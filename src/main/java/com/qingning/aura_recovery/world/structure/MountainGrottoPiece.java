package com.qingning.aura_recovery.world.structure;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.custom.AncientDaoSteleBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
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
 * 山体/洞穴「古修洞府」结构件：
 * 9×6×9 拱顶石室，铺青石板，中央供奉「古仙残碑」，前摆蒲团与青铜香炉，侧置古籍案、书架与起步资源宝箱。
 */
public class MountainGrottoPiece extends StructurePiece {

    public static final RegistryKey<LootTable> GROTTO_CHEST_LOOT =
            RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of(Aura_Recovery.MOD_ID, "chests/mountain_grotto"));

    private final int centerX;
    private final int baseY;
    private final int centerZ;
    private final long seed;

    public MountainGrottoPiece(int centerX, int baseY, int centerZ, long seed) {
        super(ModStructures.MOUNTAIN_GROTTO_PIECE, 0,
                new BlockBox(centerX - 6, baseY - 2, centerZ - 6, centerX + 6, baseY + 7, centerZ + 6));
        this.centerX = centerX;
        this.baseY = baseY;
        this.centerZ = centerZ;
        this.seed = seed;
    }

    public MountainGrottoPiece(StructureContext context, NbtCompound nbt) {
        super(ModStructures.MOUNTAIN_GROTTO_PIECE, nbt);
        this.centerX = nbt.getInt("CX", 0);
        this.baseY = nbt.getInt("BY", 50);
        this.centerZ = nbt.getInt("CZ", 0);
        this.seed = nbt.getLong("Seed", 0L);
    }

    @Override
    protected void writeNbt(StructureContext context, NbtCompound nbt) {
        nbt.putInt("CX", this.centerX);
        nbt.putInt("BY", this.baseY);
        nbt.putInt("CZ", this.centerZ);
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

        // 1. 掏空并构筑 9×6×9 洞府石室（x,z ∈ [-4..4], y ∈ [0..5]）
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int wx = this.centerX + dx;
                int wz = this.centerZ + dz;
                boolean wall = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                boolean corner = Math.abs(dx) == 4 && Math.abs(dz) == 4;
                boolean entrance = dz == 4 && Math.abs(dx) <= 1;

                // 地板
                BlockState floor = wall
                        ? Blocks.POLISHED_DEEPSLATE.getDefaultState()
                        : ModBlocks.BLUESTONE_PAVING.getDefaultState();
                setInBox(world, chunkBox, wx, this.baseY, wz, floor);
                setInBox(world, chunkBox, wx, this.baseY - 1, wz, Blocks.COBBLED_DEEPSLATE.getDefaultState());

                for (int dy = 1; dy <= 5; dy++) {
                    int wy = this.baseY + dy;
                    if (dy == 5) {
                        setInBox(world, chunkBox, wx, wy, wz, weatheredStone(wx, wy, wz));
                    } else if (wall) {
                        if (entrance && dy <= 3) {
                            // 南侧洞口留出 3×3 拱门，方便与周围洞穴连通
                            setInBox(world, chunkBox, wx, wy, wz, Blocks.AIR.getDefaultState());
                        } else if (corner) {
                            setInBox(world, chunkBox, wx, wy, wz, Blocks.POLISHED_DEEPSLATE.getDefaultState());
                        } else {
                            setInBox(world, chunkBox, wx, wy, wz, weatheredStone(wx, wy, wz));
                        }
                    } else {
                        setInBox(world, chunkBox, wx, wy, wz, Blocks.AIR.getDefaultState());
                    }
                }
            }
        }

        // 2. 洞府陈设：中央石台 + 古仙残碑 + 蒲团 + 香炉 + 石灯笼
        setInBox(world, chunkBox, this.centerX, this.baseY + 1, this.centerZ - 2,
                ModBlocks.ANCIENT_DAO_STELE.getDefaultState().with(AncientDaoSteleBlock.FACING, Direction.SOUTH));
        setInBox(world, chunkBox, this.centerX - 2, this.baseY + 1, this.centerZ - 2,
                ModBlocks.SECT_STONE_LANTERN.getDefaultState());
        setInBox(world, chunkBox, this.centerX + 2, this.baseY + 1, this.centerZ - 2,
                ModBlocks.SECT_STONE_LANTERN.getDefaultState());
        setInBox(world, chunkBox, this.centerX, this.baseY + 1, this.centerZ,
                ModBlocks.MEDITATION_CUSHION.getDefaultState());
        setInBox(world, chunkBox, this.centerX - 1, this.baseY + 1, this.centerZ - 1,
                ModBlocks.BRONZE_INCENSE_BURNER.getDefaultState());

        // 3. 左侧书案与书架 + 右侧修仙起步宝箱
        setInBox(world, chunkBox, this.centerX - 3, this.baseY + 1, this.centerZ + 1,
                ModBlocks.ANCIENT_DESK.getDefaultState());
        setInBox(world, chunkBox, this.centerX - 3, this.baseY + 1, this.centerZ,
                Blocks.BOOKSHELF.getDefaultState());
        setInBox(world, chunkBox, this.centerX - 3, this.baseY + 2, this.centerZ,
                Blocks.BOOKSHELF.getDefaultState());

        BlockPos chestPos = new BlockPos(this.centerX + 3, this.baseY + 1, this.centerZ);
        if (chunkBox.contains(chestPos)) {
            world.setBlockState(chestPos, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, Direction.WEST), 2);
            BlockEntity be = world.getBlockEntity(chestPos);
            if (be instanceof ChestBlockEntity chest) {
                chest.setLootTable(GROTTO_CHEST_LOOT, det.nextLong());
            }
        }
    }

    private static BlockState weatheredStone(int x, int y, int z) {
        int h = Math.floorMod(x * 31 + y * 17 + z * 13, 10);
        if (h < 2) return Blocks.MOSSY_STONE_BRICKS.getDefaultState();
        if (h < 4) return Blocks.CRACKED_STONE_BRICKS.getDefaultState();
        return Blocks.STONE_BRICKS.getDefaultState();
    }

    private static void setInBox(StructureWorldAccess world, BlockBox box, int x, int y, int z, BlockState state) {
        BlockPos pos = new BlockPos(x, y, z);
        if (box.contains(pos)) {
            world.setBlockState(pos, state, 2);
        }
    }
}
