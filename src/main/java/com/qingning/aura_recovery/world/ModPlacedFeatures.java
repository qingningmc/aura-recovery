package com.qingning.aura_recovery.world;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.block.ModBlocks;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registerable;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.PlacedFeature;
import net.minecraft.world.gen.feature.PlacedFeatures;
import net.minecraft.world.gen.feature.VegetationPlacedFeatures;
import net.minecraft.world.gen.placementmodifier.BiomePlacementModifier;
import net.minecraft.world.gen.placementmodifier.RarityFilterPlacementModifier;
import net.minecraft.world.gen.placementmodifier.SquarePlacementModifier;

import java.util.List;

public class ModPlacedFeatures {

    /** 蕴灵树：已取消自然生成，仅保留注册（浸灵树苗仍用 SPIRIT_TREE_KEY 生长）。 */
    public static final RegistryKey<PlacedFeature> SPIRIT_TREE_PLACED_KEY = of("spirit_tree_placed");
    /** 桃木树·桃园专用：每区块 8 棵，另有 10% 概率再多 2 棵（大量生成）。 */
    public static final RegistryKey<PlacedFeature> PEACH_TREE_PLACED_KEY = of("peach_tree_placed");
    /** 桃木树·主世界森林专用：每区块仅 5% 概率生成 1 棵（极其稀少）。 */
    public static final RegistryKey<PlacedFeature> PEACH_TREE_RARE_PLACED_KEY = of("peach_tree_rare_placed");
    /** 青崖丹枫·青崖剑冢专用：孤峰冷岩间稀疏点缀秋红枫树（每区块 1 棵，35% 概率多 1 棵）。 */
    public static final RegistryKey<PlacedFeature> CRIMSON_MAPLE_TREE_PLACED_KEY = of("crimson_maple_tree_placed");
    /** 九州古柏·幽篁古林专用：与修竹交错成林（每区块 3 棵）。 */
    public static final RegistryKey<PlacedFeature> ANCIENT_CYPRESS_TREE_PLACED_KEY = of("ancient_cypress_tree_placed");
    /** 九州孤柏·荒原/旱谷/寒墟专用：稀疏苍柏点缀末法荒凉意境。 */
    public static final RegistryKey<PlacedFeature> ANCIENT_CYPRESS_SPARSE_PLACED_KEY = of("ancient_cypress_sparse_placed");
    /** 幽雾古柏密林专用：高密度参天古柏成林。 */
    public static final RegistryKey<PlacedFeature> ANCIENT_CYPRESS_DENSE_PLACED_KEY = of("ancient_cypress_dense_placed");
    /** 云梦烟泽灵柳专用：水乡垂柳依岸成荫。 */
    public static final RegistryKey<PlacedFeature> YUNMENG_WILLOW_PLACED_KEY = of("yunmeng_willow_placed");
    /** 丹霞赤峰稀疏丹枫专用：赤岩山谷间点缀零星红枫。 */
    public static final RegistryKey<PlacedFeature> DANXIA_MAPLE_SPARSE_PLACED_KEY = of("danxia_maple_sparse_placed");
    /** 沧溟迎客松·沧溟松涛专用：悬崖与海玄石高地上成片的东方斜干奇松。 */
    public static final RegistryKey<PlacedFeature> CANGMING_PINE_TREE_PLACED_KEY = of("cangming_pine_tree_placed");

    // ---- 百草灵药野生生成 ----
    public static final RegistryKey<PlacedFeature> HERB_SPIRIT_GATHERING_PLACED = of("herb_spirit_gathering_placed");
    public static final RegistryKey<PlacedFeature> HERB_BLOOD_CLOT_PLACED = of("herb_blood_clot_placed");
    public static final RegistryKey<PlacedFeature> HERB_CLEAR_HEART_PLACED = of("herb_clear_heart_placed");
    public static final RegistryKey<PlacedFeature> HERB_MYSTIC_LICORICE_PLACED = of("herb_mystic_licorice_placed");
    public static final RegistryKey<PlacedFeature> HERB_SNOW_LOTUS_PLACED = of("herb_snow_lotus_placed");
    public static final RegistryKey<PlacedFeature> HERB_CRIMSON_LINGZHI_PLACED = of("herb_crimson_lingzhi_placed");
    public static final RegistryKey<PlacedFeature> ANCIENT_SWORD_STELE_PLACED = of("ancient_sword_stele_placed");
    public static final RegistryKey<PlacedFeature> ANCIENT_SWORD_STELE_AZURE_CLIFF_PLACED = of("ancient_sword_stele_azure_cliff_placed");
    public static final RegistryKey<PlacedFeature> BROKEN_SWORD_GRAVE_PLACED = of("broken_sword_grave_placed");
    public static final RegistryKey<PlacedFeature> SPIRIT_LOTUS_PLACED_KEY = of("spirit_lotus_placed");
    public static final RegistryKey<PlacedFeature> HOT_SPRING_STONE_PLACED_KEY = of("hot_spring_stone_placed");
    public static final RegistryKey<PlacedFeature> FROST_CRYSTAL_PLACED_KEY = of("frost_crystal_placed");
    public static final RegistryKey<PlacedFeature> FROST_ICE_SPIRE_PLACED_KEY = of("frost_ice_spire_placed");
    public static final RegistryKey<PlacedFeature> JADE_BAMBOO_CLUSTER_PLACED_KEY = of("jade_bamboo_cluster_placed");
    public static final RegistryKey<PlacedFeature> WITHERED_SUSPICIOUS_SAND_PLACED_KEY = of("withered_suspicious_sand_placed");
    public static final RegistryKey<PlacedFeature> CINNABAR_ORE_PLACED_KEY = of("cinnabar_ore_placed");
    public static final RegistryKey<PlacedFeature> NIGHT_GLOW_LOTUS_PLACED_KEY = of("night_glow_lotus_placed");
    public static final RegistryKey<PlacedFeature> GHOST_LAMP_MUSHROOM_PLACED_KEY = of("ghost_lamp_mushroom_placed");
    public static final RegistryKey<PlacedFeature> DANXIA_KARST_PILLAR_PLACED_KEY = of("danxia_karst_pillar_placed");
    public static final RegistryKey<PlacedFeature> JADE_FRUIT_TREE_PLACED_KEY = of("jade_fruit_tree_placed");
    public static final RegistryKey<PlacedFeature> GEOTHERMAL_VENT_PLACED_KEY = of("geothermal_vent_placed");
    public static final RegistryKey<PlacedFeature> DRIED_SPRING_EYE_PLACED_KEY = of("dried_spring_eye_placed");

    public static void bootstrap(Registerable<PlacedFeature> featureRegisterable) {
        RegistryEntryLookup<ConfiguredFeature<?, ?>> registryEntryLookup = featureRegisterable.getRegistryLookup(RegistryKeys.CONFIGURED_FEATURE);

        PlacedFeatures.register(featureRegisterable, SPIRIT_TREE_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.SPIRIT_TREE_KEY),
                VegetationPlacedFeatures.treeModifiersWithWouldSurvive(
                        PlacedFeatures.createCountExtraModifier(2, 0.1f, 2),
                        ModBlocks.SPIRIT_SAPLING));
        PlacedFeatures.register(featureRegisterable, PEACH_TREE_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.PEACH_TREE_KEY),
                VegetationPlacedFeatures.treeModifiersWithWouldSurvive(
                        PlacedFeatures.createCountExtraModifier(8, 0.1f, 2),
                        ModBlocks.PEACH_SAPLING));
        PlacedFeatures.register(featureRegisterable, PEACH_TREE_RARE_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.PEACH_TREE_KEY),
                VegetationPlacedFeatures.treeModifiersWithWouldSurvive(
                        PlacedFeatures.createCountExtraModifier(0, 0.05f, 1),
                        ModBlocks.PEACH_SAPLING));
        PlacedFeatures.register(featureRegisterable, CRIMSON_MAPLE_TREE_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.CRIMSON_MAPLE_TREE_KEY),
                VegetationPlacedFeatures.treeModifiersWithWouldSurvive(
                        PlacedFeatures.createCountExtraModifier(1, 0.25f, 1),
                        ModBlocks.CRIMSON_MAPLE_SAPLING));
        PlacedFeatures.register(featureRegisterable, ANCIENT_CYPRESS_TREE_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.ANCIENT_CYPRESS_TREE_KEY),
                VegetationPlacedFeatures.treeModifiersWithWouldSurvive(
                        PlacedFeatures.createCountExtraModifier(3, 0.2f, 1),
                        ModBlocks.ANCIENT_CYPRESS_SAPLING));
        PlacedFeatures.register(featureRegisterable, ANCIENT_CYPRESS_SPARSE_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.ANCIENT_CYPRESS_TREE_KEY),
                VegetationPlacedFeatures.treeModifiersWithWouldSurvive(
                        PlacedFeatures.createCountExtraModifier(0, 0.25f, 1),
                        ModBlocks.ANCIENT_CYPRESS_SAPLING));
        PlacedFeatures.register(featureRegisterable, ANCIENT_CYPRESS_DENSE_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.ANCIENT_CYPRESS_TREE_KEY),
                VegetationPlacedFeatures.treeModifiersWithWouldSurvive(
                        PlacedFeatures.createCountExtraModifier(5, 0.25f, 2),
                        ModBlocks.ANCIENT_CYPRESS_SAPLING));
        PlacedFeatures.register(featureRegisterable, YUNMENG_WILLOW_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.YUNMENG_WILLOW_TREE_KEY),
                VegetationPlacedFeatures.treeModifiersWithWouldSurvive(
                        PlacedFeatures.createCountExtraModifier(2, 0.25f, 1),
                        ModBlocks.SPIRIT_WILLOW_SAPLING));
        PlacedFeatures.register(featureRegisterable, DANXIA_MAPLE_SPARSE_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.CRIMSON_MAPLE_TREE_KEY),
                VegetationPlacedFeatures.treeModifiersWithWouldSurvive(
                        PlacedFeatures.createCountExtraModifier(0, 0.2f, 1),
                        ModBlocks.CRIMSON_MAPLE_SAPLING));
        PlacedFeatures.register(featureRegisterable, CANGMING_PINE_TREE_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.CANGMING_PINE_TREE_KEY),
                VegetationPlacedFeatures.treeModifiersWithWouldSurvive(
                        PlacedFeatures.createCountExtraModifier(4, 0.25f, 2),
                        Blocks.SPRUCE_SAPLING));

        registerHerbPlaced(featureRegisterable, registryEntryLookup, HERB_SPIRIT_GATHERING_PLACED, ModConfiguredFeatures.HERB_SPIRIT_GATHERING_KEY, 4);
        registerHerbPlaced(featureRegisterable, registryEntryLookup, HERB_BLOOD_CLOT_PLACED, ModConfiguredFeatures.HERB_BLOOD_CLOT_KEY, 6);
        registerHerbPlaced(featureRegisterable, registryEntryLookup, HERB_CLEAR_HEART_PLACED, ModConfiguredFeatures.HERB_CLEAR_HEART_KEY, 5);
        registerHerbPlaced(featureRegisterable, registryEntryLookup, HERB_MYSTIC_LICORICE_PLACED, ModConfiguredFeatures.HERB_MYSTIC_LICORICE_KEY, 5);
        registerHerbPlaced(featureRegisterable, registryEntryLookup, HERB_SNOW_LOTUS_PLACED, ModConfiguredFeatures.HERB_SNOW_LOTUS_KEY, 8);
        registerHerbPlaced(featureRegisterable, registryEntryLookup, HERB_CRIMSON_LINGZHI_PLACED, ModConfiguredFeatures.HERB_CRIMSON_LINGZHI_KEY, 7);

        PlacedFeatures.register(featureRegisterable, ANCIENT_SWORD_STELE_PLACED,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.ANCIENT_SWORD_STELE_KEY),
                List.of(
                        RarityFilterPlacementModifier.of(72),
                        SquarePlacementModifier.of(),
                        PlacedFeatures.MOTION_BLOCKING_HEIGHTMAP,
                        BiomePlacementModifier.of()
                ));
        PlacedFeatures.register(featureRegisterable, ANCIENT_SWORD_STELE_AZURE_CLIFF_PLACED,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.ANCIENT_SWORD_STELE_KEY),
                List.of(
                        RarityFilterPlacementModifier.of(56),
                        SquarePlacementModifier.of(),
                        PlacedFeatures.MOTION_BLOCKING_HEIGHTMAP,
                        BiomePlacementModifier.of()
                ));
        PlacedFeatures.register(featureRegisterable, BROKEN_SWORD_GRAVE_PLACED,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.BROKEN_SWORD_GRAVE_KEY),
                List.of(
                        RarityFilterPlacementModifier.of(16),
                        SquarePlacementModifier.of(),
                        PlacedFeatures.MOTION_BLOCKING_HEIGHTMAP,
                        BiomePlacementModifier.of()
                ));
        PlacedFeatures.register(featureRegisterable, SPIRIT_LOTUS_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.SPIRIT_LOTUS_PATCH_KEY),
                List.of(
                        net.minecraft.world.gen.placementmodifier.CountPlacementModifier.of(5),
                        SquarePlacementModifier.of(),
                        PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP,
                        BiomePlacementModifier.of()
                ));
        PlacedFeatures.register(featureRegisterable, HOT_SPRING_STONE_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.HOT_SPRING_STONE_ROCK_KEY),
                List.of(
                        net.minecraft.world.gen.placementmodifier.CountPlacementModifier.of(2),
                        SquarePlacementModifier.of(),
                        PlacedFeatures.MOTION_BLOCKING_HEIGHTMAP,
                        BiomePlacementModifier.of()
                ));
        PlacedFeatures.register(featureRegisterable, FROST_CRYSTAL_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.FROST_CRYSTAL_ROCK_KEY),
                List.of(
                        RarityFilterPlacementModifier.of(2),
                        SquarePlacementModifier.of(),
                        PlacedFeatures.MOTION_BLOCKING_HEIGHTMAP,
                        BiomePlacementModifier.of()
                ));
        PlacedFeatures.register(featureRegisterable, FROST_ICE_SPIRE_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.FROST_ICE_SPIRE_KEY),
                List.of(
                        RarityFilterPlacementModifier.of(3),
                        SquarePlacementModifier.of(),
                        PlacedFeatures.MOTION_BLOCKING_HEIGHTMAP,
                        BiomePlacementModifier.of()
                ));
        PlacedFeatures.register(featureRegisterable, JADE_BAMBOO_CLUSTER_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.JADE_BAMBOO_CLUSTER_KEY),
                List.of(
                        net.minecraft.world.gen.placementmodifier.CountPlacementModifier.of(3),
                        SquarePlacementModifier.of(),
                        PlacedFeatures.MOTION_BLOCKING_HEIGHTMAP,
                        BiomePlacementModifier.of()
                ));
        PlacedFeatures.register(featureRegisterable, WITHERED_SUSPICIOUS_SAND_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.WITHERED_SUSPICIOUS_SAND_KEY),
                List.of(
                        RarityFilterPlacementModifier.of(5),
                        SquarePlacementModifier.of(),
                        PlacedFeatures.MOTION_BLOCKING_HEIGHTMAP,
                        BiomePlacementModifier.of()
                ));
        PlacedFeatures.register(featureRegisterable, CINNABAR_ORE_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.CINNABAR_ORE_KEY),
                List.of(
                        net.minecraft.world.gen.placementmodifier.CountPlacementModifier.of(10),
                        SquarePlacementModifier.of(),
                        net.minecraft.world.gen.placementmodifier.HeightRangePlacementModifier.uniform(
                                net.minecraft.world.gen.YOffset.fixed(20),
                                net.minecraft.world.gen.YOffset.fixed(135)),
                        BiomePlacementModifier.of()
                ));
        PlacedFeatures.register(featureRegisterable, NIGHT_GLOW_LOTUS_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.NIGHT_GLOW_LOTUS_PATCH_KEY),
                List.of(
                        net.minecraft.world.gen.placementmodifier.CountPlacementModifier.of(5),
                        SquarePlacementModifier.of(),
                        PlacedFeatures.WORLD_SURFACE_WG_HEIGHTMAP,
                        BiomePlacementModifier.of()
                ));
        PlacedFeatures.register(featureRegisterable, GHOST_LAMP_MUSHROOM_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.GHOST_LAMP_MUSHROOM_PATCH_KEY),
                List.of(
                        RarityFilterPlacementModifier.of(4),
                        SquarePlacementModifier.of(),
                        PlacedFeatures.MOTION_BLOCKING_HEIGHTMAP,
                        BiomePlacementModifier.of()
                ));
        PlacedFeatures.register(featureRegisterable, DANXIA_KARST_PILLAR_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.DANXIA_KARST_PILLAR_KEY),
                List.of(
                        RarityFilterPlacementModifier.of(2),
                        SquarePlacementModifier.of(),
                        PlacedFeatures.MOTION_BLOCKING_HEIGHTMAP,
                        BiomePlacementModifier.of()
                ));
        PlacedFeatures.register(featureRegisterable, JADE_FRUIT_TREE_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.JADE_FRUIT_TREE_KEY),
                VegetationPlacedFeatures.treeModifiersWithWouldSurvive(
                        PlacedFeatures.createCountExtraModifier(4, 0.25f, 2),
                        ModBlocks.JADE_FRUIT_SAPLING));
        PlacedFeatures.register(featureRegisterable, GEOTHERMAL_VENT_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.GEOTHERMAL_VENT_VEIN_KEY),
                List.of(
                        net.minecraft.world.gen.placementmodifier.CountPlacementModifier.of(4),
                        SquarePlacementModifier.of(),
                        PlacedFeatures.MOTION_BLOCKING_HEIGHTMAP,
                        BiomePlacementModifier.of()
                ));
        PlacedFeatures.register(featureRegisterable, DRIED_SPRING_EYE_PLACED_KEY,
                registryEntryLookup.getOrThrow(ModConfiguredFeatures.DRIED_SPRING_EYE_VEIN_KEY),
                List.of(
                        RarityFilterPlacementModifier.of(2),
                        SquarePlacementModifier.of(),
                        PlacedFeatures.MOTION_BLOCKING_HEIGHTMAP,
                        BiomePlacementModifier.of()
                ));
    }

    private static void registerHerbPlaced(Registerable<PlacedFeature> registerable,
                                           RegistryEntryLookup<ConfiguredFeature<?, ?>> lookup,
                                           RegistryKey<PlacedFeature> placedKey,
                                           RegistryKey<ConfiguredFeature<?, ?>> configuredKey,
                                           int rarityChunks) {
        PlacedFeatures.register(registerable, placedKey, lookup.getOrThrow(configuredKey), List.of(
                RarityFilterPlacementModifier.of(rarityChunks),
                SquarePlacementModifier.of(),
                PlacedFeatures.MOTION_BLOCKING_HEIGHTMAP,
                BiomePlacementModifier.of()
        ));
    }

    public static RegistryKey<PlacedFeature> of(String id) {
        return RegistryKey.of(RegistryKeys.PLACED_FEATURE, Identifier.of(Aura_Recovery.MOD_ID, id));
    }
}
