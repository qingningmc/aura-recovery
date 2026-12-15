package com.qingning.aura_recovery.world.structure;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.custom.SpiritCrystalClusterBlock;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LanternBlock;
import net.minecraft.loot.LootTable;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/**
 * 上古修士洞府遗迹结构件：
 * <ul>
 *   <li>地表：残破苔石砖石亭、四角断柱、受损聚灵祭坛（嵌灵石块与发光外露灵石簇）+ 向下实心扎根基座；</li>
 *   <li>地下：藏于祭坛正下方的 9×5×9 上古藏经密室，内设古籍案、书架、灵魂灯笼与 2 个功法战利品宝箱！</li>
 * </ul>
 */
public class AncientRuinPiece extends StructurePiece {

    public static final RegistryKey<LootTable> RUIN_CHEST_LOOT =
            RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of(Aura_Recovery.MOD_ID, "chests/ancient_cultivator_ruin"));

    private final int centerX;
    private final int baseY;
    private final int centerZ;
    private final int elementOrdinal;
    private final long seed;

    public AncientRuinPiece(int centerX, int baseY, int centerZ, SpiritElement element, long seed) {
        super(ModStructures.ANCIENT_RUIN_PIECE, 0,
                new BlockBox(centerX - 8, baseY - 12, centerZ - 8, centerX + 8, baseY + 12, centerZ + 8));
        this.centerX = centerX;
        this.baseY = baseY;
        this.centerZ = centerZ;
        this.elementOrdinal = element.ordinal();
        this.seed = seed;
    }

    public AncientRuinPiece(StructureContext context, NbtCompound nbt) {
        super(ModStructures.ANCIENT_RUIN_PIECE, nbt);
        this.centerX = nbt.getInt("CX", 0);
        this.baseY = nbt.getInt("BY", 70);
        this.centerZ = nbt.getInt("CZ", 0);
        this.elementOrdinal = nbt.getInt("Elem", 0);
        this.seed = nbt.getLong("Seed", 0L);
    }

    @Override
    protected void writeNbt(StructureContext context, NbtCompound nbt) {
        nbt.putInt("CX", this.centerX);
        nbt.putInt("BY", this.baseY);
        nbt.putInt("CZ", this.centerZ);
        nbt.putInt("Elem", this.elementOrdinal);
        nbt.putLong("Seed", this.seed);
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
        Random det = Random.create(this.seed);
        SpiritElement[] all = SpiritElement.values();
        SpiritElement el = all[Math.floorMod(this.elementOrdinal, all.length)];
        Block spiritBlock = spiritBlockFor(el);
        Block spiritCluster = clusterFor(el);

        // 1. 地表石台基座（-6..6, y = baseY - 1..baseY），向下扎根填实防浮空
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                boolean corner = Math.abs(dx) == 6 && Math.abs(dz) == 6;
                if (corner) {
                    continue;
                }
                int wx = this.centerX + dx;
                int wz = this.centerZ + dz;
                if (wx < chunkBox.getMinX() || wx > chunkBox.getMaxX() || wz < chunkBox.getMinZ() || wz > chunkBox.getMaxZ()) {
                    continue;
                }

                // 清空地表上方空气
                for (int dy = 1; dy <= 8; dy++) {
                    setInBox(world, chunkBox, wx, this.baseY + dy, wz, Blocks.AIR.getDefaultState());
                }

                // 基座表层：外圈磨制深板岩，内圈沧桑石砖
                boolean border = Math.abs(dx) == 6 || Math.abs(dz) == 6;
                BlockState floor = border ? Blocks.POLISHED_DEEPSLATE.getDefaultState() : weatheredBrick(wx, this.baseY, wz);
                setInBox(world, chunkBox, wx, this.baseY, wz, floor);

                // 向下填实至实心原地形（最多 10 格）
                BlockPos.Mutable down = new BlockPos.Mutable();
                for (int dy = -1; dy >= -10; dy--) {
                    int wy = this.baseY + dy;
                    if (wy < world.getBottomY() + 2) {
                        break;
                    }
                    down.set(wx, wy, wz);
                    if (world.getBlockState(down).isOpaqueFullCube()) {
                        break;
                    }
                    setInBox(world, chunkBox, wx, wy, wz, Blocks.COBBLED_DEEPSLATE.getDefaultState());
                }
            }
        }

        // 2. 四角残破石柱（随机断柱高度 4..7）+ 顶部悬灯/藤蔓沧桑感
        int[][] pillars = {{-5, -5}, {5, -5}, {-5, 5}, {5, 5}};
        for (int[] p : pillars) {
            int pHeight = 4 + det.nextInt(4);
            int px = this.centerX + p[0];
            int pz = this.centerZ + p[1];
            for (int dy = 1; dy <= pHeight; dy++) {
                BlockState col = (dy == 1 || dy == pHeight)
                        ? Blocks.CHISELED_STONE_BRICKS.getDefaultState()
                        : weatheredBrick(px, this.baseY + dy, pz);
                setInBox(world, chunkBox, px, this.baseY + dy, pz, col);
            }
            if (pHeight >= 6) {
                setInBox(world, chunkBox, px, this.baseY + pHeight + 1, pz,
                        Blocks.SOUL_LANTERN.getDefaultState().with(LanternBlock.HANGING, false));
            }
        }

        // 3. 中央上古聚灵石坛（方解石 + 灵石块 + 外露灵石簇）
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int dist = Math.abs(dx) + Math.abs(dz);
                if (dist > 3) {
                    continue;
                }
                int wx = this.centerX + dx;
                int wz = this.centerZ + dz;
                if (dist == 0) {
                    setInBox(world, chunkBox, wx, this.baseY + 1, wz, spiritBlock.getDefaultState());
                    setInBox(world, chunkBox, wx, this.baseY + 2, wz,
                            spiritCluster.getDefaultState()
                                    .with(SpiritCrystalClusterBlock.FACING, Direction.UP)
                                    .with(SpiritCrystalClusterBlock.STAGE, 2)
                                    .with(SpiritCrystalClusterBlock.WATERLOGGED, false));
                    BlockPos clusterPos = new BlockPos(wx, this.baseY + 2, wz);
                    if (chunkBox.contains(clusterPos)
                            && world.getBlockEntity(clusterPos) instanceof com.qingning.aura_recovery.block.entity.custom.SpiritMineralBlockEntity be) {
                        be.setStoneDataImmediate(com.qingning.aura_recovery.cultivation.SpiritStoneData.singleElement(
                                com.qingning.aura_recovery.cultivation.SpiritStoneSize.STANDARD,
                                com.qingning.aura_recovery.alchemy.PillGrade.SPIRIT,
                                el, 100));
                    }
                } else if (dist == 1) {
                    setInBox(world, chunkBox, wx, this.baseY + 1, wz, Blocks.CALCITE.getDefaultState());
                } else {
                    setInBox(world, chunkBox, wx, this.baseY, wz, Blocks.TUFF.getDefaultState());
                }
            }
        }

        // 4. 地下藏经密室（-4..4, y = baseY - 6 .. baseY - 2）
        int vaultFloorY = this.baseY - 6;
        int vaultCeilY = this.baseY - 2;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int wx = this.centerX + dx;
                int wz = this.centerZ + dz;
                boolean wall = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                for (int y = vaultFloorY; y <= vaultCeilY; y++) {
                    if (y == vaultFloorY || y == vaultCeilY || wall) {
                        setInBox(world, chunkBox, wx, y, wz, weatheredBrick(wx, y, wz));
                    } else {
                        setInBox(world, chunkBox, wx, y, wz, Blocks.CAVE_AIR.getDefaultState());
                    }
                }
            }
        }

        // 密室内部陈设：中央古籍案、两侧书架、灵魂灯笼与 2 个战利品宝箱
        int interiorY = vaultFloorY + 1;
        setInBox(world, chunkBox, this.centerX, interiorY, this.centerZ, ModBlocks.ANCIENT_DESK.getDefaultState());
        setInBox(world, chunkBox, this.centerX - 3, interiorY, this.centerZ - 3, Blocks.BOOKSHELF.getDefaultState());
        setInBox(world, chunkBox, this.centerX - 3, interiorY + 1, this.centerZ - 3, Blocks.BOOKSHELF.getDefaultState());
        setInBox(world, chunkBox, this.centerX + 3, interiorY, this.centerZ - 3, Blocks.BOOKSHELF.getDefaultState());
        setInBox(world, chunkBox, this.centerX + 3, interiorY + 1, this.centerZ - 3, Blocks.BOOKSHELF.getDefaultState());

        setInBox(world, chunkBox, this.centerX, vaultCeilY - 1, this.centerZ,
                Blocks.SOUL_LANTERN.getDefaultState().with(LanternBlock.HANGING, true));

        // 2 个上古洞府战利品宝箱（产出功法玉简与灵石）
        BlockPos chest1 = new BlockPos(this.centerX - 2, interiorY, this.centerZ + 2);
        BlockPos chest2 = new BlockPos(this.centerX + 2, interiorY, this.centerZ + 2);
        if (chunkBox.contains(chest1)) {
            this.addChest(world, chunkBox, det, chest1, RUIN_CHEST_LOOT, null);
        }
        if (chunkBox.contains(chest2)) {
            this.addChest(world, chunkBox, det, chest2, RUIN_CHEST_LOOT, null);
        }
    }

    private static void setInBox(StructureWorldAccess world, BlockBox box, int x, int y, int z, BlockState state) {
        BlockPos pos = new BlockPos(x, y, z);
        if (box.contains(pos) && !world.getBlockState(pos).isOf(Blocks.BEDROCK)) {
            world.setBlockState(pos, state, Block.NOTIFY_LISTENERS);
        }
    }

    private static BlockState weatheredBrick(int x, int y, int z) {
        long h = (x * 374761393L + y * 668265263L + z * 2147483647L);
        h = (h ^ (h >>> 13)) * 1274126177L;
        int r = (int) ((h >>> 16) & 0xFF);
        if (r < 65) {
            return Blocks.MOSSY_STONE_BRICKS.getDefaultState();
        }
        if (r < 120) {
            return Blocks.CRACKED_STONE_BRICKS.getDefaultState();
        }
        return Blocks.STONE_BRICKS.getDefaultState();
    }

    private static Block spiritBlockFor(SpiritElement el) {
        return ModBlocks.SPIRIT_MOTHER_ROCK;
    }

    private static Block clusterFor(SpiritElement el) {
        return ModBlocks.SPIRIT_CRYSTAL_CLUSTER;
    }
}
