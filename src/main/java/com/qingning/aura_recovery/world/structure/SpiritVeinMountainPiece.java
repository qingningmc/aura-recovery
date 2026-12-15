package com.qingning.aura_recovery.world.structure;

import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import net.minecraft.block.AmethystClusterBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/**
 * 巨型跨区块「灵脉矿山」结构件（直径 64～88 格，高 34～52 格）：
 * <ul>
 *   <li>多峰联绵的石头山地（主峰 + 2～3 座侧峰），表层与内部贯穿凝灰岩（Tuff）与方解石（Calcite）交织的矿脉纹路；</li>
 *   <li>整座山只孕育<b>单一五行属性</b>，内部生成 6 条蜿蜒矿脉交汇于核心节点；</li>
 *   <li>在矿脉交汇处形成 1～2 座大型空心灵石晶洞（凝灰岩外壳、方解石中层、灵石块/灵石母岩内壁、六向外露灵石簇）；</li>
 *   <li>完全按 {@code chunkBox} 确定性逐区块裁剪生成，无 3×3 区块边界裁切问题。</li>
 * </ul>
 */
public class SpiritVeinMountainPiece extends StructurePiece {

    private static final Direction[] DIRECTIONS = Direction.values();
    /** 包围盒向下预留足够深度，保证在陡峭山崖/峡谷边缘也能一路扎根到真实地面不浮空。 */
    private static final int BOX_MIN_SINK = 96;

    private final int centerX;
    private final int baseY;
    private final int centerZ;
    private final int radius;
    private final int height;
    private final int elementOrdinal;
    private final long layoutSeed;

    private record Peak(double ox, double oz, double rad, double h) {
    }

    private static final class VeinSegment {
        final double x1, y1, z1;
        final double vx, vy, vz, lenSq;
        final double thicknessSq, coreThicknessSq;
        final double minX, maxX, minY, maxY, minZ, maxZ;

        VeinSegment(double x1, double y1, double z1, double x2, double y2, double z2, double thickness) {
            this.x1 = x1;
            this.y1 = y1;
            this.z1 = z1;
            this.vx = x2 - x1;
            this.vy = y2 - y1;
            this.vz = z2 - z1;
            this.lenSq = vx * vx + vy * vy + vz * vz;
            this.thicknessSq = thickness * thickness;
            double core = thickness * 0.65;
            this.coreThicknessSq = core * core;
            this.minX = Math.min(x1, x2) - thickness;
            this.maxX = Math.max(x1, x2) + thickness;
            this.minY = Math.min(y1, y2) - thickness;
            this.maxY = Math.max(y1, y2) + thickness;
            this.minZ = Math.min(z1, z2) - thickness;
            this.maxZ = Math.max(z1, z2) + thickness;
        }
    }

    private record Geode(double x, double y, double z, double rInner) {
    }

    public SpiritVeinMountainPiece(int centerX, int baseY, int centerZ, int radius, int height, SpiritElement element, long layoutSeed) {
        super(ModStructures.SPIRIT_VEIN_MOUNTAIN_PIECE, 0, createBox(centerX, baseY, centerZ, radius, height));
        this.centerX = centerX;
        this.baseY = baseY;
        this.centerZ = centerZ;
        this.radius = radius;
        this.height = height;
        this.elementOrdinal = element.ordinal();
        this.layoutSeed = layoutSeed;
    }

    public SpiritVeinMountainPiece(StructureContext context, NbtCompound nbt) {
        super(ModStructures.SPIRIT_VEIN_MOUNTAIN_PIECE, nbt);
        this.centerX = nbt.getInt("CX", 0);
        this.baseY = nbt.getInt("BY", 80);
        this.centerZ = nbt.getInt("CZ", 0);
        this.radius = nbt.getInt("Rad", 36);
        this.height = nbt.getInt("Hgt", 42);
        this.elementOrdinal = nbt.getInt("Elem", 0);
        this.layoutSeed = nbt.getLong("Seed", 0L);
    }

    private static BlockBox createBox(int cx, int by, int cz, int radius, int height) {
        int pad = radius + 4;
        return new BlockBox(cx - pad, Math.max(-64, by - BOX_MIN_SINK), cz - pad, cx + pad, by + height + 4, cz + pad);
    }

    @Override
    protected void writeNbt(StructureContext context, NbtCompound nbt) {
        nbt.putInt("CX", this.centerX);
        nbt.putInt("BY", this.baseY);
        nbt.putInt("CZ", this.centerZ);
        nbt.putInt("Rad", this.radius);
        nbt.putInt("Hgt", this.height);
        nbt.putInt("Elem", this.elementOrdinal);
        nbt.putLong("Seed", this.layoutSeed);
    }

    @Override
    public void generate(
            StructureWorldAccess world,
            StructureAccessor structureAccessor,
            ChunkGenerator chunkGenerator,
            Random chunkRandom,
            BlockBox chunkBox,
            ChunkPos chunkPos,
            BlockPos pivot
    ) {
        int minX = Math.max(this.boundingBox.getMinX(), chunkBox.getMinX());
        int maxX = Math.min(this.boundingBox.getMaxX(), chunkBox.getMaxX());
        int minZ = Math.max(this.boundingBox.getMinZ(), chunkBox.getMinZ());
        int maxZ = Math.min(this.boundingBox.getMaxZ(), chunkBox.getMaxZ());
        if (minX > maxX || minZ > maxZ) {
            return;
        }

        // 用固定 layoutSeed 确定性重建山峰、矿脉与晶洞几何，确保跨区块无缝衔接
        Random det = Random.create(this.layoutSeed);
        double phase1 = det.nextDouble() * MathHelper.TAU;
        double phase2 = det.nextDouble() * MathHelper.TAU;

        // 1. 主峰 + 3 座侧峰构成连绵山地
        Peak[] peaks = new Peak[4];
        peaks[0] = new Peak(0.0, 0.0, this.radius * 0.78, this.height);
        for (int i = 1; i < peaks.length; i++) {
            double angle = (MathHelper.TAU / 3.0) * (i - 1) + (det.nextDouble() - 0.5) * 0.65;
            double dist = this.radius * (0.36 + det.nextDouble() * 0.22);
            double subRad = this.radius * (0.44 + det.nextDouble() * 0.16);
            double subH = this.height * (0.58 + det.nextDouble() * 0.24);
            peaks[i] = new Peak(Math.cos(angle) * dist, Math.sin(angle) * dist, subRad, subH);
        }

        // 2. 矿脉交汇核心 + 1~2 座晶洞
        double mainCoreX = this.centerX + (det.nextDouble() - 0.5) * 4.0;
        double mainCoreY = this.baseY + this.height * 0.30;
        double mainCoreZ = this.centerZ + (det.nextDouble() - 0.5) * 4.0;

        boolean hasMainGeode = det.nextFloat() < 0.85F;
        boolean hasSubGeode = det.nextFloat() < 0.50F;
        double subCoreX = this.centerX + peaks[1].ox * 0.72;
        double subCoreY = this.baseY + peaks[1].h * 0.32;
        double subCoreZ = this.centerZ + peaks[1].oz * 0.72;

        Geode[] geodes = new Geode[2];
        geodes[0] = hasMainGeode ? new Geode(mainCoreX, mainCoreY, mainCoreZ, 4.4 + det.nextDouble() * 1.4) : null;
        geodes[1] = hasSubGeode ? new Geode(subCoreX, subCoreY, subCoreZ, 3.0 + det.nextDouble() * 1.0) : null;

        // 3. 从主交汇核向外辐射 6 条折线灵石矿脉（含一条连通副交汇核）
        VeinSegment[] segments = new VeinSegment[12];
        int segIdx = 0;
        // 连通主核与副核的主脉
        double midX = (mainCoreX + subCoreX) * 0.5 + (det.nextDouble() - 0.5) * 4.0;
        double midY = (mainCoreY + subCoreY) * 0.5 + (det.nextDouble() - 0.5) * 3.0;
        double midZ = (mainCoreZ + subCoreZ) * 0.5 + (det.nextDouble() - 0.5) * 4.0;
        segments[segIdx++] = new VeinSegment(mainCoreX, mainCoreY, mainCoreZ, midX, midY, midZ, 2.2);
        segments[segIdx++] = new VeinSegment(midX, midY, midZ, subCoreX, subCoreY, subCoreZ, 2.0);

        for (int v = 0; v < 5; v++) {
            double yaw = (MathHelper.TAU / 5.0) * v + (det.nextDouble() - 0.5) * 0.45;
            double len1 = this.radius * (0.35 + det.nextDouble() * 0.15);
            double len2 = this.radius * (0.72 + det.nextDouble() * 0.18);
            double dy1 = (det.nextDouble() - 0.45) * 10.0;
            double dy2 = (det.nextDouble() - 0.55) * 12.0;

            double x1 = mainCoreX + Math.cos(yaw) * len1;
            double y1 = mainCoreY + dy1;
            double z1 = mainCoreZ + Math.sin(yaw) * len1;

            double yaw2 = yaw + (det.nextDouble() - 0.5) * 0.55;
            double x2 = mainCoreX + Math.cos(yaw2) * len2;
            double y2 = mainCoreY + dy2;
            double z2 = mainCoreZ + Math.sin(yaw2) * len2;

            segments[segIdx++] = new VeinSegment(mainCoreX, mainCoreY, mainCoreZ, x1, y1, z1, 2.1);
            segments[segIdx++] = new VeinSegment(x1, y1, z1, x2, y2, z2, 1.7);
        }

        SpiritElement[] elements = SpiritElement.FIVE_ELEMENTS;
        SpiritElement element = elements[Math.floorMod(this.elementOrdinal, elements.length)];
        Block oreBlock = oreFor(element);
        Block rawOreBlock = rawOreFor(element);
        Block stoneBlock = blockFor(element);
        Block buddingBlock = buddingFor(element);
        Block clusterBlock = clusterFor(element);

        BlockPos.Mutable pos = new BlockPos.Mutable();

        // ---- 第一遍：在本区块范围内铺设山体、凝灰岩/方解石脉络、灵石矿脉与晶洞壳腔 ----
        int worldBottom = world.getBottomY() + 2;
        for (int x = minX; x <= maxX; x++) {
            int dx = x - this.centerX;
            for (int z = minZ; z <= maxZ; z++) {
                int dz = z - this.centerZ;
                double strength = computeMountainStrength(dx, dz, peaks, phase1, phase2);
                if (strength <= 0.0) {
                    continue;
                }

                // 查询该列真实固体地面高度（跳过树干/树叶/积雪/水），让山脚自然贴合山坡、底部一路扎根绝不浮空
                int localGroundY = findSolidGroundY(world, pos, x, z, this.baseY + this.height);
                // 核心区以 baseY 为主、外缘平滑过渡到 localGroundY，使山体边缘无缝融入原生山坡
                double edgeBlend = MathHelper.clamp(1.0 - strength * 1.4, 0.0, 1.0);
                int colBaseY = (int) Math.round(MathHelper.lerp(edgeBlend, this.baseY, localGroundY));
                int topOffset = (int) Math.round(this.height * strength);
                int maxY = Math.min(this.boundingBox.getMaxY(), colBaseY + topOffset);

                // 向下必须覆盖到真实固体地面以下 3 格（确保陡坡/悬崖边 100% 实心扎根，无任何悬空缝隙），
                // 同时在山体核心区也至少覆盖到 baseY - 14 以便内部矿脉/晶洞完整生成
                int minY = Math.max(worldBottom, Math.min(localGroundY - 3, this.baseY - 14));

                for (int y = minY; y <= maxY; y++) {
                    pos.set(x, y, z);
                    BlockState existing = world.getBlockState(pos);
                    if (existing.isOf(Blocks.BEDROCK)) {
                        continue;
                    }

                    // 优先判断晶洞（空腔 / 灵石内壁 / 方解石中层 / 凝灰岩外壳）
                    BlockState geodeState = sampleGeodes(x, y, z, geodes, stoneBlock, buddingBlock, oreBlock);
                    if (geodeState != null) {
                        world.setBlockState(pos, geodeState, Block.NOTIFY_LISTENERS);
                        continue;
                    }

                    // 灵石矿脉（可穿透原有地下岩层）
                    BlockState veinState = sampleSpiritVeins(x, y, z, segments, oreBlock, rawOreBlock);
                    if (veinState != null) {
                        world.setBlockState(pos, veinState, Block.NOTIFY_LISTENERS);
                        continue;
                    }

                    // 已经深入真实原生实心岩体 3 格以下：保留原岩层，仅在凝灰岩/方解石脉络处渗透
                    if (y < localGroundY - 3 && isSolidTerrain(existing)) {
                        BlockState veinRock = sampleTuffOrCalcite(x, y, z, phase1, phase2);
                        if (veinRock != null) {
                            world.setBlockState(pos, veinRock, Block.NOTIFY_LISTENERS);
                        }
                        continue;
                    }

                    // 常规山体岩石 + 凝灰岩/方解石脉络（同时无缝填实山脚至真实地面的所有空隙）
                    BlockState rock = pickMountainRock(x, y, z, colBaseY, phase1, phase2);
                    world.setBlockState(pos, rock, Block.NOTIFY_LISTENERS);
                }
            }
        }

        // ---- 第二遍：在晶洞内壁朝向空腔的面上生长外露灵石簇 ----
        BlockPos.Mutable neighbor = new BlockPos.Mutable();
        for (Geode geode : geodes) {
            if (geode == null) {
                continue;
            }
            int r = MathHelper.ceil(geode.rInner) + 2;
            int gxMin = Math.max(minX, MathHelper.floor(geode.x) - r);
            int gxMax = Math.min(maxX, MathHelper.ceil(geode.x) + r);
            int gzMin = Math.max(minZ, MathHelper.floor(geode.z) - r);
            int gzMax = Math.min(maxZ, MathHelper.ceil(geode.z) + r);
            int gyMin = Math.max(world.getBottomY() + 2, MathHelper.floor(geode.y) - r);
            int gyMax = Math.min(this.boundingBox.getMaxY(), MathHelper.ceil(geode.y) + r);

            for (int x = gxMin; x <= gxMax; x++) {
                for (int y = gyMin; y <= gyMax; y++) {
                    for (int z = gzMin; z <= gzMax; z++) {
                        pos.set(x, y, z);
                        if (!world.getBlockState(pos).isAir()) {
                            continue;
                        }
                        double d = geodeDist(x, y, z, geode);
                        if (d >= geode.rInner) {
                            continue;
                        }
                        // 检查六个方向是否贴着母岩或灵石块，按确定性哈希放置外露灵石簇
                        for (Direction dir : DIRECTIONS) {
                            neighbor.set(pos, dir.getOpposite());
                            BlockState support = world.getBlockState(neighbor);
                            if ((support.isOf(buddingBlock) || support.isOf(stoneBlock))
                                    && hashFloat(x, y, z, dir.ordinal() * 31 + 7) < 0.38F) {
                                world.setBlockState(pos, clusterBlock.getDefaultState()
                                        .with(com.qingning.aura_recovery.block.custom.SpiritCrystalClusterBlock.FACING, dir)
                                        .with(com.qingning.aura_recovery.block.custom.SpiritCrystalClusterBlock.STAGE, 2)
                                        .with(com.qingning.aura_recovery.block.custom.SpiritCrystalClusterBlock.WATERLOGGED, false), Block.NOTIFY_LISTENERS);
                                if (world.getBlockEntity(pos) instanceof com.qingning.aura_recovery.block.entity.custom.SpiritMineralBlockEntity be) {
                                    be.setStoneDataImmediate(com.qingning.aura_recovery.cultivation.SpiritStoneData.singleElement(
                                            com.qingning.aura_recovery.cultivation.SpiritStoneSize.STANDARD,
                                            com.qingning.aura_recovery.alchemy.PillGrade.MORTAL,
                                            element, 100));
                                }
                                break;
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * 计算多峰联绵山地的归一化高度权重（0 表示超出山脚，1 表示主峰最高点）。
     */
    private static double computeMountainStrength(int dx, int dz, Peak[] peaks, double phase1, double phase2) {
        double maxPeakH = Math.max(1.0, peaks[0].h);
        double best = 0.0;
        double ridgeNoise = (Math.sin(dx * 0.13 + phase1) * Math.cos(dz * 0.13 - phase2)
                + 0.5 * Math.sin((dx - dz) * 0.24 + phase2)) * 0.12;
        for (Peak p : peaks) {
            double px = dx - p.ox;
            double pz = dz - p.oz;
            double norm = Math.sqrt(px * px + pz * pz) / p.rad + ridgeNoise;
            if (norm < 1.0) {
                // 山脚平缓过渡、山腰陡峭、山顶嶙峋
                double h = (p.h / maxPeakH) * Math.pow(1.0 - norm, 1.45);
                if (h > best) {
                    best = h;
                }
            }
        }
        return best;
    }

    /** 从海洋底高度图起点向下寻找该列真正的实心地面（跳过树木/水），仅需 1~4 次查询。 */
    private static int findSolidGroundY(StructureWorldAccess world, BlockPos.Mutable pos, int x, int z, int topHint) {
        int startY = Math.min(world.getTopYInclusive(), world.getTopY(Heightmap.Type.OCEAN_FLOOR_WG, x, z));
        int bottomY = world.getBottomY() + 2;
        for (int y = startY; y >= bottomY; y--) {
            pos.set(x, y, z);
            if (isSolidTerrain(world.getBlockState(pos))) {
                return y;
            }
        }
        return bottomY;
    }

    private static boolean isSolidTerrain(BlockState state) {
        if (!state.isOpaqueFullCube()) {
            return false;
        }
        return !state.isIn(BlockTags.LOGS) && !state.isIn(BlockTags.LEAVES);
    }

    private static double geodeDist(int x, int y, int z, Geode g) {
        double dx = x - g.x;
        double dy = (y - g.y) * 1.15;
        double dz = z - g.z;
        double warp = Math.sin(x * 0.45 + z * 0.35) * 0.28;
        return Math.sqrt(dx * dx + dy * dy + dz * dz) + warp;
    }

    private static BlockState sampleGeodes(int x, int y, int z, Geode[] geodes, Block stoneBlock, Block buddingBlock, Block oreBlock) {
        for (Geode g : geodes) {
            if (g == null) {
                continue;
            }
            double rTuff = g.rInner + 3.2;
            if (Math.abs(x - g.x) > rTuff + 1 || Math.abs(y - g.y) > rTuff + 1 || Math.abs(z - g.z) > rTuff + 1) {
                continue;
            }
            double d = geodeDist(x, y, z, g);
            if (d < g.rInner) {
                return Blocks.CAVE_AIR.getDefaultState();
            }
            if (d < g.rInner + 1.1) {
                float r = hashFloat(x, y, z, 11);
                if (r < 0.30F) {
                    return buddingBlock.getDefaultState();
                }
                if (r < 0.82F) {
                    return stoneBlock.getDefaultState();
                }
                return oreBlock.getDefaultState();
            }
            if (d < g.rInner + 2.1) {
                return Blocks.CALCITE.getDefaultState();
            }
            if (d < rTuff) {
                return Blocks.TUFF.getDefaultState();
            }
        }
        return null;
    }

    private static BlockState sampleSpiritVeins(int x, int y, int z, VeinSegment[] segments, Block oreBlock, Block rawOreBlock) {
        for (VeinSegment seg : segments) {
            if (seg == null) {
                continue;
            }
            if (x < seg.minX || x > seg.maxX || y < seg.minY || y > seg.maxY || z < seg.minZ || z > seg.maxZ) {
                continue;
            }
            double distSq = distSqToSegment(x, y, z, seg);
            if (distSq <= seg.thicknessSq) {
                float h = hashFloat(x, y, z, 23);
                if (distSq <= seg.coreThicknessSq) {
                    if (h < 0.56F) {
                        return oreBlock.getDefaultState();
                    }
                    if (h < 0.88F) {
                        return rawOreBlock.getDefaultState();
                    }
                    return Blocks.CALCITE.getDefaultState();
                }
                if (h < 0.38F) {
                    return rawOreBlock.getDefaultState();
                }
                if (h < 0.68F) {
                    return Blocks.TUFF.getDefaultState();
                }
            }
        }
        return null;
    }

    private static double distSqToSegment(double px, double py, double pz, VeinSegment s) {
        double t = s.lenSq < 1e-6 ? 0.0 : ((px - s.x1) * s.vx + (py - s.y1) * s.vy + (pz - s.z1) * s.vz) / s.lenSq;
        t = MathHelper.clamp(t, 0.0, 1.0);
        double dx = px - (s.x1 + s.vx * t);
        double dy = py - (s.y1 + s.vy * t);
        double dz = pz - (s.z1 + s.vz * t);
        return dx * dx + dy * dy + dz * dz;
    }

    private static BlockState sampleTuffOrCalcite(int x, int y, int z, double phase1, double phase2) {
        double w1 = Math.abs(Math.sin(x * 0.16 + y * 0.20 + z * 0.14 + phase1));
        if (w1 < 0.075) {
            return Blocks.CALCITE.getDefaultState();
        }
        double w2 = Math.abs(Math.sin(x * 0.13 - y * 0.17 + z * 0.19 + phase2));
        if (w2 < 0.055) {
            return Blocks.CALCITE.getDefaultState();
        }
        if (w1 < 0.21 || w2 < 0.15) {
            return Blocks.TUFF.getDefaultState();
        }
        return null;
    }

    private static BlockState pickMountainRock(int x, int y, int z, int baseY, double phase1, double phase2) {
        BlockState vein = sampleTuffOrCalcite(x, y, z, phase1, phase2);
        if (vein != null) {
            return vein;
        }
        float h = hashFloat(x, y, z, 5);
        if (y < baseY - 6 && h < 0.35F) {
            return Blocks.DEEPSLATE.getDefaultState();
        }
        if (h < 0.73F) {
            return Blocks.STONE.getDefaultState();
        }
        if (h < 0.92F) {
            return Blocks.ANDESITE.getDefaultState();
        }
        return Blocks.COBBLESTONE.getDefaultState();
    }

    /** 轻量确定性 3D 哈希 -> [0, 1)，保证跨区块完全一致。 */
    private static float hashFloat(int x, int y, int z, int salt) {
        long h = x * 374761393L + y * 668265263L + z * 2147483647L + salt * 1274126177L;
        h = (h ^ (h >>> 13)) * 1274126177L;
        h ^= (h >>> 16);
        return (h & 0xFFFFL) / 65536.0F;
    }

    private static Block oreFor(SpiritElement el) {
        return ModBlocks.SPIRIT_STONE_ORE;
    }

    private static Block rawOreFor(SpiritElement el) {
        return ModBlocks.SPIRIT_STONE_ORE;
    }

    private static Block blockFor(SpiritElement el) {
        return ModBlocks.SPIRIT_MOTHER_ROCK;
    }

    private static Block buddingFor(SpiritElement el) {
        return ModBlocks.SPIRIT_MOTHER_ROCK;
    }

    private static Block clusterFor(SpiritElement el) {
        return ModBlocks.SPIRIT_CRYSTAL_CLUSTER;
    }
}
