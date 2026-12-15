package com.qingning.aura_recovery.entity;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.entity.custom.MeditationSeatEntity;
import com.qingning.aura_recovery.entity.custom.WanderingCultivatorEntity;
import com.qingning.aura_recovery.fauna.KoiFishEntity;
import com.qingning.aura_recovery.fauna.RockLizardEntity;
import com.qingning.aura_recovery.fauna.SikaDeerEntity;
import com.qingning.aura_recovery.fauna.WhiteCraneEntity;
import com.qingning.aura_recovery.npc.ArtisanNpcEntity;
import com.qingning.aura_recovery.world.biome.ModBiomes;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.mob.WaterCreatureEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.BiomeKeys;

/**
 * 模组生物/修仙 NPC 实体注册中心。
 */
public final class ModEntities {

    private ModEntities() {
    }

    public static final RegistryKey<EntityType<?>> WANDERING_CULTIVATOR_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "wandering_cultivator"));

    public static final EntityType<WanderingCultivatorEntity> WANDERING_CULTIVATOR = Registry.register(
            Registries.ENTITY_TYPE,
            WANDERING_CULTIVATOR_KEY,
            EntityType.Builder.create(WanderingCultivatorEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.6F, 1.8F)
                    .eyeHeight(1.62F)
                    .maxTrackingRange(10)
                    .build(WANDERING_CULTIVATOR_KEY));

    public static final RegistryKey<EntityType<?>> MEDITATION_SEAT_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "meditation_seat"));

    public static final EntityType<MeditationSeatEntity> MEDITATION_SEAT = Registry.register(
            Registries.ENTITY_TYPE,
            MEDITATION_SEAT_KEY,
            EntityType.Builder.create(MeditationSeatEntity::new, SpawnGroup.MISC)
                    .dimensions(0.01F, 0.01F)
                    .maxTrackingRange(4)
                    .trackingTickInterval(10)
                    .disableSummon()
                    .build(MEDITATION_SEAT_KEY));

    public static final RegistryKey<EntityType<?>> SLASH_ARC_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "slash_arc"));

    public static final EntityType<com.qingning.aura_recovery.entity.custom.SlashArcEntity> SLASH_ARC = Registry.register(
            Registries.ENTITY_TYPE,
            SLASH_ARC_KEY,
            EntityType.Builder.create(com.qingning.aura_recovery.entity.custom.SlashArcEntity::new, SpawnGroup.MISC)
                    .dimensions(0.5F, 0.5F)
                    .maxTrackingRange(8)
                    .trackingTickInterval(1)
                    .disableSummon()
                    .build(SLASH_ARC_KEY));

    public static final RegistryKey<EntityType<?>> SWORD_VEIN_GUARDIAN_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "sword_vein_guardian"));

    public static final EntityType<com.qingning.aura_recovery.entity.custom.SwordVeinGuardianEntity> SWORD_VEIN_GUARDIAN = Registry.register(
            Registries.ENTITY_TYPE,
            SWORD_VEIN_GUARDIAN_KEY,
            EntityType.Builder.create(com.qingning.aura_recovery.entity.custom.SwordVeinGuardianEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.65F, 1.95F)
                    .eyeHeight(1.75F)
                    .maxTrackingRange(12)
                    .build(SWORD_VEIN_GUARDIAN_KEY));

    // ---- 九州常规山野生灵（4 种自研 + 原版狐狸接入九州群系，走内置 Bedrock `.geo.json` 管线） ----
    public static final RegistryKey<EntityType<?>> WHITE_CRANE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE, Identifier.of(Aura_Recovery.MOD_ID, "white_crane"));
    public static final EntityType<WhiteCraneEntity> WHITE_CRANE = Registry.register(
            Registries.ENTITY_TYPE, WHITE_CRANE_KEY,
            EntityType.Builder.create(WhiteCraneEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.65F, 1.45F)
                    .eyeHeight(1.28F)
                    .maxTrackingRange(10)
                    .build(WHITE_CRANE_KEY));

    public static final RegistryKey<EntityType<?>> SIKA_DEER_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE, Identifier.of(Aura_Recovery.MOD_ID, "sika_deer"));
    public static final EntityType<SikaDeerEntity> SIKA_DEER = Registry.register(
            Registries.ENTITY_TYPE, SIKA_DEER_KEY,
            EntityType.Builder.create(SikaDeerEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.9F, 1.45F)
                    .eyeHeight(1.26F)
                    .maxTrackingRange(10)
                    .build(SIKA_DEER_KEY));

    public static final RegistryKey<EntityType<?>> KOI_FISH_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE, Identifier.of(Aura_Recovery.MOD_ID, "koi_fish"));
    public static final EntityType<KoiFishEntity> KOI_FISH = Registry.register(
            Registries.ENTITY_TYPE, KOI_FISH_KEY,
            EntityType.Builder.create(KoiFishEntity::new, SpawnGroup.WATER_AMBIENT)
                    .dimensions(0.55F, 0.35F)
                    .maxTrackingRange(6)
                    .build(KOI_FISH_KEY));

    public static final RegistryKey<EntityType<?>> ROCK_LIZARD_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE, Identifier.of(Aura_Recovery.MOD_ID, "rock_lizard"));
    public static final EntityType<RockLizardEntity> ROCK_LIZARD = Registry.register(
            Registries.ENTITY_TYPE, ROCK_LIZARD_KEY,
            EntityType.Builder.create(RockLizardEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.65F, 0.36F)
                    .eyeHeight(0.24F)
                    .makeFireImmune()
                    .maxTrackingRange(8)
                    .build(ROCK_LIZARD_KEY));

    // ---- 九州六大特殊常驻匠人 NPC（YSM 规范 `.geo.json` 骨骼管线） ----
    public static final RegistryKey<EntityType<?>> ARTISAN_NPC_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE, Identifier.of(Aura_Recovery.MOD_ID, "artisan_npc"));
    public static final EntityType<ArtisanNpcEntity> ARTISAN_NPC = Registry.register(
            Registries.ENTITY_TYPE, ARTISAN_NPC_KEY,
            EntityType.Builder.create(ArtisanNpcEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.6F, 1.85F)
                    .eyeHeight(1.64F)
                    .maxTrackingRange(10)
                    .build(ARTISAN_NPC_KEY));

    public static void register() {
        FabricDefaultAttributeRegistry.register(WANDERING_CULTIVATOR, WanderingCultivatorEntity.createCultivatorAttributes());
        FabricDefaultAttributeRegistry.register(SWORD_VEIN_GUARDIAN,
                com.qingning.aura_recovery.entity.custom.SwordVeinGuardianEntity.createGuardianAttributes());
        FabricDefaultAttributeRegistry.register(WHITE_CRANE, WhiteCraneEntity.createCraneAttributes());
        FabricDefaultAttributeRegistry.register(SIKA_DEER, SikaDeerEntity.createDeerAttributes());
        FabricDefaultAttributeRegistry.register(KOI_FISH, KoiFishEntity.createKoiAttributes());
        FabricDefaultAttributeRegistry.register(ROCK_LIZARD, RockLizardEntity.createLizardAttributes());
        FabricDefaultAttributeRegistry.register(ARTISAN_NPC, ArtisanNpcEntity.createArtisanAttributes());

        // 自然刷怪地形校验
        SpawnRestriction.register(WHITE_CRANE, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, AnimalEntity::isValidNaturalSpawn);
        SpawnRestriction.register(SIKA_DEER, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, AnimalEntity::isValidNaturalSpawn);
        SpawnRestriction.register(KOI_FISH, SpawnLocationTypes.IN_WATER, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, WaterCreatureEntity::canSpawn);
        SpawnRestriction.register(ROCK_LIZARD, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                (type, world, reason, pos, random) -> world.getBaseLightLevel(pos, 0) > 6);

        // 在桃花源、平原、森林与山地草甸稀有生成云游修士，方便探索时偶遇
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(
                        ModBiomes.TAO_YUAN,
                        BiomeKeys.PLAINS,
                        BiomeKeys.FOREST,
                        BiomeKeys.BIRCH_FOREST,
                        BiomeKeys.MEADOW),
                SpawnGroup.CREATURE,
                WANDERING_CULTIVATOR,
                3, 1, 1);

        // 九州常规山野生灵分布（紧扣对应群系风貌）
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(ModBiomes.YUNMENG_MIST_MARSH, ModBiomes.TAO_YUAN, ModBiomes.MISTY_BAMBOO_WOODS),
                SpawnGroup.CREATURE, WHITE_CRANE, 10, 1, 3);
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(ModBiomes.TAO_YUAN, ModBiomes.MISTY_BAMBOO_WOODS, ModBiomes.CANGMING_PINE_SEA, ModBiomes.YOUWU_MIST_CYPRESS),
                SpawnGroup.CREATURE, SIKA_DEER, 12, 2, 4);
        // 融合原版狐狸至九州山地/雪原群系（寒地自动为雪狐，暖地为赤狐，且可轻刷/喂桃得山狐软绒）
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(ModBiomes.DANXIA_CRIMSON_PEAKS, ModBiomes.FROST_SHA_RUINS, ModBiomes.CANGMING_PINE_SEA, ModBiomes.YOUWU_MIST_CYPRESS),
                SpawnGroup.CREATURE, EntityType.FOX, 9, 1, 3);
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(ModBiomes.TAO_YUAN, ModBiomes.YUNMENG_MIST_MARSH, ModBiomes.MISTY_BAMBOO_WOODS),
                SpawnGroup.WATER_AMBIENT, KOI_FISH, 14, 3, 6);
        BiomeModifications.addSpawn(
                BiomeSelectors.includeByKey(ModBiomes.QINGLIN_DROUGHT_VALLEY, ModBiomes.WITHERED_VEIN_WASTES, ModBiomes.DANXIA_CRIMSON_PEAKS),
                SpawnGroup.CREATURE, ROCK_LIZARD, 12, 1, 3);

        Aura_Recovery.LOGGER.info("Registering Aura_Recovery Entities");
    }
}
