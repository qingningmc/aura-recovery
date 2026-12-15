package com.qingning.aura_recovery.datagen;

import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.item.ModItems;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.registry.RegistryWrapper;

import java.util.concurrent.CompletableFuture;

/**
 * 简体中文语言文件的数据生成（生成到 assets/aura_recovery/lang/zh_cn.json）。
 *
 * <p>与 {@link AuraRecoveryENUSLanProvider} 成对：英文/中文都由 datagen 产出，
 * 这样新增方块/物品时只要记得两边都加，就不容易出现"只有一种语言有键"的情况。
 * 注意：语言 provider 是<b>整体覆盖</b>写出文件的，所以这里必须包含全部中文键；
 * 之前手写的 src/main/resources/.../lang/zh_cn.json 已删除，避免同一路径两份文件。
 */
public class AuraRecoveryZHCNLanProvider extends FabricLanguageProvider {

    public AuraRecoveryZHCNLanProvider(FabricDataOutput dataOutput, CompletableFuture<RegistryWrapper.WrapperLookup> registryLookup) {
        super(dataOutput, "zh_cn", registryLookup);
    }

    @Override
    public void generateTranslations(RegistryWrapper.WrapperLookup wrapperLookup, TranslationBuilder translationBuilder) {
        // ---- 属性：境界 ----
        translationBuilder.add("attribute.name.aura_recovery.realm", "境界");

        // ---- 修仙体系：境界 ----
        translationBuilder.add("realm.aura_recovery.body_refining", "炼体");
        translationBuilder.add("realm.aura_recovery.qi_refining", "炼气");
        translationBuilder.add( "realm.aura_recovery.foundation_establishment", "筑基");
        translationBuilder.add("realm.aura_recovery.golden_core", "金丹");
        translationBuilder.add("realm.aura_recovery.nascent_soul", "元婴");
        translationBuilder.add("realm.aura_recovery.spirit_separation", "分神");
        translationBuilder.add("realm.aura_recovery.spirit_transformation", "化神");
        translationBuilder.add("realm.aura_recovery.integration", "合体");
        translationBuilder.add("realm.aura_recovery.tribulation", "渡劫");
        translationBuilder.add("realm.aura_recovery.mahayana", "大乘");

        // ---- 炼气三档 ----
        translationBuilder.add("qi_phase.aura_recovery.early", "初期");
        translationBuilder.add("qi_phase.aura_recovery.middle", "中期");
        translationBuilder.add("qi_phase.aura_recovery.late", "后期");

        // ---- 功法（占位）----
        translationBuilder.add("technique.aura_recovery.basic_body_tempering", "基础炼体术");
        translationBuilder.add("technique.aura_recovery.qi_gathering", "聚气诀");

        // ---- 指令反馈 ----
        translationBuilder.add("cultivation.breakthrough.title", "突破 · %s");
        translationBuilder.add("cultivation.breakthrough.subtitle", "境界提升：%s");
        translationBuilder.add("cultivation.breakthrough.chat", "你的境界提升至 %s");
        translationBuilder.add("cultivation.breakthrough.max", "已至最高境界");
        translationBuilder.add("cultivation.breakthrough.not_ready", "条件不足：需要 %s");
        translationBuilder.add("cultivation.requirement.qi_layer", "炼气 %s 层");
        translationBuilder.add("cultivation.info.realm", "境界：%s（修为 %s / 上限 %s）");
        translationBuilder.add("cultivation.info.physique", "体魄：%s");
        translationBuilder.add("cultivation.info.layer", "炼气 %s 层 · %s");
        translationBuilder.add("cultivation.info.placeholder", "专属机制是否已实装：%s");
        translationBuilder.add("cultivation.implemented.yes", "已实装");
        translationBuilder.add("cultivation.implemented.no", "尚未实装（占位）");
        translationBuilder.add("cultivation.info.qi", "灵气：%s / %s");
        translationBuilder.add("cultivation.info.techniques", "已修习功法：%s 门");
        translationBuilder.add("cultivation.info.shenshi", "神识范围：%s（外放时以描边感知：红=敌对，蓝=友善，白=中立）");
        translationBuilder.add("cultivation.shen_shi.locked", "神识未开：需要 %s");
        translationBuilder.add("cultivation.shen_shi.active", "神识外放：WASD 飞行（距本体 %s 格内），空格/Shift 升降；期间无法交互，本体沿原轨迹移动，再按一次收回");
        translationBuilder.add("cultivation.set.done", "修为已设为 %s");
        translationBuilder.add("cultivation.physique.set.done", "体魄已设为 %s");
        translationBuilder.add("cultivation.qi.set.done", "灵气已设为 %s");
        translationBuilder.add("cultivation.learn.done", "修习成功：%s");
        translationBuilder.add("cultivation.learn.already", "你已经修习过 %s");
        translationBuilder.add("cultivation.learn.unknown", "未知功法：%s");
        translationBuilder.add("cultivation.practice.done", "运功 %s：修为 %s，体魄 %s，灵气 %s");
        translationBuilder.add("cultivation.practice.not_learned", "你还没有修习 %s");
        translationBuilder.add("cultivation.practice.stage_too_low", "境界不足，需要 %s");
        translationBuilder.add("cultivation.technique.none", "还没有修习任何功法");
        translationBuilder.add("cultivation.technique.entry", "· %s");

        // ---- 识海 ----
        translationBuilder.add("cultivation.sea.entered", "已入识海（空间半边长 %s 格）");
        translationBuilder.add("cultivation.sea.left", "已出识海");
        translationBuilder.add("cultivation.sea.locked", "尚未开辟识海：需要 %s");
        translationBuilder.add("cultivation.sea.unavailable", "识海维度未加载");
        translationBuilder.add("cultivation.sea.boundary", "被识海边界挡下");
        translationBuilder.add("cultivation.spirit_stone.full", "当前境界修为已满，请先破境");
        translationBuilder.add("cultivation.spirit_stone.absorbed", "吸收灵石：修为 +%s");
        translationBuilder.add("cultivation.spirit_stone.absorbed_with_qi", "吸收灵石：修为 +%s，灵气 +%s");
        translationBuilder.add("cultivation.spirit_stone.absorbed_matched", "灵根共鸣！吸收灵石：修为 +%s");
        translationBuilder.add("cultivation.spirit_stone.absorbed_matched_with_qi", "灵根共鸣！吸收灵石：修为 +%s，灵气 +%s");
        translationBuilder.add("cultivation.breakthrough.not_enough_qi", "灵气不足，无法破境：需要 %s 灵气（当前 %s）");

        // ---- 天道雷劫（金丹及以上）----
        translationBuilder.add("cultivation.tribulation.title", "天劫降临");
        translationBuilder.add("cultivation.tribulation.subtitle", "%s 雷劫 · 共 %s 道天雷");
        translationBuilder.add("cultivation.tribulation.strike", "天劫第 %s / %s 道天雷！");
        translationBuilder.add("cultivation.tribulation.need_sky", "渡劫需于露天之地，不可遮蔽天幕");
        translationBuilder.add("cultivation.tribulation.already", "你正在渡劫之中！");
        translationBuilder.add("cultivation.tribulation.failed", "渡劫失败，道心受创！");
        translationBuilder.add("cultivation.tribulation.demonic_title", "九幽灭魔雷");
        translationBuilder.add("cultivation.tribulation.demonic_subtitle", "%s 魔劫 · %s 道灭魔天雷");
        translationBuilder.add("cultivation.tribulation.demonic_warn", "魔煞冲霄，引来九幽灭魔雷！劫雷威势暴涨！");
        translationBuilder.add("cultivation.tribulation.demonic_strike", "九幽灭魔雷第 %s / %s 道！");
        translationBuilder.add("cultivation.tribulation.righteous_blessing", "清正道心感天，天道赐下清灵余泽！");
        translationBuilder.add("cultivation.breakthrough.demonic_need_hp", "魔道燃血强破需保留半数以上气血！");
        translationBuilder.add("cultivation.breakthrough.demonic_sacrifice", "你燃耗半数气血，以魔煞之念强行冲破瓶颈！");
        translationBuilder.add("cultivation.mind_state.righteous", "清正道心");
        translationBuilder.add("cultivation.mind_state.neutral", "守中逍遥");
        translationBuilder.add("cultivation.mind_state.demonic", "魔煞侵心");
        translationBuilder.add("cultivation.mind_state.demonic_kill", "戾气缠身，道心蒙尘……");

        // ---- 八灵根（五行 + 风雷冰变异）与独立品阶 ----
        translationBuilder.add("spirit_root.aura_recovery.gold", "金灵根");
        translationBuilder.add("spirit_root.aura_recovery.wood", "木灵根");
        translationBuilder.add("spirit_root.aura_recovery.water", "水灵根");
        translationBuilder.add("spirit_root.aura_recovery.fire", "火灵根");
        translationBuilder.add("spirit_root.aura_recovery.dirt", "土灵根");
        translationBuilder.add("spirit_root.aura_recovery.wind", "风灵根");
        translationBuilder.add("spirit_root.aura_recovery.lightning", "雷灵根");
        translationBuilder.add("spirit_root.aura_recovery.ice", "冰灵根");
        translationBuilder.add("spirit_root.count.aura_recovery.single", "单灵根");
        translationBuilder.add("spirit_root.count.aura_recovery.double", "双灵根");
        translationBuilder.add("spirit_root.count.aura_recovery.triple", "三灵根");
        translationBuilder.add("spirit_root.count.aura_recovery.quad", "四灵根");
        translationBuilder.add("spirit_root.count.aura_recovery.five", "五灵根");
        translationBuilder.add("spirit_root.count.aura_recovery.six", "六灵根");
        translationBuilder.add("spirit_root.count.aura_recovery.seven", "七灵根");
        translationBuilder.add("spirit_root.count.aura_recovery.eight", "八灵根");
        translationBuilder.add("spirit_root.count.aura_recovery.none", "未觉醒");
        translationBuilder.add("spirit_root.tier.aura_recovery.mortal", "凡品");
        translationBuilder.add("spirit_root.tier.aura_recovery.spirit", "灵品");
        translationBuilder.add("spirit_root.tier.aura_recovery.earth", "地品");
        translationBuilder.add("spirit_root.tier.aura_recovery.heaven", "天品");
        translationBuilder.add("spirit_root.tier.aura_recovery.chaos", "先天品");
        translationBuilder.add("cultivation.root.info", "灵根：%s · %s（%s）｜灵气上限 %s%%｜破境耗气 %s%%｜灵石灵气 %s%%");
        translationBuilder.add("cultivation.root.set.done", "已设置灵根：%s · %s（%s）");

        // ---- 世界与区块灵气浓度 ----
        translationBuilder.add("aura.tier.aura_recovery.depleted", "末法枯竭");
        translationBuilder.add("aura.tier.aura_recovery.scarce", "稀薄");
        translationBuilder.add("aura.tier.aura_recovery.normal", "凡境");
        translationBuilder.add("aura.tier.aura_recovery.rich", "灵脉");
        translationBuilder.add("aura.tier.aura_recovery.abundant", "福地");
        translationBuilder.add("cultivation.world_aura.recovery_milestone", "✦ 地脉震鸣，沉寂千载的天地灵气开始复苏……（当前世界灵气浓度：%s）");
        translationBuilder.add("cultivation.aura.info", "当前灵气浓度：%s（%s）｜世界 %s + 区块灵物 %s");
        translationBuilder.add("cultivation.aura.world.set", "已将世界基础灵气浓度设为 %s");
        translationBuilder.add("cultivation.aura.world.reset", "已将世界基础灵气浓度重置为 %s");
        translationBuilder.add("cultivation.aura.world.breakthrough_recovery", "天地感应到 %s 破境入 %s，世界灵气复苏 +%s（当前世界浓度 %s）");
        translationBuilder.add("cultivation.aura.world.boss_recovery", "%s 斩杀 %s 涤荡浊气，世界灵气复苏 +%s（当前世界浓度 %s）");

        // ---- 按键 ----
        translationBuilder.add("key.aura_recovery.shen_shi", "神识外放");
        translationBuilder.add("key.aura_recovery.sea", "进出识海");
        translationBuilder.add("key.aura_recovery.cultivation_scroll", "打开修炼卷轴");
        translationBuilder.add("key.aura_recovery.meditate", "打坐运功");
        translationBuilder.add("key.aura_recovery.cast_skill", "施放功法神通");
        translationBuilder.add("key.aura_recovery.remnant_soul", "神念传音 · 唤出残魂");
        translationBuilder.add("key.categories.aura_recovery.cultivation", "灵气复苏 · 修仙");

        // ---- 功法熟练度与新增功法/玉简 ----
        translationBuilder.add("technique.aura_recovery.nine_turns_body", "九转玄功");
        translationBuilder.add("technique.aura_recovery.azure_sword_art", "青莲剑诀");
        translationBuilder.add("technique.mastery.aura_recovery.novice", "入门");
        translationBuilder.add("technique.mastery.aura_recovery.minor", "小成");
        translationBuilder.add("technique.mastery.aura_recovery.major", "大成");
        translationBuilder.add("technique.mastery.aura_recovery.perfection", "圆满");
        translationBuilder.add("cultivation.technique.mastery_up", "功法精进！《%s》已达【%s】之境！");
        translationBuilder.add("cultivation.technique.studied", "参悟《%s》玉简：熟练度 +%s");
        translationBuilder.add("cultivation.technique.already_max", "《%s》已臻圆满化境");
        translationBuilder.add("item.aura_recovery.basic_body_tempering_slip", "玉简 · 基础炼体术");
        translationBuilder.add("item.aura_recovery.qi_gathering_slip", "玉简 · 基础吐纳诀");
        translationBuilder.add("item.aura_recovery.nine_turns_body_slip", "玉简 · 九转玄功");
        translationBuilder.add("item.aura_recovery.azure_sword_art_slip", "玉简 · 青莲剑歌");
        translationBuilder.add("item.aura_recovery.shangqing_primordial_slip", "玉简 · 上清混元功");
        translationBuilder.add("item.aura_recovery.taibai_gold_sword_slip", "玉简 · 太白庚金剑典");
        translationBuilder.add("item.aura_recovery.evergreen_wood_slip", "玉简 · 青木长生诀");
        translationBuilder.add("item.aura_recovery.xuanming_wave_slip", "玉简 · 玄冥沧浪诀");
        translationBuilder.add("item.aura_recovery.lihuo_nine_suns_slip", "玉简 · 离火九阳录");
        translationBuilder.add("item.aura_recovery.thunder_swift_sword_slip", "玉简 · 惊雷疾剑诀");
        translationBuilder.add("item.aura_recovery.raging_wave_saber_slip", "玉简 · 狂澜断岳刀");
        translationBuilder.add("item.aura_recovery.roaming_dragon_spear_slip", "玉简 · 游龙破阵枪");
        translationBuilder.add("item.aura_recovery.mountain_shaker_hammer_slip", "玉简 · 撼山震天诀");
        translationBuilder.add("item.aura_recovery.eight_wastes_fist_slip", "玉简 · 八荒崩山拳");
        translationBuilder.add("item.aura_recovery.gold_myriad_blades_slip", "玉简 · 庚金万刃术");
        translationBuilder.add("item.aura_recovery.wood_vine_bind_slip", "玉简 · 青藤缚灵阵");
        translationBuilder.add("item.aura_recovery.water_mirror_shield_slip", "玉简 · 玄水镜华盾");
        translationBuilder.add("item.aura_recovery.fire_crimson_lotus_slip", "玉简 · 红莲业火印");
        translationBuilder.add("item.aura_recovery.dirt_earth_ridge_slip", "玉简 · 厚土岩脊破");
        translationBuilder.add("item.aura_recovery.wind_soaring_gale_slip", "玉简 · 扶摇风卷术");
        translationBuilder.add("item.aura_recovery.lightning_nine_heavens_slip", "玉简 · 九霄引雷诀");
        translationBuilder.add("item.aura_recovery.ice_frost_cones_slip", "玉简 · 玄霜凝锥术");

        // ---- 功法三维体系、22 门功法名、16 门主动招式名、散功与触媒 ----
        translationBuilder.add("technique.aura_recovery.shangqing_primordial", "上清混元功");
        translationBuilder.add("technique.aura_recovery.taibai_gold_sword", "太白庚金剑典");
        translationBuilder.add("technique.aura_recovery.evergreen_wood", "青木长生诀");
        translationBuilder.add("technique.aura_recovery.xuanming_wave", "玄冥沧浪诀");
        translationBuilder.add("technique.aura_recovery.lihuo_nine_suns", "离火九阳录");
        translationBuilder.add("technique.aura_recovery.thunder_swift_sword", "惊雷疾剑诀");
        translationBuilder.add("technique.aura_recovery.raging_wave_saber", "狂澜断岳刀");
        translationBuilder.add("technique.aura_recovery.roaming_dragon_spear", "游龙破阵枪");
        translationBuilder.add("technique.aura_recovery.mountain_shaker_hammer", "撼山震天诀");
        translationBuilder.add("technique.aura_recovery.eight_wastes_fist", "八荒崩山拳");
        translationBuilder.add("technique.aura_recovery.gold_myriad_blades", "庚金万刃术");
        translationBuilder.add("technique.aura_recovery.wood_vine_bind", "青藤缚灵阵");
        translationBuilder.add("technique.aura_recovery.water_mirror_shield", "玄水镜华盾");
        translationBuilder.add("technique.aura_recovery.fire_crimson_lotus", "红莲业火印");
        translationBuilder.add("technique.aura_recovery.dirt_earth_ridge", "厚土岩脊破");
        translationBuilder.add("technique.aura_recovery.wind_soaring_gale", "扶摇风卷术");
        translationBuilder.add("technique.aura_recovery.lightning_nine_heavens", "九霄引雷诀");
        translationBuilder.add("technique.aura_recovery.ice_frost_cones", "玄霜凝锥术");

        translationBuilder.add("skill.aura_recovery.azure_lotus_beam", "青莲剑气");
        translationBuilder.add("skill.aura_recovery.lotus_step_back", "步步生莲");
        translationBuilder.add("skill.aura_recovery.thunder_flash_slash", "雷光一闪");
        translationBuilder.add("skill.aura_recovery.wild_saber_cyclone", "横扫八荒");
        translationBuilder.add("skill.aura_recovery.hundred_birds_spear", "百鸟朝凤");
        translationBuilder.add("skill.aura_recovery.meteor_hammer_fall", "陨星坠");
        translationBuilder.add("skill.aura_recovery.vajra_demon_fist", "金刚伏魔拳");
        translationBuilder.add("skill.aura_recovery.nine_turns_quake", "玄功震地");
        translationBuilder.add("skill.aura_recovery.gold_myriad_blades", "庚金万刃术");
        translationBuilder.add("skill.aura_recovery.wood_vine_bind", "青藤缚灵阵");
        translationBuilder.add("skill.aura_recovery.water_mirror_shield", "玄水镜华盾");
        translationBuilder.add("skill.aura_recovery.fire_crimson_lotus", "红莲业火印");
        translationBuilder.add("skill.aura_recovery.dirt_earth_ridge", "厚土岩脊破");
        translationBuilder.add("skill.aura_recovery.wind_soaring_gale", "扶摇风卷术");
        translationBuilder.add("skill.aura_recovery.lightning_nine_heavens", "九霄引雷诀");
        translationBuilder.add("skill.aura_recovery.ice_frost_cones", "玄霜凝锥术");

        translationBuilder.add("technique.category.aura_recovery.inner_mind", "心法");
        translationBuilder.add("technique.category.aura_recovery.weapon_art", "兵诀");
        translationBuilder.add("technique.category.aura_recovery.spell_art", "术法");
        translationBuilder.add("technique.weapon_type.aura_recovery.sword", "剑");
        translationBuilder.add("technique.weapon_type.aura_recovery.saber", "灵刀");
        translationBuilder.add("technique.weapon_type.aura_recovery.spear", "灵枪");
        translationBuilder.add("technique.weapon_type.aura_recovery.hammer", "灵锤");
        translationBuilder.add("technique.weapon_type.aura_recovery.bare_fist", "空手拳掌");

        translationBuilder.add("cultivation.learn.cap_full", "道基容量已满（%s/%s），请先在修行卷轴 [K] 中散功忘却旧法");
        translationBuilder.add("cultivation.technique.forgotten", "已散功忘却《%s》（保留五成感悟底蕴）");
        translationBuilder.add("cultivation.skill.not_learned", "尚未领悟此门招式");
        translationBuilder.add("cultivation.skill.wrong_weapon", "需持握【%s】方可施展此门兵诀武技");
        translationBuilder.add("cultivation.skill.need_catalyst", "体内无【%s】灵根，需持握融有该系元素触媒之兵刃法器方可施展");
        translationBuilder.add("cultivation.ultimate.sword_not_ready", "剑势未满百，尚不可解放剑意");
        translationBuilder.add("cultivation.ultimate.body_not_ready", "体修血气未满百，尚不可气血爆发");
        translationBuilder.add("cultivation.ultimate.none_ready", "当前剑势与血气均未蓄满");
        translationBuilder.add("tooltip.aura_recovery.element_catalyst", "✦ 元素触媒：%s（可引动对应术法）");
        translationBuilder.add("key.aura_recovery.unleash_ultimate", "道韵奥义解放（剑意/气血）");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.techniques_cap", "已修习功法：%s / %s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.forget_btn", "散功");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.forget_confirm", "确认?");
        translationBuilder.add("block.aura_recovery.ancient_sword_stele.grant_technique", "残碑剑意贯顶，赐予你【%s】感悟！");

        // ---- 打坐运功界面与神通 ----
        translationBuilder.add("screen.aura_recovery.meditation", "打坐运功");
        translationBuilder.add("screen.aura_recovery.meditation.cycle_btn", "运转周天 [Space]");
        translationBuilder.add("screen.aura_recovery.meditation.slot_hint", "放入精炼灵石辅佐吐纳（可挂机或运转周天）");
        translationBuilder.add("screen.aura_recovery.meditation.active_tech", "%s·%s");
        translationBuilder.add("screen.aura_recovery.meditation.no_tech", "凡人吐纳");
        translationBuilder.add("screen.aura_recovery.meditation.perfect", "完美周天 ×2.5！（连击 %s）");
        translationBuilder.add("screen.aura_recovery.meditation.good", "气海共鸣 ×1.5（连击 %s）");
        translationBuilder.add("screen.aura_recovery.meditation.miss", "气散重来");
        translationBuilder.add("cultivation.skill.none", "当前主修功法无主动神通（请在卷轴切换战斗功法）");
        translationBuilder.add("cultivation.skill.cooldown", "神通调息中，剩余 %s 秒");
        translationBuilder.add("cultivation.skill.no_qi", "灵气不足，施放神通需 %s 灵气");
        translationBuilder.add("cultivation.skill.azure_sword", "青莲剑诀 · 青莲剑气【%s】");
        translationBuilder.add("cultivation.skill.nine_turns", "九转玄功 · 玄功震地【%s】");

        // ---- 修炼卷轴界面 ----
        translationBuilder.add("screen.aura_recovery.cultivation_scroll", "修炼卷轴");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.overview", "修仙录 · 境界");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.techniques", "修仙录 · 功法");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.stage", "境界：%s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.stage_qi", "境界：%s %s层(%s)");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.realm", "修为：%s / %s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.qi", "灵气：%s / %s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.qi_locked", "灵气：未开灵海");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.physique", "体魄：%s / %s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.health", "气血：%s / %s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.health_abs", "气血：%s/%s (+%s)");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.combat", "护甲：%s  攻击：%s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.spirit", "神识：%s格  识海：%s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.unlocked", "已开");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.locked", "未开");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.gain_realm", "修为+%s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.gain_physique", "体魄+%s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.gain_qi", "灵气+%s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.aura", "灵气浓度：%s（%s）");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.root_tip_grade", "灵根：%s · %s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.root_tip_elements", "拥有灵根：%s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.insight", "游历感悟：%s / %s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.mind_state", "道心心性：%s（%s）");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.demonic_tribulation_warn", "九幽灭魔雷：%s 道");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.root_tip_eff", "修炼效率：%s%% ｜ 同系灵石：%s%%");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.root_tip_cap", "灵气存量上限：%s%%");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.root_tip_stone_qi", "吸灵石灵气倍率：%s%%");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.root_tip_breakthrough", "破境灵气消耗倍率：%s%%");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.root_tip_cost", "下次破境需灵气：%s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.aura_tip_world", "世界/群系浓度：%s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.aura_tip_chunk", "区块有灵之物加成：+%s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.aura_tip_abundant", "洞天福地：作物速生、生灵回血庇佑、妖物滋生");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.aura_tip_rich", "灵脉汇聚：作物催熟、自然生灵回血成长");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.aura_tip_normal", "放置灵石矿/块或灵木可提升区块浓度");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.btn_breakthrough", "破境");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.btn_tribulation", "引动天劫");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.btn_max", "已至绝巅");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.next_stage", "下境：%s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.need_qi", "需灵气：%s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.tribulation_warn", "天劫：%s 道天雷");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.no_tribulation", "无天劫 · 达标即破");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.prev_page", "< 上一卷");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.next_page", "下一卷 >");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.aura_section", "天地灵气 · 神识");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.aura_world_short", "世界浓度：%s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.aura_chunk_short", "区块灵物：+%s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.tech_click_hint", "点击切换主修");

        // ---- 灵石与矿石 ----
        translationBuilder.add("item.aura_recovery.spirit_stone", "灵石");
        translationBuilder.add("block.aura_recovery.spirit_stone_ore", "灵石矿");
        translationBuilder.add("block.aura_recovery.spirit_mother_rock", "灵石母岩");
        translationBuilder.add("block.aura_recovery.spirit_stone_block", "灵石块");
        translationBuilder.add("block.aura_recovery.spirit_crystal_cluster", "灵石晶体簇");
        translationBuilder.add("spirit_stone.size.aura_recovery.shard", "灵石碎晶");
        translationBuilder.add("spirit_stone.size.aura_recovery.standard", "灵石");
        translationBuilder.add("spirit_stone.size.aura_recovery.prism", "棱灵石");
        translationBuilder.add("tooltip.aura_recovery.spirit_stone.name_pure", "%s · 纯净%s");
        translationBuilder.add("tooltip.aura_recovery.spirit_stone.name_hybrid", "%s · 混元%s");
        translationBuilder.add("tooltip.aura_recovery.spirit_stone.name_element", "%s · %s系%s");
        translationBuilder.add("tooltip.aura_recovery.spirit_stone.size_grade", "规格：%s（%s×）｜ 品阶：%s（%s×）");
        translationBuilder.add("tooltip.aura_recovery.spirit_stone.pure_desc", "纯净无属性（全灵根平稳吸收）");
        translationBuilder.add("tooltip.aura_recovery.spirit_stone.elements_prefix", "元素量：");
        translationBuilder.add("item.aura_recovery.peach", "桃");
        translationBuilder.add("block.aura_recovery.accumulate_spirit_table", "蕴灵台");
        translationBuilder.add("container.accumulate_spirit_table", "蕴灵台");
        translationBuilder.add("block.aura_recovery.ancient_desk", "古籍案");
        translationBuilder.add("entity.minecraft.villager.aura_recovery.archaeologist", "考古学家");
        translationBuilder.add("entity.aura_recovery.wandering_cultivator", "清风道人 · 云游修士");
        translationBuilder.add("item.aura_recovery.wandering_cultivator_spawn_egg", "云游修士刷怪蛋");

        // ---- 浸灵木 ----
        translationBuilder.add("block.aura_recovery.spirit_log", "浸灵木原木");
        translationBuilder.add("block.aura_recovery.spirit_wood", "浸灵木");
        translationBuilder.add("block.aura_recovery.stripped_spirit_log", "去皮浸灵木原木");
        translationBuilder.add("block.aura_recovery.stripped_spirit_wood", "去皮浸灵木");
        translationBuilder.add("block.aura_recovery.spirit_leaves", "浸灵木树叶");
        translationBuilder.add("block.aura_recovery.spirit_planks", "浸灵木木板");
        translationBuilder.add("block.aura_recovery.spirit_wood_stairs", "浸灵木楼梯");
        translationBuilder.add("block.aura_recovery.spirit_wood_slab", "浸灵木台阶");
        translationBuilder.add("block.aura_recovery.spirit_wood_button", "浸灵木按钮");
        translationBuilder.add("block.aura_recovery.spirit_wood_pressure_plate", "浸灵木压力板");
        translationBuilder.add("block.aura_recovery.spirit_wood_fence", "浸灵木栅栏");
        translationBuilder.add("block.aura_recovery.spirit_wood_gate", "浸灵木栅栏门");
        translationBuilder.add("block.aura_recovery.spirit_wood_door", "浸灵木门");
        translationBuilder.add("block.aura_recovery.spirit_wood_trapdoor", "浸灵木活板门");
        translationBuilder.add("block.aura_recovery.spirit_tree_sapling", "浸灵树苗");
        translationBuilder.add("item.aura_recovery.spirit_wood_boat_raft", "浸灵木船");
        translationBuilder.add("item.aura_recovery.spirit_wood_chest_boat_chest_raft", "浸灵木运输船");

        // ---- 桃木与桃花 ----
        translationBuilder.add("block.aura_recovery.peach_log", "桃木原木");
        translationBuilder.add("block.aura_recovery.peach_wood", "桃木");
        translationBuilder.add("block.aura_recovery.stripped_peach_log", "去皮桃木原木");
        translationBuilder.add("block.aura_recovery.stripped_peach_wood", "去皮桃木");
        translationBuilder.add("block.aura_recovery.peach_leaves", "桃树叶");
        translationBuilder.add("block.aura_recovery.peach_planks", "桃木木板");
        translationBuilder.add("block.aura_recovery.peach_wood_stairs", "桃木楼梯");
        translationBuilder.add("block.aura_recovery.peach_wood_slab", "桃木台阶");
        translationBuilder.add("block.aura_recovery.peach_wood_button", "桃木按钮");
        translationBuilder.add("block.aura_recovery.peach_wood_pressure_plate", "桃木压力板");
        translationBuilder.add("block.aura_recovery.peach_wood_fence", "桃木栅栏");
        translationBuilder.add("block.aura_recovery.peach_wood_gate", "桃木栅栏门");
        translationBuilder.add("block.aura_recovery.peach_wood_door", "桃木门");
        translationBuilder.add("block.aura_recovery.peach_wood_trapdoor", "桃木活板门");
        translationBuilder.add("block.aura_recovery.peach_tree_sapling", "桃树苗");
        translationBuilder.add("block.aura_recovery.peach_blossom_cluster", "桃花花簇");
        translationBuilder.add("block.aura_recovery.peach_blossom_leaves", "桃花树叶");

        // ---- 花岗岩 / 闪长岩 / 安山岩 石砖变体 ----
        translationBuilder.add("block.aura_recovery.granite_bricks", "花岗岩砖");
        translationBuilder.add("block.aura_recovery.cracked_granite_bricks", "裂纹花岗岩砖");
        translationBuilder.add("block.aura_recovery.granite_brick_stairs", "花岗岩砖楼梯");
        translationBuilder.add("block.aura_recovery.granite_brick_slab", "花岗岩砖台阶");
        translationBuilder.add("block.aura_recovery.granite_brick_wall", "花岗岩砖墙");

        translationBuilder.add("block.aura_recovery.diorite_bricks", "闪长岩砖");
        translationBuilder.add("block.aura_recovery.cracked_diorite_bricks", "裂纹闪长岩砖");
        translationBuilder.add("block.aura_recovery.diorite_brick_stairs", "闪长岩砖楼梯");
        translationBuilder.add("block.aura_recovery.diorite_brick_slab", "闪长岩砖台阶");
        translationBuilder.add("block.aura_recovery.diorite_brick_wall", "闪长岩砖墙");

        translationBuilder.add("block.aura_recovery.andesite_bricks", "安山岩砖");
        translationBuilder.add("block.aura_recovery.cracked_andesite_bricks", "裂纹安山岩砖");
        translationBuilder.add("block.aura_recovery.andesite_brick_stairs", "安山岩砖楼梯");
        translationBuilder.add("block.aura_recovery.andesite_brick_slab", "安山岩砖台阶");
        translationBuilder.add("block.aura_recovery.andesite_brick_wall", "安山岩砖墙");

        // ---- 宗门古建装饰方块与素瓦坯 ----
        translationBuilder.add("item.aura_recovery.unfired_tile_mix", "素瓦坯");
        translationBuilder.add("block.aura_recovery.cyan_roof_tiles", "青灰筒瓦");
        translationBuilder.add("block.aura_recovery.cyan_roof_tile_stairs", "青灰筒瓦楼梯");
        translationBuilder.add("block.aura_recovery.cyan_roof_tile_slab", "青灰筒瓦台阶");
        translationBuilder.add("block.aura_recovery.cyan_roof_tile_sheet", "青灰片瓦");
        translationBuilder.add("block.aura_recovery.jade_glazed_tiles", "青玉琉璃瓦");
        translationBuilder.add("block.aura_recovery.jade_glazed_tile_stairs", "青玉琉璃瓦楼梯");
        translationBuilder.add("block.aura_recovery.jade_glazed_tile_slab", "青玉琉璃瓦台阶");
        translationBuilder.add("block.aura_recovery.jade_glazed_tile_sheet", "青玉琉璃片瓦");
        translationBuilder.add("block.aura_recovery.gold_glazed_tiles", "鎏金琉璃瓦");
        translationBuilder.add("block.aura_recovery.gold_glazed_tile_stairs", "鎏金琉璃瓦楼梯");
        translationBuilder.add("block.aura_recovery.gold_glazed_tile_slab", "鎏金琉璃瓦台阶");
        translationBuilder.add("block.aura_recovery.gold_glazed_tile_sheet", "鎏金琉璃片瓦");
        translationBuilder.add("block.aura_recovery.vermilion_pillar", "朱红漆木柱");
        translationBuilder.add("block.aura_recovery.white_jade_pillar", "汉白玉雕花柱");
        translationBuilder.add("block.aura_recovery.white_plaster_wall", "古风粉墙");
        translationBuilder.add("block.aura_recovery.bluestone_paving", "青石板路砖");
        translationBuilder.add("block.aura_recovery.peach_lattice_window", "桃木镂空花窗");
        translationBuilder.add("block.aura_recovery.sect_stone_lantern", "宗门石灯笼");
        translationBuilder.add("block.aura_recovery.meditation_cushion", "修仙蒲团");
        translationBuilder.add("block.aura_recovery.bronze_incense_burner", "青铜三足香炉");
        translationBuilder.add("block.aura_recovery.antique_screen", "古风山水大座屏");
        translationBuilder.add("block.aura_recovery.alchemy_furnace", "紫金八卦炼丹炉");
        translationBuilder.add("container.alchemy_furnace", "紫金八卦炼丹炉");
        translationBuilder.add("screen.aura_recovery.alchemy.herbs", "药材 (6)");
        translationBuilder.add("screen.aura_recovery.alchemy.fuel", "燃料");
        translationBuilder.add("screen.aura_recovery.alchemy.pill", "成丹");
        translationBuilder.add("screen.aura_recovery.alchemy.dregs", "药渣");
        translationBuilder.add("item.aura_recovery.qi_gathering_pill", "聚气丹");
        translationBuilder.add("item.aura_recovery.rejuvenation_pill", "回春丹");
        translationBuilder.add("item.aura_recovery.body_tempering_pill", "淬体丹");
        translationBuilder.add("item.aura_recovery.soul_nourishing_pill", "养魂丹");
        translationBuilder.add("item.aura_recovery.harmony_pill", "清心调和丹");
        translationBuilder.add("item.aura_recovery.foundation_pill", "破境丹");
        translationBuilder.add("item.aura_recovery.medicinal_dregs", "药渣");

        // ---- 符修四宝、画符案与画符界面 ----
        translationBuilder.add("item.aura_recovery.yellow_talisman_paper", "黄纸符底");
        translationBuilder.add("item.aura_recovery.cinnabar_ink", "朱砂灵墨");
        translationBuilder.add("item.aura_recovery.spirit_brush", "灵笔");
        translationBuilder.add("item.aura_recovery.ink_eraser_cloth", "净尘灵布");
        translationBuilder.add("item.aura_recovery.spirit_stone_pouch", "灵石袋");
        translationBuilder.add("tooltip.aura_recovery.spirit_stone_pouch.count", "已收纳：%s 颗灵石（%s / %s 格）");
        translationBuilder.add("tooltip.aura_recovery.spirit_stone_pouch.hint", "右键打开收纳袋 · 潜行右键一键归袋");
        translationBuilder.add("item.aura_recovery.spirit_stone_pouch.vacuumed", "已将 %s 颗灵石一键收入灵石袋！");
        translationBuilder.add("item.aura_recovery.spirit_stone_pouch.vacuum_none", "背包里没有可归袋的灵石（或灵石袋已满）。");
        translationBuilder.add("item.aura_recovery.talisman", "灵符");
        translationBuilder.add("block.aura_recovery.wooden_table", "木案");
        translationBuilder.add("block.aura_recovery.tabletop_ornaments", "案头器物");
        translationBuilder.add("item.aura_recovery.brush_inkstone", "笔砚");
        translationBuilder.add("item.aura_recovery.carving_kit", "刻刀架");
        translationBuilder.add("item.aura_recovery.desk_incense", "小香炉");
        translationBuilder.add("item.aura_recovery.tea_cup", "茶盏");
        translationBuilder.add("item.aura_recovery.scroll_stack", "书卷");
        translationBuilder.add("tooltip.aura_recovery.ornament.brush_inkstone", "案头文房：摆在木案上右键挥毫，享静案加持");
        translationBuilder.add("tooltip.aura_recovery.ornament.carving_kit", "百工雕具：摆在木案上右键斫琴、制笛、糊扇");
        translationBuilder.add("tooltip.aura_recovery.ornament.desk_incense", "书斋清供：摆在案头右键点香或熄香，青烟袅袅");
        translationBuilder.add("tooltip.aura_recovery.ornament.tea_cup", "青瓷茗盏：摆在案头微泛茶雾，右键浅酌回春");
        translationBuilder.add("tooltip.aura_recovery.ornament.scroll_stack", "竹帛书卷：摆在案头添几分书卷气，右键展卷翻阅");
        translationBuilder.add("tooltip.aura_recovery.ornament.shared_table", "同格四角独立朝向混搭 · 潜行空手右键旋转 · 左键单独取回");
        translationBuilder.add("ornament.aura_recovery.rotated", "已将该角位摆件转至 %s°（左键轻敲可单独取回）");
        translationBuilder.add("ornament.aura_recovery.incense_lit", "✦ 已点燃案头清香，青烟袅袅凝神");
        translationBuilder.add("ornament.aura_recovery.incense_unlit", "已敛去炉中香火");
        translationBuilder.add("ornament.aura_recovery.tea_sip", "✦ 浅酌一口温热灵茶，心旷神怡");
        translationBuilder.add("ornament.aura_recovery.scroll_read", "沙沙——展卷轻翻，墨香盈袖");
        translationBuilder.add("tooltip.aura_recovery.spirit_brush.line1", "右键随时挥毫画符（需携带黄纸符底与朱砂灵墨）");
        translationBuilder.add("tooltip.aura_recovery.spirit_brush.line2", "在「笔砚」案头落笔可享「静案加持 +6 分」");
        translationBuilder.add("tooltip.aura_recovery.spirit_brush.line3", "对着地面按住右键连续画 16×16 阵纹 · 潜行右键切笔宽（当前：%s）");
        translationBuilder.add("tooltip.aura_recovery.ink_eraser_cloth.line1", "按住右键拖动擦除地面灵墨 · 潜行右键整格擦净");
        translationBuilder.add("tooltip.aura_recovery.ink_eraser_cloth.line2", "潜行右键空气切换擦拭宽度（当前：%s）");
        translationBuilder.add("tooltip.aura_recovery.talisman.elemental_name", "%s · %s系%s");
        translationBuilder.add("tooltip.aura_recovery.talisman.grade_score", "品阶：%s（成符评分 %s）");
        translationBuilder.add("tooltip.aura_recovery.talisman.element", "五行灵墨：%s");
        translationBuilder.add("tooltip.aura_recovery.talisman.blind_badge", "✦ 盲画成符 · 道心通明");
        translationBuilder.add("talisman.kind.aura_recovery.elemental_strike", "攻伐符");
        translationBuilder.add("talisman.kind.aura_recovery.elemental_shield", "护身符");
        translationBuilder.add("talisman.kind.aura_recovery.elemental_field", "灵域符");
        translationBuilder.add("talisman.kind.aura_recovery.qi_gather", "聚灵符");
        translationBuilder.add("talisman.kind.aura_recovery.swift_step", "神行符");
        translationBuilder.add("talisman.kind.aura_recovery.binding", "定身符");
        translationBuilder.add("talisman.kind.aura_recovery.heart_guard", "护心符");
        translationBuilder.add("talisman.desc.aura_recovery.elemental_strike", "右键祭出五行灵光贯穿前方目标");
        translationBuilder.add("talisman.desc.aura_recovery.elemental_shield", "右键凝聚五行护体灵盾与元素庇佑");
        translationBuilder.add("talisman.desc.aura_recovery.elemental_field", "右键展开周身五行灵域震慑四方");
        translationBuilder.add("talisman.desc.aura_recovery.qi_gather", "右键燃符聚气，瞬间充盈丹田灵气与生机");
        translationBuilder.add("talisman.desc.aura_recovery.swift_step", "右键御风疾行，大幅提升移速与腾跃");
        translationBuilder.add("talisman.desc.aura_recovery.binding", "右键射出金锁封镇前方目标使其难动分毫");
        translationBuilder.add("talisman.desc.aura_recovery.heart_guard", "右键护持心脉、赋予强盾并涤荡诸邪杂症");
        translationBuilder.add("talisman.aura_recovery.need_brush", "需携带「灵笔」方可在画符案上挥毫！");
        translationBuilder.add("talisman.aura_recovery.need_supplies", "背包中需备齐「黄纸符底」与「朱砂灵墨」方可画符！");
        translationBuilder.add("talisman.aura_recovery.need_element_stone", "缺少对应属性的「%s」灵石，无法催发元素灵墨！");
        translationBuilder.add("talisman.aura_recovery.crafted", "落笔成符！获得 %s（评分 %s）");
        translationBuilder.add("talisman.aura_recovery.crafted_capped", "落笔成符：%s（评分 %s，受当前修为所限最高凝为【%s】）");
        translationBuilder.add("talisman.aura_recovery.cast", "祭出 %s！");
        translationBuilder.add("screen.aura_recovery.talisman.title", "挥毫制符");
        translationBuilder.add("screen.aura_recovery.talisman.desk_bonus", "✦ 静案加持 +6");
        translationBuilder.add("screen.aura_recovery.talisman.mode_trace", "古符临摹");
        translationBuilder.add("screen.aura_recovery.talisman.mode_elemental", "元素涂鸦");
        translationBuilder.add("screen.aura_recovery.talisman.blind_off", "临摹底图：显示（点击切换盲画）");
        translationBuilder.add("screen.aura_recovery.talisman.blind_on", "✦ 盲画模式已开启（成符 +10）");
        translationBuilder.add("screen.aura_recovery.talisman.grade_cap", "当前修为成符上限：%s");
        translationBuilder.add("screen.aura_recovery.talisman.element_hint", "蘸取五行灵石，自由挥毫成符：");
        translationBuilder.add("screen.aura_recovery.talisman.doodle_guide", "折角→攻伐 · 闭合→护身 · 舒展→灵域");
        translationBuilder.add("screen.aura_recovery.talisman.brush_label", "笔锋粗细：");
        translationBuilder.add("screen.aura_recovery.talisman.brush_thin", "细毫");
        translationBuilder.add("screen.aura_recovery.talisman.brush_medium", "中锋");
        translationBuilder.add("screen.aura_recovery.talisman.brush_thick", "粗笔");
        translationBuilder.add("screen.aura_recovery.talisman.strokes_info", "笔数：%s  落墨：%s 点");
        translationBuilder.add("screen.aura_recovery.talisman.mouse_tip", "左键运笔 · 右键拭墨");
        translationBuilder.add("screen.aura_recovery.talisman.clear", "清空重画");
        translationBuilder.add("screen.aura_recovery.talisman.craft", "落笔成符");

        // ---- 阵法系统（子像素灵墨阵纹 + 阵眼阵盘）----
        translationBuilder.add("block.aura_recovery.array_core", "阵眼阵盘");
        translationBuilder.add("block.aura_recovery.array_ink", "灵墨阵纹");
        translationBuilder.add("formation.type.aura_recovery.qi_gathering", "聚灵阵");
        translationBuilder.add("formation.type.aura_recovery.protection", "护宗防护阵");
        translationBuilder.add("formation.type.aura_recovery.slaying", "杀伐剑阵");
        translationBuilder.add("formation.type.aura_recovery.trapping", "困敌迷阵");
        translationBuilder.add("formation.aura_recovery.brush_width_set", "地面画阵笔宽已切换为：%s");
        translationBuilder.add("formation.aura_recovery.eraser_width_set", "净尘灵布擦拭宽度已切换为：%s");
        translationBuilder.add("formation.aura_recovery.need_ink", "需要「朱砂灵墨」方可在地面新格落墨！");
        translationBuilder.add("formation.aura_recovery.node_placed", "已在此阵纹镶嵌【%s】灵石作为阵脚！");
        translationBuilder.add("formation.aura_recovery.energy_added", "阵眼充能成功（当前灵能：%s / %s）");
        translationBuilder.add("formation.aura_recovery.energy_full", "阵眼灵能已满，无需继续注入！");
        translationBuilder.add("formation.aura_recovery.need_energy", "阵眼尚无灵能，请先手持五行灵石右键充能！");
        translationBuilder.add("formation.aura_recovery.unclosed", "灵气外泄，阵脉未闭！请补全红光提示处的缺口。");
        translationBuilder.add("formation.aura_recovery.activated", "起阵成功！【%s · %s】已运转（阵脚：%s 处）");
        translationBuilder.add("formation.aura_recovery.activated_truncated", "起阵成功！【%s · %s】已运转（%s 格超出当前神识半径，未通灵）");
        translationBuilder.add("formation.aura_recovery.deactivated", "阵眼已收敛，阵法停转。");

        // ---- 器修三步工坊、飞剑与铭纹 ----
        translationBuilder.add("block.aura_recovery.spirit_furnace_bricks", "玄石炉砖");
        translationBuilder.add("block.aura_recovery.spirit_smelter", "熔灵炉");
        translationBuilder.add("block.aura_recovery.spirit_smelter.formed", "地火熔灵大阵 · 炉芯");
        translationBuilder.add("block.aura_recovery.forging_anvil", "锻灵砧");
        translationBuilder.add("block.aura_recovery.quenching_pool", "玄石灵池");
        translationBuilder.add("item.aura_recovery.refining_hammer", "炼器灵锤");
        translationBuilder.add("item.aura_recovery.hot_spirit_blank", "赤热灵胚");
        translationBuilder.add("item.aura_recovery.flying_sword", "飞剑");
        translationBuilder.add("tooltip.aura_recovery.refining_hammer.line1", "在「锻灵砧」上右键敲打赤热灵胚提纯成型");
        translationBuilder.add("tooltip.aura_recovery.refining_hammer.line2", "敲打满 5 次后投入「淬灵池」即可出宝");
        translationBuilder.add("tooltip.aura_recovery.hot_blank.progress", "锻打进度：%s / %s ｜ 当前纯度：%s%%");
        translationBuilder.add("tooltip.aura_recovery.hot_blank.need_hammer", "请放到「锻灵砧」上用炼器灵锤继续敲打");
        translationBuilder.add("tooltip.aura_recovery.hot_blank.ready", "✦ 精锻完毕！右键浸入「淬灵池」定型出宝");
        translationBuilder.add("tooltip.aura_recovery.flying_sword.name_element", "%s · %s系飞剑");
        translationBuilder.add("tooltip.aura_recovery.flying_sword.grade_purity", "品阶：%s ｜ 锻打纯度：%s%%");
        translationBuilder.add("tooltip.aura_recovery.flying_sword.element", "五行灵韵：%s");
        translationBuilder.add("tooltip.aura_recovery.flying_sword.inscribed", "✦ 铭纹槽：[%s] %s（潜行右键循环施放）");
        translationBuilder.add("tooltip.aura_recovery.flying_sword.slot_empty", "铭纹槽：空（在锻灵砧上可用灵符铭刻神通）");
        translationBuilder.add("tooltip.aura_recovery.flying_sword.controls", "左键：三段连击 | [%s]：招架弹反 | 右键：灵技（潜行激发铭纹）");
        translationBuilder.add("artifact.aura_recovery.smelter_started", "灵火已起！正在熔炼赤热灵胚……");
        translationBuilder.add("artifact.aura_recovery.smelter_running", "熔灵炉正在熔炼灵胚，请稍候……");
        translationBuilder.add("artifact.aura_recovery.smelter_need_material", "请先投入主材（铁锭 / 金锭 / 钻石 / 下界合金锭）！");
        translationBuilder.add("artifact.aura_recovery.smelter_need_core", "主材已入炉，还需投入 1 颗灵石作为灵核！");
        translationBuilder.add("artifact.aura_recovery.smelter_material_full", "炉内已有主材，请投入灵石起火熔炼！");
        translationBuilder.add("artifact.aura_recovery.smelter_core_full", "炉内已有灵核，请投入主材起火熔炼！");
        translationBuilder.add("artifact.aura_recovery.anvil_hit_progress", "铛！锻打进度 %s / %s（纯度 %s%%）");
        translationBuilder.add("artifact.aura_recovery.anvil_forged_done", "✦ 精锻圆满（纯度 %s%%）！请空手取下投入「淬灵池」淬火！");
        translationBuilder.add("artifact.aura_recovery.anvil_ready_quench", "灵胚已精锻完成，请空手取下并投入「淬灵池」！");
        translationBuilder.add("artifact.aura_recovery.quench_not_forged", "灵胚尚需锤炼（当前 %s / %s 次），请先上「锻灵砧」敲打！");
        translationBuilder.add("artifact.aura_recovery.quench_need_water", "玄石灵池中尚无灵水，请先以水桶注水！");
        translationBuilder.add("artifact.aura_recovery.quench_infused", "✦ 灵石融入池水，整座灵池化为灵泉（淬火纯度提升）！");
        translationBuilder.add("artifact.aura_recovery.pool_fluid_conflict", "池中已有另一种液体，请先舀空后再注入！");
        translationBuilder.add("artifact.aura_recovery.pool_need_multiblock", "需在下方搭建 3×3×3 地火熔灵大阵并用「炼器灵锤」敲击成阵后，方可在岩浆池中熔炼！");
        translationBuilder.add("artifact.aura_recovery.multiblock_no_core", "附近未检测到「熔灵炉」炉芯！");
        translationBuilder.add("artifact.aura_recovery.multiblock_incomplete", "3×3×3 炉灶式地火熔炉结构尚不完整（1层: 8块玄石炉砖+前中熔灵炉；2层: L形5砖+2×2玄石灵池；3层: L形5砖护墙）！");
        translationBuilder.add("artifact.aura_recovery.multiblock_formed", "✦ 铛——地火熔灵大阵已成！向顶池注岩浆、炉芯添燃料，即可 Q 键投料熔炼灵胚！");
        translationBuilder.add("artifact.aura_recovery.multiblock_status", "地火熔灵大阵运行中 · 剩余炉火 %s 秒（火候 %s 阶）");
        translationBuilder.add("artifact.aura_recovery.smelter_fueled", "✦ 已向熔灵炉添入燃料！剩余炉火 %s 秒（火候 %s 阶）");
        translationBuilder.add("artifact.aura_recovery.smelter_need_fuel", "熔灵炉尚未生火，请先右键投入煤炭、烈焰棒等燃料！");
        translationBuilder.add("artifact.aura_recovery.smelter_furnace_started", "炉火熊熊，正在高速熔炼材料！");
        translationBuilder.add("artifact.aura_recovery.weapon.flying_sword", "飞剑");
        translationBuilder.add("artifact.aura_recovery.weapon.spirit_saber", "灵刀");
        translationBuilder.add("artifact.aura_recovery.weapon.spirit_spear", "灵枪");
        translationBuilder.add("artifact.aura_recovery.weapon.spirit_hammer", "重锤");
        translationBuilder.add("artifact.aura_recovery.anvil_too_cold", "器胚已冷却发硬，请投入岩浆玄石灵池「回炉复热」后再锻！");
        translationBuilder.add("artifact.aura_recovery.anvil_light_hit", "铛！轻敲收锋 · 纯度 %s%% | 余温 %s°");
        translationBuilder.add("artifact.aura_recovery.anvil_heavy_hit", "咚！重锤拓宽 · 纯度 %s%% | 余温 %s°");
        translationBuilder.add("artifact.aura_recovery.anvil_crit_hit", "✦ 金铁交鸣 · 会心一锻！纯度 %s%% | 余温 %s°");
        translationBuilder.add("artifact.aura_recovery.anvil_shaped_ready", "✦ 已塑形为【%s】（纯度 %s%%）！可空手取下投入灵水淬火！");
        translationBuilder.add("artifact.aura_recovery.anvil_malformed", "✕ 器胚塑形失衡！继续淬水将会崩裂，请投入岩浆池「回炉重铸」！");
        translationBuilder.add("artifact.aura_recovery.quench_failed_shatter", "咔嚓——器胚塑形失衡，淬火崩裂化作废铁残渣...");
        translationBuilder.add("artifact.aura_recovery.blank_reheated", "✦ 回炉复热 · 百炼 %s 折（纯度 %s%%，余温已满）！");
        translationBuilder.add("hud.aura_recovery.anvil.title", "锻灵砧 · 塑形预览");
        translationBuilder.add("hud.aura_recovery.anvil.expected", "当前趋向：%s");
        translationBuilder.add("hud.aura_recovery.anvil.ready", "✦ 已成型：%s（可取下）");
        translationBuilder.add("hud.aura_recovery.anvil.malformed", "✕ 塑形偏差！请回炉重铸");
        translationBuilder.add("hud.aura_recovery.anvil.zone_tip", "锋 ");
        translationBuilder.add("hud.aura_recovery.anvil.zone_body", "脊 ");
        translationBuilder.add("hud.aura_recovery.anvil.zone_hilt", "柄 ");
        translationBuilder.add("hud.aura_recovery.anvil.temp", "余温 %s°");
        translationBuilder.add("hud.aura_recovery.anvil.purity_folds", "纯度 %s/%s%% · 百炼 %s 折");
        translationBuilder.add("hud.aura_recovery.anvil.hint_controls", "右键:轻敲收锋 | 潜行+右键:重锤");
        translationBuilder.add("hud.aura_recovery.anvil.hint_reheat", "余温过低！请投入岩浆池复热");
        translationBuilder.add("artifact.aura_recovery.quenched_success", "嗤——霞光冲天！炼成 %s！");
        translationBuilder.add("artifact.aura_recovery.inscribed", "✦ 铭纹成功！飞剑已习得【%s】神通！");
        translationBuilder.add("artifact.aura_recovery.vanilla_awakened", "✦ 器韵觉醒！此剑已洗炼晋升为【%s】灵兵！");
        translationBuilder.add("artifact.aura_recovery.need_qi", "丹田灵气不足，无法催动飞剑神通！");

        // ---- 丹药品阶、副药性与提示 ----
        translationBuilder.add("pill.grade.aura_recovery.mortal", "凡品");
        translationBuilder.add("pill.grade.aura_recovery.spirit", "灵品");
        translationBuilder.add("pill.grade.aura_recovery.earth", "地品");
        translationBuilder.add("pill.grade.aura_recovery.heaven", "天品");
        translationBuilder.add("pill.grade.aura_recovery.innate", "先天");
        translationBuilder.add("tooltip.aura_recovery.pill.name_format", "%s · %s");
        translationBuilder.add("tooltip.aura_recovery.pill.grade", "品阶：%s（药效 %s×）");
        translationBuilder.add("tooltip.aura_recovery.pill.perfect_balance", "✦ 阴阳圆满 · 药力纯正");
        translationBuilder.add("tooltip.aura_recovery.pill.bonus_prefix", "✦ 副效：%s");
        translationBuilder.add("pill.bonus.aura_recovery.qi_gather", "蕴灵（额外回复灵气与修为）");
        translationBuilder.add("pill.bonus.aura_recovery.healing", "回春（额外疗伤与再生）");
        translationBuilder.add("pill.bonus.aura_recovery.body_temper", "护体（额外抗性与护盾）");
        translationBuilder.add("pill.bonus.aura_recovery.soul_nourish", "明神（夜视并祛除目盲眩晕）");
        translationBuilder.add("pill.bonus.aura_recovery.harmony", "调和（祛除剧毒凋零与虚弱）");
        translationBuilder.add("cultivation.pill.qi_gathering_used", "服下【%s】聚气丹：丹田灵气奔涌，修为精进！");
        translationBuilder.add("cultivation.pill.rejuvenation_used", "服下【%s】回春丹：生机盎然，伤势迅速愈合！");
        translationBuilder.add("cultivation.pill.body_tempering_used", "服下【%s】淬体丹：筋骨齐鸣，体魄如铜墙铁壁！");
        translationBuilder.add("cultivation.pill.soul_nourishing_used", "服下【%s】养魂丹：识海清明，灵台一片通透！");
        translationBuilder.add("cultivation.pill.harmony_used", "服下【%s】清心调和丹：百脉调畅，诸邪杂症尽去！");
        translationBuilder.add("cultivation.pill.foundation_used", "服下【%s】破境丹：磅礴药力冲刷经脉，修为大进！");

        // ---- 百草灵药（阴阳 + 主药性双维度）----
        translationBuilder.add("herb.yinyang.aura_recovery.pure_yin", "纯阴");
        translationBuilder.add("herb.yinyang.aura_recovery.minor_yin", "偏阴");
        translationBuilder.add("herb.yinyang.aura_recovery.balanced", "平和");
        translationBuilder.add("herb.yinyang.aura_recovery.minor_yang", "偏阳");
        translationBuilder.add("herb.yinyang.aura_recovery.pure_yang", "纯阳");
        translationBuilder.add("herb.property.aura_recovery.qi_gather", "蕴灵");
        translationBuilder.add("herb.property.aura_recovery.healing", "回复");
        translationBuilder.add("herb.property.aura_recovery.body_temper", "炼体");
        translationBuilder.add("herb.property.aura_recovery.soul_nourish", "养魂");
        translationBuilder.add("herb.property.aura_recovery.harmony", "调和");
        translationBuilder.add("tooltip.aura_recovery.herb.yinyang", "阴阳：%s (%s)");
        translationBuilder.add("tooltip.aura_recovery.herb.property", "药性：%s");
        translationBuilder.add("tooltip.aura_recovery.herb.chew_soul", "右键空手可直接嚼服，温养神魂并缓解晕眩反胃");
        translationBuilder.add("action.aura_recovery.herb.chew_soul", "嚼服灵草，清凉直透眉心（神魂 +%s）");
        translationBuilder.add("block.aura_recovery.spirit_gathering_grass", "聚灵草");

        // ---- 凡人入道、裂纹古玉佩与古仙残碑 ----
        translationBuilder.add("realm.aura_recovery.mortal", "凡人");
        translationBuilder.add("item.aura_recovery.cracked_jade_pendant", "裂纹古玉佩");
        translationBuilder.add("item.aura_recovery.cracked_jade_pendant.silent", "一块布满细纹的旧玉，入手微凉，看不出什么特别之处。");
        translationBuilder.add("item.aura_recovery.cracked_jade_pendant.warm", "旧玉握在掌心比寻常石块温润些许，裂纹深处似乎藏着一点微弱的青色。");
        translationBuilder.add("tooltip.aura_recovery.cracked_jade_pendant.line1", "一枚不知历经多少岁月的裂纹旧玉，质地奇异，不惧水火");
        translationBuilder.add("tooltip.aura_recovery.cracked_jade_pendant.line2", "贴身带着总觉得凉润称手，至于有无他用，尚不得而知");
        translationBuilder.add("cultivation.pendant.omen", "✦ 恍惚间耳畔掠过一声极轻的叹息，转瞬便被风吹散……");
        translationBuilder.add("cultivation.pendant.awaken", "✦ 「……过了这么久，我这一缕残魂居然还有幸能再度苏醒？」青玄残魂已自古玉中苏醒！按 [H] 或右键古玉佩与之对话。");
        translationBuilder.add("cultivation.pendant.reencounter", "箱底角落里躺着一块看着有些眼熟的裂纹旧玉……");
        translationBuilder.add("cultivation.pendant.drain_sensation.0", "眼前莫名恍惚了一瞬，像刚熬了个大夜似的，转眼却又清明了。");
        translationBuilder.add("cultivation.pendant.drain_sensation.1", "眉心轻轻一沉，掠过一阵说不清缘由的倦意……");
        translationBuilder.add("cultivation.pendant.drain_sensation.2", "太阳穴微微发凉，恍惚间像有谁在很远的地方轻叹了一声。");
        translationBuilder.add("cultivation.pendant.drain_sensation.3", "神思忽然空了一拍，回过神来时，四周却只有风声。");
        translationBuilder.add("cultivation.pendant.low_soul_dizzy", "神思一阵发虚，眼前微暗，似乎有什么东西在悄悄耗着你的精力……");
        translationBuilder.add("cultivation.h_key.unmet.0", "一阵清风拂过，四周安安静静，什么也没有。");
        translationBuilder.add("cultivation.h_key.unmet.1", "又是一阵微风吹过草叶，你四下望了望，还是只有风。");
        translationBuilder.add("cultivation.h_key.unmet.2", "山野静悄悄的……倒隐约觉得，这方天地间还有什么旧物没被翻出来。");
        translationBuilder.add("cultivation.h_key.carrying.0", "一阵清风掠过耳畔，隐约觉得好像有人欲言又止，但四周空无一物。");
        translationBuilder.add("cultivation.h_key.carrying.1", "你凝神静听，除了风声与自己的心跳，什么也没听见……只是眉心莫名凉了半分。");
        translationBuilder.add("cultivation.h_key.carrying.2", "似乎有一缕极轻的叹息卡在半空，还没飘到耳边就散了。");
        translationBuilder.add("cultivation.h_key.lost.0", "一阵微风拂过，夹杂着一声极轻的、像谁清了清嗓子似的动静……");
        translationBuilder.add("cultivation.h_key.lost.1", "你莫名觉得，自己好像把什么要紧的小玩意儿忘在哪个箱子里了……");
        translationBuilder.add("cultivation.h_key.lost.2", "「……咳。我说小家伙，你把我那块旧玉佩落进哪个箱底吃灰呢？」");
        translationBuilder.add("cultivation.h_key.lost.3", "「还按？连随身揣着的玉佩都能忘得一干二净，我睡了这么久头一回见着你这号人……」");
        translationBuilder.add("cultivation.h_key.lost.4", "「行行行，别敲了！我借几分气运挪个位置，下次在野外开箱时仔细瞧着点，再落下可别怪我念叨！」");
        translationBuilder.add("cultivation.remnant_soul.not_found", "一阵清风拂过，四周安安静静，什么也没有。");
        translationBuilder.add("cultivation.mortal.cannot_meditate", "你试着静心吐纳，却只觉思绪纷杂，一无所获……");
        translationBuilder.add("cultivation.mortal.need_awakening", "凡尘蒙昧，灵台未开，尚无从感应天地灵气……");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.mortal_title", "无字残卷");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.mortal_body_1", "凡尘蒙昧，灵台未开……");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.mortal_body_2", "山川旧迹间，似有微光未熄。");
        translationBuilder.add("cultivation.command.stage_set", "已将当前境界设为【%s】。");
        translationBuilder.add("block.aura_recovery.ancient_dao_stele", "古仙残碑");
        translationBuilder.add("block.aura_recovery.ancient_dao_stele.start", "你凝神静望残碑古篆，一缕微光悄然浮现……（请静立或盘坐碑前参悟）");
        translationBuilder.add("block.aura_recovery.ancient_dao_stele.comprehending", "碑文微光流转，静心参悟中…… [%s] %s%%");
        translationBuilder.add("block.aura_recovery.ancient_dao_stele.interrupted", "心神移离，碑文灵光悄然敛去……");
        translationBuilder.add("block.aura_recovery.ancient_dao_stele.enlightened", "✦ 一缕青色灵光汇入体内，周身顿觉轻盈清明，你已初窥天地灵气，正式踏入【炼气 · 前期】！");
        translationBuilder.add("block.aura_recovery.ancient_dao_stele.already_awakened", "古仙残碑泛起温和青光，与你体内道韵微微共鸣。");
        translationBuilder.add("block.aura_recovery.meditation_cushion.sat", "盘膝落座蒲团（再次右键或按 [Z] 入定运功，效率 +20%；[Shift] 起身）");
        translationBuilder.add("block.aura_recovery.meditation_cushion.sat_mortal", "你盘膝坐上蒲团，心绪渐趋宁静……（[Shift] 起身）");
        translationBuilder.add("block.aura_recovery.blood_clot_herb", "凝血草");
        translationBuilder.add("block.aura_recovery.clear_heart_orchid", "清心兰");
        translationBuilder.add("block.aura_recovery.mystic_licorice", "玄甘草");
        translationBuilder.add("block.aura_recovery.snow_lotus", "天山雪莲");
        translationBuilder.add("block.aura_recovery.crimson_lingzhi", "赤炎芝");

        // ---- 器修四器型法宝与动作连段/招架/五行连携 ----
        translationBuilder.add("key.aura_recovery.weapon_parry", "兵器招架 / 弹反");
        translationBuilder.add("item.aura_recovery.spirit_saber", "灵刀");
        translationBuilder.add("item.aura_recovery.spirit_spear", "灵枪");
        translationBuilder.add("item.aura_recovery.spirit_hammer", "灵锤");
        translationBuilder.add("tooltip.aura_recovery.artifact.name_element", "%s·%s灵%s");
        translationBuilder.add("tooltip.aura_recovery.artifact.combo.flying_sword", "武艺连段：斜撩 → 反挑 → 惊鸿横扫（三式回气涨剑势）");
        translationBuilder.add("tooltip.aura_recovery.artifact.combo.spirit_saber", "武艺连段：横斩 → 逆劈 → 裂地重劈（每击蓄积刀势）");
        translationBuilder.add("tooltip.aura_recovery.artifact.combo.spirit_spear", "武艺连段：点星直刺（枪尖甜区暴击）→ 横扫 → 挑龙浮空");
        translationBuilder.add("tooltip.aura_recovery.artifact.combo.spirit_hammer", "武艺连段：右摆 → 左抡 → 崩天重砸（碎控爆发）");
        translationBuilder.add("tooltip.aura_recovery.artifact.skill.flying_sword", "灵技：斩空剑气（逐刻飞行月牙波，斩落飞矢穿透群敌）");
        translationBuilder.add("tooltip.aura_recovery.artifact.skill.spirit_saber", "灵技：烈风踏斩（踏步倾泻刀势，劈出宽幅霸道刀芒）");
        translationBuilder.add("tooltip.aura_recovery.artifact.skill.spirit_spear", "灵技：游龙破阵突（持枪化龙冲锋穿阵，挑飞沿途强敌）");
        translationBuilder.add("tooltip.aura_recovery.artifact.skill.spirit_hammer", "灵技：撼岳崩山击（沉钧砸地，激发三重扩散震地波）");
        translationBuilder.add("artifact.aura_recovery.need_qi_realm", "需踏入【炼气期】开辟气海后方可催动灵气战技（左键三段连招与招架不受限）");
        translationBuilder.add("combat.aura_recovery.parry_perfect", "✦ 见招拆招 · 精准弹反！（无伤震反，剑势暴涨，敌露破绽）");
        translationBuilder.add("combat.aura_recovery.parry_counter_hit", "✦ 破招重创！（看破破绽 +50% 伤害）");
        translationBuilder.add("combat.aura_recovery.reaction.wildfire", "✦ 五行连携 ·【燎原爆燃】！");
        translationBuilder.add("combat.aura_recovery.reaction.frostblade", "✦ 五行连携 ·【寒锋破甲】（下次兵刃命中碎冰重创）！");
        translationBuilder.add("combat.aura_recovery.reaction.molten_break", "✦ 五行连携 ·【熔金碎甲】！");
        translationBuilder.add("combat.aura_recovery.reaction.vine_bind", "✦ 五行连携 ·【生机蔓缚】！");
        translationBuilder.add("combat.aura_recovery.reaction.earth_shatter", "✦ 五行连携 ·【崩岩碎击】！");
        translationBuilder.add("combat.aura_recovery.reaction.wind_swirl", "✦ 异灵根连携 ·【借风扩散】！");
        translationBuilder.add("combat.aura_recovery.reaction.electro_chain", "✦ 异灵根连携 ·【感电雷狱】！");
        translationBuilder.add("combat.aura_recovery.reaction.overload", "✦ 异灵根连携 ·【雷火超载】！");
        translationBuilder.add("combat.aura_recovery.reaction.cryo_shatter", "✦ 异灵根连携 ·【极寒碎冰】！");
        translationBuilder.add("cultivation.instinct.food_refine", "炼五谷精气化灵：灵气 +%s");
        translationBuilder.add("cultivation.golden_core.none", "未结丹");
        translationBuilder.add("cultivation.golden_core.low", "下品金丹");
        translationBuilder.add("cultivation.golden_core.mid", "中品金丹");
        translationBuilder.add("cultivation.golden_core.high", "上品金丹");
        translationBuilder.add("cultivation.golden_core.flawless", "无瑕金丹");
        translationBuilder.add("cultivation.golden_core.nine_turns", "九转金丹");
        translationBuilder.add("cultivation.golden_core.evaluated", "✦ 丹成九窍，灵光映照 —— 结得【%s】（被动吐纳回气 +%s）！");
        translationBuilder.add("cultivation.nascent_escape.title", "元婴出窍 · 遁空保命");
        translationBuilder.add("cultivation.nascent_escape.subtitle", "肉身受创垂危，元婴化虹遁逃 8 秒，撑过此劫即可重塑肉身！");
        translationBuilder.add("cultivation.nascent_escape.reform_title", "元婴归窍 · 肉身重塑");
        translationBuilder.add("cultivation.nascent_escape.reform_subtitle", "耗损灵气重聚法体，恢复四成气血，暂入元气虚弱期");
        translationBuilder.add("pill.aura_recovery.saturation_warn", "体内药力尚有淤积（本次修为吸收 %s%%），可打坐运功、品饮茶盏或服清心调和丹炼化");
        translationBuilder.add("ornament.aura_recovery.tea_sip_digest", "轻啜灵茗，清气涤荡经脉，体内淤积药力化散不少");

        // ---- 剑修大道与古剑碑 ----
        translationBuilder.add("block.aura_recovery.ancient_sword_stele", "古剑碑");
        translationBuilder.add("sword.aura_recovery.realm.none", "未入剑心");
        translationBuilder.add("sword.aura_recovery.realm.none.desc", "尚未领悟剑心，可持剑历战或于山巅参悟古剑碑");
        translationBuilder.add("sword.aura_recovery.realm.glimpse", "剑心初窥");
        translationBuilder.add("sword.aura_recovery.realm.glimpse.desc", "草木皆剑：任意剑类均带剑气与 +10% 剑伤");
        translationBuilder.add("sword.aura_recovery.realm.formed", "剑心通明");
        translationBuilder.add("sword.aura_recovery.realm.formed.desc", "心若明镜：+22% 剑伤，自动净化失明/黑暗/反胃");
        translationBuilder.add("sword.aura_recovery.realm.lucid", "剑心澄澈");
        translationBuilder.add("sword.aura_recovery.realm.lucid.desc", "尘埃不染：+36% 剑伤，额外净化虚弱状态");
        translationBuilder.add("sword.aura_recovery.realm.immaculate", "剑心无垢");
        translationBuilder.add("sword.aura_recovery.realm.immaculate.desc", "万剑归宗：+55% 剑伤，满剑势解放剑意时召十二道飞剑齐发！");
        translationBuilder.add("sword.aura_recovery.intent.sharp", "锋锐剑意");
        translationBuilder.add("sword.aura_recovery.intent.sharp.desc", "一线破甲绝杀斩，贯穿 22 格直线上所有强敌");
        translationBuilder.add("sword.aura_recovery.intent.azure_lotus", "青莲剑意");
        translationBuilder.add("sword.aura_recovery.intent.azure_lotus.desc", "三环青莲剑域环斩，并回复自身气血");
        translationBuilder.add("sword.aura_recovery.intent.frost_thunder", "寒雷剑意");
        translationBuilder.add("sword.aura_recovery.intent.frost_thunder.desc", "引动天雷霜寒，锁定并冻结周遭最多 4 名强敌");
        translationBuilder.add("sword.aura_recovery.intent.righteous", "浩然剑意");
        translationBuilder.add("sword.aura_recovery.intent.righteous.desc", "金色正气剑域净化自身负面状态，对亡灵造成高额重创");
        translationBuilder.add("sword.aura_recovery.nurture_ready", "✦ 鞘中养剑已至圆满，出鞘首击将爆发「拔剑术」！");
        translationBuilder.add("sword.aura_recovery.momentum_full", "✦ 剑势已满！按主动功法键 [G] 解放剑意！");
        translationBuilder.add("sword.aura_recovery.resonance", "✦ 剑鸣嗡然！感应到附近强敌或剑碑，剑势 +%s");
        translationBuilder.add("sword.aura_recovery.sword_draw", "✦ 拔剑术！瞬斩爆发 +%s 剑气伤害");
        translationBuilder.add("sword.aura_recovery.unleash", "✦ 剑意解放 · [%s]！");
        translationBuilder.add("sword.aura_recovery.myriad_swords", "✦ 剑心无垢 · 万剑归宗！十二道剑光凌空齐发！");
        translationBuilder.add("sword.aura_recovery.intent_switched", "当前剑意已切换为 [%s]");
        translationBuilder.add("sword.aura_recovery.breakthrough.title", "剑心破境 · %s");
        translationBuilder.add("sword.aura_recovery.breakthrough.chat", "✦ 你心中剑意豁然贯通，剑心踏入 [%s]！");
        translationBuilder.add("sword.aura_recovery.command.info", "剑心：%s（感悟 %s）| 剑意：%s | 剑势：%s%% | 养剑：%s%%");
        translationBuilder.add("sword.aura_recovery.command.xp_set", "剑心感悟已设为 %s（当前境界：%s）");
        translationBuilder.add("block.aura_recovery.ancient_sword_stele.need_sword", "需手持剑类（本命飞剑或原版剑）方可参悟古剑碑");
        translationBuilder.add("block.aura_recovery.ancient_sword_stele.cooldown", "剑碑余韵未歇，请 %s 秒后再来参悟");
        translationBuilder.add("block.aura_recovery.ancient_sword_stele.start", "你握剑凝视古剑碑，碑上剑痕泛起清冷寒光……（静立或坐于蒲团上参悟）");
        translationBuilder.add("block.aura_recovery.ancient_sword_stele.comprehending", "剑痕入眼，剑心澄明…… [%s] %s%%");
        translationBuilder.add("block.aura_recovery.ancient_sword_stele.interrupted", "移步或收剑过早，剑碑共鸣悄然散去……");
        translationBuilder.add("block.aura_recovery.ancient_sword_stele.unlocked_intent", "✦ 古剑碑剑鸣大作！你领悟了 [%s]，剑心感悟 +%s！");
        translationBuilder.add("block.aura_recovery.ancient_sword_stele.enlightened", "✦ 观剑有所得，剑心感悟 +%s，剑势充盈！");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.sword_row", "剑道：%s · %s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.sword_tip_realm", "剑心：%s（感悟 %s / %s）");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.sword_tip_realm_max", "剑心：%s（圆满 · 感悟 %s）");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.sword_tip_intent", "当前剑意：%s（已悟 %s/4，点击切换）");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.sword_tip_gauges", "剑势：%s%%  |  养剑：%s%%（满剑势按 G 解放）");

        // ---- 体修大道与 2×2×2 灵药浴桶 ----
        translationBuilder.add("block.aura_recovery.medicinal_bath_tub", "灵药浴桶");
        translationBuilder.add("body.aura_recovery.realm.mortal", "凡胎");
        translationBuilder.add("body.aura_recovery.realm.mortal.desc", "肉身尚未淬炼，可通过药浴、空手实战或极端环境抗压打熬筋骨");
        translationBuilder.add("body.aura_recovery.realm.iron_skin", "铜皮铁骨");
        translationBuilder.add("body.aura_recovery.realm.iron_skin.desc", "空手重拳 +2.5 伤与破甲，水下闭气大幅延长");
        translationBuilder.add("body.aura_recovery.realm.bone_resonance", "筋骨齐鸣");
        translationBuilder.add("body.aura_recovery.realm.bone_resonance.desc", "空手重拳 +5 伤；解锁「开山拳」(空手潜行右键震碎 1×2×2 岩壁)");
        translationBuilder.add("body.aura_recovery.realm.marrow_wash", "洗髓换血");
        translationBuilder.add("body.aura_recovery.realm.marrow_wash.desc", "空手重拳 +8 伤；开山拳扩大至 3×3×2；重伤触发气血沸腾");
        translationBuilder.add("body.aura_recovery.realm.indestructible", "金刚不坏");
        translationBuilder.add("body.aura_recovery.realm.indestructible.desc", "空手重拳 +11.5 伤；开山拳扩大至 3×3×4；烈火岩浆难伤其身");
        translationBuilder.add("body.aura_recovery.realm.body_saint", "肉身成圣");
        translationBuilder.add("body.aura_recovery.realm.body_saint.desc", "空手重拳 +16 伤；开山拳扩大至 5×5×5，徒手崩山裂石！");
        translationBuilder.add("body.aura_recovery.blood_qi_full", "✦ 血气战意已满！空手按 [G] 释放「崩山震地击 + 金刚霸体」！");
        translationBuilder.add("body.aura_recovery.blood_surge", "✦ 气血沸腾！危急关头体魄自护，获赠护体吸收与回春！");
        translationBuilder.add("body.aura_recovery.quake_unleash", "✦ 崩山震地击！金刚霸体护身，撼岳震敌！");
        translationBuilder.add("body.aura_recovery.shatter_fist", "✦ 开山拳！拳风震碎前方 %s 块岩土！");
        translationBuilder.add("body.aura_recovery.breakthrough.title", "肉身破境 · %s");
        translationBuilder.add("body.aura_recovery.breakthrough.chat", "✦ 筋骨轰鸣，气血如龙！你的肉身正式踏入 [%s]！");
        translationBuilder.add("body.aura_recovery.command.info", "肉身：%s（淬炼度 %s）| 血气：%s%% | 药浴余韵：%s 秒");
        translationBuilder.add("body.aura_recovery.command.xp_set", "肉身淬炼度已设为 %s（当前境界：%s）");
        translationBuilder.add("block.aura_recovery.medicinal_bath_tub.water_full", "浴桶清水已满，可投入药渣、灵草或淬体丹熬汤");
        translationBuilder.add("block.aura_recovery.medicinal_bath_tub.water_added", "已向灵药浴桶注水（%s / %s 桶）");
        translationBuilder.add("block.aura_recovery.medicinal_bath_tub.need_water", "请先向浴桶注入至少 2 桶清水再投药");
        translationBuilder.add("block.aura_recovery.medicinal_bath_tub.herb_full", "此锅药汤药力已达极浓（90 秒），快入桶泡澡吧！");
        translationBuilder.add("block.aura_recovery.medicinal_bath_tub.herb_added", "药材入汤！药力充盈（%s / %s 秒）");
        translationBuilder.add("block.aura_recovery.medicinal_bath_tub.herb_added_balanced", "✦ 阴阳调和完美药汤！（%s / %s 秒，导气吸收大幅提升）");
        translationBuilder.add("block.aura_recovery.medicinal_bath_tub.status_need_water", "灵药浴桶：清水 %s/%s 桶（请先用水桶注水）");
        translationBuilder.add("block.aura_recovery.medicinal_bath_tub.status_need_heat", "灵药浴桶：清水 %s/%s 桶 | 药力 %s 秒（请在桶底生火/篝火/岩浆块加热）");
        translationBuilder.add("block.aura_recovery.medicinal_bath_tub.status_need_herb", "灵药浴桶：清水 %s/%s 桶（已加热，请投入药渣、灵草或淬体丹）");
        translationBuilder.add("block.aura_recovery.medicinal_bath_tub.status_ready", "灵药浴桶：热汤沸腾！剩余药力 %s 秒（站入桶中随药气冲关潜行/右键导气）");
        translationBuilder.add("body.aura_recovery.bath_surge_prompt", "✦ 药气冲关！立刻按 [Shift] 潜行凝神或右键桶壁导气炼骨！");
        translationBuilder.add("body.aura_recovery.bath_channel_ok", "✦ 导气炼骨成功！肉身淬炼 +%s（剩余药力 %s 秒）");
        translationBuilder.add("body.aura_recovery.bath_channel_perfect", "✦ 阴阳完美导气！筋骨齐鸣 +%s（剩余药力 %s 秒）");
        translationBuilder.add("body.aura_recovery.bath_missed", "未及时导气，药力随热气散逸……（剩余药力 %s 秒）");
        translationBuilder.add("body.aura_recovery.bath_complete", "✦ 一锅药浴圆满吸尽！获得 5 分钟「药浴余韵」，外出战斗、开山或抗压双倍淬体！");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.body_row", "体道：%s · 血气%s%%");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.body_tip_realm", "肉身：%s（淬炼度 %s / %s）");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.body_tip_realm_max", "肉身：%s（大成 · 淬炼度 %s）");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.body_tip_gauges", "血气：%s%%  |  药浴余韵：%s 秒（空手满血气按 G，潜行右键开山拳）");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.tab_realm", "境界篇");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.tab_sword", "剑道篇");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.tab_body", "体道篇");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.tab_techniques", "功法篇");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.sword_page_left", "剑心 · 剑势");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.sword_page_right", "剑意流派");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.sword_bonus", "剑伤加成：+%s%%");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.sword_momentum", "剑势：%s%%");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.sword_nurture", "养剑：%s%%");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.sword_hint", "满剑势按 [G] 解放");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.intent_active", "当前已御使此剑意");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.intent_click", "点击切换为此剑意");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.intent_locked", "未领悟（持剑参悟古剑碑解锁）");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.body_page_left", "肉身 · 血气");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.body_page_right", "体修秘术");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.body_blood_qi", "战意血气：%s%%");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.body_afterglow", "药浴余韵：%s 秒");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.body_fist", "空手重拳：+%s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.body_shatter", "开山拳：%s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.body_hint_1", "空手满血气 [G] 震地");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.body_hint_2", "空手潜行右键 开山拳");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.body_hint_3", "2×2×2浴桶 药浴淬体");

        // ---- 灵植修与灵酿（蕴灵沃土 + 年份灵草 + 灵酿酒坛 + 灵酒葫芦） ----
        translationBuilder.add("block.aura_recovery.spirit_soil", "蕴灵沃土");
        translationBuilder.add("block.aura_recovery.brewing_jar", "灵酿酒坛");
        translationBuilder.add("item.aura_recovery.spirit_wine_gourd", "灵酒葫芦");
        translationBuilder.add("planting.aura_recovery.herb_age.wild", "凡株");
        translationBuilder.add("planting.aura_recovery.herb_age.ten_year", "十年份");
        translationBuilder.add("planting.aura_recovery.herb_age.hundred_year", "百年份");
        translationBuilder.add("planting.aura_recovery.herb_age.thousand_year", "千年份");
        translationBuilder.add("planting.aura_recovery.aged_herb_name", "%s·%s");
        translationBuilder.add("tooltip.aura_recovery.herb.age", "年份：%s（入丹品阶评分 +%s）");
        translationBuilder.add("planting.aura_recovery.soil_full_fertility", "此方蕴灵沃土肥力已满（3/3）");
        translationBuilder.add("planting.aura_recovery.soil_fertilized", "已追施灵肥！当前沃土肥力：%s / 3");
        translationBuilder.add("planting.aura_recovery.soil_status_empty", "蕴灵沃土：肥力 %s/3（可栽种六大灵草，用药渣/灵石追肥）");
        translationBuilder.add("planting.aura_recovery.soil_status_herb", "灵植：%s | 肥力 %s/3（追肥并配合水土/聚灵阵可冲破百千年瓶颈）");
        translationBuilder.add("planting.aura_recovery.soil_status_herb_eco", "✦ 水土相宜！灵植：%s | 肥力 %s/3（潜行空手右键可留根采收）");
        translationBuilder.add("planting.aura_recovery.wine.peach_blossom", "桃花醉");
        translationBuilder.add("planting.aura_recovery.wine.peach_blossom.desc", "灵桃佳酿：回气疗伤，轻身迅捷");
        translationBuilder.add("planting.aura_recovery.wine.azure_sword", "青莲剑酒");
        translationBuilder.add("planting.aura_recovery.wine.azure_sword.desc", "酒剑仙佳酿：豪饮立涨剑势并精进剑心！");
        translationBuilder.add("planting.aura_recovery.wine.blazing_tiger", "烈阳虎骨酒");
        translationBuilder.add("planting.aura_recovery.wine.blazing_tiger.desc", "体修烈酒：沸腾战意血气，赋予刚猛力量与抗性！");
        translationBuilder.add("planting.aura_recovery.wine.clear_heart", "百草清心酿");
        translationBuilder.add("planting.aura_recovery.wine.clear_heart.desc", "涤荡诸般负面状态，充盈灵气、清目凝神");
        translationBuilder.add("planting.aura_recovery.wine.immortal_nectar", "仙家琼浆");
        translationBuilder.add("planting.aura_recovery.wine.immortal_nectar.desc", "百千年宝药精酿：大幅增进修为与灵气！");
        translationBuilder.add("planting.aura_recovery.gourd_named", "%s·%s葫芦");
        translationBuilder.add("planting.aura_recovery.gourd_empty_use", "葫芦已空，对准成酒的【灵酿酒坛】右键即可灌装");
        translationBuilder.add("planting.aura_recovery.gourd_mismatch", "葫芦内尚存其他灵酒，请先饮尽再灌装新酒");
        translationBuilder.add("planting.aura_recovery.gourd_full", "灵酒葫芦已满（8/8 口）");
        translationBuilder.add("planting.aura_recovery.gourd_filled", "✦ 酒香四溢！已灌入 [%s·%s]（当前 %s/8 口）");
        translationBuilder.add("planting.aura_recovery.jar_not_ready", "坛中尚无酿成的灵酒");
        translationBuilder.add("planting.aura_recovery.jar_sealed_hint", "红绸封坛发酵中，空手右键可查看进度或揭封开坛");
        translationBuilder.add("planting.aura_recovery.jar_use_gourd", "美酒已成！请用【灵酒葫芦】右键灌装，或空手右键直接捧坛畅饮");
        translationBuilder.add("planting.aura_recovery.jar_water_already", "坛中已注满清泉，请投入灵桃、灵草或灵石引子");
        translationBuilder.add("planting.aura_recovery.jar_water_ok", "清泉入坛！请投入 1~3 份灵桃/灵草/灵石，随后空手右键封坛");
        translationBuilder.add("planting.aura_recovery.jar_need_water", "请先用水桶向酒坛注入清泉");
        translationBuilder.add("planting.aura_recovery.jar_ingredients_full", "坛中酒料已满（3/3），请空手右键盖上红绸封坛发酵！");
        translationBuilder.add("planting.aura_recovery.jar_added_ingredient", "酒料入坛（%s/3，主韵：%s），可继续添料或空手右键封坛");
        translationBuilder.add("planting.aura_recovery.jar_empty_hint", "灵酿酒坛：先倒入一桶水，再投入灵桃/灵草，空手右键红绸封坛");
        translationBuilder.add("planting.aura_recovery.jar_sealed_start", "✦ 红绸泥封已成！正在酿造 [%s]（阴凉地窖或聚灵阵内可加速陈酿升品）");
        translationBuilder.add("planting.aura_recovery.jar_fermenting", "坛中 [%s] 正在发酵醇化……（%s%%）");
        translationBuilder.add("planting.aura_recovery.jar_unsealed_ready", "✦ 拍开泥封，十里酒香！[%s·%s] 已成（共 %s 口，可用葫芦灌装）");
        translationBuilder.add("planting.aura_recovery.jar_drank_sip", "捧坛痛饮一口！（坛中还剩 %s 口）");
        translationBuilder.add("planting.aura_recovery.jar_drank_last", "坛中最后一滴佳酿已饮尽！");
        translationBuilder.add("planting.aura_recovery.wine_drank", "✦ 仰头畅饮一口 [%s·%s]，酒力化作灵韵流转周身！");
        translationBuilder.add("planting.aura_recovery.wine_tipsy", "✦ 连饮数口，醉步微醺！触发「醉仙护体」吸收与抗伤！");
        translationBuilder.add("tooltip.aura_recovery.gourd.empty", "空葫芦（对准成酒的灵酿酒坛右键灌装，容量 8 口）");
        translationBuilder.add("tooltip.aura_recovery.gourd.wine", "盛装：%s·%s（剩余 %s / %s 口）");

        // ---- 器修百工雅器、一器一艺手作与成器题铭赐名 ----
        translationBuilder.add("block.aura_recovery.guqin", "古琴");
        translationBuilder.add("item.aura_recovery.jade_flute", "玉笛");
        translationBuilder.add("item.aura_recovery.spirit_fan", "折扇");
        translationBuilder.add("artifact.aura_recovery.not_enough_qi", "丹田灵气不足，难以催动法宝灵韵！");
        translationBuilder.add("artifact.aura_recovery.artisan_missing_materials", "耗材或灵石不足，无法成器！");
        translationBuilder.add("artifact.aura_recovery.artisan_crafted", "✦ 匠心巧制，制成 [%s] %s！");
        translationBuilder.add("artifact.aura_recovery.named_ok", "✦ 已为器物题铭落款：【%s】");
        translationBuilder.add("artifact.aura_recovery.name_cleared", "✦ 已拭去落款，恢复朴素原名：【%s】");
        translationBuilder.add("artifact.aura_recovery.music_resonance", "✦ 雅乐共鸣！清音涤荡四方，灵气回涌、同伴回春！");
        translationBuilder.add("artifact.aura_recovery.resonance_harmony", "✦ 太和清音！谐律盈满，灵气回涌、百脉涤清！");
        translationBuilder.add("artifact.aura_recovery.resonance_dissonance", "✦ 变徵破阵！铮杀裂律化作音刃，震碎飞矢、重创群敌！");
        translationBuilder.add("artifact.aura_recovery.resonance_dual", "✦ 宫移羽换 · 刚柔并济！清音护体与破阵杀音同刻齐发！");
        translationBuilder.add("artifact.aura_recovery.sonic_cast_boosted", "✦ 仙音余韵加持：护佑 +%s%% ｜ 破阵音波 +%s%%");
        translationBuilder.add("tooltip.aura_recovery.instrument.skill_guqin", "器物妙用：可摆于 1×2 木案抚奏 · 潜行天音镇魂波");
        translationBuilder.add("tooltip.aura_recovery.instrument.skill_flute", "器物妙用：气息长音吹奏 · 潜行裂空清风引");
        translationBuilder.add("tooltip.aura_recovery.guqin.controls", "对桌面右键安放古琴 | 空中右键抚奏 | 潜行右键天音震波");
        translationBuilder.add("tooltip.aura_recovery.instrument.controls", "右键开启底栏演奏 | 潜行右键瞬发音杀神通");
        translationBuilder.add("tooltip.aura_recovery.spirit_fan.skill", "御风妙用：低头振风冲霄缓降 · 平视罡风吹敌反矢");
        translationBuilder.add("tooltip.aura_recovery.spirit_fan.controls", "低头脚下右键振风升空 | 平视右键罡风破敌（潜行触发铭刻符纹）");
        translationBuilder.add("screen.aura_recovery.artisan.title", "刻刀架 · 百工造物");
        translationBuilder.add("screen.aura_recovery.artisan.max_grade", "境界上限：%s");
        translationBuilder.add("screen.aura_recovery.artisan.select_type", "选择造物：");
        translationBuilder.add("screen.aura_recovery.artisan.select_element", "引灵倾向：");
        translationBuilder.add("screen.aura_recovery.artisan.pure_short", "纯净");
        translationBuilder.add("screen.aura_recovery.artisan.cost_short.guqin", "需：2木板+3线+1灵石");
        translationBuilder.add("screen.aura_recovery.artisan.cost_short.jade_flute", "需：2竹/木板+1灵石");
        translationBuilder.add("screen.aura_recovery.artisan.cost_short.spirit_fan", "需：2鹤羽/符纸/纸+2竹/棍+1灵石");
        translationBuilder.add("screen.aura_recovery.artisan.lack_mats_btn", "背包耗材或灵石不足");
        translationBuilder.add("screen.aura_recovery.artisan.guqin_header", "斫琴 · 张丝调轸（点 -/+ 或滚轮听音校弦）");
        translationBuilder.add("screen.aura_recovery.artisan.guqin_finish_perfect", "✦ 五弦谐鸣 · 定弦成琴！");
        translationBuilder.add("screen.aura_recovery.artisan.guqin_finish_tune", "请将五弦调入中心金徽（尚偏 %s 音）");
        translationBuilder.add("screen.aura_recovery.artisan.flute_header", "制笛 · 度尺开孔（已凿 %s / %s 孔）");
        translationBuilder.add("screen.aura_recovery.artisan.flute_hint", "对准管身金标依次点击，凿出吹孔与五枚音孔");
        translationBuilder.add("screen.aura_recovery.artisan.reset_blank", "换料重凿");
        translationBuilder.add("screen.aura_recovery.artisan.fan_header_ribs", "糊扇 · 穿铆展骨（已展开 %s / %s 骨）");
        translationBuilder.add("screen.aura_recovery.artisan.fan_header_paint", "糊扇 · 扇面挥毫（左键拖拽点染丹青）");
        translationBuilder.add("screen.aura_recovery.artisan.fan_drag_hint", "按住左键从左向右划过扇弧，展开九根竹扇骨");
        translationBuilder.add("screen.aura_recovery.artisan.fan_need_ink", "请在扇面上至少挥毫 %s 笔再收扇");
        translationBuilder.add("screen.aura_recovery.artisan.fan_finish", "✦ 丹青已成 · 收扇成器！");
        translationBuilder.add("screen.aura_recovery.naming.title", "器成题铭（可选）");
        translationBuilder.add("screen.aura_recovery.naming.title_rename", "重题名号 / 抹去落款");
        translationBuilder.add("screen.aura_recovery.naming.grade_badge", "品阶：%s");
        translationBuilder.add("screen.aura_recovery.naming.placeholder", "输入自定义名号（可留空）");
        translationBuilder.add("screen.aura_recovery.naming.confirm", "题铭赐名");
        translationBuilder.add("screen.aura_recovery.naming.clear", "恢复原名");
        translationBuilder.add("screen.aura_recovery.naming.cancel", "取消");
        translationBuilder.add("screen.aura_recovery.naming.skip", "保持原名");
        translationBuilder.add("screen.aura_recovery.instrument.title_guqin", "古琴");
        translationBuilder.add("screen.aura_recovery.instrument.title_flute", "玉笛");
        translationBuilder.add("screen.aura_recovery.instrument.gauge_harmony", "谐");
        translationBuilder.add("screen.aura_recovery.instrument.gauge_dissonance", "铮");
        translationBuilder.add("screen.aura_recovery.instrument.interval.open", "起调立宫 +%s");
        translationBuilder.add("screen.aura_recovery.instrument.interval.octave", "清浊八度 +%s");
        translationBuilder.add("screen.aura_recovery.instrument.interval.fifth_fourth", "宫徵相生 +%s");
        translationBuilder.add("screen.aura_recovery.instrument.interval.third_sixth", "三六和雅 +%s");
        translationBuilder.add("screen.aura_recovery.instrument.interval.stepwise", "流云顺阶 +%s");
        translationBuilder.add("screen.aura_recovery.instrument.interval.repeat_grace", "吟猱余韵 +%s");
        translationBuilder.add("screen.aura_recovery.instrument.interval.tritone", "变徵裂帛 +%s");
        translationBuilder.add("screen.aura_recovery.instrument.interval.semitone", "半音相激 +%s");
        translationBuilder.add("screen.aura_recovery.instrument.interval.major_seventh", "寒芒刺调 +%s");
        translationBuilder.add("screen.aura_recovery.instrument.interval.wide_leap", "惊弦破阵 +%s");
        translationBuilder.add("screen.aura_recovery.instrument.interval.minor_seventh", "激越促调 +%s");
        translationBuilder.add("screen.aura_recovery.instrument.cam_hint", "按住右键转视角 · Esc 收手");
        translationBuilder.add("screen.aura_recovery.instrument.mode_pentatonic", "五声音阶 [Tab]");
        translationBuilder.add("screen.aura_recovery.instrument.mode_diatonic", "全音阶 (+Shift#) [Tab]");
        translationBuilder.add("screen.aura_recovery.instrument.octave.0", "高");
        translationBuilder.add("screen.aura_recovery.instrument.octave.1", "中");
        translationBuilder.add("screen.aura_recovery.instrument.octave.2", "低");

        // ---- 物品组 ----
        translationBuilder.add("itemGroup.aura_recovery.functional_blocks", "灵气复苏 · 功能方块");
        translationBuilder.add("itemGroup.aura_recovery.natural_blocks", "灵气复苏 · 自然方块");
        translationBuilder.add("itemGroup.aura_recovery.building_blocks", "灵气复苏 · 建筑方块");
        translationBuilder.add("itemGroup.aura_recovery.tools", "灵气复苏 · 工具与器物");
        translationBuilder.add("itemGroup.aura_recovery.ores", "灵气复苏 · 矿石灵脉");
        translationBuilder.add("itemGroup.aura_recovery.raw_materials", "灵气复苏 · 原材料");
        translationBuilder.add("itemGroup.aura_recovery.techniques", "灵气复苏 · 功法秘籍");
        translationBuilder.add("itemGroup.aura_recovery.food_and_pills", "灵气复苏 · 灵食丹药");

        // ---- 青崖剑冢 · 封脉守剑人 & 世界纪元 ----
        translationBuilder.add("generator.aura_recovery.jiuzhou", "九州");
        translationBuilder.add("biome.aura_recovery.azure_cliff_sword_grave", "青崖剑冢");
        translationBuilder.add("block.aura_recovery.crimson_maple_leaves", "青崖丹枫叶");
        translationBuilder.add("block.aura_recovery.crimson_maple_sapling", "青崖丹枫树苗");
        translationBuilder.add("block.aura_recovery.crimson_maple_log", "丹枫原木");
        translationBuilder.add("block.aura_recovery.crimson_maple_wood", "丹枫木");
        translationBuilder.add("block.aura_recovery.stripped_crimson_maple_log", "去皮丹枫原木");
        translationBuilder.add("block.aura_recovery.stripped_crimson_maple_wood", "去皮丹枫木");
        translationBuilder.add("block.aura_recovery.crimson_maple_planks", "丹枫木板");
        translationBuilder.add("block.aura_recovery.crimson_maple_stairs", "丹枫木楼梯");
        translationBuilder.add("block.aura_recovery.crimson_maple_slab", "丹枫木台阶");
        translationBuilder.add("block.aura_recovery.crimson_maple_fence", "丹枫木栅栏");
        translationBuilder.add("block.aura_recovery.crimson_maple_fence_gate", "丹枫木栅栏门");
        translationBuilder.add("block.aura_recovery.crimson_maple_door", "丹枫木门");
        translationBuilder.add("block.aura_recovery.crimson_maple_trapdoor", "丹枫木活板门");
        translationBuilder.add("block.aura_recovery.crimson_maple_button", "丹枫木按钮");
        translationBuilder.add("block.aura_recovery.crimson_maple_pressure_plate", "丹枫木压力板");
        translationBuilder.add("block.aura_recovery.ancient_cypress_leaves", "古柏树叶");
        translationBuilder.add("block.aura_recovery.ancient_cypress_sapling", "古柏树苗");
        translationBuilder.add("block.aura_recovery.ancient_cypress_log", "古柏原木");
        translationBuilder.add("block.aura_recovery.ancient_cypress_wood", "古柏木");
        translationBuilder.add("block.aura_recovery.stripped_ancient_cypress_log", "去皮古柏原木");
        translationBuilder.add("block.aura_recovery.stripped_ancient_cypress_wood", "去皮古柏木");
        translationBuilder.add("block.aura_recovery.ancient_cypress_planks", "古柏木板");
        translationBuilder.add("block.aura_recovery.ancient_cypress_stairs", "古柏木楼梯");
        translationBuilder.add("block.aura_recovery.ancient_cypress_slab", "古柏木台阶");
        translationBuilder.add("block.aura_recovery.ancient_cypress_fence", "古柏木栅栏");
        translationBuilder.add("block.aura_recovery.ancient_cypress_fence_gate", "古柏木栅栏门");
        translationBuilder.add("block.aura_recovery.ancient_cypress_door", "古柏木门");
        translationBuilder.add("block.aura_recovery.ancient_cypress_trapdoor", "古柏木活板门");
        translationBuilder.add("block.aura_recovery.ancient_cypress_button", "古柏木按钮");
        translationBuilder.add("block.aura_recovery.ancient_cypress_pressure_plate", "古柏木压力板");
        translationBuilder.add("block.aura_recovery.cracked_drought_soil", "龟裂旱土");
        translationBuilder.add("block.aura_recovery.withered_vein_stone", "枯脉灰岩");
        translationBuilder.add("block.aura_recovery.frost_sha_stone", "寒煞玄石");
        translationBuilder.add("block.aura_recovery.mossy_spirit_stone", "青苔灵石");
        translationBuilder.add("block.aura_recovery.danxia_red_rock", "丹霞赤岩");
        translationBuilder.add("block.aura_recovery.cangming_slate", "沧溟海玄石");
        translationBuilder.add("block.aura_recovery.spirit_willow_leaves", "云梦灵柳叶");
        translationBuilder.add("block.aura_recovery.spirit_willow_vines", "云梦垂柳丝");
        translationBuilder.add("block.aura_recovery.spirit_willow_sapling", "云梦灵柳树苗");
        translationBuilder.add("block.aura_recovery.spirit_willow_log", "灵柳原木");
        translationBuilder.add("block.aura_recovery.spirit_willow_wood", "灵柳木");
        translationBuilder.add("block.aura_recovery.stripped_spirit_willow_log", "去皮灵柳原木");
        translationBuilder.add("block.aura_recovery.stripped_spirit_willow_wood", "去皮灵柳木");
        translationBuilder.add("block.aura_recovery.spirit_willow_planks", "灵柳木板");
        translationBuilder.add("block.aura_recovery.spirit_willow_stairs", "灵柳木楼梯");
        translationBuilder.add("block.aura_recovery.spirit_willow_slab", "灵柳木台阶");
        translationBuilder.add("block.aura_recovery.spirit_willow_fence", "灵柳木栅栏");
        translationBuilder.add("block.aura_recovery.spirit_willow_fence_gate", "灵柳木栅栏门");
        translationBuilder.add("block.aura_recovery.spirit_willow_door", "灵柳木门");
        translationBuilder.add("block.aura_recovery.spirit_willow_trapdoor", "灵柳木活板门");
        translationBuilder.add("block.aura_recovery.spirit_willow_button", "灵柳木按钮");
        translationBuilder.add("block.aura_recovery.spirit_willow_pressure_plate", "灵柳木压力板");
        translationBuilder.add("biome.aura_recovery.withered_vein_wastes", "枯脉荒原");
        translationBuilder.add("biome.aura_recovery.qinglin_drought_valley", "青霖旱谷");
        translationBuilder.add("biome.aura_recovery.misty_bamboo_woods", "幽篁古林");
        translationBuilder.add("biome.aura_recovery.frost_sha_ruins", "寒煞灵墟");
        translationBuilder.add("biome.aura_recovery.danxia_crimson_peaks", "丹霞赤峰");
        translationBuilder.add("biome.aura_recovery.yunmeng_mist_marsh", "云梦烟泽");
        translationBuilder.add("biome.aura_recovery.cangming_pine_sea", "沧溟松涛");
        translationBuilder.add("biome.aura_recovery.youwu_mist_cypress", "幽雾古柏林");

        // 九州舆图与开局择州 UI
        translationBuilder.add("screen.aura_recovery.jiuzhou_origin.title", "九州舆图 · 入世择州");
        translationBuilder.add("screen.aura_recovery.jiuzhou_origin.header", "《九州舆图 · 入世择州》");
        translationBuilder.add("screen.aura_recovery.jiuzhou_origin.confirm", "✦ 踏入此州 · 开启仙途");
        translationBuilder.add("screen.aura_recovery.jiuzhou_origin.faction_label", "出身势力（未来扩展）");
        translationBuilder.add("screen.aura_recovery.jiuzhou_origin.faction_default", "一介散修 · 暂待开宗");
        translationBuilder.add("screen.aura_recovery.jiuzhou_origin.constitution_label", "先天体质（未来扩展）");
        translationBuilder.add("screen.aura_recovery.jiuzhou_origin.constitution_default", "凡胎俗骨 · 暂待洗髓");
        translationBuilder.add("jiuzhou.origin.arrived_title", "✦ 踏足【%s】· 灵途初启");

        translationBuilder.add("jiuzhou.region.qingya.dir", "中州");
        translationBuilder.add("jiuzhou.region.qingya.name", "青崖州");
        translationBuilder.add("jiuzhou.region.qingya.title", "剑冢孤峰 · 环山桃源");
        translationBuilder.add("jiuzhou.region.qingya.desc", "九州腹心之地，平野开阔、剑峰入云，群山深处藏有世外桃源大谷与青崖古宗遗迹。");
        translationBuilder.add("jiuzhou.region.qingya.tags", "古剑冢|桃源谷|青崖宗");

        translationBuilder.add("jiuzhou.region.xuanshuang.dir", "正北");
        translationBuilder.add("jiuzhou.region.xuanshuang.name", "玄霜州");
        translationBuilder.add("jiuzhou.region.xuanshuang.title", "寒煞灵墟 · 极北冻原");
        translationBuilder.add("jiuzhou.region.xuanshuang.desc", "末法寒煞郁结的北境高寒之地，玄石覆雪、朔风凛冽，蕴藏珍稀寒系灵材。");
        translationBuilder.add("jiuzhou.region.xuanshuang.tags", "寒煞玄石|极北雪原");

        translationBuilder.add("jiuzhou.region.cangming.dir", "东北");
        translationBuilder.add("jiuzhou.region.cangming.name", "沧溟州");
        translationBuilder.add("jiuzhou.region.cangming.title", "古松寒林 · 雪峰连绵");
        translationBuilder.add("jiuzhou.region.cangming.desc", "广袤针叶林海与雪覆群峰交错，地势苍茫辽阔，矿脉丰厚。");
        translationBuilder.add("jiuzhou.region.cangming.tags", "苍松林海|矿脉雪峰");

        translationBuilder.add("jiuzhou.region.youhuang.dir", "正东");
        translationBuilder.add("jiuzhou.region.youhuang.name", "幽篁州");
        translationBuilder.add("jiuzhou.region.youhuang.title", "水墨竹海 · 青苔灵涧");
        translationBuilder.add("jiuzhou.region.youhuang.desc", "修竹古柏成海、青苔灵石遍布溪涧，最宜散修隐居结庐与采药悟道。");
        translationBuilder.add("jiuzhou.region.youhuang.tags", "幽篁竹海|青苔灵石");

        translationBuilder.add("jiuzhou.region.yunmeng.dir", "东南");
        translationBuilder.add("jiuzhou.region.yunmeng.name", "云梦州");
        translationBuilder.add("jiuzhou.region.yunmeng.title", "烟波大泽 · 灵木水乡");
        translationBuilder.add("jiuzhou.region.yunmeng.desc", "水网密布、烟雾缭绕的东南大泽，水木灵气偏润，草木繁盛。");
        translationBuilder.add("jiuzhou.region.yunmeng.tags", "烟波大泽|水木灵润");

        translationBuilder.add("jiuzhou.region.qinglin.dir", "正南");
        translationBuilder.add("jiuzhou.region.qinglin.name", "青霖州");
        translationBuilder.add("jiuzhou.region.qinglin.title", "龟裂旱谷 · 化龙古闻");
        translationBuilder.add("jiuzhou.region.qinglin.desc", "传闻曾有青蟒舍身降雨化龙的南方旱谷，龟裂旱土绵延，深山藏有古洞天。");
        translationBuilder.add("jiuzhou.region.qinglin.tags", "龟裂旱谷|化龙古闻");

        translationBuilder.add("jiuzhou.region.danxia.dir", "西南");
        translationBuilder.add("jiuzhou.region.danxia.name", "丹霞州");
        translationBuilder.add("jiuzhou.region.danxia.title", "赤岩丹峰 · 炽烈旱丘");
        translationBuilder.add("jiuzhou.region.danxia.desc", "赤红山岩如霞映日、地气燥烈，乃火阳修行与炼器采矿的绝佳去处。");
        translationBuilder.add("jiuzhou.region.danxia.tags", "赤岩丹峰|火阳地气");

        translationBuilder.add("jiuzhou.region.kumai.dir", "正西");
        translationBuilder.add("jiuzhou.region.kumai.name", "枯脉州");
        translationBuilder.add("jiuzhou.region.kumai.title", "枯脉荒原 · 裂谷纵横");
        translationBuilder.add("jiuzhou.region.kumai.desc", "上古大灵脉崩断后的广袤荒原，沙砾砂土交错、大地裂谷深邃，苍凉悲壮。");
        translationBuilder.add("jiuzhou.region.kumai.tags", "枯脉裂谷|古柏荒原");

        translationBuilder.add("jiuzhou.region.youwu.dir", "西北");
        translationBuilder.add("jiuzhou.region.youwu.name", "幽雾州");
        translationBuilder.add("jiuzhou.region.youwu.title", "古柏霜林 · 苍茫荒墟");
        translationBuilder.add("jiuzhou.region.youwu.desc", "介于北境寒墟与西荒枯脉之间的幽冷林墟，古木参天、雾霭沉沉。");
        translationBuilder.add("jiuzhou.region.youwu.tags", "古柏霜林|沉雾荒墟");
        translationBuilder.add("block.aura_recovery.azure_cliff_stele", "青崖残碑");
        translationBuilder.add("block.aura_recovery.sealed_vein_altar", "九锁封脉灵眼");
        translationBuilder.add("item.aura_recovery.vein_compass", "寻脉罗盘");
        translationBuilder.add("item.aura_recovery.azure_cliff_sword_token", "青崖残剑令");
        translationBuilder.add("entity.aura_recovery.sword_vein_guardian", "守脉剑傀 · 陆青崖");
        translationBuilder.add("entity.aura_recovery.sword_vein_guardian.boss_phase1", "守脉剑傀 · 浊气蒙尘");
        translationBuilder.add("entity.aura_recovery.sword_vein_guardian.boss_phase2", "青崖掌门 · 陆青崖（清明回光）");
        translationBuilder.add("entity.aura_recovery.sword_vein_guardian.awaken", "「……三百年了。既执剑叩阵，且出剑吧——让老夫验一验，这修仙大世究竟回来了几分！」");
        translationBuilder.add("entity.aura_recovery.sword_vein_guardian.phase2", "「浊气已散……青崖末代掌门陆青崖，便以生前「青崖三剑」，考校后辈！」");
        translationBuilder.add("entity.aura_recovery.sword_vein_guardian.staggered", "✦ 精准弹反！守脉剑傀浊气震散，陷入破防硬直！");
        translationBuilder.add("entity.aura_recovery.sword_vein_guardian.parry_clash", "✦ 剑锋相击！已连续弹反 %s 式，继续格挡破其连招！");
        translationBuilder.add("entity.aura_recovery.sword_vein_guardian.master_praise", "「好快的剑！连拆老夫数招，果真后生可畏！」");
        translationBuilder.add("entity.aura_recovery.sword_vein_guardian.shield_broken", "✦ 重剑破盾！盾牌被震开 5 秒，请善用走位或 [B] 弹反！");
        translationBuilder.add("entity.aura_recovery.sword_vein_guardian.art_1", "【青崖第一式 · 瞬步十字斩】");
        translationBuilder.add("entity.aura_recovery.sword_vein_guardian.art_2", "【青崖第二式 · 悬剑落雨】注意脚下金圈！");
        translationBuilder.add("entity.aura_recovery.sword_vein_guardian.art_3", "【青崖第三式 · 三叠连斩】听剑鸣举剑 [B] 连续弹反！");
        translationBuilder.add("entity.aura_recovery.sword_vein_guardian.defeated", "「好剑……大世果真回来了。这条青崖灵脉，便托付给后来人了。」");

        translationBuilder.add("block.aura_recovery.azure_cliff_stele.header.0", "【陆青崖封脉遗刻】");
        translationBuilder.add("block.aura_recovery.azure_cliff_stele.body.0", "“末法骤至，浊气蚀脉。老夫以九锁大阵封青崖灵眼于山腹，自化剑傀镇守。后世有缘剑修若至此，破阵斩傀，便还天地一缕生机。”");
        translationBuilder.add("block.aura_recovery.azure_cliff_stele.header.1", "【青崖山门残记】");
        translationBuilder.add("block.aura_recovery.azure_cliff_stele.body.1", "“崇明三十七年秋，山巅丹枫未落，灵泉却一夜枯竭。师兄弟们散入红尘，唯掌门独留剑冢。”");
        translationBuilder.add("block.aura_recovery.azure_cliff_stele.header.2", "【断剑冢铭文】");
        translationBuilder.add("block.aura_recovery.azure_cliff_stele.body.2", "“百剑埋骨于青崖，不求长生，只候春风再起、灵潮重涌之日。”");
        translationBuilder.add("block.aura_recovery.azure_cliff_stele.header.3", "【守脉弟子绝笔】");
        translationBuilder.add("block.aura_recovery.azure_cliff_stele.body.3", "“四柱锁脉阵核乃大阵根基，若力难硬撼掌门残躯，可先毁阵核，或以剑锋弹反其重斩。”");

        translationBuilder.add("block.aura_recovery.sealed_vein_altar.already_unsealed", "✦ 青崖灵眼已然解封，清冽灵泉正源源不断滋养四方。");
        translationBuilder.add("block.aura_recovery.sealed_vein_altar.guardian_active", "守脉剑傀已现身剑台，须先斩破其试炼！");

        translationBuilder.add("item.aura_recovery.vein_compass.wrong_dim", "寻脉罗盘仅在主世界可感应上古灵脉气机。");
        translationBuilder.add("item.aura_recovery.vein_compass.not_found", "罗盘指针微颤，方圆千里内未感应到被封印的上古灵脉。");
        translationBuilder.add("item.aura_recovery.vein_compass.found", "✦ 寻脉定穴：最近的「九锁封脉古洞」位于 %s，约 %s 格外。");
        translationBuilder.add("item.aura_recovery.azure_cliff_sword_token.used", "✦ 炼化青崖残剑令，一缕苍茫剑意涌入丹田，修为与剑心大进！");
        translationBuilder.add("compass.aura_recovery.dir.north", "正北方");
        translationBuilder.add("compass.aura_recovery.dir.northeast", "东北方");
        translationBuilder.add("compass.aura_recovery.dir.east", "正东方");
        translationBuilder.add("compass.aura_recovery.dir.southeast", "东南方");
        translationBuilder.add("compass.aura_recovery.dir.south", "正南方");
        translationBuilder.add("compass.aura_recovery.dir.southwest", "西南方");
        translationBuilder.add("compass.aura_recovery.dir.west", "正西方");
        translationBuilder.add("compass.aura_recovery.dir.northwest", "西北方");

        translationBuilder.add("aura.epoch.aura_recovery.depleted", "第一纪 · 末法枯竭");
        translationBuilder.add("aura.epoch.aura_recovery.depleted.desc", "灵脉沉寂，天道压制犹存");
        translationBuilder.add("aura.epoch.aura_recovery.first_tide", "第二纪 · 灵脉初潮");
        translationBuilder.add("aura.epoch.aura_recovery.first_tide.desc", "青崖古脉破封，天地灵气初现回涌");
        translationBuilder.add("aura.epoch.aura_recovery.recovery", "第三纪 · 灵气复苏");
        translationBuilder.add("aura.epoch.aura_recovery.recovery.desc", "山川灵韵渐复，修道盛景重开");
        translationBuilder.add("aura.epoch.aura_recovery.golden_age", "第四纪 · 灵气大世");
        translationBuilder.add("aura.epoch.aura_recovery.golden_age.desc", "万法归宗，四海皆成洞天福地");
        translationBuilder.add("cultivation.world_aura.vein_unlocked", "✦ 天降灵雨，霞光万里！上古灵脉已破封，世界迈入【%s】（当前世界灵气：%s）！");
        translationBuilder.add("cultivation.breakthrough.depleted_suppression", "【末法天道压制】首条上古灵脉尚未解封，天地灵气枯竭，此地强行筑基需耗灵气 %s（当前 %s）。可合成「寻脉罗盘」前往青崖剑冢破封灵脉，或在洞天福地中突破！");

        translationBuilder.add("compendium.aura_recovery.node.azure_cliff_chronicle.title", "青崖旧事");
        translationBuilder.add("compendium.aura_recovery.node.azure_cliff_chronicle.p1", "青崖剑冢曾是剑修大宗青崖古宗山门。末法骤至时，末代掌门陆青崖不忍灵脉被浊气彻底污毁，以九锁封脉大阵将最后一缕活脉深封山腹，并自化剑傀镇守百载。");
        translationBuilder.add("compendium.aura_recovery.node.azure_cliff_chronicle.p2", "炼制「寻脉罗盘」（指南针 + 灵石 + 铁锭）右键即可感应最近的九锁封脉古洞方位。洞口山门与主碑皆显露于地表，顺阶而下便是环形古剑台。");
        translationBuilder.add("compendium.aura_recovery.node.azure_cliff_guardian.title", "封脉守剑人");
        translationBuilder.add("compendium.aura_recovery.node.azure_cliff_guardian.p1", "叩响剑台中央的「九锁封脉灵眼」，即可唤醒守脉剑傀 · 陆青崖。一阶段四座石柱顶端的哭泣黑曜石阵核会为其提供护盾，拆毁阵核或以 [B] 精准弹反其重斩皆可破局。");
        translationBuilder.add("compendium.aura_recovery.node.azure_cliff_guardian.p2", "半血之后浊气尽散，陆青崖清明回光，以青崖三叠月牙剑气考验后辈。击败超度后灵眼解封，天地正式告别末法枯竭，迈入「第二纪 · 灵脉初潮」。");

        // ---- 常驻修仙玉简 HUD ----
        translationBuilder.add("key.aura_recovery.toggle_hud", "切换修仙玉简 HUD");
        translationBuilder.add("hud.aura_recovery.mode.full", "修仙玉简：完整显示");
        translationBuilder.add("hud.aura_recovery.mode.compact", "修仙玉简：极简玉条");
        translationBuilder.add("hud.aura_recovery.mode.hidden", "修仙玉简：已隐藏");
        translationBuilder.add("hud.aura_recovery.stage_qi_layer", "%s %s层");
        translationBuilder.add("hud.aura_recovery.epoch_short.depleted", "末法");
        translationBuilder.add("hud.aura_recovery.epoch_short.first_tide", "初潮");
        translationBuilder.add("hud.aura_recovery.epoch_short.recovery", "复苏");
        translationBuilder.add("hud.aura_recovery.epoch_short.golden_age", "大世");
        translationBuilder.add("hud.aura_recovery.label_realm", "修");
        translationBuilder.add("hud.aura_recovery.label_qi", "灵");
        translationBuilder.add("hud.aura_recovery.label_body", "体");
        translationBuilder.add("hud.aura_recovery.ready_breakthrough", "✦ 可破境 [K]");
        translationBuilder.add("hud.aura_recovery.active_tech", "[G] %s");
        translationBuilder.add("hud.aura_recovery.pill_sat", "药力 %s%%");

        // ---- 九州四大石材全套建筑装饰方块 ----
        translationBuilder.add("block.aura_recovery.polished_withered_vein_stone", "磨制枯脉灰岩");
        translationBuilder.add("block.aura_recovery.withered_vein_stone_bricks", "枯脉灰岩砖");
        translationBuilder.add("block.aura_recovery.withered_vein_stone_brick_stairs", "枯脉灰岩砖楼梯");
        translationBuilder.add("block.aura_recovery.withered_vein_stone_brick_slab", "枯脉灰岩砖台阶");
        translationBuilder.add("block.aura_recovery.withered_vein_stone_brick_wall", "枯脉灰岩砖墙");
        translationBuilder.add("block.aura_recovery.chiseled_withered_vein_stone_bricks", "雕纹枯脉灰岩砖");

        translationBuilder.add("block.aura_recovery.polished_frost_sha_stone", "磨制寒煞玄石");
        translationBuilder.add("block.aura_recovery.frost_sha_stone_bricks", "寒煞玄石砖");
        translationBuilder.add("block.aura_recovery.frost_sha_stone_brick_stairs", "寒煞玄石砖楼梯");
        translationBuilder.add("block.aura_recovery.frost_sha_stone_brick_slab", "寒煞玄石砖台阶");
        translationBuilder.add("block.aura_recovery.frost_sha_stone_brick_wall", "寒煞玄石砖墙");
        translationBuilder.add("block.aura_recovery.chiseled_frost_sha_stone_bricks", "雕纹寒煞玄石砖");

        translationBuilder.add("block.aura_recovery.polished_danxia_red_rock", "磨制丹霞赤岩");
        translationBuilder.add("block.aura_recovery.danxia_red_rock_bricks", "丹霞赤岩砖");
        translationBuilder.add("block.aura_recovery.danxia_red_rock_brick_stairs", "丹霞赤岩砖楼梯");
        translationBuilder.add("block.aura_recovery.danxia_red_rock_brick_slab", "丹霞赤岩砖台阶");
        translationBuilder.add("block.aura_recovery.danxia_red_rock_brick_wall", "丹霞赤岩砖墙");
        translationBuilder.add("block.aura_recovery.chiseled_danxia_red_rock_bricks", "雕纹丹霞赤岩砖");

        translationBuilder.add("block.aura_recovery.polished_cangming_slate", "磨制沧溟海玄石");
        translationBuilder.add("block.aura_recovery.cangming_slate_bricks", "沧溟海玄石砖");
        translationBuilder.add("block.aura_recovery.cangming_slate_brick_stairs", "沧溟海玄石砖楼梯");
        translationBuilder.add("block.aura_recovery.cangming_slate_brick_slab", "沧溟海玄石砖台阶");
        translationBuilder.add("block.aura_recovery.cangming_slate_brick_wall", "沧溟海玄石砖墙");
        translationBuilder.add("block.aura_recovery.chiseled_cangming_slate_bricks", "雕纹沧溟海玄石砖");

        // ---- 古建中式真瓦进阶构件 ----
        translationBuilder.add("block.aura_recovery.cyan_sloped_roof_tile", "青灰筒瓦斜瓦");
        translationBuilder.add("block.aura_recovery.cyan_roof_ridge", "青灰正脊瓦");
        translationBuilder.add("block.aura_recovery.cyan_flying_eave", "青灰飞檐翘角");
        translationBuilder.add("block.aura_recovery.cyan_roof_finial", "青灰鸱吻脊兽");

        translationBuilder.add("block.aura_recovery.jade_sloped_roof_tile", "青玉琉璃斜瓦");
        translationBuilder.add("block.aura_recovery.jade_roof_ridge", "青玉琉璃正脊瓦");
        translationBuilder.add("block.aura_recovery.jade_flying_eave", "青玉琉璃飞檐翘角");
        translationBuilder.add("block.aura_recovery.jade_roof_finial", "青玉琉璃鸱吻脊兽");

        translationBuilder.add("block.aura_recovery.gold_sloped_roof_tile", "鎏金琉璃斜瓦");
        translationBuilder.add("block.aura_recovery.gold_roof_ridge", "鎏金琉璃正脊瓦");
        translationBuilder.add("block.aura_recovery.gold_flying_eave", "鎏金琉璃飞檐翘角");
        translationBuilder.add("block.aura_recovery.gold_roof_finial", "鎏金琉璃鸱吻脊兽");

        // ---- 九州特色生态点睛方块与新群系名 ----
        translationBuilder.add("block.aura_recovery.spirit_lotus", "云梦灵荷花");
        translationBuilder.add("block.aura_recovery.danxia_hot_spring_stone", "丹霞赤炎泉石");
        translationBuilder.add("block.aura_recovery.frost_crystal_block", "玄霜灵冰晶");
        translationBuilder.add("biome.aura_recovery.yunmeng_lotus_pond", "云梦荷塘");
        translationBuilder.add("biome.aura_recovery.danxia_hot_spring_valley", "丹霞温泉谷");
        translationBuilder.add("biome.aura_recovery.xuanshuang_ice_plains", "玄冰晶原");

        // ---- 御剑飞行 ----
        translationBuilder.add("key.aura_recovery.sword_flight", "御剑飞行");
        translationBuilder.add("cultivation.sword_flight.started", "✦ 剑诀起！踏剑乘风，御空而行");
        translationBuilder.add("cultivation.sword_flight.stopped", "收剑敛锋，御风缓降");
        translationBuilder.add("cultivation.sword_flight.landed", "足踏实地，飞剑归鞘");
        translationBuilder.add("cultivation.sword_flight.need_sword", "需主手或副手握持「飞剑」方可御剑飞行！");
        translationBuilder.add("cultivation.sword_flight.need_realm", "需达【炼气期】及以上方可御剑乘风！");
        translationBuilder.add("cultivation.sword_flight.no_qi", "丹田灵气不足，无法催动飞剑升空！");
        translationBuilder.add("cultivation.sword_flight.out_of_qi", "灵气耗竭，飞剑散光缓降……");

        // ---- 九州特产生态方块与风物特产 ----
        translationBuilder.add(ModBlocks.RESIN_CRIMSON_MAPLE_LOG, "泌脂红枫木");
        translationBuilder.add(ModBlocks.JADE_BAMBOO, "玉节竹");
        translationBuilder.add(ModBlocks.ETERNAL_FROST_CORE, "万年冰髓");
        translationBuilder.add(ModBlocks.LIGHTNING_STRUCK_LOG, "雷击木");
        translationBuilder.add(ModBlocks.NIGHT_GLOW_LOTUS, "夜光莲");
        translationBuilder.add(ModBlocks.NIGHT_LOTUS_PAD, "夜光莲叶");
        translationBuilder.add(ModBlocks.CINNABAR_ORE, "天然朱砂矿");
        translationBuilder.add(ModBlocks.GHOST_LAMP_MUSHROOM, "幽灯菇");

        translationBuilder.add(ModItems.CRIMSON_MAPLE_RESIN, "赤枫脂");
        translationBuilder.add(ModItems.FROST_CRYSTAL_DUST, "玄冰晶屑");
        translationBuilder.add(ModItems.CANGMING_IRON_SAND, "苍冥玄铁砂");
        translationBuilder.add(ModItems.LIGHTNING_WOOD_CORE, "雷击木芯");
        translationBuilder.add(ModItems.INK_BAMBOO_SAP, "墨竹沥");
        translationBuilder.add(ModItems.NIGHT_LOTUS_DEW, "夜荷露");
        translationBuilder.add(ModItems.NATURAL_CINNABAR, "天然朱砂晶");
        translationBuilder.add(ModItems.SUNKEN_GOLD_DUST, "沉沙金屑");
        translationBuilder.add(ModItems.GHOST_LAMP_SPORE, "幽灯孢子");
        translationBuilder.add(ModItems.HUNDRED_FLOWER_HONEY, "百花蜜");
        translationBuilder.add(ModItems.JADE_SCALE_FRUIT, "翠鳞鲜果");

        // ---- 九州装饰 × 功能特色方块 & 百花谷 ----
        translationBuilder.add(ModBlocks.GEOTHERMAL_VENT, "地火气眼");
        translationBuilder.add(ModBlocks.FROST_ICE_LANTERN, "霜纹冰灯");
        translationBuilder.add(ModBlocks.BAMBOO_SHISHI_ODOSHI, "竹泉惊鹿");
        translationBuilder.add(ModBlocks.MIST_DISPELLING_LANTERN, "驱雾幽灯");
        translationBuilder.add(ModBlocks.DRIED_SPRING_EYE, "涸泉眼");
        translationBuilder.add(ModBlocks.EAVE_WIND_CHIME, "屋檐风铃");
        translationBuilder.add(ModBlocks.JADE_FRUIT_LEAVES, "翠鳞果叶");
        translationBuilder.add(ModBlocks.JADE_FRUIT_SAPLING, "翠鳞果树苗");
        translationBuilder.add("biome.aura_recovery.hundred_flowers_valley", "百花谷");
        translationBuilder.add("message.aura_recovery.frost_ice_lantern.calm", "冰磬清鸣，心神微澄。");
        translationBuilder.add("message.aura_recovery.mist_dispelling_lantern.clear", "幽灯微明，眼中迷雾尽散。");
        translationBuilder.add("message.aura_recovery.dried_spring_eye.revived", "✦ 涸泉重涌，周边旱土渐生青翠！");

        // ---- 宋代雅玩 · 合香与打香篆 ----
        translationBuilder.add(ModItems.SMOKED_CYPRESS_WOOD, "熏柏木");
        translationBuilder.add(ModItems.SMOKED_MAPLE_RESIN, "熏枫脂");
        translationBuilder.add(ModItems.CYPRESS_INCENSE_POWDER, "古柏沉香粉");
        translationBuilder.add(ModItems.MAPLE_INCENSE_POWDER, "赤枫暖香粉");
        translationBuilder.add(ModItems.LOTUS_INCENSE_POWDER, "荷露清香粉");
        translationBuilder.add(ModItems.GHOST_INCENSE_POWDER, "幽灯安魂粉");
        translationBuilder.add(ModItems.INCENSE_SEAL_MOLD, "香篆压印模");
        translationBuilder.add(ModItems.SEAL_INCENSE, "篆香");

        // ---- 古窑多方块与建盏 ----
        translationBuilder.add(ModBlocks.KILN_BRICK, "耐火窑砖");
        translationBuilder.add(ModBlocks.CERAMIC_KILN, "古窑窑门");
        translationBuilder.add(ModBlocks.KILN_CORE, "馒头古窑");
        translationBuilder.add(ModItems.UNFIRED_JIANZHAN, "素胚建盏");
        translationBuilder.add(ModItems.JIANZHAN_BLACK, "乌金建盏");
        translationBuilder.add(ModItems.JIANZHAN_HARE_FUR, "兔毫建盏");
        translationBuilder.add(ModItems.JIANZHAN_YOBEN, "曜变金毫盏");
        translationBuilder.add(ModItems.UNFIRED_SEAL_BURNER, "素胚篆炉");
        translationBuilder.add(ModBlocks.XUANDE_SEAL_BURNER, "宣德篆香炉");

        // ---- 点茶 · 茶百戏与雅室插花 ----
        translationBuilder.add(ModItems.BAMBOO_TEA_WHISK, "青竹茶筅");
        translationBuilder.add(ModItems.BAMBOO_TEA_POWDER, "墨竹清露茶末");
        translationBuilder.add(ModItems.LOTUS_TEA_POWDER, "夜荷雪沫茶末");
        translationBuilder.add(ModItems.HONEY_TEA_POWDER, "百花蜜香茶末");
        translationBuilder.add(ModItems.FROST_TEA_POWDER, "玄冰冷萃茶末");
        translationBuilder.add(ModItems.WHISKED_TEA_BOWL, "点茶盏");
        translationBuilder.add(ModBlocks.PLACED_TEA_BOWL, "案头点茶盏");
        translationBuilder.add(ModItems.UNFIRED_VASE, "素胚花瓶");
        translationBuilder.add(ModBlocks.CELADON_VASE, "青瓷胆瓶");
        translationBuilder.add(ModBlocks.KINTSUGI_VASE, "金缮梅瓶");
        translationBuilder.add(ModBlocks.JADE_BAMBOO_VASE, "玉节竹花筒");

        // ---- 统一四小境分期、游历感悟与心性瓶颈 ----
        translationBuilder.add("sub_realm.aura_recovery.early", "前期");
        translationBuilder.add("sub_realm.aura_recovery.middle", "中期");
        translationBuilder.add("sub_realm.aura_recovery.late", "后期");
        translationBuilder.add("sub_realm.aura_recovery.peak", "圆满");
        translationBuilder.add("hud.aura_recovery.stage_sub", "%s · %s");
        translationBuilder.add("cultivation.breakthrough.need_insight", "游历感悟尚浅，难以勘破此关（需 %s，当前 %s；踏足九州新群系或历战可增感悟）");
        translationBuilder.add("cultivation.breakthrough.need_mind", "心性未稳，尚不足以冲破此关（需 %s，当前 %s）");
        translationBuilder.add("cultivation.insight.new_biome", "✦ 踏足新境，游历感悟 +%s（当前 %s）");
        translationBuilder.add("cultivation.minor_breakthrough.title", "小境破关 · %s");
        translationBuilder.add("cultivation.minor_breakthrough.subtitle", "心明气顺，修为迈入 %s");
        translationBuilder.add("cultivation.minor_breakthrough.chat", "✦ 瓶颈豁然松动！你的修为正式迈入 [%s]！");
        translationBuilder.add("cultivation.bottleneck.reached_hint", "✦ 修为已抵本境瓶颈，需备妥游历感悟于 [K] 修炼卷轴破关");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.btn_minor_breakthrough", "破关→%s");
        translationBuilder.add("screen.aura_recovery.cultivation_scroll.insight_mind", "感悟 %s/%s · 心性 %s/%s");

        // ---- 九州山野生灵、实用掉落与六位九州匠人 NPC ----
        translationBuilder.add("entity.aura_recovery.white_crane", "白鹤");
        translationBuilder.add("entity.aura_recovery.sika_deer", "梅花鹿");
        translationBuilder.add("entity.aura_recovery.koi_fish", "锦鲤");
        translationBuilder.add("entity.aura_recovery.rock_lizard", "岩蜥");
        translationBuilder.add("entity.aura_recovery.artisan_npc", "九州匠人");

        translationBuilder.add(ModItems.CRANE_FEATHER, "鹤羽");
        translationBuilder.add(ModItems.DEER_ANTLER, "梅花鹿角");
        translationBuilder.add(ModItems.RAW_VENISON, "生鹿肉");
        translationBuilder.add(ModItems.COOKED_VENISON, "烤鹿肉");
        translationBuilder.add(ModItems.DEER_ANTLER_SALVE, "鹿茸养元膏");
        translationBuilder.add(ModItems.FOX_PELT_TUFT, "山狐软绒");
        translationBuilder.add(ModItems.KOI_BUCKET, "锦鲤水桶");
        translationBuilder.add(ModItems.ROCK_LIZARD_SCALE, "岩蜥蜕鳞");
        translationBuilder.add(ModItems.FIRE_SCALE_CHARM, "蜥鳞耐火护符");

        translationBuilder.add(ModItems.WHITE_CRANE_SPAWN_EGG, "白鹤刷怪蛋");
        translationBuilder.add(ModItems.SIKA_DEER_SPAWN_EGG, "梅花鹿刷怪蛋");
        translationBuilder.add(ModItems.KOI_FISH_SPAWN_EGG, "锦鲤刷怪蛋");
        translationBuilder.add(ModItems.ROCK_LIZARD_SPAWN_EGG, "岩蜥刷怪蛋");
        translationBuilder.add(ModItems.ARTISAN_NPC_SPAWN_EGG, "九州匠人生成蛋");

        translationBuilder.add("tooltip.aura_recovery.fox_fur_lined", "✦ 狐绒暖衬（防冻伤 · 细雪不陷 · 踏雪疾步）");
        translationBuilder.add("tooltip.aura_recovery.fox_pelt_tuft", "轻刷或喂桃予狐狸所得；于锻造台为任意盔甲加衬（无需模板）");
        translationBuilder.add("tooltip.aura_recovery.crane_feather", "可于刻刀架作折扇扇面材质，制成白鹤羽差分折扇（省气轻捷）");
        translationBuilder.add("tooltip.aura_recovery.spirit_fan.material.crane_feather", "扇面材质：白鹤羽（清风省气 · 拂风迅捷）");
        translationBuilder.add("tooltip.aura_recovery.spirit_fan.material.talisman_paper", "扇面材质：黄纸符底（朱砂画扇）");
        translationBuilder.add("action.aura_recovery.fox.brush_cooldown", "这只狐狸方才才梳过毛，约 %s 秒后再来轻刷吧");
        translationBuilder.add("tooltip.aura_recovery.deer_antler_salve.line1", "右键服用：立刻恢复生命，赋予生命恢复 II 与护盾吸收");
        translationBuilder.add("tooltip.aura_recovery.fire_scale_charm.line1", "右键激发 20 秒防火抗热；携带于身遇火自动扑灭明火");
        translationBuilder.add("tooltip.aura_recovery.fire_scale_charm.line2", "以岩蜥蜕鳞串制，最宜烧窑与探索丹霞赤峰");
        translationBuilder.add("fauna.aura_recovery.koi.pond_calm", "✦ 池中锦鲤悠游，心绪不由一静（心性 +2）");

        CompendiumTranslations.registerZhCn(translationBuilder);
    }
}
