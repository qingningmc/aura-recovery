package com.qingning.aura_recovery.block;

import com.google.common.collect.Maps;
import com.qingning.aura_recovery.entity.ModSigns;
import com.qingning.aura_recovery.item.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.data.family.BlockFamily;
import net.minecraft.registry.Registries;

import java.util.Map;
import java.util.stream.Stream;

public class ModBlockFamilies {
    private static final Map<Block, BlockFamily> BASE_BLOCKS_TO_FAMILIES = Maps.newHashMap();

    public static BlockFamily SPIRIT_WOOD;
    public static BlockFamily PEACH_WOOD;
    public static BlockFamily CRIMSON_MAPLE_WOOD;
    public static BlockFamily ANCIENT_CYPRESS_WOOD;
    public static BlockFamily SPIRIT_WILLOW_WOOD;
    public static BlockFamily GRANITE_BRICKS;
    public static BlockFamily DIORITE_BRICKS;
    public static BlockFamily ANDESITE_BRICKS;
    public static BlockFamily WITHERED_VEIN_STONE_BRICKS;
    public static BlockFamily FROST_SHA_STONE_BRICKS;
    public static BlockFamily DANXIA_RED_ROCK_BRICKS;
    public static BlockFamily CANGMING_SLATE_BRICKS;
    public static BlockFamily CYAN_ROOF_TILES;
    public static BlockFamily JADE_GLAZED_TILES;
    public static BlockFamily GOLD_GLAZED_TILES;


    public static BlockFamily.Builder register(Block baseBlock) {
        BlockFamily.Builder builder = new BlockFamily.Builder(baseBlock);
        BlockFamily blockFamily = (BlockFamily)BASE_BLOCKS_TO_FAMILIES.put(baseBlock, builder.build());
        if (blockFamily != null) {
            throw new IllegalStateException("Duplicate family definition for " + String.valueOf(Registries.BLOCK.getId(baseBlock)));
        } else {
            return builder;
        }
    }

    public static Stream<BlockFamily> getFamilies() {
        return BASE_BLOCKS_TO_FAMILIES.values().stream();
    }


    static {
        SPIRIT_WOOD =
                register(ModBlocks.SPIRIT_PLANKS)
                        .button(ModBlocks.SPIRIT_WOOD_BUTTON)
                        .fence(ModBlocks.SPIRIT_WOOD_FENCE).fenceGate(ModBlocks.SPIRIT_WOOD_GATE).pressurePlate(ModBlocks.SPIRIT_WOOD_PRESSURE_PLATE)
                        .slab(ModBlocks.SPIRIT_WOOD_SLAB)
                        .stairs(ModBlocks.SPIRIT_WOOD_STAIRS)
                        .door(ModBlocks.SPIRIT_WOOD_DOOR)
                        .trapdoor(ModBlocks.SPIRIT_WOOD_TRAPDOOR)
                        .group("wooden")
                        .unlockCriterionName("has_spirit_planks")
                        .build();
        PEACH_WOOD  =
                register(ModBlocks.PEACH_PLANKS)
                        .button(ModBlocks.PEACH_WOOD_BUTTON)
                        .fence(ModBlocks.PEACH_WOOD_FENCE).fenceGate(ModBlocks.PEACH_WOOD_GATE).pressurePlate(ModBlocks.PEACH_WOOD_PRESSURE_PLATE)
                        .slab(ModBlocks.PEACH_WOOD_SLAB)
                        .stairs(ModBlocks.PEACH_WOOD_STAIRS)
                        .door(ModBlocks.PEACH_WOOD_DOOR)
                        .trapdoor(ModBlocks.PEACH_WOOD_TRAPDOOR)
                        .group("wooden")
                        .unlockCriterionName("peach_planks")
                        .build();
        CRIMSON_MAPLE_WOOD =
                register(ModBlocks.CRIMSON_MAPLE_PLANKS)
                        .button(ModBlocks.CRIMSON_MAPLE_BUTTON)
                        .fence(ModBlocks.CRIMSON_MAPLE_FENCE)
                        .fenceGate(ModBlocks.CRIMSON_MAPLE_FENCE_GATE)
                        .pressurePlate(ModBlocks.CRIMSON_MAPLE_PRESSURE_PLATE)
                        .slab(ModBlocks.CRIMSON_MAPLE_SLAB)
                        .stairs(ModBlocks.CRIMSON_MAPLE_STAIRS)
                        .door(ModBlocks.CRIMSON_MAPLE_DOOR)
                        .trapdoor(ModBlocks.CRIMSON_MAPLE_TRAPDOOR)
                        .group("wooden")
                        .unlockCriterionName("has_crimson_maple_planks")
                        .build();
        ANCIENT_CYPRESS_WOOD =
                register(ModBlocks.ANCIENT_CYPRESS_PLANKS)
                        .button(ModBlocks.ANCIENT_CYPRESS_BUTTON)
                        .fence(ModBlocks.ANCIENT_CYPRESS_FENCE)
                        .fenceGate(ModBlocks.ANCIENT_CYPRESS_FENCE_GATE)
                        .pressurePlate(ModBlocks.ANCIENT_CYPRESS_PRESSURE_PLATE)
                        .slab(ModBlocks.ANCIENT_CYPRESS_SLAB)
                        .stairs(ModBlocks.ANCIENT_CYPRESS_STAIRS)
                        .door(ModBlocks.ANCIENT_CYPRESS_DOOR)
                        .trapdoor(ModBlocks.ANCIENT_CYPRESS_TRAPDOOR)
                        .group("wooden")
                        .unlockCriterionName("has_ancient_cypress_planks")
                        .build();
        SPIRIT_WILLOW_WOOD =
                register(ModBlocks.SPIRIT_WILLOW_PLANKS)
                        .button(ModBlocks.SPIRIT_WILLOW_BUTTON)
                        .fence(ModBlocks.SPIRIT_WILLOW_FENCE)
                        .fenceGate(ModBlocks.SPIRIT_WILLOW_FENCE_GATE)
                        .pressurePlate(ModBlocks.SPIRIT_WILLOW_PRESSURE_PLATE)
                        .slab(ModBlocks.SPIRIT_WILLOW_SLAB)
                        .stairs(ModBlocks.SPIRIT_WILLOW_STAIRS)
                        .door(ModBlocks.SPIRIT_WILLOW_DOOR)
                        .trapdoor(ModBlocks.SPIRIT_WILLOW_TRAPDOOR)
                        .group("wooden")
                        .unlockCriterionName("has_spirit_willow_planks")
                        .build();
        GRANITE_BRICKS =
                register(ModBlocks.GRANITE_BRICKS)
                        .cracked(ModBlocks.CRACKED_GRANITE_BRICKS)
                        .stairs(ModBlocks.GRANITE_BRICK_STAIRS)
                        .slab(ModBlocks.GRANITE_BRICK_SLAB)
                        .wall(ModBlocks.GRANITE_BRICK_WALL)
                        .build();
        DIORITE_BRICKS =
                register(ModBlocks.DIORITE_BRICKS)
                        .cracked(ModBlocks.CRACKED_DIORITE_BRICKS)
                        .stairs(ModBlocks.DIORITE_BRICK_STAIRS)
                        .slab(ModBlocks.DIORITE_BRICK_SLAB)
                        .wall(ModBlocks.DIORITE_BRICK_WALL)
                        .build();
        ANDESITE_BRICKS =
                register(ModBlocks.ANDESITE_BRICKS)
                        .cracked(ModBlocks.CRACKED_ANDESITE_BRICKS)
                        .stairs(ModBlocks.ANDESITE_BRICK_STAIRS)
                        .slab(ModBlocks.ANDESITE_BRICK_SLAB)
                        .wall(ModBlocks.ANDESITE_BRICK_WALL)
                        .build();
        WITHERED_VEIN_STONE_BRICKS =
                register(ModBlocks.WITHERED_VEIN_STONE_BRICKS)
                        .stairs(ModBlocks.WITHERED_VEIN_STONE_BRICK_STAIRS)
                        .slab(ModBlocks.WITHERED_VEIN_STONE_BRICK_SLAB)
                        .wall(ModBlocks.WITHERED_VEIN_STONE_BRICK_WALL)
                        .chiseled(ModBlocks.CHISELED_WITHERED_VEIN_STONE_BRICKS)
                        .build();
        FROST_SHA_STONE_BRICKS =
                register(ModBlocks.FROST_SHA_STONE_BRICKS)
                        .stairs(ModBlocks.FROST_SHA_STONE_BRICK_STAIRS)
                        .slab(ModBlocks.FROST_SHA_STONE_BRICK_SLAB)
                        .wall(ModBlocks.FROST_SHA_STONE_BRICK_WALL)
                        .chiseled(ModBlocks.CHISELED_FROST_SHA_STONE_BRICKS)
                        .build();
        DANXIA_RED_ROCK_BRICKS =
                register(ModBlocks.DANXIA_RED_ROCK_BRICKS)
                        .stairs(ModBlocks.DANXIA_RED_ROCK_BRICK_STAIRS)
                        .slab(ModBlocks.DANXIA_RED_ROCK_BRICK_SLAB)
                        .wall(ModBlocks.DANXIA_RED_ROCK_BRICK_WALL)
                        .chiseled(ModBlocks.CHISELED_DANXIA_RED_ROCK_BRICKS)
                        .build();
        CANGMING_SLATE_BRICKS =
                register(ModBlocks.CANGMING_SLATE_BRICKS)
                        .stairs(ModBlocks.CANGMING_SLATE_BRICK_STAIRS)
                        .slab(ModBlocks.CANGMING_SLATE_BRICK_SLAB)
                        .wall(ModBlocks.CANGMING_SLATE_BRICK_WALL)
                        .chiseled(ModBlocks.CHISELED_CANGMING_SLATE_BRICKS)
                        .build();
        CYAN_ROOF_TILES =
                register(ModBlocks.CYAN_ROOF_TILES)
                        .stairs(ModBlocks.CYAN_ROOF_TILE_STAIRS)
                        .slab(ModBlocks.CYAN_ROOF_TILE_SLAB)
                        .build();
        JADE_GLAZED_TILES =
                register(ModBlocks.JADE_GLAZED_TILES)
                        .stairs(ModBlocks.JADE_GLAZED_TILE_STAIRS)
                        .slab(ModBlocks.JADE_GLAZED_TILE_SLAB)
                        .build();
        GOLD_GLAZED_TILES =
                register(ModBlocks.GOLD_GLAZED_TILES)
                        .stairs(ModBlocks.GOLD_GLAZED_TILE_STAIRS)
                        .slab(ModBlocks.GOLD_GLAZED_TILE_SLAB)
                        .build();
    }
}
