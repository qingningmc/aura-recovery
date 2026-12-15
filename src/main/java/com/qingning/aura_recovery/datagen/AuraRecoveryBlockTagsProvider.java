package com.qingning.aura_recovery.datagen;

import com.qingning.aura_recovery.block.ModBlocks;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.BlockTags;

import java.util.concurrent.CompletableFuture;

public class AuraRecoveryBlockTagsProvider extends FabricTagProvider.BlockTagProvider {


    public AuraRecoveryBlockTagsProvider(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registriesFuture) {
        super(output, registriesFuture);
    }

    @Override
    protected void configure(RegistryWrapper.WrapperLookup wrapperLookup) {
        valueLookupBuilder(BlockTags.PICKAXE_MINEABLE)
                // 蕴灵台写了 requiresTool()，但此前不在任何 mineable 标签里：
                // PlayerEntity#canHarvest → ItemStack#isSuitableFor 恒为 false，
                // 于是 ServerPlayerInteractionManager 不会调用 Block#afterBreak，掉落表永远不 roll（本体不掉）。
                .add(ModBlocks.ACCUMULATE_SPIRIT_TABLE)
                // 花岗岩 / 闪长岩 / 安山岩 石砖变体
                .add(ModBlocks.GRANITE_BRICKS)
                .add(ModBlocks.CRACKED_GRANITE_BRICKS)
                .add(ModBlocks.GRANITE_BRICK_STAIRS)
                .add(ModBlocks.GRANITE_BRICK_SLAB)
                .add(ModBlocks.GRANITE_BRICK_WALL)
                .add(ModBlocks.DIORITE_BRICKS)
                .add(ModBlocks.CRACKED_DIORITE_BRICKS)
                .add(ModBlocks.DIORITE_BRICK_STAIRS)
                .add(ModBlocks.DIORITE_BRICK_SLAB)
                .add(ModBlocks.DIORITE_BRICK_WALL)
                .add(ModBlocks.ANDESITE_BRICKS)
                .add(ModBlocks.CRACKED_ANDESITE_BRICKS)
                .add(ModBlocks.ANDESITE_BRICK_STAIRS)
                .add(ModBlocks.ANDESITE_BRICK_SLAB)
                .add(ModBlocks.ANDESITE_BRICK_WALL)
                // 宗门古建装饰方块
                .add(ModBlocks.CYAN_ROOF_TILES)
                .add(ModBlocks.CYAN_ROOF_TILE_STAIRS)
                .add(ModBlocks.CYAN_ROOF_TILE_SLAB)
                .add(ModBlocks.CYAN_ROOF_TILE_SHEET)
                .add(ModBlocks.JADE_GLAZED_TILES)
                .add(ModBlocks.JADE_GLAZED_TILE_STAIRS)
                .add(ModBlocks.JADE_GLAZED_TILE_SLAB)
                .add(ModBlocks.JADE_GLAZED_TILE_SHEET)
                .add(ModBlocks.GOLD_GLAZED_TILES)
                .add(ModBlocks.GOLD_GLAZED_TILE_STAIRS)
                .add(ModBlocks.GOLD_GLAZED_TILE_SLAB)
                .add(ModBlocks.GOLD_GLAZED_TILE_SHEET)
                .add(ModBlocks.WHITE_JADE_PILLAR)
                .add(ModBlocks.WHITE_PLASTER_WALL)
                .add(ModBlocks.BLUESTONE_PAVING)
                .add(ModBlocks.SECT_STONE_LANTERN)
                .add(ModBlocks.BRONZE_INCENSE_BURNER)
                .add(ModBlocks.ALCHEMY_FURNACE)
                .add(ModBlocks.ARRAY_CORE)
                .add(ModBlocks.SPIRIT_STONE_ORE)
                .add(ModBlocks.SPIRIT_MOTHER_ROCK)
                .add(ModBlocks.SPIRIT_STONE_BLOCK)
                .add(ModBlocks.SPIRIT_CRYSTAL_CLUSTER)
                .add(ModBlocks.SPIRIT_FURNACE_BRICKS)
                .add(ModBlocks.SPIRIT_SMELTER)
                .add(ModBlocks.FORGING_ANVIL)
                .add(ModBlocks.QUENCHING_POOL)
                .add(ModBlocks.ANCIENT_DAO_STELE)
                .add(ModBlocks.ANCIENT_SWORD_STELE)
                .add(ModBlocks.BREWING_JAR);

        valueLookupBuilder(BlockTags.SHOVEL_MINEABLE)
                .add(ModBlocks.SPIRIT_SOIL);

        valueLookupBuilder(BlockTags.WALLS)
                .add(ModBlocks.GRANITE_BRICK_WALL)
                .add(ModBlocks.DIORITE_BRICK_WALL)
                .add(ModBlocks.ANDESITE_BRICK_WALL);

        valueLookupBuilder(BlockTags.STAIRS)
                .add(ModBlocks.GRANITE_BRICK_STAIRS)
                .add(ModBlocks.DIORITE_BRICK_STAIRS)
                .add(ModBlocks.ANDESITE_BRICK_STAIRS)
                .add(ModBlocks.CYAN_ROOF_TILE_STAIRS)
                .add(ModBlocks.JADE_GLAZED_TILE_STAIRS)
                .add(ModBlocks.GOLD_GLAZED_TILE_STAIRS);

        valueLookupBuilder(BlockTags.SLABS)
                .add(ModBlocks.GRANITE_BRICK_SLAB)
                .add(ModBlocks.DIORITE_BRICK_SLAB)
                .add(ModBlocks.ANDESITE_BRICK_SLAB)
                .add(ModBlocks.CYAN_ROOF_TILE_SLAB)
                .add(ModBlocks.JADE_GLAZED_TILE_SLAB)
                .add(ModBlocks.GOLD_GLAZED_TILE_SLAB);

        valueLookupBuilder(BlockTags.NEEDS_IRON_TOOL)
                .add(ModBlocks.SPIRIT_STONE_ORE)
                .add(ModBlocks.SPIRIT_MOTHER_ROCK);

        valueLookupBuilder(BlockTags.LOGS_THAT_BURN)
                .add(ModBlocks.SPIRIT_LOG)
                .add(ModBlocks.SPIRIT_WOOD)
                .add(ModBlocks.STRIPPED_SPIRIT_WOOD)
                .add(ModBlocks.STRIPPED_SPIRIT_LOG)
                .add(ModBlocks.PEACH_LOG)
                .add(ModBlocks.PEACH_WOOD)
                .add(ModBlocks.STRIPPED_PEACH_WOOD)
                .add(ModBlocks.STRIPPED_PEACH_LOG)
                .add(ModBlocks.CRIMSON_MAPLE_LOG)
                .add(ModBlocks.CRIMSON_MAPLE_WOOD)
                .add(ModBlocks.STRIPPED_CRIMSON_MAPLE_WOOD)
                .add(ModBlocks.STRIPPED_CRIMSON_MAPLE_LOG)
                .add(ModBlocks.ANCIENT_CYPRESS_LOG)
                .add(ModBlocks.ANCIENT_CYPRESS_WOOD)
                .add(ModBlocks.STRIPPED_ANCIENT_CYPRESS_WOOD)
                .add(ModBlocks.STRIPPED_ANCIENT_CYPRESS_LOG)
                .add(ModBlocks.SPIRIT_WILLOW_LOG)
                .add(ModBlocks.SPIRIT_WILLOW_WOOD)
                .add(ModBlocks.STRIPPED_SPIRIT_WILLOW_WOOD)
                .add(ModBlocks.STRIPPED_SPIRIT_WILLOW_LOG)
                .add(ModBlocks.RESIN_CRIMSON_MAPLE_LOG);

        valueLookupBuilder(BlockTags.PLANKS)
                .add(ModBlocks.SPIRIT_PLANKS)
                .add(ModBlocks.PEACH_PLANKS)
                .add(ModBlocks.CRIMSON_MAPLE_PLANKS)
                .add(ModBlocks.ANCIENT_CYPRESS_PLANKS)
                .add(ModBlocks.SPIRIT_WILLOW_PLANKS);

        valueLookupBuilder(BlockTags.PICKAXE_MINEABLE)
                .add(ModBlocks.WITHERED_VEIN_STONE)
                .add(ModBlocks.FROST_SHA_STONE)
                .add(ModBlocks.MOSSY_SPIRIT_STONE)
                .add(ModBlocks.DANXIA_RED_ROCK)
                .add(ModBlocks.CANGMING_SLATE)
                .add(ModBlocks.DANXIA_HOT_SPRING_STONE)
                .add(ModBlocks.FROST_CRYSTAL_BLOCK)
                .add(ModBlocks.ETERNAL_FROST_CORE)
                .add(ModBlocks.CINNABAR_ORE)
                .add(ModBlocks.GEOTHERMAL_VENT)
                .add(ModBlocks.FROST_ICE_LANTERN)
                .add(ModBlocks.MIST_DISPELLING_LANTERN)
                .add(ModBlocks.DRIED_SPRING_EYE)
                .add(ModBlocks.POLISHED_WITHERED_VEIN_STONE)
                .add(ModBlocks.WITHERED_VEIN_STONE_BRICKS)
                .add(ModBlocks.WITHERED_VEIN_STONE_BRICK_STAIRS)
                .add(ModBlocks.WITHERED_VEIN_STONE_BRICK_SLAB)
                .add(ModBlocks.WITHERED_VEIN_STONE_BRICK_WALL)
                .add(ModBlocks.CHISELED_WITHERED_VEIN_STONE_BRICKS)
                .add(ModBlocks.POLISHED_FROST_SHA_STONE)
                .add(ModBlocks.FROST_SHA_STONE_BRICKS)
                .add(ModBlocks.FROST_SHA_STONE_BRICK_STAIRS)
                .add(ModBlocks.FROST_SHA_STONE_BRICK_SLAB)
                .add(ModBlocks.FROST_SHA_STONE_BRICK_WALL)
                .add(ModBlocks.CHISELED_FROST_SHA_STONE_BRICKS)
                .add(ModBlocks.POLISHED_DANXIA_RED_ROCK)
                .add(ModBlocks.DANXIA_RED_ROCK_BRICKS)
                .add(ModBlocks.DANXIA_RED_ROCK_BRICK_STAIRS)
                .add(ModBlocks.DANXIA_RED_ROCK_BRICK_SLAB)
                .add(ModBlocks.DANXIA_RED_ROCK_BRICK_WALL)
                .add(ModBlocks.CHISELED_DANXIA_RED_ROCK_BRICKS)
                .add(ModBlocks.POLISHED_CANGMING_SLATE)
                .add(ModBlocks.CANGMING_SLATE_BRICKS)
                .add(ModBlocks.CANGMING_SLATE_BRICK_STAIRS)
                .add(ModBlocks.CANGMING_SLATE_BRICK_SLAB)
                .add(ModBlocks.CANGMING_SLATE_BRICK_WALL)
                .add(ModBlocks.CHISELED_CANGMING_SLATE_BRICKS)
                .add(ModBlocks.CYAN_SLOPED_ROOF_TILE)
                .add(ModBlocks.CYAN_ROOF_RIDGE)
                .add(ModBlocks.CYAN_FLYING_EAVE)
                .add(ModBlocks.CYAN_ROOF_FINIAL)
                .add(ModBlocks.JADE_SLOPED_ROOF_TILE)
                .add(ModBlocks.JADE_ROOF_RIDGE)
                .add(ModBlocks.JADE_FLYING_EAVE)
                .add(ModBlocks.JADE_ROOF_FINIAL)
                .add(ModBlocks.GOLD_SLOPED_ROOF_TILE)
                .add(ModBlocks.GOLD_ROOF_RIDGE)
                .add(ModBlocks.GOLD_FLYING_EAVE)
                .add(ModBlocks.GOLD_ROOF_FINIAL);
        valueLookupBuilder(BlockTags.WALLS)
                .add(ModBlocks.WITHERED_VEIN_STONE_BRICK_WALL)
                .add(ModBlocks.FROST_SHA_STONE_BRICK_WALL)
                .add(ModBlocks.DANXIA_RED_ROCK_BRICK_WALL)
                .add(ModBlocks.CANGMING_SLATE_BRICK_WALL);
        valueLookupBuilder(BlockTags.STAIRS)
                .add(ModBlocks.WITHERED_VEIN_STONE_BRICK_STAIRS)
                .add(ModBlocks.FROST_SHA_STONE_BRICK_STAIRS)
                .add(ModBlocks.DANXIA_RED_ROCK_BRICK_STAIRS)
                .add(ModBlocks.CANGMING_SLATE_BRICK_STAIRS);
        valueLookupBuilder(BlockTags.SLABS)
                .add(ModBlocks.WITHERED_VEIN_STONE_BRICK_SLAB)
                .add(ModBlocks.FROST_SHA_STONE_BRICK_SLAB)
                .add(ModBlocks.DANXIA_RED_ROCK_BRICK_SLAB)
                .add(ModBlocks.CANGMING_SLATE_BRICK_SLAB);
        valueLookupBuilder(BlockTags.SHOVEL_MINEABLE)
                .add(ModBlocks.CRACKED_DROUGHT_SOIL);
        valueLookupBuilder(BlockTags.DIRT)
                .add(ModBlocks.CRACKED_DROUGHT_SOIL);
        valueLookupBuilder(BlockTags.OVERWORLD_CARVER_REPLACEABLES)
                .add(ModBlocks.CRACKED_DROUGHT_SOIL)
                .add(ModBlocks.WITHERED_VEIN_STONE)
                .add(ModBlocks.FROST_SHA_STONE)
                .add(ModBlocks.MOSSY_SPIRIT_STONE)
                .add(ModBlocks.DANXIA_RED_ROCK)
                .add(ModBlocks.CANGMING_SLATE)
                .add(ModBlocks.DANXIA_HOT_SPRING_STONE)
                .add(ModBlocks.FROST_CRYSTAL_BLOCK)
                .add(ModBlocks.ETERNAL_FROST_CORE)
                .add(ModBlocks.CINNABAR_ORE)
                .add(ModBlocks.GEOTHERMAL_VENT)
                .add(ModBlocks.FROST_ICE_LANTERN)
                .add(ModBlocks.MIST_DISPELLING_LANTERN)
                .add(ModBlocks.DRIED_SPRING_EYE);

        valueLookupBuilder(BlockTags.AXE_MINEABLE)
                .add(ModBlocks.ANCIENT_DESK)
                .add(ModBlocks.WOODEN_TABLE)
                .add(ModBlocks.GUQIN)
                .add(ModBlocks.VERMILION_PILLAR)
                .add(ModBlocks.PEACH_LATTICE_WINDOW)
                .add(ModBlocks.ANTIQUE_SCREEN);

        valueLookupBuilder(BlockTags.FENCES)
                .add(ModBlocks.SPIRIT_WOOD_FENCE)
                .add(ModBlocks.PEACH_WOOD_FENCE)
                .add(ModBlocks.CRIMSON_MAPLE_FENCE)
                .add(ModBlocks.ANCIENT_CYPRESS_FENCE)
                .add(ModBlocks.SPIRIT_WILLOW_FENCE);
        valueLookupBuilder(BlockTags.FENCE_GATES)
                .add(ModBlocks.SPIRIT_WOOD_GATE)
                .add(ModBlocks.PEACH_WOOD_GATE)
                .add(ModBlocks.CRIMSON_MAPLE_FENCE_GATE)
                .add(ModBlocks.ANCIENT_CYPRESS_FENCE_GATE)
                .add(ModBlocks.SPIRIT_WILLOW_FENCE_GATE);
        valueLookupBuilder(BlockTags.BUTTONS)
                .add(ModBlocks.SPIRIT_WOOD_BUTTON)
                .add(ModBlocks.PEACH_WOOD_BUTTON)
                .add(ModBlocks.CRIMSON_MAPLE_BUTTON)
                .add(ModBlocks.ANCIENT_CYPRESS_BUTTON)
                .add(ModBlocks.SPIRIT_WILLOW_BUTTON);
        valueLookupBuilder(BlockTags.PRESSURE_PLATES)
                .add(ModBlocks.SPIRIT_WOOD_PRESSURE_PLATE)
                .add(ModBlocks.PEACH_WOOD_PRESSURE_PLATE)
                .add(ModBlocks.CRIMSON_MAPLE_PRESSURE_PLATE)
                .add(ModBlocks.ANCIENT_CYPRESS_PRESSURE_PLATE)
                .add(ModBlocks.SPIRIT_WILLOW_PRESSURE_PLATE);
        valueLookupBuilder(BlockTags.WOODEN_FENCES)
                .add(ModBlocks.SPIRIT_WOOD_FENCE)
                .add(ModBlocks.PEACH_WOOD_FENCE)
                .add(ModBlocks.CRIMSON_MAPLE_FENCE)
                .add(ModBlocks.ANCIENT_CYPRESS_FENCE)
                .add(ModBlocks.SPIRIT_WILLOW_FENCE);

        // 树叶标签：统一加入 leaves 与 mineable/hoe
        valueLookupBuilder(BlockTags.LEAVES)
                .add(ModBlocks.SPIRIT_LEAVES)
                .add(ModBlocks.PEACH_LEAVES)
                .add(ModBlocks.PEACH_BLOSSOM_LEAVES)
                .add(ModBlocks.CRIMSON_MAPLE_LEAVES)
                .add(ModBlocks.ANCIENT_CYPRESS_LEAVES)
                .add(ModBlocks.SPIRIT_WILLOW_LEAVES);
        valueLookupBuilder(BlockTags.HOE_MINEABLE)
                .add(ModBlocks.SPIRIT_LEAVES)
                .add(ModBlocks.PEACH_LEAVES)
                .add(ModBlocks.PEACH_BLOSSOM_LEAVES)
                .add(ModBlocks.CRIMSON_MAPLE_LEAVES)
                .add(ModBlocks.ANCIENT_CYPRESS_LEAVES);
        // 花簇与桃花树叶都算"花"：蜜蜂会被吸引（原版 cherry_leaves / pink_petals 就在 flowers 里）
        valueLookupBuilder(BlockTags.FLOWERS)
                .add(ModBlocks.PEACH_BLOSSOM_CLUSTER)
                .add(ModBlocks.PEACH_BLOSSOM_LEAVES);

    }
}