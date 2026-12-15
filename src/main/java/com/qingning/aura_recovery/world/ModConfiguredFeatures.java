package com.qingning.aura_recovery.world;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.custom.PeachBlossomLeavesBlock;
import com.qingning.aura_recovery.world.tree.oriental.AncientCypressTrunkPlacer;
import com.qingning.aura_recovery.world.tree.oriental.CloudPadFoliagePlacer;
import com.qingning.aura_recovery.world.tree.oriental.LightningStruckTreeDecorator;
import com.qingning.aura_recovery.world.tree.oriental.OrientalGnarledTrunkPlacer;
import com.qingning.aura_recovery.world.tree.oriental.ResinHollowTreeDecorator;
import com.qingning.aura_recovery.world.tree.oriental.WeepingWillowFoliagePlacer;
import com.qingning.aura_recovery.world.tree.peach.PeachBlossomTreeDecorator;
import com.qingning.aura_recovery.world.tree.spirit.SpiritTrunkPlacer;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registerable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.collection.Pool;
import net.minecraft.util.math.intprovider.ConstantIntProvider;
import net.minecraft.util.math.intprovider.UniformIntProvider;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.ConfiguredFeatures;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.PlacedFeatures;
import net.minecraft.world.gen.feature.RandomPatchFeatureConfig;
import net.minecraft.world.gen.feature.SimpleBlockFeatureConfig;
import net.minecraft.world.gen.feature.TreeFeatureConfig;
import net.minecraft.world.gen.feature.size.TwoLayersFeatureSize;
import net.minecraft.world.gen.foliage.CherryFoliagePlacer;
import net.minecraft.world.gen.foliage.PineFoliagePlacer;
import net.minecraft.world.gen.foliage.SpruceFoliagePlacer;
import net.minecraft.world.gen.stateprovider.BlockStateProvider;
import net.minecraft.world.gen.stateprovider.WeightedBlockStateProvider;
import net.minecraft.world.gen.trunk.CherryTrunkPlacer;
import net.minecraft.world.gen.trunk.StraightTrunkPlacer;
import net.minecraft.world.gen.trunk.UpwardsBranchingTrunkPlacer;

import java.util.List;


public class ModConfiguredFeatures {
    public static RegistryKey<ConfiguredFeature<?, ?>> of(String id) {
        return RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, Identifier.of(Aura_Recovery.MOD_ID, id));
    }
    public static final RegistryKey<ConfiguredFeature<?, ?>> SPIRIT_TREE_KEY = of("spirit_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> PEACH_TREE_KEY = of("peach_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> CRIMSON_MAPLE_TREE_KEY = of("crimson_maple_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ANCIENT_CYPRESS_TREE_KEY = of("ancient_cypress_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> YUNMENG_WILLOW_TREE_KEY = of("yunmeng_willow_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> CANGMING_PINE_TREE_KEY = of("cangming_pine_tree");
    public static final RegistryKey<ConfiguredFeature<?, ?>> JADE_FRUIT_TREE_KEY = of("jade_fruit_tree");

    // ---- 百草灵药野生群落 ----
    public static final RegistryKey<ConfiguredFeature<?, ?>> HERB_SPIRIT_GATHERING_KEY = of("herb_spirit_gathering");
    public static final RegistryKey<ConfiguredFeature<?, ?>> HERB_BLOOD_CLOT_KEY = of("herb_blood_clot");
    public static final RegistryKey<ConfiguredFeature<?, ?>> HERB_CLEAR_HEART_KEY = of("herb_clear_heart");
    public static final RegistryKey<ConfiguredFeature<?, ?>> HERB_MYSTIC_LICORICE_KEY = of("herb_mystic_licorice");
    public static final RegistryKey<ConfiguredFeature<?, ?>> HERB_SNOW_LOTUS_KEY = of("herb_snow_lotus");
    public static final RegistryKey<ConfiguredFeature<?, ?>> HERB_CRIMSON_LINGZHI_KEY = of("herb_crimson_lingzhi");
    public static final RegistryKey<ConfiguredFeature<?, ?>> ANCIENT_SWORD_STELE_KEY = of("ancient_sword_stele");
    public static final RegistryKey<ConfiguredFeature<?, ?>> BROKEN_SWORD_GRAVE_KEY = of("broken_sword_grave");
    // ---- 九州特色子群系地貌与生态点睛特征 ----
    public static final RegistryKey<ConfiguredFeature<?, ?>> SPIRIT_LOTUS_PATCH_KEY = of("spirit_lotus_patch");
    public static final RegistryKey<ConfiguredFeature<?, ?>> HOT_SPRING_STONE_ROCK_KEY = of("hot_spring_stone_rock");
    public static final RegistryKey<ConfiguredFeature<?, ?>> FROST_CRYSTAL_ROCK_KEY = of("frost_crystal_rock");
    // ---- 九州特产生态特征 ----
    public static final RegistryKey<ConfiguredFeature<?, ?>> FROST_ICE_SPIRE_KEY = of("frost_ice_spire");
    public static final RegistryKey<ConfiguredFeature<?, ?>> JADE_BAMBOO_CLUSTER_KEY = of("jade_bamboo_cluster");
    public static final RegistryKey<ConfiguredFeature<?, ?>> WITHERED_SUSPICIOUS_SAND_KEY = of("withered_suspicious_sand");
    public static final RegistryKey<ConfiguredFeature<?, ?>> CINNABAR_ORE_KEY = of("cinnabar_ore");
    public static final RegistryKey<ConfiguredFeature<?, ?>> NIGHT_GLOW_LOTUS_PATCH_KEY = of("night_glow_lotus_patch");
    public static final RegistryKey<ConfiguredFeature<?, ?>> GHOST_LAMP_MUSHROOM_PATCH_KEY = of("ghost_lamp_mushroom_patch");
    public static final RegistryKey<ConfiguredFeature<?, ?>> DANXIA_KARST_PILLAR_KEY = of("danxia_karst_pillar");
    public static final RegistryKey<ConfiguredFeature<?, ?>> GEOTHERMAL_VENT_VEIN_KEY = of("geothermal_vent_vein");
    public static final RegistryKey<ConfiguredFeature<?, ?>> DRIED_SPRING_EYE_VEIN_KEY = of("dried_spring_eye_vein");


private static TreeFeatureConfig.Builder spirit() {
    return new TreeFeatureConfig.Builder(

            BlockStateProvider.of(ModBlocks.SPIRIT_LOG),
            new SpiritTrunkPlacer(
                    5,
                    3,
                    4,
                    ConstantIntProvider.create(4),
                    UniformIntProvider.create(2, 5),
                    UniformIntProvider.create(-4, -2),
                    UniformIntProvider.create(-2, 0)
            ),

            BlockStateProvider.of(ModBlocks.SPIRIT_LEAVES),
            new CherryFoliagePlacer(
                    UniformIntProvider.create(4,5), // radius
                    ConstantIntProvider.create(0),   // offset
                    ConstantIntProvider.create(4),   // height
                    0.1f, 0.1f, 0.2f, 0.2f
            ),


            new TwoLayersFeatureSize(2, 0, 2)
    ).ignoreVines();
}
    private static TreeFeatureConfig.Builder peach() {
        return new TreeFeatureConfig.Builder(
                BlockStateProvider.of(ModBlocks.PEACH_LOG),
                // 古雅横枝桃树：低矮微曲主干 + 3~4 根错落舒展花枝，告别原版樱花树翻版
                new OrientalGnarledTrunkPlacer(
                        4, 2, 0,
                        0.55F,
                        UniformIntProvider.create(3, 4),
                        UniformIntProvider.create(2, 4),
                        false,
                        false
                ),
                // 权重 3:1 → 约 1/4 的树叶 fruitful=true（可结果采摘）
                new WeightedBlockStateProvider(Pool.<BlockState>builder()
                        .add(ModBlocks.PEACH_BLOSSOM_LEAVES.getDefaultState()
                                .with(PeachBlossomLeavesBlock.FRUITFUL, false), 3)
                        .add(ModBlocks.PEACH_BLOSSOM_LEAVES.getDefaultState()
                                .with(PeachBlossomLeavesBlock.FRUITFUL, true), 1)),
                // 轻盈舒展的粉霞层云花冠，带少量微垂花叶
                new CloudPadFoliagePlacer(
                        UniformIntProvider.create(2, 3),
                        ConstantIntProvider.create(0),
                        ConstantIntProvider.create(2),
                        0.25F,
                        0.22F
                ),
                new TwoLayersFeatureSize(1, 0, 2)
        )
                .decorators(List.of(new PeachBlossomTreeDecorator(48, 3, 1, 4)))
                .ignoreVines();
    }

    /** 青崖丹枫：盘根错节虬曲老干 + 多层扁平云霞伞盖红枫冠。 */
    private static TreeFeatureConfig.Builder crimsonMaple() {
        return new TreeFeatureConfig.Builder(
                BlockStateProvider.of(ModBlocks.CRIMSON_MAPLE_LOG),
                new OrientalGnarledTrunkPlacer(
                        5, 2, 1,
                        0.70F,
                        UniformIntProvider.create(3, 5),
                        UniformIntProvider.create(3, 5),
                        true,
                        false
                ),
                BlockStateProvider.of(ModBlocks.CRIMSON_MAPLE_LEAVES),
                new CloudPadFoliagePlacer(
                        ConstantIntProvider.create(3),
                        ConstantIntProvider.create(0),
                        ConstantIntProvider.create(2),
                        0.28F,
                        0.15F
                ),
                new TwoLayersFeatureSize(1, 0, 2)
        ).decorators(List.of(new ResinHollowTreeDecorator(0.62F))).ignoreVines();
    }

    /** 九州古柏：道观千年古柏——四向盘根厚重老干 + 螺旋层叠苍翠云盘枝冠，告别原版云杉圣诞树！ */
    private static TreeFeatureConfig.Builder ancientCypress() {
        return new TreeFeatureConfig.Builder(
                BlockStateProvider.of(ModBlocks.ANCIENT_CYPRESS_LOG),
                new AncientCypressTrunkPlacer(10, 4, 2),
                BlockStateProvider.of(ModBlocks.ANCIENT_CYPRESS_LEAVES),
                new CloudPadFoliagePlacer(
                        UniformIntProvider.create(2, 3),
                        ConstantIntProvider.create(0),
                        ConstantIntProvider.create(2),
                        0.22F,
                        0.08F
                ),
                new TwoLayersFeatureSize(2, 0, 2)
        ).ignoreVines();
    }

    /** 云梦灵柳：临水斜倾盘根老柳干 + 拱形微垂主枝 + 垂帘绿幕与 2~5 格轻盈灵柳垂丝。 */
    private static TreeFeatureConfig.Builder yunmengWillow() {
        return new TreeFeatureConfig.Builder(
                BlockStateProvider.of(ModBlocks.SPIRIT_WILLOW_LOG),
                new OrientalGnarledTrunkPlacer(
                        5, 2, 1,
                        0.85F,
                        UniformIntProvider.create(3, 4),
                        UniformIntProvider.create(3, 5),
                        true,
                        true
                ),
                BlockStateProvider.of(ModBlocks.SPIRIT_WILLOW_LEAVES),
                new WeepingWillowFoliagePlacer(
                        ConstantIntProvider.create(3),
                        ConstantIntProvider.create(0),
                        ConstantIntProvider.create(3),
                        3
                ),
                new TwoLayersFeatureSize(1, 0, 2)
        ).decorators(List.of(
                new com.qingning.aura_recovery.world.tree.willow.WillowStrandTreeDecorator(0.42F, 2, 5)
        )).ignoreVines();
    }

    /** 沧溟迎客松：悬崖斜干盘根奇松，苍劲长枝向一侧舒展，扁平松针云盖迎风独立。 */
    private static TreeFeatureConfig.Builder cangmingPine() {
        return new TreeFeatureConfig.Builder(
                BlockStateProvider.of(Blocks.SPRUCE_LOG),
                new OrientalGnarledTrunkPlacer(
                        7, 3, 2,
                        1.15F,
                        UniformIntProvider.create(3, 4),
                        UniformIntProvider.create(3, 6),
                        true,
                        false
                ),
                BlockStateProvider.of(Blocks.SPRUCE_LEAVES),
                new CloudPadFoliagePlacer(
                        UniformIntProvider.create(2, 3),
                        ConstantIntProvider.create(0),
                        ConstantIntProvider.create(2),
                        0.20F,
                        0.06F
                ),
                new TwoLayersFeatureSize(2, 0, 2)
        ).decorators(List.of(new LightningStruckTreeDecorator(0.035F))).ignoreVines();
    }

    /** 百花谷翠鳞果树：古雅低干繁枝 + 翠绿挂果云冠 + 天然蜂巢（24% 概率），产出翠鳞鲜果与百花蜜源。 */
    private static TreeFeatureConfig.Builder jadeFruitTree() {
        return new TreeFeatureConfig.Builder(
                BlockStateProvider.of(Blocks.OAK_LOG),
                new OrientalGnarledTrunkPlacer(
                        4, 2, 0,
                        0.50F,
                        UniformIntProvider.create(3, 4),
                        UniformIntProvider.create(2, 4),
                        false,
                        false
                ),
                new WeightedBlockStateProvider(Pool.<BlockState>builder()
                        .add(ModBlocks.JADE_FRUIT_LEAVES.getDefaultState()
                                .with(com.qingning.aura_recovery.block.custom.JadeFruitLeavesBlock.FRUITFUL, false), 2)
                        .add(ModBlocks.JADE_FRUIT_LEAVES.getDefaultState()
                                .with(com.qingning.aura_recovery.block.custom.JadeFruitLeavesBlock.FRUITFUL, true)
                                .with(com.qingning.aura_recovery.block.custom.JadeFruitLeavesBlock.FRUIT_AGE, 2), 1)),
                new CloudPadFoliagePlacer(
                        UniformIntProvider.create(2, 3),
                        ConstantIntProvider.create(0),
                        ConstantIntProvider.create(2),
                        0.24F,
                        0.18F
                ),
                new TwoLayersFeatureSize(1, 0, 2)
        ).decorators(List.of(
                new net.minecraft.world.gen.treedecorator.BeehiveTreeDecorator(0.24F)
        )).ignoreVines();
    }

    public static void bootstrap(Registerable<ConfiguredFeature<?, ?>> featureRegisterable) {
        ConfiguredFeatures.register(featureRegisterable, SPIRIT_TREE_KEY, Feature.TREE, spirit().build());
        ConfiguredFeatures.register(featureRegisterable, PEACH_TREE_KEY, Feature.TREE, peach().build());
        ConfiguredFeatures.register(featureRegisterable, CRIMSON_MAPLE_TREE_KEY, Feature.TREE, crimsonMaple().build());
        ConfiguredFeatures.register(featureRegisterable, ANCIENT_CYPRESS_TREE_KEY, Feature.TREE, ancientCypress().build());
        ConfiguredFeatures.register(featureRegisterable, YUNMENG_WILLOW_TREE_KEY, Feature.TREE, yunmengWillow().build());
        ConfiguredFeatures.register(featureRegisterable, CANGMING_PINE_TREE_KEY, Feature.TREE, cangmingPine().build());
        ConfiguredFeatures.register(featureRegisterable, JADE_FRUIT_TREE_KEY, Feature.TREE, jadeFruitTree().build());

        registerHerbPatch(featureRegisterable, HERB_SPIRIT_GATHERING_KEY, ModBlocks.SPIRIT_GATHERING_GRASS, 16);
        registerHerbPatch(featureRegisterable, HERB_BLOOD_CLOT_KEY, ModBlocks.BLOOD_CLOT_HERB, 12);
        registerHerbPatch(featureRegisterable, HERB_CLEAR_HEART_KEY, ModBlocks.CLEAR_HEART_ORCHID, 12);
        registerHerbPatch(featureRegisterable, HERB_MYSTIC_LICORICE_KEY, ModBlocks.MYSTIC_LICORICE, 14);
        registerHerbPatch(featureRegisterable, HERB_SNOW_LOTUS_KEY, ModBlocks.SNOW_LOTUS, 8);
        registerHerbPatch(featureRegisterable, HERB_CRIMSON_LINGZHI_KEY, ModBlocks.CRIMSON_LINGZHI, 10);

        ConfiguredFeatures.register(featureRegisterable, ANCIENT_SWORD_STELE_KEY,
                ModWorldGeneration.ANCIENT_SWORD_STELE_FEATURE, DefaultFeatureConfig.INSTANCE);
        ConfiguredFeatures.register(featureRegisterable, BROKEN_SWORD_GRAVE_KEY,
                ModWorldGeneration.BROKEN_SWORD_GRAVE_FEATURE, DefaultFeatureConfig.INSTANCE);

        // 云梦灵荷花水面群落
        ConfiguredFeatures.register(featureRegisterable, SPIRIT_LOTUS_PATCH_KEY, Feature.RANDOM_PATCH,
                new RandomPatchFeatureConfig(
                        24, 7, 3,
                        PlacedFeatures.createEntry(Feature.SIMPLE_BLOCK,
                                new SimpleBlockFeatureConfig(BlockStateProvider.of(ModBlocks.SPIRIT_LOTUS)))));
        // 丹霞赤炎泉石簇（持续升腾温泉蒸汽）
        ConfiguredFeatures.register(featureRegisterable, HOT_SPRING_STONE_ROCK_KEY, Feature.FOREST_ROCK,
                new net.minecraft.world.gen.feature.SingleStateFeatureConfig(ModBlocks.DANXIA_HOT_SPRING_STONE.getDefaultState()));
        // 玄霜灵冰晶簇（微光冰晶点缀雪原）
        ConfiguredFeatures.register(featureRegisterable, FROST_CRYSTAL_ROCK_KEY, Feature.FOREST_ROCK,
                new net.minecraft.world.gen.feature.SingleStateFeatureConfig(ModBlocks.FROST_CRYSTAL_BLOCK.getDefaultState()));

        // 玄霜大型冰锥地物（内核藏万年冰髓）
        ConfiguredFeatures.register(featureRegisterable, FROST_ICE_SPIRE_KEY,
                ModWorldGeneration.FROST_ICE_SPIRE_FEATURE, DefaultFeatureConfig.INSTANCE);
        // 幽篁玉节竹丛（截断雨天露天蓄墨竹沥）
        ConfiguredFeatures.register(featureRegisterable, JADE_BAMBOO_CLUSTER_KEY,
                ModWorldGeneration.JADE_BAMBOO_FEATURE, DefaultFeatureConfig.INSTANCE);
        // 枯脉可疑沙堆（刷子淘沉沙金屑）
        ConfiguredFeatures.register(featureRegisterable, WITHERED_SUSPICIOUS_SAND_KEY,
                ModWorldGeneration.WITHERED_SUSPICIOUS_SAND_FEATURE, DefaultFeatureConfig.INSTANCE);
        // 丹霞天然朱砂矿脉
        ConfiguredFeatures.register(featureRegisterable, CINNABAR_ORE_KEY, Feature.ORE,
                new net.minecraft.world.gen.feature.OreFeatureConfig(List.of(
                        net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(
                                new net.minecraft.structure.rule.BlockMatchRuleTest(ModBlocks.DANXIA_RED_ROCK),
                                ModBlocks.CINNABAR_ORE.getDefaultState()),
                        net.minecraft.world.gen.feature.OreFeatureConfig.createTarget(
                                new net.minecraft.structure.rule.TagMatchRuleTest(net.minecraft.registry.tag.BlockTags.STONE_ORE_REPLACEABLES),
                                ModBlocks.CINNABAR_ORE.getDefaultState())
                ), 6));
        // 云梦夜光莲水面大莲台（2×2 或 3×3 宽大莲叶 + 每片至多一朵发光荷花）
        ConfiguredFeatures.register(featureRegisterable, NIGHT_GLOW_LOTUS_PATCH_KEY,
                ModWorldGeneration.NIGHT_GLOW_LOTUS_FEATURE, DefaultFeatureConfig.INSTANCE);
        // 幽雾幽灯菇潮湿林地群落（适度稀少，点缀深林微光）
        ConfiguredFeatures.register(featureRegisterable, GHOST_LAMP_MUSHROOM_PATCH_KEY, Feature.RANDOM_PATCH,
                new RandomPatchFeatureConfig(
                        10, 5, 2,
                        PlacedFeatures.createEntry(Feature.SIMPLE_BLOCK,
                                new SimpleBlockFeatureConfig(BlockStateProvider.of(ModBlocks.GHOST_LAMP_MUSHROOM)))));
        // 丹霞喀斯特直立赤岩孤峰 / 方山小丘
        ConfiguredFeatures.register(featureRegisterable, DANXIA_KARST_PILLAR_KEY,
                ModWorldGeneration.DANXIA_KARST_PILLAR_FEATURE, DefaultFeatureConfig.INSTANCE);
        // 丹霞地火气眼（直接嵌入可见地表与浅水温泉床，100% 地表可见）
        ConfiguredFeatures.register(featureRegisterable, GEOTHERMAL_VENT_VEIN_KEY,
                ModWorldGeneration.SURFACE_SPOT_FEATURE,
                new net.minecraft.world.gen.feature.SingleStateFeatureConfig(ModBlocks.GEOTHERMAL_VENT.getDefaultState()));
        // 枯脉涸泉眼（直接嵌入干涸旱土与荒原可见表层，待水与灵石激活）
        ConfiguredFeatures.register(featureRegisterable, DRIED_SPRING_EYE_VEIN_KEY,
                ModWorldGeneration.SURFACE_SPOT_FEATURE,
                new net.minecraft.world.gen.feature.SingleStateFeatureConfig(ModBlocks.DRIED_SPRING_EYE.getDefaultState()));
    }

    private static void registerHerbPatch(Registerable<ConfiguredFeature<?, ?>> registerable,
                                          RegistryKey<ConfiguredFeature<?, ?>> key,
                                          net.minecraft.block.Block herbBlock,
                                          int tries) {
        ConfiguredFeatures.register(registerable, key, Feature.RANDOM_PATCH,
                new RandomPatchFeatureConfig(
                        tries, 5, 2,
                        PlacedFeatures.createEntry(Feature.SIMPLE_BLOCK,
                                new SimpleBlockFeatureConfig(BlockStateProvider.of(herbBlock)))));
    }
}
