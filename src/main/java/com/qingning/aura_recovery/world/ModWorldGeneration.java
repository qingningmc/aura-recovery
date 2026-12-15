package com.qingning.aura_recovery.world;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.world.biome.ModBiomes;
import com.qingning.aura_recovery.world.feature.AncientSwordSteleFeature;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;

public class ModWorldGeneration {

    public static final Feature<DefaultFeatureConfig> ANCIENT_SWORD_STELE_FEATURE = Registry.register(
            Registries.FEATURE,
            Identifier.of(Aura_Recovery.MOD_ID, "ancient_sword_stele"),
            new AncientSwordSteleFeature(DefaultFeatureConfig.CODEC)
    );

    public static final Feature<DefaultFeatureConfig> BROKEN_SWORD_GRAVE_FEATURE = Registry.register(
            Registries.FEATURE,
            Identifier.of(Aura_Recovery.MOD_ID, "broken_sword_grave"),
            new com.qingning.aura_recovery.world.feature.BrokenSwordGraveFeature(DefaultFeatureConfig.CODEC)
    );

    public static final Feature<DefaultFeatureConfig> FROST_ICE_SPIRE_FEATURE = Registry.register(
            Registries.FEATURE,
            Identifier.of(Aura_Recovery.MOD_ID, "frost_ice_spire"),
            new com.qingning.aura_recovery.world.feature.FrostIceSpireFeature(DefaultFeatureConfig.CODEC)
    );

    public static final Feature<DefaultFeatureConfig> JADE_BAMBOO_FEATURE = Registry.register(
            Registries.FEATURE,
            Identifier.of(Aura_Recovery.MOD_ID, "jade_bamboo_cluster"),
            new com.qingning.aura_recovery.world.feature.JadeBambooFeature(DefaultFeatureConfig.CODEC)
    );

    public static final Feature<DefaultFeatureConfig> WITHERED_SUSPICIOUS_SAND_FEATURE = Registry.register(
            Registries.FEATURE,
            Identifier.of(Aura_Recovery.MOD_ID, "withered_suspicious_sand"),
            new com.qingning.aura_recovery.world.feature.WitheredSuspiciousSandFeature(DefaultFeatureConfig.CODEC)
    );

    public static final Feature<DefaultFeatureConfig> NIGHT_GLOW_LOTUS_FEATURE = Registry.register(
            Registries.FEATURE,
            Identifier.of(Aura_Recovery.MOD_ID, "night_glow_lotus_cluster"),
            new com.qingning.aura_recovery.world.feature.NightGlowLotusFeature(DefaultFeatureConfig.CODEC)
    );

    public static final Feature<DefaultFeatureConfig> DANXIA_KARST_PILLAR_FEATURE = Registry.register(
            Registries.FEATURE,
            Identifier.of(Aura_Recovery.MOD_ID, "danxia_karst_pillar"),
            new com.qingning.aura_recovery.world.feature.DanxiaKarstPillarFeature(DefaultFeatureConfig.CODEC)
    );

    public static final Feature<net.minecraft.world.gen.feature.SingleStateFeatureConfig> SURFACE_SPOT_FEATURE = Registry.register(
            Registries.FEATURE,
            Identifier.of(Aura_Recovery.MOD_ID, "surface_spot"),
            new com.qingning.aura_recovery.world.feature.SurfaceSpotFeature(net.minecraft.world.gen.feature.SingleStateFeatureConfig.CODEC)
    );

    public static void registerWorldGenerations() {
        ModTreeGeneration.registerTrees();
        registerHerbs();
        registerSwordSteles();
        // 灵脉矿山已升级为跨区块大型结构（data/aura_recovery/worldgen/structure/spirit_vein_mountain.json），
        // 不再以小型 Feature 注入群系。
    }

    private static void registerSwordSteles() {
        BiomeModifications.addFeature(
                BiomeSelectors.includeByKey(
                        BiomeKeys.JAGGED_PEAKS, BiomeKeys.STONY_PEAKS, BiomeKeys.FROZEN_PEAKS,
                        BiomeKeys.WINDSWEPT_HILLS, BiomeKeys.MEADOW,
                        ModBiomes.TAO_YUAN, ModBiomes.CANGMING_PINE_SEA,
                        ModBiomes.DANXIA_CRIMSON_PEAKS, ModBiomes.FROST_SHA_RUINS),
                GenerationStep.Feature.SURFACE_STRUCTURES, ModPlacedFeatures.ANCIENT_SWORD_STELE_PLACED);
    }

    private static void registerHerbs() {
        // 聚灵草（平和·蕴灵）：平原、森林、桃花源、百花谷、幽篁古林、云梦烟泽、沧溟松涛
        BiomeModifications.addFeature(
                BiomeSelectors.includeByKey(
                        BiomeKeys.PLAINS, BiomeKeys.FOREST,
                        ModBiomes.TAO_YUAN, ModBiomes.HUNDRED_FLOWERS_VALLEY,
                        ModBiomes.MISTY_BAMBOO_WOODS, ModBiomes.YUNMENG_MIST_MARSH, ModBiomes.CANGMING_PINE_SEA),
                GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.HERB_SPIRIT_GATHERING_PLACED);
        // 凝血草（偏阳·回复）：森林、繁花森林、风袭丘陵、百花谷、沧溟松涛、丹霞赤峰
        BiomeModifications.addFeature(
                BiomeSelectors.includeByKey(
                        BiomeKeys.FOREST, BiomeKeys.FLOWER_FOREST, BiomeKeys.WINDSWEPT_HILLS,
                        ModBiomes.HUNDRED_FLOWERS_VALLEY, ModBiomes.CANGMING_PINE_SEA, ModBiomes.DANXIA_CRIMSON_PEAKS),
                GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.HERB_BLOOD_CLOT_PLACED);
        // 清心兰（偏阴·养魂）：桃花源、白桦林、高山草甸、百花谷、幽雾古柏林、幽篁古林、云梦荷塘
        BiomeModifications.addFeature(
                BiomeSelectors.includeByKey(
                        ModBiomes.TAO_YUAN, BiomeKeys.BIRCH_FOREST, BiomeKeys.MEADOW,
                        ModBiomes.HUNDRED_FLOWERS_VALLEY, ModBiomes.YOUWU_MIST_CYPRESS,
                        ModBiomes.MISTY_BAMBOO_WOODS, ModBiomes.YUNMENG_LOTUS_POND),
                GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.HERB_CLEAR_HEART_PLACED);
        // 玄甘草（平和·调和）：平原、高山草甸、桃花源、百花谷、幽篁古林、青霖旱谷
        BiomeModifications.addFeature(
                BiomeSelectors.includeByKey(
                        BiomeKeys.PLAINS, BiomeKeys.MEADOW,
                        ModBiomes.TAO_YUAN, ModBiomes.HUNDRED_FLOWERS_VALLEY,
                        ModBiomes.MISTY_BAMBOO_WOODS, ModBiomes.QINGLIN_DROUGHT_VALLEY),
                GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.HERB_MYSTIC_LICORICE_PLACED);
        // 天山雪莲（纯阴·回复）：积雪山坡、雪原、冰刺之地、寒煞灵墟（玄冰晶原已在 ModBiomes 内直接配置）
        BiomeModifications.addFeature(
                BiomeSelectors.includeByKey(
                        BiomeKeys.SNOWY_SLOPES, BiomeKeys.SNOWY_PLAINS, BiomeKeys.ICE_SPIKES,
                        ModBiomes.FROST_SHA_RUINS),
                GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.HERB_SNOW_LOTUS_PLACED);
        // 赤炎芝（纯阳·炼体）：黑森林、恶地、丹霞赤峰（丹霞温泉谷已在 ModBiomes 内直接配置）
        BiomeModifications.addFeature(
                BiomeSelectors.includeByKey(
                        BiomeKeys.DARK_FOREST, BiomeKeys.BADLANDS, BiomeKeys.WOODED_BADLANDS,
                        ModBiomes.DANXIA_CRIMSON_PEAKS),
                GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.HERB_CRIMSON_LINGZHI_PLACED);
    }
}
