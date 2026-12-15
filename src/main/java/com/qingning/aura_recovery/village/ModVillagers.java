package com.qingning.aura_recovery.village;

import com.google.common.collect.ImmutableSet;
import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.cultivation.SpiritStoneData;
import com.qingning.aura_recovery.cultivation.SpiritStoneSize;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.fabricmc.fabric.api.object.builder.v1.world.poi.PointOfInterestHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradedItem;
import net.minecraft.village.VillagerProfession;
import net.minecraft.world.poi.PointOfInterestType;

import java.util.Optional;

/**
 * 村庄新职业「考古学家（Archaeologist）」：
 * 以「古籍案（Ancient Desk）」为工作站点，收购纸张、凝灰岩/方解石与粗灵石，
 * 并向玩家售卖他们自己看不懂的“上古功法玉简”与灵石藏品。
 */
public final class ModVillagers {

    private ModVillagers() {
    }

    public static final Identifier ARCHAEOLOGIST_POI_ID = Identifier.of(Aura_Recovery.MOD_ID, "archaeologist_poi");
    public static final RegistryKey<PointOfInterestType> ARCHAEOLOGIST_POI_KEY =
            RegistryKey.of(RegistryKeys.POINT_OF_INTEREST_TYPE, ARCHAEOLOGIST_POI_ID);

    public static final Identifier ARCHAEOLOGIST_ID = Identifier.of(Aura_Recovery.MOD_ID, "archaeologist");
    public static final RegistryKey<VillagerProfession> ARCHAEOLOGIST_KEY =
            RegistryKey.of(RegistryKeys.VILLAGER_PROFESSION, ARCHAEOLOGIST_ID);

    public static void register() {
        PointOfInterestHelper.register(ARCHAEOLOGIST_POI_ID, 1, 1, ModBlocks.ANCIENT_DESK);

        Registry.register(
                Registries.VILLAGER_PROFESSION,
                ARCHAEOLOGIST_KEY,
                new VillagerProfession(
                        Text.translatable("entity.minecraft.villager.aura_recovery.archaeologist"),
                        entry -> entry.matchesKey(ARCHAEOLOGIST_POI_KEY),
                        entry -> entry.matchesKey(ARCHAEOLOGIST_POI_KEY),
                        ImmutableSet.of(),
                        ImmutableSet.of(),
                        SoundEvents.ENTITY_VILLAGER_WORK_LIBRARIAN
                )
        );

        registerTrades();
    }

    private static void registerTrades() {
        // 1 级（学徒）：收购常见古物材料 + 售卖基础炼体术玉简
        TradeOfferHelper.registerVillagerOffers(ARCHAEOLOGIST_KEY, 1, factories -> {
            factories.add((world, entity, random) -> new TradeOffer(
                    new TradedItem(Items.PAPER, 10),
                    new ItemStack(Items.EMERALD, 1),
                    12, 2, 0.05F));
            factories.add((world, entity, random) -> new TradeOffer(
                    new TradedItem(Items.CALCITE, 8),
                    new ItemStack(Items.EMERALD, 1),
                    12, 2, 0.05F));
            factories.add((world, entity, random) -> new TradeOffer(
                    new TradedItem(Items.EMERALD, 12),
                    Optional.of(new TradedItem(Items.PAPER, 2)),
                    new ItemStack(ModItems.BASIC_BODY_TEMPERING_SLIP, 1),
                    6, 5, 0.05F));
        });

        // 2 级（熟练）：收购灵石与灵草 + 售卖上清聚气诀玉简
        TradeOfferHelper.registerVillagerOffers(ARCHAEOLOGIST_KEY, 2, factories -> {
            factories.add((world, entity, random) -> new TradeOffer(
                    new TradedItem(ModItems.SPIRIT_STONE, 3),
                    new ItemStack(Items.EMERALD, 2),
                    10, 5, 0.05F));
            factories.add((world, entity, random) -> new TradeOffer(
                    new TradedItem(ModBlocks.SPIRIT_GATHERING_GRASS, 4),
                    new ItemStack(Items.EMERALD, 2),
                    10, 5, 0.05F));
            factories.add((world, entity, random) -> new TradeOffer(
                    new TradedItem(Items.EMERALD, 18),
                    Optional.of(new TradedItem(Items.BOOK, 1)),
                    new ItemStack(ModItems.QI_GATHERING_SLIP, 1),
                    6, 10, 0.05F));
            factories.add((world, entity, random) -> new TradeOffer(
                    new TradedItem(Items.EMERALD, 14),
                    Optional.of(new TradedItem(Items.AMETHYST_SHARD, 2)),
                    new ItemStack(ModBlocks.MEDITATION_CUSHION, 1),
                    3, 12, 0.05F));
            factories.add((world, entity, random) -> new TradeOffer(
                    new TradedItem(Items.EMERALD, 20),
                    Optional.of(new TradedItem(Items.BOOK, 1)),
                    new ItemStack(ModItems.EVERGREEN_WOOD_SLIP, 1),
                    4, 12, 0.05F));
            factories.add((world, entity, random) -> new TradeOffer(
                    new TradedItem(Items.EMERALD, 20),
                    Optional.of(new TradedItem(Items.BOOK, 1)),
                    new ItemStack(ModItems.EIGHT_WASTES_FIST_SLIP, 1),
                    4, 12, 0.05F));
        });

        // 3 级（老手）：售卖灵品金系灵石 + 九转玄功 / 五行基础术法玉简
        TradeOfferHelper.registerVillagerOffers(ARCHAEOLOGIST_KEY, 3, factories -> {
            factories.add((world, entity, random) -> new TradeOffer(
                    new TradedItem(Items.EMERALD, 8),
                    SpiritStoneItem.createStack(
                            SpiritStoneData.singleElement(SpiritStoneSize.STANDARD, PillGrade.SPIRIT, SpiritElement.GOLD, 100), 2),
                    8, 10, 0.05F));
            factories.add((world, entity, random) -> new TradeOffer(
                    new TradedItem(Items.EMERALD, 26),
                    Optional.of(new TradedItem(Items.BOOK, 1)),
                    new ItemStack(ModItems.NINE_TURNS_BODY_SLIP, 1),
                    4, 15, 0.05F));
            factories.add((world, entity, random) -> new TradeOffer(
                    new TradedItem(Items.EMERALD, 24),
                    Optional.of(new TradedItem(Items.BOOK, 1)),
                    new ItemStack(ModItems.GOLD_MYRIAD_BLADES_SLIP, 1),
                    4, 15, 0.05F));
            factories.add((world, entity, random) -> new TradeOffer(
                    new TradedItem(Items.EMERALD, 24),
                    Optional.of(new TradedItem(Items.BOOK, 1)),
                    new ItemStack(ModItems.WATER_MIRROR_SHIELD_SLIP, 1),
                    4, 15, 0.05F));
            factories.add((world, entity, random) -> new TradeOffer(
                    new TradedItem(Items.EMERALD, 24),
                    Optional.of(new TradedItem(Items.BOOK, 1)),
                    new ItemStack(ModItems.FIRE_CRIMSON_LOTUS_SLIP, 1),
                    4, 15, 0.05F));
        });

        // 4 级（专家）：售卖灵品火系灵石 + 青莲剑诀玉简
        TradeOfferHelper.registerVillagerOffers(ARCHAEOLOGIST_KEY, 4, factories -> {
            factories.add((world, entity, random) -> new TradeOffer(
                    new TradedItem(Items.EMERALD, 8),
                    SpiritStoneItem.createStack(
                            SpiritStoneData.singleElement(SpiritStoneSize.STANDARD, PillGrade.SPIRIT, SpiritElement.FIRE, 100), 2),
                    8, 12, 0.05F));
            factories.add((world, entity, random) -> new TradeOffer(
                    new TradedItem(Items.EMERALD, 30),
                    Optional.of(new TradedItem(Items.DIAMOND, 1)),
                    new ItemStack(ModItems.AZURE_SWORD_ART_SLIP, 1),
                    4, 20, 0.05F));
        });

        // 5 级（大师）：售卖稀有外露灵石晶体簇与高阶玉简
        TradeOfferHelper.registerVillagerOffers(ARCHAEOLOGIST_KEY, 5, factories -> {
            factories.add((world, entity, random) -> new TradeOffer(
                    new TradedItem(Items.EMERALD, 16),
                    Optional.of(new TradedItem(ModItems.SPIRIT_STONE, 2)),
                    new ItemStack(ModBlocks.SPIRIT_CRYSTAL_CLUSTER, 1),
                    4, 25, 0.05F));
            factories.add((world, entity, random) -> new TradeOffer(
                    new TradedItem(Items.EMERALD, 24),
                    Optional.of(new TradedItem(ModItems.SPIRIT_STONE, 2)),
                    new ItemStack(ModItems.AZURE_SWORD_ART_SLIP, 1),
                    3, 30, 0.05F));
        });
    }
}
