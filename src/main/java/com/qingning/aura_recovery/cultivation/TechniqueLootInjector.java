package com.qingning.aura_recovery.cultivation;

import com.qingning.aura_recovery.item.ModItems;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.item.Item;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.LootTables;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.registry.RegistryKey;
import net.minecraft.loot.LootTable;

import java.util.Set;

/**
 * 使用 Fabric {@link LootTableEvents#MODIFY} 将正道心法、兵诀与八系术法玉简按合理权重注入原版与九州遗迹战利品箱。
 */
public final class TechniqueLootInjector {

    private static final Set<RegistryKey<LootTable>> COMMON_RUINS = Set.of(
            LootTables.SIMPLE_DUNGEON_CHEST,
            LootTables.ABANDONED_MINESHAFT_CHEST,
            LootTables.DESERT_PYRAMID_CHEST,
            LootTables.JUNGLE_TEMPLE_CHEST,
            LootTables.SHIPWRECK_TREASURE_CHEST,
            LootTables.STRONGHOLD_LIBRARY_CHEST
    );

    private static final Set<RegistryKey<LootTable>> HIGH_TIER_RUINS = Set.of(
            LootTables.WOODLAND_MANSION_CHEST,
            LootTables.ANCIENT_CITY_CHEST,
            LootTables.END_CITY_TREASURE_CHEST
    );

    private static final Item[] QI_REFINING_SLIPS = {
            ModItems.SHANGQING_PRIMORDIAL_SLIP,
            ModItems.TAIBAI_GOLD_SWORD_SLIP,
            ModItems.EVERGREEN_WOOD_SLIP,
            ModItems.RAGING_WAVE_SABER_SLIP,
            ModItems.ROAMING_DRAGON_SPEAR_SLIP,
            ModItems.EIGHT_WASTES_FIST_SLIP,
            ModItems.GOLD_MYRIAD_BLADES_SLIP,
            ModItems.WOOD_VINE_BIND_SLIP,
            ModItems.WATER_MIRROR_SHIELD_SLIP,
            ModItems.FIRE_CRIMSON_LOTUS_SLIP,
            ModItems.DIRT_EARTH_RIDGE_SLIP,
            ModItems.WIND_SOARING_GALE_SLIP
    };

    private static final Item[] FOUNDATION_SLIPS = {
            ModItems.XUANMING_WAVE_SLIP,
            ModItems.LIHUO_NINE_SUNS_SLIP,
            ModItems.THUNDER_SWIFT_SWORD_SLIP,
            ModItems.MOUNTAIN_SHAKER_HAMMER_SLIP,
            ModItems.LIGHTNING_NINE_HEAVENS_SLIP,
            ModItems.ICE_FROST_CONES_SLIP
    };

    private TechniqueLootInjector() {
    }

    public static void register() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            String path = key.getValue().getPath();
            boolean isModRuin = "aura_recovery".equals(key.getValue().getNamespace()) && path.contains("chest");

            if (COMMON_RUINS.contains(key) || isModRuin) {
                LootPool.Builder pool = LootPool.builder()
                        .rolls(ConstantLootNumberProvider.create(1))
                        .conditionally(RandomChanceLootCondition.builder(isModRuin ? 0.42F : 0.28F));
                for (Item slip : QI_REFINING_SLIPS) {
                    pool.with(ItemEntry.builder(slip).weight(3));
                }
                for (Item slip : FOUNDATION_SLIPS) {
                    pool.with(ItemEntry.builder(slip).weight(1));
                }
                tableBuilder.pool(pool);
            } else if (HIGH_TIER_RUINS.contains(key)) {
                LootPool.Builder pool = LootPool.builder()
                        .rolls(ConstantLootNumberProvider.create(1))
                        .conditionally(RandomChanceLootCondition.builder(0.45F));
                for (Item slip : FOUNDATION_SLIPS) {
                    pool.with(ItemEntry.builder(slip).weight(4));
                }
                for (Item slip : QI_REFINING_SLIPS) {
                    pool.with(ItemEntry.builder(slip).weight(2));
                }
                tableBuilder.pool(pool);
            }
        });
    }
}
