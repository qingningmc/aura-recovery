package com.qingning.aura_recovery.world.biome;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import com.qingning.aura_recovery.world.ModConfiguredCarvers;
import com.qingning.aura_recovery.world.ModPlacedFeatures;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.TintedParticleEffect;
import net.minecraft.registry.Registerable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.world.attribute.AmbientParticle;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeEffects;
import net.minecraft.world.biome.GenerationSettings;
import net.minecraft.world.biome.SpawnSettings;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.DefaultBiomeFeatures;
import net.minecraft.world.gen.feature.OceanPlacedFeatures;
import net.minecraft.world.gen.feature.VegetationPlacedFeatures;

import java.util.List;

public class ModBiomes {

    public static final RegistryKey<Biome> TAO_YUAN = RegistryKey.of(RegistryKeys.BIOME,
            Identifier.of(Aura_Recovery.MOD_ID, "tao_yuan"));

    /** 青崖剑冢：孤峰冷岩、断剑石冢、丹枫点缀的古剑宗遗址群系。 */
    public static final RegistryKey<Biome> AZURE_CLIFF_SWORD_GRAVE = RegistryKey.of(RegistryKeys.BIOME,
            Identifier.of(Aura_Recovery.MOD_ID, "azure_cliff_sword_grave"));

    /** 枯脉荒原：上古灵脉枯竭后的苍茫灰褐古荒原，孤柏散立。 */
    public static final RegistryKey<Biome> WITHERED_VEIN_WASTES = RegistryKey.of(RegistryKeys.BIOME,
            Identifier.of(Aura_Recovery.MOD_ID, "withered_vein_wastes"));

    /** 青霖旱谷：《青蟒化龙》传说发生地，龟裂旱土与干涸河床交错。 */
    public static final RegistryKey<Biome> QINGLIN_DROUGHT_VALLEY = RegistryKey.of(RegistryKeys.BIOME,
            Identifier.of(Aura_Recovery.MOD_ID, "qinglin_drought_valley"));

    /** 幽篁古林：修竹古柏交错、青苔涧石遍布的水墨隐修竹林。 */
    public static final RegistryKey<Biome> MISTY_BAMBOO_WOODS = RegistryKey.of(RegistryKeys.BIOME,
            Identifier.of(Aura_Recovery.MOD_ID, "misty_bamboo_woods"));

    /** 寒煞灵墟：北境末法浊气郁结的高寒玄石古墟，风雪苍茫。 */
    public static final RegistryKey<Biome> FROST_SHA_RUINS = RegistryKey.of(RegistryKeys.BIOME,
            Identifier.of(Aura_Recovery.MOD_ID, "frost_sha_ruins"));

    /** 丹霞赤峰：西南火阳炽烈的层叠赤岩丹霞峰林，点缀耐旱丹枫。 */
    public static final RegistryKey<Biome> DANXIA_CRIMSON_PEAKS = RegistryKey.of(RegistryKeys.BIOME,
            Identifier.of(Aura_Recovery.MOD_ID, "danxia_crimson_peaks"));

    /** 云梦烟泽：东南水墨烟波大泽，青碧垂柳依岸、睡莲满塘。 */
    public static final RegistryKey<Biome> YUNMENG_MIST_MARSH = RegistryKey.of(RegistryKeys.BIOME,
            Identifier.of(Aura_Recovery.MOD_ID, "yunmeng_mist_marsh"));

    /** 沧溟松涛：东北高远寒松林海与海玄石崖峰，苍茫辽阔、矿脉丰厚。 */
    public static final RegistryKey<Biome> CANGMING_PINE_SEA = RegistryKey.of(RegistryKeys.BIOME,
            Identifier.of(Aura_Recovery.MOD_ID, "cangming_pine_sea"));

    /** 幽雾古柏林：西北沉雾弥漫的参天古柏幽林，苔石霜木交错。 */
    public static final RegistryKey<Biome> YOUWU_MIST_CYPRESS = RegistryKey.of(RegistryKeys.BIOME,
            Identifier.of(Aura_Recovery.MOD_ID, "youwu_mist_cypress"));

    /** 云梦荷塘：碧波浅泽、灵荷满塘、江南水乡烟雨仙境。 */
    public static final RegistryKey<Biome> YUNMENG_LOTUS_POND = RegistryKey.of(RegistryKeys.BIOME,
            Identifier.of(Aura_Recovery.MOD_ID, "yunmeng_lotus_pond"));

    /** 丹霞温泉谷：赤岩谷地间地火温润、蒸汽袅袅、赤血灵芝滋生。 */
    public static final RegistryKey<Biome> DANXIA_HOT_SPRING_VALLEY = RegistryKey.of(RegistryKeys.BIOME,
            Identifier.of(Aura_Recovery.MOD_ID, "danxia_hot_spring_valley"));

    /** 玄冰晶原：极北寒煞玄石与冰晶尖柱林立，天山雪莲微光点缀。 */
    public static final RegistryKey<Biome> XUANSHUANG_ICE_PLAINS = RegistryKey.of(RegistryKeys.BIOME,
            Identifier.of(Aura_Recovery.MOD_ID, "xuanshuang_ice_plains"));

    /** 百花谷：青鳞州深处繁花似锦、蜂鸣果熟、药草芬芳的隐世仙谷。 */
    public static final RegistryKey<Biome> HUNDRED_FLOWERS_VALLEY = RegistryKey.of(RegistryKeys.BIOME,
            Identifier.of(Aura_Recovery.MOD_ID, "hundred_flowers_valley"));

    public static void globalOverWorldGeneration(GenerationSettings.LookupBackedBuilder builder) {
        DefaultBiomeFeatures.addLandCarvers(builder);
        DefaultBiomeFeatures.addAmethystGeodes(builder);
        DefaultBiomeFeatures.addDungeons(builder);
        DefaultBiomeFeatures.addMineables(builder);
        DefaultBiomeFeatures.addSprings(builder);
        DefaultBiomeFeatures.addFrozenTopLayer(builder);
    }

    private static Biome taoyuan(Registerable<Biome> context) {
        SpawnSettings.Builder spawnSettings = new SpawnSettings.Builder();
//       spawnSettings.spawn(SpawnGroup.CREATURE, new SpawnSettings.SpawnEntry(, 3, 5));


        DefaultBiomeFeatures.addFarmAnimals(spawnSettings);
        DefaultBiomeFeatures.addCaveMobs(spawnSettings);
        GenerationSettings.LookupBackedBuilder generationSettings =
                new GenerationSettings.LookupBackedBuilder(context.getRegistryLookup(RegistryKeys.PLACED_FEATURE),
                        context.getRegistryLookup(RegistryKeys.CONFIGURED_CARVER));
        globalOverWorldGeneration(generationSettings);
//        DefaultBiomeFeatures.addMossyRocks(generationSettings);
        DefaultBiomeFeatures.addDefaultOres(generationSettings);
//        DefaultBiomeFeatures.addExtraGoldOre(generationSettings);
        // 水边/水下的沙、黏土、砂砾盘：原版 land 群系（forest/river/beach…）都有，之前漏了，
        // 所以桃园的水域里看不到黏土、砂砾、沙滩。必须放在 ores 之后，
        // 与原版阶段内顺序（ores → disk_sand → disk_clay → disk_gravel）保持一致，否则会成环。
        DefaultBiomeFeatures.addDefaultDisks(generationSettings);
        DefaultBiomeFeatures.addForestFlowers(generationSettings);
        DefaultBiomeFeatures.addLargeFerns(generationSettings);
        DefaultBiomeFeatures.addDefaultMushrooms(generationSettings);
        // 水边植被：甘蔗 + 萤火虫灌木（原版 forest/river 同样有）
        DefaultBiomeFeatures.addDefaultVegetationNearWater(generationSettings);
        // 水草：用河流那一档。原版 river 也是把它排在 patch_firefly_bush_near_water 之后，
        // 顺序必须一致，否则 PlacedFeatureIndexer 会判定特征顺序环。
        generationSettings.feature(GenerationStep.Feature.VEGETAL_DECORATION, OceanPlacedFeatures.SEAGRASS_RIVER);

        // 必须留在本阶段的最后一行：Fabric 的 BiomeModifications.addFeature 是把特性追加到
        // 原版群系该阶段列表的末尾，若同一个 placed feature 在本群系里位置更靠前，
        // 就会触发 PlacedFeatureIndexer 的 "Feature order cycle found" 崩溃。
        // 桃园里大量生成桃木树；蕴灵树已取消自然生成（见 ModTreeGeneration）。
        generationSettings.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.PEACH_TREE_PLACED_KEY);
//        DefaultBiomeFeatures.addDefaultVegetation(generationSettings,include);

        return new Biome.Builder()
                .precipitation(true)
                .downfall(0.5f)
                .temperature(0.3f)
                .generationSettings(generationSettings.build())
                .spawnSettings(spawnSettings.build())
                .effects((new BiomeEffects.Builder())
                        // 水面/水中的水体色调：与草地 #7c9b45 搭配的青碧色
                        .waterColor(0x3fa6a0)
                        .grassColor(0x7c9b45)
                        .foliageColor(0x7c9b45)
                        .build())
                // 水下雾色：1.21.11 起它是环境属性，不再是 BiomeEffects 的字段。
                // 该属性内部是 ARGB，值必须带不透明位（原版默认 0xFF050533），
                // 所以这里写 0xFF0A2E2C，只写 0x0A2E2C 会变成全透明。
                .setEnvironmentAttribute(EnvironmentAttributes.SKY_COLOR_VISUAL, 0xFF8CC8F0)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_COLOR_VISUAL, 0xFFDCEEF5)
                .setEnvironmentAttribute(EnvironmentAttributes.WATER_FOG_COLOR_VISUAL, 0xFF0A2E2C)
                .setEnvironmentAttribute(EnvironmentAttributes.AMBIENT_PARTICLES_VISUAL, List.of(
                        new AmbientParticle(ParticleTypes.CHERRY_LEAVES, 0.008F),
                        new AmbientParticle(new SpiritAuraParticleEffect(0x88E8C8), 0.003F)
                ))
                .build();
    }

    private static Biome azureCliffSwordGrave(Registerable<Biome> context) {
        SpawnSettings.Builder spawnSettings = new SpawnSettings.Builder();
        DefaultBiomeFeatures.addCaveMobs(spawnSettings);
        DefaultBiomeFeatures.addMonsters(spawnSettings, 65, 5, 65, 65, false);

        GenerationSettings.LookupBackedBuilder generationSettings =
                new GenerationSettings.LookupBackedBuilder(context.getRegistryLookup(RegistryKeys.PLACED_FEATURE),
                        context.getRegistryLookup(RegistryKeys.CONFIGURED_CARVER));
        globalOverWorldGeneration(generationSettings);
        DefaultBiomeFeatures.addDefaultOres(generationSettings);
        DefaultBiomeFeatures.addExtraGoldOre(generationSettings);
        DefaultBiomeFeatures.addDefaultDisks(generationSettings);
        DefaultBiomeFeatures.addDefaultMushrooms(generationSettings);

        // 青崖剑冢专属地表地物：高频断剑石冢 + 高密度古剑碑
        generationSettings.feature(GenerationStep.Feature.SURFACE_STRUCTURES, ModPlacedFeatures.BROKEN_SWORD_GRAVE_PLACED);
        generationSettings.feature(GenerationStep.Feature.SURFACE_STRUCTURES, ModPlacedFeatures.ANCIENT_SWORD_STELE_AZURE_CLIFF_PLACED);

        // 冷灰孤峰间稀疏点缀的秋红丹枫树
        generationSettings.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.CRIMSON_MAPLE_TREE_PLACED_KEY);

        return new Biome.Builder()
                .precipitation(true)
                .downfall(0.4f)
                .temperature(0.25f)
                .generationSettings(generationSettings.build())
                .spawnSettings(spawnSettings.build())
                .effects((new BiomeEffects.Builder())
                        // 冷碧水色 + 水墨灰青草地 + 苍冷秋叶底色
                        .waterColor(0x3A6C73)
                        .grassColor(0x5E756C)
                        .foliageColor(0x6C7A68)
                        .build())
                .setEnvironmentAttribute(EnvironmentAttributes.SKY_COLOR_VISUAL, 0xFF6B8499)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_COLOR_VISUAL, 0xFFB8C7D1)
                .setEnvironmentAttribute(EnvironmentAttributes.WATER_FOG_COLOR_VISUAL, 0xFF0D232A)
                .setEnvironmentAttribute(EnvironmentAttributes.AMBIENT_PARTICLES_VISUAL, List.of(
                        new AmbientParticle(TintedParticleEffect.create(ParticleTypes.TINTED_LEAVES, 0xFFC83A28), 0.006F),
                        new AmbientParticle(new SpiritAuraParticleEffect(0x72E4F5), 0.004F)
                ))
                .build();
    }

    /** 枯脉荒原：灵脉干涸的苍茫古原，风化枯脉灰岩与稀疏孤柏。 */
    private static Biome witheredVeinWastes(Registerable<Biome> context) {
        SpawnSettings.Builder spawnSettings = new SpawnSettings.Builder();
        DefaultBiomeFeatures.addCaveMobs(spawnSettings);
        DefaultBiomeFeatures.addMonsters(spawnSettings, 95, 5, 100, 100, false);

        GenerationSettings.LookupBackedBuilder gen = new GenerationSettings.LookupBackedBuilder(
                context.getRegistryLookup(RegistryKeys.PLACED_FEATURE),
                context.getRegistryLookup(RegistryKeys.CONFIGURED_CARVER));
        globalOverWorldGeneration(gen);
        // 枯脉荒原专属高频大地裂谷
        gen.carver(ModConfiguredCarvers.WITHERED_RIFT);
        gen.feature(GenerationStep.Feature.SURFACE_STRUCTURES, ModPlacedFeatures.WITHERED_SUSPICIOUS_SAND_PLACED_KEY);
        DefaultBiomeFeatures.addDefaultOres(gen);
        gen.feature(GenerationStep.Feature.UNDERGROUND_ORES, ModPlacedFeatures.DRIED_SPRING_EYE_PLACED_KEY);
        DefaultBiomeFeatures.addDefaultDisks(gen);
        DefaultBiomeFeatures.addDefaultGrass(gen);
        DefaultBiomeFeatures.addBadlandsVegetation(gen);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.ANCIENT_CYPRESS_SPARSE_PLACED_KEY);

        return new Biome.Builder()
                .precipitation(true)
                .downfall(0.2f)
                .temperature(0.75f)
                .generationSettings(gen.build())
                .spawnSettings(spawnSettings.build())
                .effects(new BiomeEffects.Builder()
                        .waterColor(0x5B6A64)
                        .grassColor(0x9A8C56)
                        .foliageColor(0x847849)
                        .build())
                .setEnvironmentAttribute(EnvironmentAttributes.SKY_COLOR_VISUAL, 0xFFA29A82)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_COLOR_VISUAL, 0xFFC4B99B)
                .setEnvironmentAttribute(EnvironmentAttributes.WATER_FOG_COLOR_VISUAL, 0xFF1F2724)
                .setEnvironmentAttribute(EnvironmentAttributes.AMBIENT_PARTICLES_VISUAL,
                        AmbientParticle.of(ParticleTypes.ASH, 0.012F))
                .build();
    }

    /** 青霖旱谷：《青蟒化龙》旱年传说发生地，龟裂旱土、枯草与稀疏孤柏。 */
    private static Biome qinglinDroughtValley(Registerable<Biome> context) {
        SpawnSettings.Builder spawnSettings = new SpawnSettings.Builder();
        DefaultBiomeFeatures.addFarmAnimals(spawnSettings);
        DefaultBiomeFeatures.addCaveMobs(spawnSettings);
        DefaultBiomeFeatures.addMonsters(spawnSettings, 90, 5, 95, 95, false);

        GenerationSettings.LookupBackedBuilder gen = new GenerationSettings.LookupBackedBuilder(
                context.getRegistryLookup(RegistryKeys.PLACED_FEATURE),
                context.getRegistryLookup(RegistryKeys.CONFIGURED_CARVER));
        globalOverWorldGeneration(gen);
        gen.feature(GenerationStep.Feature.SURFACE_STRUCTURES, ModPlacedFeatures.WITHERED_SUSPICIOUS_SAND_PLACED_KEY);
        DefaultBiomeFeatures.addDefaultOres(gen);
        gen.feature(GenerationStep.Feature.UNDERGROUND_ORES, ModPlacedFeatures.DRIED_SPRING_EYE_PLACED_KEY);
        DefaultBiomeFeatures.addDefaultDisks(gen);
        DefaultBiomeFeatures.addDefaultGrass(gen);
        DefaultBiomeFeatures.addBadlandsVegetation(gen);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.ANCIENT_CYPRESS_SPARSE_PLACED_KEY);

        return new Biome.Builder()
                .precipitation(false)
                .downfall(0.0f)
                .temperature(1.25f)
                .generationSettings(gen.build())
                .spawnSettings(spawnSettings.build())
                .effects(new BiomeEffects.Builder()
                        .waterColor(0x6E8669)
                        .grassColor(0xB59B56)
                        .foliageColor(0x9C8546)
                        .build())
                .setEnvironmentAttribute(EnvironmentAttributes.SKY_COLOR_VISUAL, 0xFFC2AE7E)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_COLOR_VISUAL, 0xFFD9C598)
                .setEnvironmentAttribute(EnvironmentAttributes.WATER_FOG_COLOR_VISUAL, 0xFF282D1F)
                .setEnvironmentAttribute(EnvironmentAttributes.AMBIENT_PARTICLES_VISUAL,
                        AmbientParticle.of(ParticleTypes.WHITE_ASH, 0.008F))
                .build();
    }

    /** 幽篁古林：东方水墨竹海与苍劲古柏交错的清幽灵林。 */
    private static Biome mistyBambooWoods(Registerable<Biome> context) {
        SpawnSettings.Builder spawnSettings = new SpawnSettings.Builder();
        DefaultBiomeFeatures.addFarmAnimals(spawnSettings);
        DefaultBiomeFeatures.addCaveMobs(spawnSettings);
        DefaultBiomeFeatures.addMonsters(spawnSettings, 80, 5, 85, 85, false);

        GenerationSettings.LookupBackedBuilder gen = new GenerationSettings.LookupBackedBuilder(
                context.getRegistryLookup(RegistryKeys.PLACED_FEATURE),
                context.getRegistryLookup(RegistryKeys.CONFIGURED_CARVER));
        globalOverWorldGeneration(gen);
        DefaultBiomeFeatures.addDefaultOres(gen);
        DefaultBiomeFeatures.addDefaultDisks(gen);
        // 与原版 bamboo_jungle 保持一致：BAMBOO 必须在蘑菇/水边植被之前，避免 PlacedFeatureIndexer 特征顺序环！
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, VegetationPlacedFeatures.BAMBOO);
        DefaultBiomeFeatures.addLargeFerns(gen);
        DefaultBiomeFeatures.addDefaultMushrooms(gen);
        DefaultBiomeFeatures.addDefaultVegetationNearWater(gen);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, OceanPlacedFeatures.SEAGRASS_RIVER);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.ANCIENT_CYPRESS_TREE_PLACED_KEY);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.JADE_BAMBOO_CLUSTER_PLACED_KEY);

        return new Biome.Builder()
                .precipitation(true)
                .downfall(0.8f)
                .temperature(0.55f)
                .generationSettings(gen.build())
                .spawnSettings(spawnSettings.build())
                .effects(new BiomeEffects.Builder()
                        .waterColor(0x3B8E88)
                        .grassColor(0x5E8F6A)
                        .foliageColor(0x4B7B5C)
                        .build())
                .setEnvironmentAttribute(EnvironmentAttributes.SKY_COLOR_VISUAL, 0xFF7CA89C)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_COLOR_VISUAL, 0xFFB6D1C8)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_START_DISTANCE_VISUAL, 24.0F)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_END_DISTANCE_VISUAL, 140.0F)
                .setEnvironmentAttribute(EnvironmentAttributes.WATER_FOG_COLOR_VISUAL, 0xFF0E2B2A)
                .setEnvironmentAttribute(EnvironmentAttributes.AMBIENT_PARTICLES_VISUAL, List.of(
                        new AmbientParticle(ParticleTypes.FIREFLY, 0.004F),
                        new AmbientParticle(ParticleTypes.SPORE_BLOSSOM_AIR, 0.005F)
                ))
                .build();
    }

    /** 寒煞灵墟：北境极寒浊气山峦，玄石覆雪、古柏孤立。 */
    private static Biome frostShaRuins(Registerable<Biome> context) {
        SpawnSettings.Builder spawnSettings = new SpawnSettings.Builder();
        DefaultBiomeFeatures.addCaveMobs(spawnSettings);
        DefaultBiomeFeatures.addMonsters(spawnSettings, 90, 5, 95, 95, false);

        GenerationSettings.LookupBackedBuilder gen = new GenerationSettings.LookupBackedBuilder(
                context.getRegistryLookup(RegistryKeys.PLACED_FEATURE),
                context.getRegistryLookup(RegistryKeys.CONFIGURED_CARVER));
        globalOverWorldGeneration(gen);
        gen.feature(GenerationStep.Feature.SURFACE_STRUCTURES, ModPlacedFeatures.FROST_ICE_SPIRE_PLACED_KEY);
        DefaultBiomeFeatures.addDefaultOres(gen);
        DefaultBiomeFeatures.addExtraGoldOre(gen);
        DefaultBiomeFeatures.addDefaultDisks(gen);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.ANCIENT_CYPRESS_SPARSE_PLACED_KEY);

        return new Biome.Builder()
                .precipitation(true)
                .downfall(0.6f)
                .temperature(-0.45f)
                .generationSettings(gen.build())
                .spawnSettings(spawnSettings.build())
                .effects(new BiomeEffects.Builder()
                        .waterColor(0x2D4E68)
                        .grassColor(0x697D82)
                        .foliageColor(0x586D75)
                        .build())
                .setEnvironmentAttribute(EnvironmentAttributes.SKY_COLOR_VISUAL, 0xFF5D768E)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_COLOR_VISUAL, 0xFF9EB4C7)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_START_DISTANCE_VISUAL, 20.0F)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_END_DISTANCE_VISUAL, 128.0F)
                .setEnvironmentAttribute(EnvironmentAttributes.WATER_FOG_COLOR_VISUAL, 0xFF0B1824)
                .setEnvironmentAttribute(EnvironmentAttributes.AMBIENT_PARTICLES_VISUAL, List.of(
                        new AmbientParticle(ParticleTypes.SNOWFLAKE, 0.014F),
                        new AmbientParticle(new SpiritAuraParticleEffect(0x64B8E8), 0.003F)
                ))
                .build();
    }

    /** 丹霞赤峰：赤岩丹霞群峰、炽烈火阳地气，稀疏丹枫点缀赤崖。 */
    private static Biome danxiaCrimsonPeaks(Registerable<Biome> context) {
        SpawnSettings.Builder spawnSettings = new SpawnSettings.Builder();
        DefaultBiomeFeatures.addCaveMobs(spawnSettings);
        DefaultBiomeFeatures.addMonsters(spawnSettings, 95, 5, 100, 100, false);

        GenerationSettings.LookupBackedBuilder gen = new GenerationSettings.LookupBackedBuilder(
                context.getRegistryLookup(RegistryKeys.PLACED_FEATURE),
                context.getRegistryLookup(RegistryKeys.CONFIGURED_CARVER));
        globalOverWorldGeneration(gen);
        gen.feature(GenerationStep.Feature.SURFACE_STRUCTURES, ModPlacedFeatures.DANXIA_KARST_PILLAR_PLACED_KEY);
        DefaultBiomeFeatures.addDefaultOres(gen);
        DefaultBiomeFeatures.addExtraGoldOre(gen);
        gen.feature(GenerationStep.Feature.UNDERGROUND_ORES, ModPlacedFeatures.CINNABAR_ORE_PLACED_KEY);
        DefaultBiomeFeatures.addDefaultDisks(gen);
        DefaultBiomeFeatures.addBadlandsGrass(gen);
        DefaultBiomeFeatures.addDefaultMushrooms(gen);
        DefaultBiomeFeatures.addBadlandsVegetation(gen);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.DANXIA_MAPLE_SPARSE_PLACED_KEY);

        return new Biome.Builder()
                .precipitation(false)
                .downfall(0.05f)
                .temperature(1.85f)
                .generationSettings(gen.build())
                .spawnSettings(spawnSettings.build())
                .effects(new BiomeEffects.Builder()
                        .waterColor(0x549894)
                        .grassColor(0x9C8649)
                        .foliageColor(0xA67542)
                        .build())
                .setEnvironmentAttribute(EnvironmentAttributes.SKY_COLOR_VISUAL, 0xFFD4926B)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_COLOR_VISUAL, 0xFFE8B48E)
                .setEnvironmentAttribute(EnvironmentAttributes.WATER_FOG_COLOR_VISUAL, 0xFF1F2B28)
                .setEnvironmentAttribute(EnvironmentAttributes.AMBIENT_PARTICLES_VISUAL, List.of(
                        new AmbientParticle(TintedParticleEffect.create(ParticleTypes.TINTED_LEAVES, 0xFFD84E2A), 0.003F),
                        new AmbientParticle(new SpiritAuraParticleEffect(0xFF9A3C), 0.004F)
                ))
                .build();
    }

    /** 云梦烟泽：青碧水墨江南大泽，垂柳依岸、睡莲浮水、水木灵气丰沛。 */
    private static Biome yunmengMistMarsh(Registerable<Biome> context) {
        SpawnSettings.Builder spawnSettings = new SpawnSettings.Builder();
        DefaultBiomeFeatures.addFarmAnimals(spawnSettings);
        DefaultBiomeFeatures.addCaveMobs(spawnSettings);
        DefaultBiomeFeatures.addMonsters(spawnSettings, 95, 5, 100, 100, false);

        GenerationSettings.LookupBackedBuilder gen = new GenerationSettings.LookupBackedBuilder(
                context.getRegistryLookup(RegistryKeys.PLACED_FEATURE),
                context.getRegistryLookup(RegistryKeys.CONFIGURED_CARVER));
        globalOverWorldGeneration(gen);
        DefaultBiomeFeatures.addDefaultOres(gen);
        DefaultBiomeFeatures.addClayDisk(gen);
        DefaultBiomeFeatures.addSwampFeatures(gen);
        DefaultBiomeFeatures.addDefaultMushrooms(gen);
        DefaultBiomeFeatures.addSwampVegetation(gen);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.YUNMENG_WILLOW_PLACED_KEY);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.NIGHT_GLOW_LOTUS_PLACED_KEY);

        return new Biome.Builder()
                .precipitation(true)
                .downfall(0.92f)
                .temperature(0.78f)
                .generationSettings(gen.build())
                .spawnSettings(spawnSettings.build())
                .effects(new BiomeEffects.Builder()
                        .waterColor(0x3B9B96)
                        .grassColor(0x5B9E68)
                        .foliageColor(0x4F9260)
                        .build())
                .setEnvironmentAttribute(EnvironmentAttributes.SKY_COLOR_VISUAL, 0xFF7FAEB0)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_COLOR_VISUAL, 0xFFBAD9D6)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_START_DISTANCE_VISUAL, 24.0F)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_END_DISTANCE_VISUAL, 144.0F)
                .setEnvironmentAttribute(EnvironmentAttributes.WATER_FOG_COLOR_VISUAL, 0xFF143A38)
                .setEnvironmentAttribute(EnvironmentAttributes.AMBIENT_PARTICLES_VISUAL, List.of(
                        new AmbientParticle(ParticleTypes.FIREFLY, 0.006F),
                        new AmbientParticle(ParticleTypes.WHITE_ASH, 0.004F)
                ))
                .build();
    }

    /** 沧溟松涛：东北寒松林海与海玄石陡崖，风涛苍茫、矿藏丰厚。 */
    private static Biome cangmingPineSea(Registerable<Biome> context) {
        SpawnSettings.Builder spawnSettings = new SpawnSettings.Builder();
        DefaultBiomeFeatures.addFarmAnimals(spawnSettings);
        DefaultBiomeFeatures.addCaveMobs(spawnSettings);
        DefaultBiomeFeatures.addMonsters(spawnSettings, 95, 5, 100, 100, false);

        GenerationSettings.LookupBackedBuilder gen = new GenerationSettings.LookupBackedBuilder(
                context.getRegistryLookup(RegistryKeys.PLACED_FEATURE),
                context.getRegistryLookup(RegistryKeys.CONFIGURED_CARVER));
        globalOverWorldGeneration(gen);
        DefaultBiomeFeatures.addDefaultOres(gen);
        DefaultBiomeFeatures.addDefaultDisks(gen);
        DefaultBiomeFeatures.addEmeraldOre(gen);
        DefaultBiomeFeatures.addMossyRocks(gen);
        DefaultBiomeFeatures.addLargeFerns(gen);
        DefaultBiomeFeatures.addDefaultFlowers(gen);
        DefaultBiomeFeatures.addTaigaGrass(gen);
        DefaultBiomeFeatures.addDefaultMushrooms(gen);
        DefaultBiomeFeatures.addDefaultVegetation(gen, true);
        DefaultBiomeFeatures.addSweetBerryBushes(gen);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.CANGMING_PINE_TREE_PLACED_KEY);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.ANCIENT_CYPRESS_SPARSE_PLACED_KEY);

        return new Biome.Builder()
                .precipitation(true)
                .downfall(0.75f)
                .temperature(0.18f)
                .generationSettings(gen.build())
                .spawnSettings(spawnSettings.build())
                .effects(new BiomeEffects.Builder()
                        .waterColor(0x2E6E92)
                        .grassColor(0x5E8A6B)
                        .foliageColor(0x4A785B)
                        .build())
                .setEnvironmentAttribute(EnvironmentAttributes.SKY_COLOR_VISUAL, 0xFF6B96B8)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_COLOR_VISUAL, 0xFFB2CADB)
                .setEnvironmentAttribute(EnvironmentAttributes.WATER_FOG_COLOR_VISUAL, 0xFF0E2332)
                .setEnvironmentAttribute(EnvironmentAttributes.AMBIENT_PARTICLES_VISUAL,
                        AmbientParticle.of(ParticleTypes.WHITE_ASH, 0.005F))
                .build();
    }

    /** 幽雾古柏林：西北沉雾弥漫的参天古柏密林，苔石霜岩与古菌错落。 */
    private static Biome youwuMistCypress(Registerable<Biome> context) {
        SpawnSettings.Builder spawnSettings = new SpawnSettings.Builder();
        DefaultBiomeFeatures.addCaveMobs(spawnSettings);
        DefaultBiomeFeatures.addMonsters(spawnSettings, 95, 5, 100, 100, false);

        GenerationSettings.LookupBackedBuilder gen = new GenerationSettings.LookupBackedBuilder(
                context.getRegistryLookup(RegistryKeys.PLACED_FEATURE),
                context.getRegistryLookup(RegistryKeys.CONFIGURED_CARVER));
        globalOverWorldGeneration(gen);
        DefaultBiomeFeatures.addDefaultOres(gen);
        DefaultBiomeFeatures.addDefaultDisks(gen);
        DefaultBiomeFeatures.addMossyRocks(gen);
        DefaultBiomeFeatures.addLargeFerns(gen);
        DefaultBiomeFeatures.addGiantTaigaGrass(gen);
        DefaultBiomeFeatures.addDefaultMushrooms(gen);
        DefaultBiomeFeatures.addDefaultVegetation(gen, true);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.ANCIENT_CYPRESS_DENSE_PLACED_KEY);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.GHOST_LAMP_MUSHROOM_PLACED_KEY);

        return new Biome.Builder()
                .precipitation(true)
                .downfall(0.85f)
                .temperature(0.22f)
                .generationSettings(gen.build())
                .spawnSettings(spawnSettings.build())
                .effects(new BiomeEffects.Builder()
                        .waterColor(0x2D5259)
                        .grassColor(0x4E6D60)
                        .foliageColor(0x405F54)
                        .build())
                .setEnvironmentAttribute(EnvironmentAttributes.SKY_COLOR_VISUAL, 0xFF4F666A)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_COLOR_VISUAL, 0xFF839C9E)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_START_DISTANCE_VISUAL, 10.0F)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_END_DISTANCE_VISUAL, 96.0F)
                .setEnvironmentAttribute(EnvironmentAttributes.WATER_FOG_COLOR_VISUAL, 0xFF0E1D22)
                .setEnvironmentAttribute(EnvironmentAttributes.AMBIENT_PARTICLES_VISUAL, List.of(
                        new AmbientParticle(ParticleTypes.WHITE_ASH, 0.016F),
                        new AmbientParticle(new SpiritAuraParticleEffect(0x7AD4C4), 0.003F)
                ))
                .build();
    }

    /** 云梦荷塘：碧波浅泽、云梦灵荷满塘盛开，水木灵气充盈。 */
    private static Biome yunmengLotusPond(Registerable<Biome> context) {
        SpawnSettings.Builder spawnSettings = new SpawnSettings.Builder();
        DefaultBiomeFeatures.addFarmAnimals(spawnSettings);
        DefaultBiomeFeatures.addCaveMobs(spawnSettings);
        DefaultBiomeFeatures.addMonsters(spawnSettings, 95, 5, 100, 100, false);

        GenerationSettings.LookupBackedBuilder gen = new GenerationSettings.LookupBackedBuilder(
                context.getRegistryLookup(RegistryKeys.PLACED_FEATURE),
                context.getRegistryLookup(RegistryKeys.CONFIGURED_CARVER));
        globalOverWorldGeneration(gen);
        DefaultBiomeFeatures.addDefaultOres(gen);
        DefaultBiomeFeatures.addClayDisk(gen);
        DefaultBiomeFeatures.addSwampFeatures(gen);
        DefaultBiomeFeatures.addDefaultMushrooms(gen);
        DefaultBiomeFeatures.addSwampVegetation(gen);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.YUNMENG_WILLOW_PLACED_KEY);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.SPIRIT_LOTUS_PLACED_KEY);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.NIGHT_GLOW_LOTUS_PLACED_KEY);

        return new Biome.Builder()
                .precipitation(true)
                .downfall(0.95f)
                .temperature(0.80f)
                .generationSettings(gen.build())
                .spawnSettings(spawnSettings.build())
                .effects(new BiomeEffects.Builder()
                        .waterColor(0x42B6AA)
                        .grassColor(0x63AE72)
                        .foliageColor(0x529E65)
                        .build())
                .setEnvironmentAttribute(EnvironmentAttributes.SKY_COLOR_VISUAL, 0xFF88C2BE)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_COLOR_VISUAL, 0xFFC4E3DF)
                .setEnvironmentAttribute(EnvironmentAttributes.WATER_FOG_COLOR_VISUAL, 0xFF1A4B47)
                .setEnvironmentAttribute(EnvironmentAttributes.AMBIENT_PARTICLES_VISUAL, List.of(
                        new AmbientParticle(ParticleTypes.FIREFLY, 0.008F),
                        new AmbientParticle(new SpiritAuraParticleEffect(0x6AE8B8), 0.004F)
                ))
                .build();
    }

    /** 丹霞温泉谷：赤岩溪谷间散布赤炎泉石，温泉水汽袅袅、丹枫与赤血灵芝共生。 */
    private static Biome danxiaHotSpringValley(Registerable<Biome> context) {
        SpawnSettings.Builder spawnSettings = new SpawnSettings.Builder();
        DefaultBiomeFeatures.addFarmAnimals(spawnSettings);
        DefaultBiomeFeatures.addCaveMobs(spawnSettings);
        DefaultBiomeFeatures.addMonsters(spawnSettings, 95, 5, 100, 100, false);

        GenerationSettings.LookupBackedBuilder gen = new GenerationSettings.LookupBackedBuilder(
                context.getRegistryLookup(RegistryKeys.PLACED_FEATURE),
                context.getRegistryLookup(RegistryKeys.CONFIGURED_CARVER));
        globalOverWorldGeneration(gen);
        DefaultBiomeFeatures.addDefaultOres(gen);
        DefaultBiomeFeatures.addExtraGoldOre(gen);
        gen.feature(GenerationStep.Feature.UNDERGROUND_ORES, ModPlacedFeatures.CINNABAR_ORE_PLACED_KEY);
        gen.feature(GenerationStep.Feature.UNDERGROUND_ORES, ModPlacedFeatures.GEOTHERMAL_VENT_PLACED_KEY);
        DefaultBiomeFeatures.addDefaultDisks(gen);
        gen.feature(GenerationStep.Feature.LOCAL_MODIFICATIONS, ModPlacedFeatures.HOT_SPRING_STONE_PLACED_KEY);
        DefaultBiomeFeatures.addBadlandsGrass(gen);
        DefaultBiomeFeatures.addDefaultMushrooms(gen);
        DefaultBiomeFeatures.addBadlandsVegetation(gen);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.DANXIA_MAPLE_SPARSE_PLACED_KEY);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.HERB_CRIMSON_LINGZHI_PLACED);

        return new Biome.Builder()
                .precipitation(false)
                .downfall(0.20f)
                .temperature(1.60f)
                .generationSettings(gen.build())
                .spawnSettings(spawnSettings.build())
                .effects(new BiomeEffects.Builder()
                        .waterColor(0x5BC4B8)
                        .grassColor(0xA68E52)
                        .foliageColor(0xB46B3C)
                        .build())
                .setEnvironmentAttribute(EnvironmentAttributes.SKY_COLOR_VISUAL, 0xFFD9A37C)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_COLOR_VISUAL, 0xFFEAC8AC)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_START_DISTANCE_VISUAL, 20.0F)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_END_DISTANCE_VISUAL, 128.0F)
                .setEnvironmentAttribute(EnvironmentAttributes.WATER_FOG_COLOR_VISUAL, 0xFF284844)
                .setEnvironmentAttribute(EnvironmentAttributes.AMBIENT_PARTICLES_VISUAL, List.of(
                        new AmbientParticle(ParticleTypes.CLOUD, 0.006F),
                        new AmbientParticle(new SpiritAuraParticleEffect(0xFF8040), 0.004F)
                ))
                .build();
    }

    /** 玄冰晶原：极北冰晶尖柱与发光玄霜灵冰晶林立，偶生天山雪莲。 */
    private static Biome xuanshuangIcePlains(Registerable<Biome> context) {
        SpawnSettings.Builder spawnSettings = new SpawnSettings.Builder();
        DefaultBiomeFeatures.addSnowyMobs(spawnSettings, false);

        GenerationSettings.LookupBackedBuilder gen = new GenerationSettings.LookupBackedBuilder(
                context.getRegistryLookup(RegistryKeys.PLACED_FEATURE),
                context.getRegistryLookup(RegistryKeys.CONFIGURED_CARVER));
        globalOverWorldGeneration(gen);
        gen.feature(GenerationStep.Feature.SURFACE_STRUCTURES, net.minecraft.world.gen.feature.MiscPlacedFeatures.ICE_SPIKE);
        gen.feature(GenerationStep.Feature.SURFACE_STRUCTURES, net.minecraft.world.gen.feature.MiscPlacedFeatures.ICE_PATCH);
        gen.feature(GenerationStep.Feature.SURFACE_STRUCTURES, ModPlacedFeatures.FROST_ICE_SPIRE_PLACED_KEY);
        gen.feature(GenerationStep.Feature.LOCAL_MODIFICATIONS, ModPlacedFeatures.FROST_CRYSTAL_PLACED_KEY);
        DefaultBiomeFeatures.addDefaultOres(gen);
        DefaultBiomeFeatures.addDefaultDisks(gen);
        DefaultBiomeFeatures.addSnowySpruceTrees(gen);
        DefaultBiomeFeatures.addDefaultFlowers(gen);
        DefaultBiomeFeatures.addDefaultGrass(gen);
        DefaultBiomeFeatures.addDefaultMushrooms(gen);
        DefaultBiomeFeatures.addDefaultVegetation(gen, true);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.HERB_SNOW_LOTUS_PLACED);

        return new Biome.Builder()
                .precipitation(true)
                .downfall(0.80f)
                .temperature(-0.45f)
                .generationSettings(gen.build())
                .spawnSettings(spawnSettings.build())
                .effects(new BiomeEffects.Builder()
                        .waterColor(0x366B8A)
                        .grassColor(0x74979E)
                        .foliageColor(0x648892)
                        .build())
                .setEnvironmentAttribute(EnvironmentAttributes.SKY_COLOR_VISUAL, 0xFF72A4C4)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_COLOR_VISUAL, 0xFFBBD8EA)
                .setEnvironmentAttribute(EnvironmentAttributes.WATER_FOG_COLOR_VISUAL, 0xFF102838)
                .setEnvironmentAttribute(EnvironmentAttributes.AMBIENT_PARTICLES_VISUAL, List.of(
                        new AmbientParticle(ParticleTypes.SNOWFLAKE, 0.016F),
                        new AmbientParticle(new SpiritAuraParticleEffect(0x9CE8FF), 0.005F)
                ))
                .build();
    }

    /** 百花谷：青鳞州繁花似锦的润泽山谷，百花争艳、药草葱郁、翠鳞果树与蜂巢相映成趣。 */
    private static Biome hundredFlowersValley(Registerable<Biome> context) {
        SpawnSettings.Builder spawnSettings = new SpawnSettings.Builder();
        DefaultBiomeFeatures.addFarmAnimals(spawnSettings);
        DefaultBiomeFeatures.addCaveMobs(spawnSettings);
        DefaultBiomeFeatures.addMonsters(spawnSettings, 70, 5, 70, 70, false);

        GenerationSettings.LookupBackedBuilder gen = new GenerationSettings.LookupBackedBuilder(
                context.getRegistryLookup(RegistryKeys.PLACED_FEATURE),
                context.getRegistryLookup(RegistryKeys.CONFIGURED_CARVER));
        globalOverWorldGeneration(gen);
        DefaultBiomeFeatures.addDefaultOres(gen);
        DefaultBiomeFeatures.addDefaultDisks(gen);
        DefaultBiomeFeatures.addForestFlowers(gen);
        DefaultBiomeFeatures.addDefaultFlowers(gen);
        DefaultBiomeFeatures.addDefaultGrass(gen);
        DefaultBiomeFeatures.addDefaultMushrooms(gen);
        DefaultBiomeFeatures.addDefaultVegetationNearWater(gen);
        gen.feature(GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.JADE_FRUIT_TREE_PLACED_KEY);

        return new Biome.Builder()
                .precipitation(true)
                .downfall(0.72f)
                .temperature(0.75f)
                .generationSettings(gen.build())
                .spawnSettings(spawnSettings.build())
                .effects(new BiomeEffects.Builder()
                        .waterColor(0x44BFA8)
                        .grassColor(0x6BBF59)
                        .foliageColor(0x5AB352)
                        .build())
                .setEnvironmentAttribute(EnvironmentAttributes.SKY_COLOR_VISUAL, 0xFF90D0F8)
                .setEnvironmentAttribute(EnvironmentAttributes.FOG_COLOR_VISUAL, 0xFFE6F4EB)
                .setEnvironmentAttribute(EnvironmentAttributes.WATER_FOG_COLOR_VISUAL, 0xFF163D38)
                .setEnvironmentAttribute(EnvironmentAttributes.AMBIENT_PARTICLES_VISUAL, List.of(
                        new AmbientParticle(ParticleTypes.CHERRY_LEAVES, 0.006F),
                        new AmbientParticle(ParticleTypes.FIREFLY, 0.005F),
                        new AmbientParticle(new SpiritAuraParticleEffect(0xFFE680), 0.004F)
                ))
                .build();
    }

    public static void register(Registerable<Biome> context) {
        context.register(TAO_YUAN, taoyuan(context));
        context.register(AZURE_CLIFF_SWORD_GRAVE, azureCliffSwordGrave(context));
        context.register(WITHERED_VEIN_WASTES, witheredVeinWastes(context));
        context.register(QINGLIN_DROUGHT_VALLEY, qinglinDroughtValley(context));
        context.register(MISTY_BAMBOO_WOODS, mistyBambooWoods(context));
        context.register(FROST_SHA_RUINS, frostShaRuins(context));
        context.register(DANXIA_CRIMSON_PEAKS, danxiaCrimsonPeaks(context));
        context.register(YUNMENG_MIST_MARSH, yunmengMistMarsh(context));
        context.register(CANGMING_PINE_SEA, cangmingPineSea(context));
        context.register(YOUWU_MIST_CYPRESS, youwuMistCypress(context));
        context.register(YUNMENG_LOTUS_POND, yunmengLotusPond(context));
        context.register(DANXIA_HOT_SPRING_VALLEY, danxiaHotSpringValley(context));
        context.register(XUANSHUANG_ICE_PLAINS, xuanshuangIcePlains(context));
        context.register(HUNDRED_FLOWERS_VALLEY, hundredFlowersValley(context));
    }
}
