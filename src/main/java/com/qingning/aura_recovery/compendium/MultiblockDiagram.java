package com.qingning.aura_recovery.compendium;

import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.kiln.CeramicKilnBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Direction;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * 书内交互式多方块逐层切片图解 & 真实世界 3D 方块模型全息虚影数据源：
 * 每个格位均携带真实 {@link BlockState} 模型供 {@code MultiblockHologramController} 渲染半透明真实方块模型投影。
 */
public final class MultiblockDiagram {

    public record VoxelCell(
            int x,
            int y,
            int z,
            Supplier<ItemStack> stackSupplier,
            int topColor,
            int leftColor,
            int rightColor,
            String noteKey,
            boolean checkInWorld,
            Predicate<BlockState> worldMatcher,
            @Nullable Supplier<BlockState> ghostStateSupplier
    ) {
        public VoxelCell(int x, int y, int z, Supplier<ItemStack> stackSupplier,
                         int topColor, int leftColor, int rightColor, String noteKey) {
            this(x, y, z, stackSupplier, topColor, leftColor, rightColor, noteKey,
                    true, defaultMatcher(stackSupplier), defaultGhostState(stackSupplier));
        }

        private static Predicate<BlockState> defaultMatcher(Supplier<ItemStack> supplier) {
            return state -> {
                ItemStack s = supplier.get();
                if (s.getItem() instanceof BlockItem bi) {
                    return state.isOf(bi.getBlock());
                }
                return false;
            };
        }

        private static @Nullable Supplier<BlockState> defaultGhostState(Supplier<ItemStack> supplier) {
            return () -> {
                ItemStack s = supplier.get();
                if (s.getItem() instanceof BlockItem bi) {
                    return bi.getBlock().getDefaultState();
                }
                return null;
            };
        }
    }

    public record MaterialLine(Supplier<ItemStack> stackSupplier, int count, String labelKey) {
    }

    private final String id;
    private final String titleKey;
    private final int sizeX;
    private final int sizeY;
    private final int sizeZ;
    private final List<VoxelCell> cells;
    private final List<MaterialLine> materials;

    public MultiblockDiagram(String id, String titleKey, int sizeX, int sizeY, int sizeZ,
                             List<VoxelCell> cells, List<MaterialLine> materials) {
        this.id = id;
        this.titleKey = titleKey;
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        this.sizeZ = sizeZ;
        this.cells = List.copyOf(cells);
        this.materials = List.copyOf(materials);
    }

    public String id() {
        return this.id;
    }

    public String titleKey() {
        return this.titleKey;
    }

    public int sizeX() {
        return this.sizeX;
    }

    public int sizeY() {
        return this.sizeY;
    }

    public int sizeZ() {
        return this.sizeZ;
    }

    public List<VoxelCell> cells() {
        return this.cells;
    }

    public List<MaterialLine> materials() {
        return this.materials;
    }

    public static final MultiblockDiagram SPIRIT_REFINERY_3X3X3 = buildRefinery();
    public static final MultiblockDiagram ALCHEMY_FURNACE_3X3X3 = buildAlchemyFurnace();
    public static final MultiblockDiagram MEDICINAL_BATH_TUB_2X2X3 = buildBathTub();
    public static final MultiblockDiagram FORMATION_RING_5X5 = buildFormationRing();
    public static final MultiblockDiagram CERAMIC_KILN_3X3X3 = buildCeramicKiln();

    private static MultiblockDiagram buildCeramicKiln() {
        List<VoxelCell> list = new ArrayList<>();
        Supplier<ItemStack> brick = () -> new ItemStack(ModBlocks.KILN_BRICK);
        Supplier<ItemStack> door = () -> new ItemStack(ModBlocks.CERAMIC_KILN);
        Supplier<BlockState> brickState = () -> ModBlocks.KILN_BRICK.getDefaultState();
        Supplier<BlockState> doorState = () -> ModBlocks.CERAMIC_KILN.getDefaultState()
                .with(CeramicKilnBlock.FACING, Direction.SOUTH);

        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                if (x == 1 && z == 2) {
                    list.add(new VoxelCell(x, 0, z, door, 0xFF9E5A36, 0xFFE68438, 0xFF6B3820,
                            "compendium.diagram.note.kiln_door", true,
                            s -> s.isOf(ModBlocks.CERAMIC_KILN), doorState));
                } else {
                    list.add(new VoxelCell(x, 0, z, brick, 0xFF9C8674, 0xFF7A6656, 0xFF5E4E42,
                            "compendium.diagram.note.kiln_brick", true,
                            s -> s.isOf(ModBlocks.KILN_BRICK), brickState));
                }
            }
        }
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                if (x == 1 && z == 1) continue;
                list.add(new VoxelCell(x, 1, z, brick, 0xFFA6907C, 0xFF826E5C, 0xFF665648,
                        "compendium.diagram.note.kiln_hollow", true,
                        s -> s.isOf(ModBlocks.KILN_BRICK), brickState));
            }
        }
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                if (x == 1 && z == 1) continue;
                list.add(new VoxelCell(x, 2, z, brick, 0xFFB09A84, 0xFF8C7765, 0xFF6E5C4E,
                        "compendium.diagram.note.kiln_chimney", true,
                        s -> s.isOf(ModBlocks.KILN_BRICK), brickState));
            }
        }

        List<MaterialLine> mats = List.of(
                new MaterialLine(brick, 24, ""),
                new MaterialLine(door, 1, "compendium.diagram.mat.kiln_door_front")
        );
        return new MultiblockDiagram("ceramic_kiln", "compendium.diagram.kiln.title", 3, 3, 3, list, mats);
    }

    private static MultiblockDiagram buildRefinery() {
        List<VoxelCell> list = new ArrayList<>();
        Supplier<ItemStack> brick = () -> new ItemStack(ModBlocks.SPIRIT_FURNACE_BRICKS);
        Supplier<ItemStack> smelter = () -> new ItemStack(ModBlocks.SPIRIT_SMELTER);
        Supplier<ItemStack> pool = () -> new ItemStack(ModBlocks.QUENCHING_POOL);
        Supplier<ItemStack> lava = () -> new ItemStack(Items.LAVA_BUCKET);

        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                if (x == 1 && z == 2) {
                    list.add(new VoxelCell(x, 0, z, smelter, 0xFF5A626B, 0xFFE87838, 0xFF3E454D,
                            "compendium.diagram.note.smelter_core"));
                } else {
                    list.add(new VoxelCell(x, 0, z, brick, 0xFF4C525C, 0xFF3A3F48, 0xFF2E323A, ""));
                }
            }
        }
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                if (x == 0 || z == 0) {
                    list.add(new VoxelCell(x, 1, z, brick, 0xFF4C525C, 0xFF3A3F48, 0xFF2E323A, ""));
                } else {
                    list.add(new VoxelCell(x, 1, z, pool, 0xFFFF7A2E, 0xFF3B4049, 0xFF2F343C,
                            "compendium.diagram.note.lava_pool"));
                }
            }
        }
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                if (x == 0 || z == 0) {
                    list.add(new VoxelCell(x, 2, z, brick, 0xFF565D68, 0xFF3F454F, 0xFF31363E, ""));
                }
            }
        }

        List<MaterialLine> mats = List.of(
                new MaterialLine(brick, 18, ""),
                new MaterialLine(smelter, 1, ""),
                new MaterialLine(pool, 4, ""),
                new MaterialLine(lava, 4, "compendium.diagram.mat.lava_fill"),
                new MaterialLine(() -> new ItemStack(ModItems.REFINING_HAMMER), 1, "compendium.diagram.mat.hammer_activate")
        );
        return new MultiblockDiagram("spirit_refinery", "compendium.diagram.refinery.title", 3, 3, 3, list, mats);
    }

    private static MultiblockDiagram buildAlchemyFurnace() {
        List<VoxelCell> list = new ArrayList<>();
        Supplier<ItemStack> furnace = () -> new ItemStack(ModBlocks.ALCHEMY_FURNACE);
        Supplier<ItemStack> frame = () -> new ItemStack(Items.GLASS);

        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                for (int z = 0; z < 3; z++) {
                    if (x == 1 && y == 1 && z == 1) {
                        list.add(new VoxelCell(x, y, z, furnace, 0xFFD8A648, 0xFF8C5432, 0xFF6E3E24,
                                "compendium.diagram.note.alchemy_center", true,
                                s -> s.isOf(ModBlocks.ALCHEMY_FURNACE),
                                () -> ModBlocks.ALCHEMY_FURNACE.getDefaultState()));
                    } else if (x == 1 && y == 0 && z == 2) {
                        list.add(new VoxelCell(x, y, z, () -> new ItemStack(ModItems.QI_GATHERING_PILL),
                                0xFF6EEAD6, 0xFF4BA898, 0xFF388276,
                                "compendium.diagram.note.alchemy_outlet", false, s -> true, null));
                    } else if (y == 0 || (x != 1 && z != 1 && y == 1)) {
                        list.add(new VoxelCell(x, y, z, frame, 0x5598D8C8, 0x4478B8A8, 0x445E988A,
                                "compendium.diagram.note.clear_space", false, s -> true, null));
                    }
                }
            }
        }
        List<MaterialLine> mats = List.of(
                new MaterialLine(furnace, 1, "compendium.diagram.mat.place_3x3x3"),
                new MaterialLine(() -> new ItemStack(ModItems.SPIRIT_STONE), 1, "compendium.diagram.mat.pill_catalyst"),
                new MaterialLine(() -> new ItemStack(ModBlocks.SPIRIT_GATHERING_GRASS), 3, "compendium.diagram.mat.yinyang_herbs")
        );
        return new MultiblockDiagram("alchemy_furnace", "compendium.diagram.alchemy.title", 3, 3, 3, list, mats);
    }

    private static MultiblockDiagram buildBathTub() {
        List<VoxelCell> list = new ArrayList<>();
        Supplier<ItemStack> heat = () -> new ItemStack(Items.CAMPFIRE);
        Supplier<ItemStack> tub = () -> new ItemStack(ModBlocks.MEDICINAL_BATH_TUB);
        Predicate<BlockState> heatMatcher = s -> s.isOf(Blocks.CAMPFIRE) || s.isOf(Blocks.SOUL_CAMPFIRE)
                || s.isOf(Blocks.MAGMA_BLOCK) || s.isOf(Blocks.FIRE) || s.isOf(Blocks.SOUL_FIRE);

        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 2; z++) {
                list.add(new VoxelCell(x, 0, z, heat, 0xFFFF8838, 0xFF6E472B, 0xFF52341F,
                        "compendium.diagram.note.bath_heat", x == 0 && z == 0, heatMatcher,
                        () -> Blocks.CAMPFIRE.getDefaultState()));
            }
        }
        for (int y = 1; y <= 2; y++) {
            for (int x = 0; x < 2; x++) {
                for (int z = 0; z < 2; z++) {
                    int topC = y == 1 ? 0xFF4CA89A : 0xFFA67846;
                    list.add(new VoxelCell(x, y, z, tub, topC, 0xFF8C6236, 0xFF6E4C28,
                            y == 1 && x == 0 && z == 0 ? "compendium.diagram.note.bath_origin" : "",
                            true, s -> s.isOf(ModBlocks.MEDICINAL_BATH_TUB),
                            () -> ModBlocks.MEDICINAL_BATH_TUB.getDefaultState()));
                }
            }
        }
        List<MaterialLine> mats = List.of(
                new MaterialLine(tub, 1, "compendium.diagram.mat.auto_2x2x2"),
                new MaterialLine(heat, 1, "compendium.diagram.mat.any_heat"),
                new MaterialLine(() -> new ItemStack(Items.WATER_BUCKET), 3, ""),
                new MaterialLine(() -> new ItemStack(ModItems.MEDICINAL_DREGS), 3, "compendium.diagram.mat.bath_herbs")
        );
        return new MultiblockDiagram("medicinal_bath", "compendium.diagram.bath.title", 2, 3, 2, list, mats);
    }

    private static MultiblockDiagram buildFormationRing() {
        List<VoxelCell> list = new ArrayList<>();
        Supplier<ItemStack> core = () -> new ItemStack(ModBlocks.ARRAY_CORE);
        Supplier<ItemStack> ink = () -> new ItemStack(ModItems.SPIRIT_BRUSH);
        Supplier<ItemStack> nodeStone = () -> new ItemStack(ModItems.SPIRIT_STONE);
        Supplier<BlockState> inkState = () -> ModBlocks.ARRAY_INK.getDefaultState();

        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                if (x == 1 && z == 1) {
                    list.add(new VoxelCell(x, 0, z, core, 0xFF66E6D4, 0xFF3E686E, 0xFF2E4E54,
                            "compendium.diagram.note.array_core", true,
                            s -> s.isOf(ModBlocks.ARRAY_CORE),
                            () -> ModBlocks.ARRAY_CORE.getDefaultState()));
                } else if ((x == 0 || x == 2) && (z == 0 || z == 2)) {
                    list.add(new VoxelCell(x, 0, z, nodeStone, 0xFFFFD86B, 0xFF8C7238, 0xFF6E582B,
                            "compendium.diagram.note.array_stone_node", true,
                            s -> s.isOf(ModBlocks.ARRAY_INK), inkState));
                } else {
                    list.add(new VoxelCell(x, 0, z, ink, 0xFF4CD8C0, 0xFF2C5852, 0xFF224440,
                            "compendium.diagram.note.array_closed_ink", true,
                            s -> s.isOf(ModBlocks.ARRAY_INK), inkState));
                }
            }
        }
        List<MaterialLine> mats = List.of(
                new MaterialLine(core, 1, ""),
                new MaterialLine(ink, 1, "compendium.diagram.mat.brush_closed_loop"),
                new MaterialLine(nodeStone, 4, "compendium.diagram.mat.element_nodes")
        );
        return new MultiblockDiagram("formation_ring", "compendium.diagram.formation.title", 3, 1, 3, list, mats);
    }
}
