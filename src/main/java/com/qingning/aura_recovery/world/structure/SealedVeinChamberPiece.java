package com.qingning.aura_recovery.world.structure;

import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.custom.AzureCliffSteleBlock;
import com.qingning.aura_recovery.block.custom.SealedVeinAltarBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/**
 * 「九锁封脉古洞」结构件：
 * <ul>
 *   <li>地表（{@code surfaceY}）：青石前庭、石坊山门、铁栏封锁与陆青崖遗刻主碑（variant 0）；</li>
 *   <li>北侧下沉青石阶梯（通向 {@code surfaceY - 8}）；</li>
 *   <li>山腹环形古剑台（半径 8、高 8）：中央为「九锁封脉灵眼」，四角矗立 4 座锁脉石柱（柱顶镶嵌可破坏的锁脉晶核）。</li>
 * </ul>
 */
public class SealedVeinChamberPiece extends StructurePiece {

    /** 锁脉阵核方块：破坏 4 根柱顶的它可彻底瓦解守脉剑傀一阶段的锁脉减伤护盾！ */
    public static final BlockState LOCK_CORE_BLOCK = Blocks.CRYING_OBSIDIAN.getDefaultState();

    private final int centerX;
    private final int surfaceY;
    private final int centerZ;
    private final long seed;

    public SealedVeinChamberPiece(int centerX, int surfaceY, int centerZ, long seed) {
        super(ModStructures.SEALED_VEIN_CHAMBER_PIECE, 0,
                new BlockBox(centerX - 11, surfaceY - 12, centerZ - 11, centerX + 11, surfaceY + 9, centerZ + 18));
        this.centerX = centerX;
        this.surfaceY = surfaceY;
        this.centerZ = centerZ;
        this.seed = seed;
    }

    public SealedVeinChamberPiece(StructureContext context, NbtCompound nbt) {
        super(ModStructures.SEALED_VEIN_CHAMBER_PIECE, nbt);
        this.centerX = nbt.getInt("CX", 0);
        this.surfaceY = nbt.getInt("SY", 72);
        this.centerZ = nbt.getInt("CZ", 0);
        this.seed = nbt.getLong("Seed", 0L);
    }

    @Override
    protected void writeNbt(StructureContext context, NbtCompound nbt) {
        nbt.putInt("CX", this.centerX);
        nbt.putInt("SY", this.surfaceY);
        nbt.putInt("CZ", this.centerZ);
        nbt.putLong("Seed", this.seed);
    }

    @Override
    public void generate(StructureWorldAccess world, StructureAccessor structureAccessor, ChunkGenerator chunkGenerator,
                         Random random, BlockBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        int chamberY = this.surfaceY - 8;

        // 1. 山腹环形古剑台（以 centerX, chamberY, centerZ 为中心，半径 8，高 8）
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -9; dz <= 9; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist > 9.4) {
                    continue;
                }
                int x = this.centerX + dx;
                int z = this.centerZ + dz;

                // 地面两层坚实基座
                boolean innerRing = dist <= 7.8;
                BlockState floor = innerRing
                        ? ((Math.abs(dx) + Math.abs(dz)) % 2 == 0
                        ? ModBlocks.BLUESTONE_PAVING.getDefaultState()
                        : Blocks.POLISHED_DEEPSLATE.getDefaultState())
                        : Blocks.DEEPSLATE_BRICKS.getDefaultState();
                setBlock(world, chunkBox, x, chamberY - 1, z, floor);
                setBlock(world, chunkBox, x, chamberY - 2, z, Blocks.DEEPSLATE_TILES.getDefaultState());

                // 穹顶与石壁
                int domeHeight = dist <= 5.5 ? 7 : (dist <= 7.5 ? 6 : 5);
                for (int dy = 0; dy <= domeHeight; dy++) {
                    int y = chamberY + dy;
                    boolean isWall = dist > 7.8 || dy == domeHeight;
                    if (isWall) {
                        BlockState wall = (dy == 0 || dy == domeHeight)
                                ? Blocks.DEEPSLATE_BRICKS.getDefaultState()
                                : ((x + y + z) % 5 == 0
                                ? Blocks.CRACKED_DEEPSLATE_BRICKS.getDefaultState()
                                : Blocks.DEEPSLATE_TILES.getDefaultState());
                        setBlock(world, chunkBox, x, y, z, wall);
                    } else {
                        setBlock(world, chunkBox, x, y, z, Blocks.AIR.getDefaultState());
                    }
                }
            }
        }

        // 2. 中央剑台基座 + 九锁封脉灵眼
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                setBlock(world, chunkBox, this.centerX + dx, chamberY, this.centerZ + dz,
                        Blocks.POLISHED_DEEPSLATE_SLAB.getDefaultState());
            }
        }
        setBlock(world, chunkBox, this.centerX, chamberY, this.centerZ,
                ModBlocks.SEALED_VEIN_ALTAR.getDefaultState().with(SealedVeinAltarBlock.UNSEALED, false));

        // 3. 四座锁脉石柱（位于 (±5, ±5) 处，柱顶为可破坏的锁脉阵核）
        int[][] pillarOffsets = {{-5, -5}, {5, -5}, {-5, 5}, {5, 5}};
        for (int[] off : pillarOffsets) {
            int px = this.centerX + off[0];
            int pz = this.centerZ + off[1];
            setBlock(world, chunkBox, px, chamberY, pz, Blocks.CHISELED_DEEPSLATE.getDefaultState());
            setBlock(world, chunkBox, px, chamberY + 1, pz, Blocks.DEEPSLATE_BRICK_WALL.getDefaultState());
            setBlock(world, chunkBox, px, chamberY + 2, pz, Blocks.DEEPSLATE_BRICK_WALL.getDefaultState());
            setBlock(world, chunkBox, px, chamberY + 3, pz, LOCK_CORE_BLOCK);
            setBlock(world, chunkBox, px, chamberY + 4, pz, Blocks.IRON_BARS.getDefaultState());
            setBlock(world, chunkBox, px, chamberY + 5, pz, Blocks.IRON_BARS.getDefaultState());
        }

        // 剑台四方壁灯
        setBlock(world, chunkBox, this.centerX - 7, chamberY + 2, this.centerZ, Blocks.SOUL_LANTERN.getDefaultState());
        setBlock(world, chunkBox, this.centerX + 7, chamberY + 2, this.centerZ, Blocks.SOUL_LANTERN.getDefaultState());
        setBlock(world, chunkBox, this.centerX, chamberY + 2, this.centerZ - 7, Blocks.SOUL_LANTERN.getDefaultState());

        // 4. 南侧下沉阶梯通道（从 chamberY 沿 +Z 一路上升到 surfaceY，确保玩家可直达地表！）
        for (int step = 0; step < 9; step++) {
            int z = this.centerZ + 7 + step;
            int stepY = chamberY + step;
            for (int dx = -2; dx <= 2; dx++) {
                int x = this.centerX + dx;
                boolean edge = Math.abs(dx) == 2;
                setBlock(world, chunkBox, x, stepY - 1, z, Blocks.DEEPSLATE_BRICKS.getDefaultState());
                if (!edge) {
                    setBlock(world, chunkBox, x, stepY, z, ModBlocks.BLUESTONE_PAVING.getDefaultState());
                    for (int airY = 1; airY <= 4; airY++) {
                        setBlock(world, chunkBox, x, stepY + airY, z, Blocks.AIR.getDefaultState());
                    }
                    if (step < 7) {
                        setBlock(world, chunkBox, x, stepY + 5, z, Blocks.DEEPSLATE_BRICKS.getDefaultState());
                    }
                } else {
                    for (int wallY = 0; wallY <= 4; wallY++) {
                        setBlock(world, chunkBox, x, stepY + wallY, z, Blocks.DEEPSLATE_BRICKS.getDefaultState());
                    }
                }
            }
        }

        // 5. 地表显露的青崖山门坊与陆青崖封脉主碑（位于 +Z = 15..17，绝不埋没）
        int gateZ = this.centerZ + 15;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -1; dz <= 2; dz++) {
                int x = this.centerX + dx;
                int z = gateZ + dz;
                setBlock(world, chunkBox, x, this.surfaceY, z, ModBlocks.BLUESTONE_PAVING.getDefaultState());
                // 向下补齐悬空地基
                for (int fillY = 1; fillY <= 4; fillY++) {
                    BlockPos belowPos = new BlockPos(x, this.surfaceY - fillY, z);
                    if (chunkBox.contains(belowPos) && !world.getBlockState(belowPos).isSolidBlock(world, belowPos)) {
                        world.setBlockState(belowPos, Blocks.ANDESITE.getDefaultState(), 2);
                    }
                }
                for (int clearY = 1; clearY <= 6; clearY++) {
                    setBlock(world, chunkBox, x, this.surfaceY + clearY, z, Blocks.AIR.getDefaultState());
                }
            }
        }

        // 山门左右石柱 + 横梁 + 魂灯
        for (int dy = 1; dy <= 5; dy++) {
            setBlock(world, chunkBox, this.centerX - 3, this.surfaceY + dy, gateZ, Blocks.DEEPSLATE_BRICKS.getDefaultState());
            setBlock(world, chunkBox, this.centerX + 3, this.surfaceY + dy, gateZ, Blocks.DEEPSLATE_BRICKS.getDefaultState());
        }
        for (int dx = -3; dx <= 3; dx++) {
            setBlock(world, chunkBox, this.centerX + dx, this.surfaceY + 5, gateZ, Blocks.POLISHED_DEEPSLATE.getDefaultState());
            setBlock(world, chunkBox, this.centerX + dx, this.surfaceY + 6, gateZ, Blocks.DEEPSLATE_TILE_SLAB.getDefaultState());
        }
        setBlock(world, chunkBox, this.centerX - 2, this.surfaceY + 4, gateZ, Blocks.SOUL_LANTERN.getDefaultState());
        setBlock(world, chunkBox, this.centerX + 2, this.surfaceY + 4, gateZ, Blocks.SOUL_LANTERN.getDefaultState());

        // 门前矗立陆青崖封脉主碑（variant = 0，面向南侧迎客）
        setBlock(world, chunkBox, this.centerX + 2, this.surfaceY + 1, gateZ + 2,
                ModBlocks.AZURE_CLIFF_STELE.getDefaultState()
                        .with(AzureCliffSteleBlock.FACING, Direction.SOUTH)
                        .with(AzureCliffSteleBlock.VARIANT, 0));
    }

    private void setBlock(StructureWorldAccess world, BlockBox box, int x, int y, int z, BlockState state) {
        BlockPos pos = new BlockPos(x, y, z);
        if (box.contains(pos)) {
            world.setBlockState(pos, state, 2);
        }
    }
}
