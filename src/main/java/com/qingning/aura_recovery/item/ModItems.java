package com.qingning.aura_recovery.item;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.alchemy.PillType;
import com.qingning.aura_recovery.artifact.ForgingWeaponType;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.cultivation.CultivationTechniques;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.entity.ModBoats;
import com.qingning.aura_recovery.entity.ModEntities;
import com.qingning.aura_recovery.entity.ModSigns;
import com.qingning.aura_recovery.item.custom.CrackedJadePendantItem;
import com.qingning.aura_recovery.item.custom.CultivationPillItem;
import com.qingning.aura_recovery.item.custom.FlyingSwordItem;
import com.qingning.aura_recovery.item.custom.HotSpiritBlankItem;
import com.qingning.aura_recovery.item.custom.InkEraserClothItem;
import com.qingning.aura_recovery.item.custom.RefiningHammerItem;
import com.qingning.aura_recovery.item.custom.SpiritBrushItem;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import com.qingning.aura_recovery.item.custom.SpiritStonePouchItem;
import com.qingning.aura_recovery.item.custom.SpiritWineGourdItem;
import com.qingning.aura_recovery.item.custom.TalismanItem;
import com.qingning.aura_recovery.item.custom.TechniqueJadeSlipItem;
import com.terraformersmc.terraform.boat.api.item.TerraformBoatItemHelper;
import com.terraformersmc.terraform.sign.api.block.TerraformSignBlockHelper;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroupEntries;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.*;
import net.minecraft.component.type.Consumable;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

import java.util.function.Function;

import static com.qingning.aura_recovery.entity.ModSigns.*;
import static com.qingning.aura_recovery.entity.ModSigns.spiritwoodhangingSignItem;

public class ModItems {

    /** 通用灵石（支持碎晶/灵石/棱灵石三规格 × 凡→先天五品阶 × 自由五行元素量动态调色）。 */
    public static final Item SPIRIT_STONE = registerItems("spirit_stone", s -> new SpiritStoneItem(s, null), new Item.Settings());
    public static final Item PEACH = registerItems("peach", Item::new, new Item.Settings().food(ModFoodComponents.PEACH));
    /** 素瓦坯（黏土球 + 砂土调制而成，入炉烧制即可得青灰筒瓦）。 */
    public static final Item UNFIRED_TILE_MIX = registerItems("unfired_tile_mix", Item::new, new Item.Settings());
    /** 聚气丹（主药性：聚气，服用增进修为与灵气）。 */
    public static final Item QI_GATHERING_PILL = registerPill("qi_gathering_pill", PillType.QI_GATHERING);
    /** 回春丹（主药性：疗伤，服用即刻回血、持续再生并祛毒）。 */
    public static final Item REJUVENATION_PILL = registerPill("rejuvenation_pill", PillType.REJUVENATION);
    /** 淬体丹（主药性：炼体，服用赋予吸收护盾、力量与抗性）。 */
    public static final Item BODY_TEMPERING_PILL = registerPill("body_tempering_pill", PillType.BODY_TEMPERING);
    /** 养魂丹（主药性：养魂，服用充盈灵气、清明目力与迅捷专注）。 */
    public static final Item SOUL_NOURISHING_PILL = registerPill("soul_nourishing_pill", PillType.SOUL_NOURISHING);
    /** 清心调和丹（主药性：调和，祛除杂症、阴阳双补）。 */
    public static final Item HARMONY_PILL = registerPill("harmony_pill", PillType.HARMONY);
    /** 破境丹（三味以上灵草阴阳圆满且旺火成丹，大幅推升修为与护体）。 */
    public static final Item FOUNDATION_PILL = registerPill("foundation_pill", PillType.FOUNDATION);
    /** 药渣（炼丹后的副产物）。 */
    public static final Item MEDICINAL_DREGS = registerItems("medicinal_dregs", Item::new, new Item.Settings());

    // ---- 符修四宝：黄纸符底、朱砂灵墨、灵笔、成品符箓 ----
    /** 黄纸符底（画符基础耗材）。 */
    public static final Item YELLOW_TALISMAN_PAPER = registerItems("yellow_talisman_paper", Item::new, new Item.Settings());
    /** 朱砂灵墨（画符颜料，亦可用五行灵石催发元素灵墨）。 */
    public static final Item CINNABAR_INK = registerItems("cinnabar_ink", Item::new, new Item.Settings());
    /** 灵笔（符修与阵修核心法具，右键画符、按住右键在地面连续作画）。 */
    public static final Item SPIRIT_BRUSH = registerItems("spirit_brush", SpiritBrushItem::new, new Item.Settings().maxCount(1));
    /** 净尘灵布（地面灵墨阵纹擦拭工具，按住右键拖动擦除子像素，潜行右键整格擦净）。 */
    public static final Item INK_ERASER_CLOTH = registerItems("ink_eraser_cloth", InkEraserClothItem::new, new Item.Settings().maxCount(1));
    /** 灵石袋（27 格修仙专属灵石收纳袋，潜行右键一键归袋）。 */
    public static final Item SPIRIT_STONE_POUCH = registerItems("spirit_stone_pouch", SpiritStonePouchItem::new, new Item.Settings().maxCount(1));
    /** 灵酒葫芦（可从灵酿酒坛灌装 8 口灵酒，剑修/体修/仙酿随身豪饮）。 */
    public static final Item SPIRIT_WINE_GOURD = registerItems("spirit_wine_gourd", SpiritWineGourdItem::new, new Item.Settings().maxCount(1));
    /** 裂纹古玉佩（青玄子残魂载体，防火抗岩浆，随身携带一段时间后自然触发延迟苏醒引导）。 */
    public static final Item CRACKED_JADE_PENDANT = registerItems("cracked_jade_pendant", CrackedJadePendantItem::new, new Item.Settings().maxCount(1).fireproof());
    /** 《寻仙复道》（纯粹修行、境界天劫、功法周天、剑体双道与神识识海星图典籍）。 */
    public static final Item SEEKING_IMMORTALITY_TOME = registerItems("seeking_immortality_tome",
            s -> new com.qingning.aura_recovery.item.custom.CompendiumBookItem(
                    s, com.qingning.aura_recovery.compendium.CompendiumType.SEEKING_IMMORTALITY),
            new Item.Settings().maxCount(1));
    /** 《仙工开物》（丹、符、阵、器、百工雅器与灵植仙酿专属百艺星图与多方块逐层图解典籍）。 */
    public static final Item IMMORTAL_CRAFTS_COMPENDIUM = registerItems("immortal_crafts_compendium",
            s -> new com.qingning.aura_recovery.item.custom.CompendiumBookItem(
                    s, com.qingning.aura_recovery.compendium.CompendiumType.IMMORTAL_CRAFTS),
            new Item.Settings().maxCount(1));

    // ---- 器修法具与法宝 ----
    /** 炼器灵锤（在锻灵砧上敲打赤热灵胚提纯）。 */
    public static final Item REFINING_HAMMER = registerItems("refining_hammer", RefiningHammerItem::new, new Item.Settings().maxCount(1));
    /** 赤热灵胚（熔灵炉产物，敲打 5 次后浸入淬灵池成剑）。 */
    public static final Item HOT_SPIRIT_BLANK = registerItems("hot_spirit_blank", HotSpiritBlankItem::new, new Item.Settings().maxCount(1));
    /** 本命飞剑（支持五行剑气斩、剑修剑意共鸣与锻灵砧铭刻符箓神通）。 */
    public static final Item FLYING_SWORD = registerItems("flying_sword",
            s -> new FlyingSwordItem(s, ForgingWeaponType.FLYING_SWORD),
            new Item.Settings().maxCount(1).attributeModifiers(FlyingSwordItem.buildAttributeModifiers(ForgingWeaponType.FLYING_SWORD, null)));
    /** 灵刀（横扫刀波与近战范围溅射，支持铭刻符箓）。 */
    public static final Item SPIRIT_SABER = registerItems("spirit_saber",
            s -> new FlyingSwordItem(s, ForgingWeaponType.SPIRIT_SABER),
            new Item.Settings().maxCount(1).attributeModifiers(FlyingSwordItem.buildAttributeModifiers(ForgingWeaponType.SPIRIT_SABER, null)));
    /** 灵枪（20 格贯龙穿透刺与突进破甲，支持铭刻符箓）。 */
    public static final Item SPIRIT_SPEAR = registerItems("spirit_spear",
            s -> new FlyingSwordItem(s, ForgingWeaponType.SPIRIT_SPEAR),
            new Item.Settings().maxCount(1).attributeModifiers(FlyingSwordItem.buildAttributeModifiers(ForgingWeaponType.SPIRIT_SPEAR, null)));
    /** 灵锤（震地范围冲击波与击飞迟缓，支持铭刻符箓）。 */
    public static final Item SPIRIT_HAMMER = registerItems("spirit_hammer",
            s -> new FlyingSwordItem(s, ForgingWeaponType.SPIRIT_HAMMER),
            new Item.Settings().maxCount(1).attributeModifiers(FlyingSwordItem.buildAttributeModifiers(ForgingWeaponType.SPIRIT_HAMMER, null)));
    /** 笔砚（桌面功能摆件：可与刻刀架同桌四角混搭，点击开启静案画符）。 */
    public static final Item BRUSH_INKSTONE = registerItems("brush_inkstone",
            s -> new com.qingning.aura_recovery.item.custom.TabletopOrnamentItem(
                    s, com.qingning.aura_recovery.block.custom.TabletopOrnamentType.BRUSH_INKSTONE),
            new Item.Settings());
    /** 刻刀架（桌面功能摆件：可与笔砚同桌四角混搭，点击开启一器一艺百工手作）。 */
    public static final Item CARVING_KIT = registerItems("carving_kit",
            s -> new com.qingning.aura_recovery.item.custom.TabletopOrnamentItem(
                    s, com.qingning.aura_recovery.block.custom.TabletopOrnamentType.CARVING_KIT),
            new Item.Settings());
    /** 小香炉（桌面书斋摆件：四角混搭独立朝向，右键点香袅袅凝神）。 */
    public static final Item DESK_INCENSE = registerItems("desk_incense",
            s -> new com.qingning.aura_recovery.item.custom.TabletopOrnamentItem(
                    s, com.qingning.aura_recovery.block.custom.TabletopOrnamentType.DESK_INCENSE),
            new Item.Settings());
    /** 茶盏（桌面书斋摆件：青瓷灵茶热气微袅，右键品茗清心回春）。 */
    public static final Item TEA_CUP = registerItems("tea_cup",
            s -> new com.qingning.aura_recovery.item.custom.TabletopOrnamentItem(
                    s, com.qingning.aura_recovery.block.custom.TabletopOrnamentType.TEA_CUP),
            new Item.Settings());
    /** 书卷（桌面书斋摆件：案头竹帛卷轴，右键展卷清音）。 */
    public static final Item SCROLL_STACK = registerItems("scroll_stack",
            s -> new com.qingning.aura_recovery.item.custom.TabletopOrnamentItem(
                    s, com.qingning.aura_recovery.block.custom.TabletopOrnamentType.SCROLL_STACK),
            new Item.Settings());
    /** 玉笛（3D 立体吹管雅器，支持持续呼吸长音、无遮挡底栏演奏与裂空笛芒）。 */
    public static final Item JADE_FLUTE = registerItems("jade_flute",
            s -> new com.qingning.aura_recovery.item.custom.MusicalArtifactItem(s, true),
            new Item.Settings().maxCount(1));
    /** 折扇（3D 立体御风奇宝，低头振风冲霄缓降、平推万里破妄罡风）。 */
    public static final Item SPIRIT_FAN = registerItems("spirit_fan",
            com.qingning.aura_recovery.item.custom.SpiritFanItem::new,
            new Item.Settings().maxCount(1));
    /** 成品符箓（支持元素涂鸦符与古符临摹符，右键燃符施威）。 */
    public static final Item TALISMAN = registerItems("talisman", TalismanItem::new, new Item.Settings().maxCount(16));

    // ---- 功法玉简（右键领悟功法 / 重复参悟提升熟练度；共 22 门：4 既有 + 18 新增）----
    public static final Item BASIC_BODY_TEMPERING_SLIP = registerItems("basic_body_tempering_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.BASIC_BODY_TEMPERING), new Item.Settings().maxCount(16));
    public static final Item QI_GATHERING_SLIP = registerItems("qi_gathering_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.QI_GATHERING), new Item.Settings().maxCount(16));
    public static final Item NINE_TURNS_BODY_SLIP = registerItems("nine_turns_body_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.NINE_TURNS_BODY), new Item.Settings().maxCount(16));
    public static final Item AZURE_SWORD_ART_SLIP = registerItems("azure_sword_art_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.AZURE_SWORD_ART), new Item.Settings().maxCount(16));

    // 新增 5 门正道心法玉简
    public static final Item SHANGQING_PRIMORDIAL_SLIP = registerItems("shangqing_primordial_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.SHANGQING_PRIMORDIAL), new Item.Settings().maxCount(16));
    public static final Item TAIBAI_GOLD_SWORD_SLIP = registerItems("taibai_gold_sword_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.TAIBAI_GOLD_SWORD), new Item.Settings().maxCount(16));
    public static final Item EVERGREEN_WOOD_SLIP = registerItems("evergreen_wood_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.EVERGREEN_WOOD), new Item.Settings().maxCount(16));
    public static final Item XUANMING_WAVE_SLIP = registerItems("xuanming_wave_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.XUANMING_WAVE), new Item.Settings().maxCount(16));
    public static final Item LIHUO_NINE_SUNS_SLIP = registerItems("lihuo_nine_suns_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.LIHUO_NINE_SUNS), new Item.Settings().maxCount(16));

    // 新增 5 门五大兵器兵诀玉简
    public static final Item THUNDER_SWIFT_SWORD_SLIP = registerItems("thunder_swift_sword_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.THUNDER_SWIFT_SWORD), new Item.Settings().maxCount(16));
    public static final Item RAGING_WAVE_SABER_SLIP = registerItems("raging_wave_saber_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.RAGING_WAVE_SABER), new Item.Settings().maxCount(16));
    public static final Item ROAMING_DRAGON_SPEAR_SLIP = registerItems("roaming_dragon_spear_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.ROAMING_DRAGON_SPEAR), new Item.Settings().maxCount(16));
    public static final Item MOUNTAIN_SHAKER_HAMMER_SLIP = registerItems("mountain_shaker_hammer_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.MOUNTAIN_SHAKER_HAMMER), new Item.Settings().maxCount(16));
    public static final Item EIGHT_WASTES_FIST_SLIP = registerItems("eight_wastes_fist_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.EIGHT_WASTES_FIST), new Item.Settings().maxCount(16));

    // 新增 8 门八灵根正道术法玉简
    public static final Item GOLD_MYRIAD_BLADES_SLIP = registerItems("gold_myriad_blades_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.GOLD_MYRIAD_BLADES), new Item.Settings().maxCount(16));
    public static final Item WOOD_VINE_BIND_SLIP = registerItems("wood_vine_bind_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.WOOD_VINE_BIND), new Item.Settings().maxCount(16));
    public static final Item WATER_MIRROR_SHIELD_SLIP = registerItems("water_mirror_shield_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.WATER_MIRROR_SHIELD), new Item.Settings().maxCount(16));
    public static final Item FIRE_CRIMSON_LOTUS_SLIP = registerItems("fire_crimson_lotus_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.FIRE_CRIMSON_LOTUS), new Item.Settings().maxCount(16));
    public static final Item DIRT_EARTH_RIDGE_SLIP = registerItems("dirt_earth_ridge_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.DIRT_EARTH_RIDGE), new Item.Settings().maxCount(16));
    public static final Item WIND_SOARING_GALE_SLIP = registerItems("wind_soaring_gale_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.WIND_SOARING_GALE), new Item.Settings().maxCount(16));
    public static final Item LIGHTNING_NINE_HEAVENS_SLIP = registerItems("lightning_nine_heavens_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.LIGHTNING_NINE_HEAVENS), new Item.Settings().maxCount(16));
    public static final Item ICE_FROST_CONES_SLIP = registerItems("ice_frost_cones_slip",
            s -> new TechniqueJadeSlipItem(s, CultivationTechniques.ICE_FROST_CONES), new Item.Settings().maxCount(16));

    public static final Item SPIRIT_WOOD_BOAT = TerraformBoatItemHelper.registerBoatItem(ModBoats.SPIRIT_WOOD_BOATS_ID, false, true);

    public static final Item SPIRIT_WOOD_CHEST_BOAT = TerraformBoatItemHelper.registerBoatItem(ModBoats.SPIRIT_WOOD_CHEST_BOATS_ID, true, true);

    // ---- 修仙 NPC 刷怪蛋 ----
    public static final Item WANDERING_CULTIVATOR_SPAWN_EGG = registerItems("wandering_cultivator_spawn_egg",
            SpawnEggItem::new, new Item.Settings().spawnEgg(ModEntities.WANDERING_CULTIVATOR));


//    public static final Item SPIRIT_WOOD_SIGN = Registry.register(Registries.ITEM,Identifier.of(Aura_Recovery.MOD_ID, "spirit_wood_sign"),new SignItem(spiritwoodsign, spiritwoodwallSign, new Item.Settings().maxCount(16).registryKey(RegistryKey.of(RegistryKeys.ITEM, SPIRIT_WOOD_SIGN_ID)).useBlockPrefixedTranslationKey()));
//
//    public static final Item SPIRIT_WOOD_HANGING_SIGN =  Registry.register(Registries.ITEM,Identifier.of(Aura_Recovery.MOD_ID, "spirit_wood_hanging_sign"),new HangingSignItem(spiritwoodhangingSign,spiritwoodwallHangingSign,new Item.Settings().maxCount(16).registryKey(RegistryKey.of(RegistryKeys.ITEM, SPIRIT_WOOD_HANGING_SIGN_ID)).useBlockPrefixedTranslationKey()));




    /** 寻脉罗盘：感应并定位最近的九锁封脉古洞。 */
    public static final Item VEIN_COMPASS = registerItems("vein_compass",
            com.qingning.aura_recovery.item.custom.VeinCompassItem::new,
            new Item.Settings().maxCount(1));

    /** 青崖残剑令：击败守脉剑傀 · 陆青崖掉落的剑意传承遗物。 */
    public static final Item AZURE_CLIFF_SWORD_TOKEN = registerItems("azure_cliff_sword_token",
            com.qingning.aura_recovery.item.custom.AzureCliffSwordTokenItem::new,
            new Item.Settings().maxCount(16));

    // ---- 九州地域风物特产（遵循古风自然命名） ----
    /** 赤枫脂：青崖红枫低层泌脂树洞渗出，剪刀剪取。 */
    public static final Item CRIMSON_MAPLE_RESIN = registerItem("crimson_maple_resin");
    /** 玄冰晶屑：玄霜巨型冰锥内核「万年冰髓」经普通镐开采所得寒晶碎屑。 */
    public static final Item FROST_CRYSTAL_DUST = registerItem("frost_crystal_dust");
    /** 苍冥玄铁砂：以沧溟海玄石与铁矿粗胚研炼而成的沉重锻造砂。 */
    public static final Item CANGMING_IRON_SAND = registerItem("cangming_iron_sand");
    /** 雷击木芯：沧溟天雷劈木所化雷击古木的内芯，隐含破邪雷韵。 */
    public static final Item LIGHTNING_WOOD_CORE = registerItem("lightning_wood_core");
    /** 墨竹沥：幽篁玉节竹截断后在露天雨天蓄积而成的清冽竹液。 */
    public static final Item INK_BAMBOO_SAP = registerItem("ink_bamboo_sap");
    /** 夜荷露：云梦夜光莲入夜绽放时凝结的清辉莲露。 */
    public static final Item NIGHT_LOTUS_DEW = registerItem("night_lotus_dew");
    /** 天然朱砂晶：丹霞赤岩矿脉中开采的赤红朱砂原晶。 */
    public static final Item NATURAL_CINNABAR = registerItem("natural_cinnabar");
    /** 沉沙金屑：枯脉荒原可疑沙堆中用刷子淘洗出的上古金屑。 */
    public static final Item SUNKEN_GOLD_DUST = registerItem("sunken_gold_dust");
    /** 幽灯孢子：幽雾古柏林发光幽灯菇散落的淡青微光孢子。 */
    public static final Item GHOST_LAMP_SPORE = registerItem("ghost_lamp_spore");
    /** 百花蜜：百花谷繁花蜂酿，可食用亦可作强效花肥催熟作物与树苗。 */
    public static final Item HUNDRED_FLOWER_HONEY = registerItems("hundred_flower_honey",
            com.qingning.aura_recovery.item.custom.HundredFlowerHoneyItem::new,
            new Item.Settings().maxCount(16)
                    .food(new FoodComponent.Builder().nutrition(5).saturationModifier(0.6F).alwaysEdible().build()));
    /** 翠鳞鲜果：百花谷果树挂果采摘的清甜脆果。 */
    public static final Item JADE_SCALE_FRUIT = registerItems("jade_scale_fruit",
            Item::new,
            new Item.Settings().maxCount(64)
                    .food(new FoodComponent.Builder().nutrition(4).saturationModifier(0.5F).build()));

    // ---- 宋代雅玩 · 合香与打香篆 ----
    /** 熏柏木：九州古柏原木经慢火熏焙所得沉香木料。 */
    public static final Item SMOKED_CYPRESS_WOOD = registerItem("smoked_cypress_wood");
    /** 熏枫脂：赤枫脂经微火焙炼而成的琥珀暖香脂。 */
    public static final Item SMOKED_MAPLE_RESIN = registerItem("smoked_maple_resin");
    /** 古柏沉香粉：沉稳木质清香，助静心纳气。 */
    public static final Item CYPRESS_INCENSE_POWDER = registerItem("cypress_incense_powder");
    /** 赤枫暖香粉：温煦木脂暖香，舒缓回血。 */
    public static final Item MAPLE_INCENSE_POWDER = registerItem("maple_incense_powder");
    /** 荷露清香粉：清雅莲露幽香，神清气爽。 */
    public static final Item LOTUS_INCENSE_POWDER = registerItem("lotus_incense_powder");
    /** 幽灯安魂粉：空灵微光安神香，夜视安魂。 */
    public static final Item GHOST_INCENSE_POWDER = registerItem("ghost_incense_powder");
    /** 香篆压印模：黄铜精铸，右键开启宋代打香篆小游戏。 */
    public static final Item INCENSE_SEAL_MOLD = registerItems("incense_seal_mold",
            com.qingning.aura_recovery.incense.IncenseSealMoldItem::new,
            new Item.Settings().maxCount(1));
    /** 成品篆香：携纹样、香型与品相，放入青铜香炉点燃慢燃。 */
    public static final Item SEAL_INCENSE = registerItems("seal_incense",
            com.qingning.aura_recovery.incense.SealIncenseItem::new,
            new Item.Settings().maxCount(16));

    // ---- 宋式古窑素胚与建盏 ----
    /** 素胚建盏：以黏土配苍冥玄铁砂手拉成型，入宋式瓷窑可窑变出乌金/兔毫/曜变建盏。 */
    public static final Item UNFIRED_JIANZHAN = registerItem("unfired_jianzhan");
    /** 乌金建盏：低温基础黑釉宋代建盏，古朴厚重。 */
    public static final Item JIANZHAN_BLACK = registerItems("jianzhan_black", Item::new, new Item.Settings().maxCount(16));
    /** 兔毫建盏：中温配苍冥玄铁砂窑变出银丝兔毫纹，点茶雪沫挂壁久不散。 */
    public static final Item JIANZHAN_HARE_FUR = registerItems("jianzhan_hare_fur", Item::new, new Item.Settings().maxCount(16));
    /** 曜变金毫盏：高温配沉沙金屑烧成曜变星斑金毫，宋代建窑至珍。 */
    public static final Item JIANZHAN_YOBEN = registerItems("jianzhan_yoben", Item::new, new Item.Settings().maxCount(16));
    /** 素胚篆炉：黏土配铜锭塑形，入古窑中温烧制成宣德篆香炉。 */
    public static final Item UNFIRED_SEAL_BURNER = registerItem("unfired_seal_burner");

    // ---- 点茶 · 茶百戏与花瓶素胚 ----
    /** 青竹茶筅：玉节竹精削而成，右键开启点茶与自由手绘茶百戏茶案。 */
    public static final Item BAMBOO_TEA_WHISK = registerItems("bamboo_tea_whisk",
            com.qingning.aura_recovery.tea.BambooTeaWhiskItem::new,
            new Item.Settings().maxCount(1));
    /** 墨竹清露茶末：墨竹沥配玉节竹嫩叶研细而成，点饮最善涤荡药力淤积。 */
    public static final Item BAMBOO_TEA_POWDER = registerItem("bamboo_tea_powder");
    /** 夜荷雪沫茶末：夜荷露配清心兰研细而成，点饮清神夜明回气。 */
    public static final Item LOTUS_TEA_POWDER = registerItem("lotus_tea_powder");
    /** 百花蜜香茶末：百花蜜配翠鳞鲜果焙研而成，甘甜回血护脉。 */
    public static final Item HONEY_TEA_POWDER = registerItem("honey_tea_powder");
    /** 玄冰冷萃茶末：玄冰晶屑配翠鳞鲜果冷研而成，醒神轻身抗火。 */
    public static final Item FROST_TEA_POWDER = registerItem("frost_tea_powder");
    /** 成品点茶盏：携建盏釉色、茶末品种与自由手绘茶百戏，可品茗亦可潜行置于案头展示。 */
    public static final Item WHISKED_TEA_BOWL = registerItems("whisked_tea_bowl",
            com.qingning.aura_recovery.tea.WhiskedTeaBowlItem::new,
            new Item.Settings().maxCount(1));
    /** 素胚花瓶：黏土塑形而成，入古窑中温烧成青瓷胆瓶，配沉沙金屑高温窑变金缮梅瓶。 */
    public static final Item UNFIRED_VASE = registerItem("unfired_vase");

    // ---- 九州山野生灵掉落物、实用造物与生成蛋 ----
    /** 鹤羽：白鹤自然褪落或喂鱼起舞所赠，可在刻刀架作折扇扇面材质，制成白鹤羽差分折扇。 */
    public static final Item CRANE_FEATHER = registerItem("crane_feather");
    /** 梅花鹿角：以刷子轻刷成年公鹿无伤收集，可配制鹿茸养元膏。 */
    public static final Item DEER_ANTLER = registerItem("deer_antler");
    /** 生鹿肉：梅花鹿掉落的鲜嫩山野肉材。 */
    public static final Item RAW_VENISON = registerItems("raw_venison", Item::new,
            new Item.Settings().food(new FoodComponent.Builder().nutrition(3).saturationModifier(0.3F).build()));
    /** 烤鹿肉：炙烤后的高饱食山珍。 */
    public static final Item COOKED_VENISON = registerItems("cooked_venison", Item::new,
            new Item.Settings().food(new FoodComponent.Builder().nutrition(8).saturationModifier(0.85F).build()));
    /** 鹿茸养元膏：梅花鹿角与山蜜调和而成，服用恢复生命并赋予生命恢复与护盾吸收。 */
    public static final Item DEER_ANTLER_SALVE = registerItems("deer_antler_salve",
            com.qingning.aura_recovery.fauna.item.DeerAntlerSalveItem::new,
            new Item.Settings().maxCount(16));
    /** 山狐软绒：轻刷或喂桃予狐狸所得，可在锻造台为任意盔甲加衬，赋予防冻伤、细雪不陷与踏雪疾步。 */
    public static final Item FOX_PELT_TUFT = registerItem("fox_pelt_tuft");
    /** 锦鲤水桶：捞取并完整保留花色的锦鲤，可放归庭院鱼池观鱼怡情。 */
    public static final Item KOI_BUCKET = registerItems("koi_bucket",
            s -> new EntityBucketItem(ModEntities.KOI_FISH, net.minecraft.fluid.Fluids.WATER,
                    net.minecraft.sound.SoundEvents.ITEM_BUCKET_EMPTY_FISH, s),
            new Item.Settings().maxCount(1));
    /** 岩蜥蜕鳞：岩蜥晒石自然蜕下或断尾逃生遗留的耐火鳞片。 */
    public static final Item ROCK_LIZARD_SCALE = registerItems("rock_lizard_scale", Item::new,
            new Item.Settings().fireproof());
    /** 蜥鳞耐火护符：右键防火 20 秒，随身携带遇火自动扑灭明火。 */
    public static final Item FIRE_SCALE_CHARM = registerItems("fire_scale_charm",
            com.qingning.aura_recovery.fauna.item.FireScaleCharmItem::new,
            new Item.Settings().maxCount(1).maxDamage(64).fireproof());

    public static final Item WHITE_CRANE_SPAWN_EGG = registerItems("white_crane_spawn_egg",
            SpawnEggItem::new, new Item.Settings().spawnEgg(ModEntities.WHITE_CRANE));
    public static final Item SIKA_DEER_SPAWN_EGG = registerItems("sika_deer_spawn_egg",
            SpawnEggItem::new, new Item.Settings().spawnEgg(ModEntities.SIKA_DEER));
    public static final Item KOI_FISH_SPAWN_EGG = registerItems("koi_fish_spawn_egg",
            SpawnEggItem::new, new Item.Settings().spawnEgg(ModEntities.KOI_FISH));
    public static final Item ROCK_LIZARD_SPAWN_EGG = registerItems("rock_lizard_spawn_egg",
            SpawnEggItem::new, new Item.Settings().spawnEgg(ModEntities.ROCK_LIZARD));
    public static final Item ARTISAN_NPC_SPAWN_EGG = registerItems("artisan_npc_spawn_egg",
            SpawnEggItem::new, new Item.Settings().spawnEgg(ModEntities.ARTISAN_NPC));

    private static Item registerPill(String name, PillType type) {
        return registerItems(name, s -> new CultivationPillItem(s, type),
                new Item.Settings().maxCount(16)
                        .food(new FoodComponent.Builder().nutrition(2).saturationModifier(0.4F).alwaysEdible().build()));
    }

    public static Item registerItems(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {

        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Identifier.of("aura_recovery", name));

        Item item = (Item)factory.apply(settings.registryKey(key));


        return Registry.register(Registries.ITEM, key,item);
    }

    public static Item registerItem(String name) {

        return registerItems(name, Item::new, new Item.Settings());
    }

    public static void initialize() {
        // 所有模组方块与物品现已统一分类归入 ModItemGroups 专属物品栏标签页
        Aura_Recovery.LOGGER.info("Registering Mod Items");
    }


}
