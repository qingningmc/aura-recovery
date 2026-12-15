package com.qingning.aura_recovery.cultivation;

import com.mojang.serialization.Codec;
import com.qingning.aura_recovery.Aura_Recovery;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 修仙体系的玩家数据（Fabric 附加数据 / Attachment）。
 *
 * <p>为什么用附加数据而不是自定义属性：
 * <ul>
 *   <li><b>修为值</b>用自定义属性 {@code aura_recovery:realm} —— 因为原版 /attribute 直接支持它，
 *       而且会自动存档、自动同步。</li>
 *   <li><b>境界/灵气/功法</b>是"原版不认识的数据"，属性表达不了（也不是纯数值），所以用附加数据：
 *       可以持久化（persistent）、可以同步（syncWith）、也可以是任意对象（这里是字符串列表）。</li>
 * </ul>
 */
public final class CultivationData {

    private CultivationData() {
    }

    /** 当前境界。存字符串（境界 id），新角色默认凡人（MORTAL），老存档自动保留原境界。 */
    public static final AttachmentType<String> STAGE = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "realm_stage"),
            builder -> builder
                    .initializer(() -> CultivationStage.MORTAL.id())
                    .persistent(Codec.STRING)
                    .syncWith(PacketCodecs.STRING, AttachmentSyncPredicate.all())
                    .copyOnDeath());

    /** 随身残魂「青玄子」的苏醒阶段：0=未结缘, 1=初兆低语, 2=正式苏醒（可按 H / 右键古玉对话）。 */
    public static final AttachmentType<Integer> REMNANT_SOUL_STAGE = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "remnant_soul_stage"),
            builder -> builder
                    .initializer(() -> 0)
                    .persistent(Codec.INT)
                    .syncWith(PacketCodecs.INTEGER, AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    /** 玩家随身携带裂纹古玉佩的累计秒数（用于控制无声汲取神魂的节拍）。 */
    public static final AttachmentType<Integer> PENDANT_CARRY_SECONDS = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "pendant_carry_seconds"),
            builder -> builder
                    .initializer(() -> 0)
                    .persistent(Codec.INT)
                    .copyOnDeath());

    /** 基础神魂值（魂道根基属性；随境界提升上限，亦是未苏醒裂纹古玉佩暗中汲取之源）。 */
    public static final AttachmentType<Double> SOUL_POWER = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "soul_power"),
            builder -> builder
                    .initializer(() -> 20.0)
                    .persistent(Codec.DOUBLE)
                    .syncWith(PacketCodecs.DOUBLE, AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    /** 裂纹古玉佩暗中吸收的神魂总量（服务端隐藏计数，绝不向玩家剧透具体数值与进度）。 */
    public static final AttachmentType<Double> PENDANT_SOUL_ABSORBED = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "pendant_soul_absorbed"),
            builder -> builder
                    .initializer(() -> 0.0)
                    .persistent(Codec.DOUBLE)
                    .copyOnDeath());

    /** 裂纹古玉佩的结缘状态：0=尚未现世, 1=已于宝箱现世或随身持有, 2=遗失待重逢（下次开启未开野生宝箱必再现）。 */
    public static final AttachmentType<Integer> PENDANT_ENCOUNTER_STATE = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "pendant_encounter_state"),
            builder -> builder
                    .initializer(() -> 0)
                    .persistent(Codec.INT)
                    .copyOnDeath());

    /** 踏入炼气期后开启过的未开野生宝箱计数。 */
    public static final AttachmentType<Integer> LOOT_CHESTS_OPENED = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "loot_chests_opened"),
            builder -> builder
                    .initializer(() -> 0)
                    .persistent(Codec.INT)
                    .copyOnDeath());

    /** 本存档裂纹古玉佩首次必现的野生宝箱序号（2..4 随机，首次开启野生宝箱时惰性掷出）。 */
    public static final AttachmentType<Integer> PENDANT_TARGET_CHEST = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "pendant_target_chest"),
            builder -> builder
                    .initializer(() -> 0)
                    .persistent(Codec.INT)
                    .copyOnDeath());

    /** 玉佩已现世但未在背包/副手/末影箱中被检测到的累计秒数（达 180 秒后悄然转入重逢池）。 */
    public static final AttachmentType<Integer> PENDANT_MISSING_SECONDS = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "pendant_missing_seconds"),
            builder -> builder
                    .initializer(() -> 0)
                    .persistent(Codec.INT));

    /** 残魂苏醒前按下 [H] 键的累计次数（用于递进式风声与青玄子远程吐槽彩蛋）。 */
    public static final AttachmentType<Integer> H_KEY_PRESS_COUNT = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "h_key_press_count"),
            builder -> builder
                    .initializer(() -> 0)
                    .persistent(Codec.INT)
                    .copyOnDeath());

    /** 灵气值（炼气起可以吸纳）。 */
    public static final AttachmentType<Double> QI = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "qi"),
            builder -> builder
                    .initializer(() -> 0.0)
                    .persistent(Codec.DOUBLE)
                    .syncWith(PacketCodecs.DOUBLE, AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    /**
     * 体魄：<b>决定体质类加成</b>（护甲/韧性/生命/攻击…），与灵气完全分开。
     * 由炼体类功法修习获得；满值见 {@link CultivationProgression#BODY_FULL_PHYSIQUE}。
     */
    public static final AttachmentType<Double> PHYSIQUE = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "physique"),
            builder -> builder
                    .initializer(() -> 0.0)
                    .persistent(Codec.DOUBLE)
                    .syncWith(PacketCodecs.DOUBLE, AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    /** 已修习的功法 id 列表。 */
    public static final AttachmentType<List<String>> TECHNIQUES = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "techniques"),
            builder -> builder
                    .initializer(() -> List.<String>of())
                    .persistent(Codec.STRING.listOf())
                    .syncWith(PacketCodecs.STRING.collect(PacketCodecs.toList()), AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    /** 各功法熟练度（id -> 熟练度整数），决定入门/小成/大成/圆满阶段。 */
    public static final AttachmentType<Map<String, Integer>> TECHNIQUE_PROFICIENCY = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "technique_proficiency"),
            builder -> builder
                    .initializer(() -> Map.<String, Integer>of())
                    .persistent(Codec.unboundedMap(Codec.STRING, Codec.INT))
                    .syncWith(PacketCodecs.map(HashMap::new, PacketCodecs.STRING, PacketCodecs.INTEGER), AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    /** 玩家道基最多可同时修习的功法上限（心法 + 兵诀 + 术法合计）。 */
    public static final int MAX_LEARNED_TECHNIQUES = 8;

    /** 当前选定的主运心法 id（兼容旧字段名 active_technique；打坐运功以此为准）。 */
    public static final AttachmentType<String> ACTIVE_TECHNIQUE = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "active_technique"),
            builder -> builder
                    .initializer(() -> "")
                    .persistent(Codec.STRING)
                    .syncWith(PacketCodecs.STRING, AttachmentSyncPredicate.all())
                    .copyOnDeath());

    /** 各兵器类别当前运使的兵诀映射（weaponArtType.id -> techniqueIdString）。 */
    public static final AttachmentType<Map<String, String>> ACTIVE_WEAPON_ARTS = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "active_weapon_arts"),
            builder -> builder
                    .initializer(() -> Map.<String, String>of())
                    .persistent(Codec.unboundedMap(Codec.STRING, Codec.STRING))
                    .syncWith(PacketCodecs.map(HashMap::new, PacketCodecs.STRING, PacketCodecs.STRING), AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    /**
     * 五行灵根位掩码（bit0=金, bit1=木, bit2=水, bit3=火, bit4=土；0 表示尚未觉醒，首次由服务端随机生成）。
     */
    public static final AttachmentType<Integer> SPIRIT_ROOTS = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "spirit_roots"),
            builder -> builder
                    .initializer(() -> 0)
                    .persistent(Codec.INT)
                    .syncWith(PacketCodecs.INTEGER, AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    /** 灵根独立品阶（凡品/灵品/地品/天品/先天品；空字符串表示尚未觉醒）。 */
    public static final AttachmentType<String> SPIRIT_ROOT_GRADE = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "spirit_root_grade"),
            builder -> builder
                    .initializer(() -> "")
                    .persistent(Codec.STRING)
                    .syncWith(PacketCodecs.STRING, AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    /** 体内未炼化的丹药饱和度 / 淤积药力（0..100）：连续吞服修为类丹药会递减吸收效率，打坐周天、品茗或服清心调和丹可加速炼化。 */
    public static final AttachmentType<Integer> PILL_SATURATION = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "pill_saturation"),
            builder -> builder
                    .initializer(() -> 0)
                    .persistent(Codec.INT)
                    .syncWith(PacketCodecs.INTEGER, AttachmentSyncPredicate.targetOnly()));

    /** 当前大境界内的小境分期（前期 / 中期 / 后期 / 圆满）。 */
    public static final AttachmentType<String> SUB_REALM = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "sub_realm"),
            builder -> builder
                    .initializer(() -> SubRealm.EARLY.id())
                    .persistent(Codec.STRING)
                    .syncWith(PacketCodecs.STRING, AttachmentSyncPredicate.all())
                    .copyOnDeath());

    /** 游历感悟：踏足九州新群系、参悟古迹与实战磨砺所得，突破大小境界瓶颈的核心条件之一。 */
    public static final AttachmentType<Integer> INSIGHT = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "insight"),
            builder -> builder
                    .initializer(() -> 0)
                    .persistent(Codec.INT)
                    .syncWith(PacketCodecs.INTEGER, AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    /** 心性（正魔双极轴，初始 0，范围 -100..+100；+40~+100 清正道心，-39~+39 守中逍遥，-40~-100 魔煞侵心）。 */
    public static final AttachmentType<Integer> MIND_STATE = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "mind_state"),
            builder -> builder
                    .initializer(() -> 0)
                    .persistent(Codec.INT)
                    .syncWith(PacketCodecs.INTEGER, AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    /** 已游历踏足过的群系 ID 列表（初入新群系自动赐予游历感悟）。 */
    public static final AttachmentType<List<String>> VISITED_BIOMES = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "visited_biomes"),
            builder -> builder
                    .initializer(() -> List.<String>of())
                    .persistent(Codec.STRING.listOf())
                    .copyOnDeath());

    /** 金丹成色品级（结丹成功时评定，提供永久被动回气加成）。 */
    public static final AttachmentType<String> GOLDEN_CORE_GRADE = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "golden_core_grade"),
            builder -> builder
                    .initializer(() -> GoldenCoreGrade.NONE.id())
                    .persistent(Codec.STRING)
                    .syncWith(PacketCodecs.STRING, AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    /** 元婴出窍保命剩余冷却秒数（默认 0；触发后 900 秒 = 15 分钟）。 */
    public static final AttachmentType<Integer> NASCENT_ESCAPE_COOLDOWN = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "nascent_escape_cooldown"),
            builder -> builder
                    .initializer(() -> 0)
                    .persistent(Codec.INT)
                    .syncWith(PacketCodecs.INTEGER, AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    /** 元婴出窍遁逃态剩余 tick（>0 时处于 8 秒缩小高速飞行免死遁逃状态，同步给所有客户端）。 */
    public static final AttachmentType<Integer> NASCENT_ESCAPE_TICKS = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "nascent_escape_ticks"),
            builder -> builder
                    .initializer(() -> 0)
                    .syncWith(PacketCodecs.INTEGER, AttachmentSyncPredicate.all()));

    /** 让类在 mod 初始化时被加载（附加数据在 Fabric 自己的注册表里，这里只是保证时机可控）。 */
    public static void register() {
    }

    // ---------------------------------------------------------------- 境界与残魂苏醒
    public static CultivationStage stage(PlayerEntity player) {
        String id = player.getAttached(STAGE);
        return id == null ? CultivationStage.MORTAL : CultivationStage.byId(id);
    }

    public static void setStage(PlayerEntity player, CultivationStage stage) {
        player.setAttached(STAGE, stage.id());
    }

    public static int remnantSoulStage(PlayerEntity player) {
        Integer v = player.getAttached(REMNANT_SOUL_STAGE);
        return v == null ? 0 : v;
    }

    public static void setRemnantSoulStage(PlayerEntity player, int stage) {
        player.setAttached(REMNANT_SOUL_STAGE, Math.clamp(stage, 0, 2));
    }

    public static int pendantCarrySeconds(PlayerEntity player) {
        Integer v = player.getAttached(PENDANT_CARRY_SECONDS);
        return v == null ? 0 : v;
    }

    public static void setPendantCarrySeconds(PlayerEntity player, int seconds) {
        player.setAttached(PENDANT_CARRY_SECONDS, Math.max(0, seconds));
    }

    // ---------------------------------------------------------------- 基础神魂（魂道根基）与古玉佩隐藏状态
    /** 按当前境界计算神魂上限（魂道系统基础）。 */
    public static double maxSoulPower(CultivationStage stage) {
        return switch (stage) {
            case MORTAL -> 20.0;
            case QI_REFINING -> 50.0;
            case FOUNDATION_ESTABLISHMENT -> 120.0;
            case GOLDEN_CORE -> 300.0;
            case NASCENT_SOUL -> 600.0;
            case SPIRIT_SEPARATION -> 950.0;
            case SPIRIT_TRANSFORMATION -> 1400.0;
            case INTEGRATION -> 2000.0;
            case TRIBULATION -> 2800.0;
            case MAHAYANA -> 4000.0;
        };
    }

    public static double soulPower(PlayerEntity player) {
        Double v = player.getAttached(SOUL_POWER);
        return v == null ? 20.0 : Math.max(0.0, v);
    }

    public static void setSoulPower(PlayerEntity player, double value) {
        double max = maxSoulPower(stage(player));
        player.setAttached(SOUL_POWER, Math.clamp(value, 0.0, max));
    }

    public static double pendantSoulAbsorbed(PlayerEntity player) {
        Double v = player.getAttached(PENDANT_SOUL_ABSORBED);
        return v == null ? 0.0 : Math.max(0.0, v);
    }

    public static void setPendantSoulAbsorbed(PlayerEntity player, double value) {
        player.setAttached(PENDANT_SOUL_ABSORBED, Math.max(0.0, value));
    }

    public static int pendantEncounterState(PlayerEntity player) {
        Integer v = player.getAttached(PENDANT_ENCOUNTER_STATE);
        return v == null ? 0 : Math.clamp(v, 0, 2);
    }

    public static void setPendantEncounterState(PlayerEntity player, int state) {
        player.setAttached(PENDANT_ENCOUNTER_STATE, Math.clamp(state, 0, 2));
    }

    public static int lootChestsOpened(PlayerEntity player) {
        Integer v = player.getAttached(LOOT_CHESTS_OPENED);
        return v == null ? 0 : Math.max(0, v);
    }

    public static void setLootChestsOpened(PlayerEntity player, int count) {
        player.setAttached(LOOT_CHESTS_OPENED, Math.max(0, count));
    }

    public static int ensurePendantTargetChest(PlayerEntity player) {
        Integer v = player.getAttached(PENDANT_TARGET_CHEST);
        if (v == null || v < 2 || v > 4) {
            int rolled = 2 + player.getRandom().nextInt(3); // 第 2~4 个未开野生宝箱必出
            player.setAttached(PENDANT_TARGET_CHEST, rolled);
            return rolled;
        }
        return v;
    }

    public static void setPendantTargetChest(PlayerEntity player, int target) {
        player.setAttached(PENDANT_TARGET_CHEST, Math.max(0, target));
    }

    public static int pendantMissingSeconds(PlayerEntity player) {
        Integer v = player.getAttached(PENDANT_MISSING_SECONDS);
        return v == null ? 0 : Math.max(0, v);
    }

    public static void setPendantMissingSeconds(PlayerEntity player, int seconds) {
        player.setAttached(PENDANT_MISSING_SECONDS, Math.max(0, seconds));
    }

    public static int hKeyPressCount(PlayerEntity player) {
        Integer v = player.getAttached(H_KEY_PRESS_COUNT);
        return v == null ? 0 : Math.max(0, v);
    }

    public static int incrementHKeyPressCount(PlayerEntity player) {
        int next = hKeyPressCount(player) + 1;
        player.setAttached(H_KEY_PRESS_COUNT, next);
        return next;
    }

    public static void setHKeyPressCount(PlayerEntity player, int count) {
        player.setAttached(H_KEY_PRESS_COUNT, Math.max(0, count));
    }

    // ---------------------------------------------------------------- 灵气
    public static double qi(PlayerEntity player) {
        Double value = player.getAttached(QI);
        return value == null ? 0.0 : value;
    }

    public static void setQi(PlayerEntity player, double value) {
        player.setAttached(QI, Math.max(0.0, value));
    }

    // ---------------------------------------------------------------- 体魄
    public static double physique(PlayerEntity player) {
        Double value = player.getAttached(PHYSIQUE);
        return value == null ? 0.0 : value;
    }

    public static void setPhysique(PlayerEntity player, double value) {
        player.setAttached(PHYSIQUE, Math.max(0.0, value));
    }

    // ---------------------------------------------------------------- 功法
    public static List<String> techniques(PlayerEntity player) {
        List<String> list = player.getAttached(TECHNIQUES);
        return list == null ? List.of() : list;
    }

    public static boolean knowsTechnique(PlayerEntity player, String id) {
        return techniques(player).contains(id);
    }

    public static boolean canLearnNewTechnique(PlayerEntity player, String id) {
        return knowsTechnique(player, id) || techniques(player).size() < MAX_LEARNED_TECHNIQUES;
    }

    /** @return true = 这次真的学会了；false = 早就学过或已达修习上限 */
    public static boolean learnTechnique(PlayerEntity player, String id) {
        List<String> current = techniques(player);
        if (current.contains(id) || current.size() >= MAX_LEARNED_TECHNIQUES) {
            return false;
        }
        List<String> next = new ArrayList<>(current);
        next.add(id);
        player.setAttached(TECHNIQUES, List.copyOf(next));

        CultivationTechniques.findByString(id).ifPresent(tech -> {
            if (tech.category() == CultivationTechniques.Category.INNER_MIND) {
                if (activeMindTechnique(player).isEmpty()) {
                    setActiveTechnique(player, id);
                }
            } else if (tech.category() == CultivationTechniques.Category.WEAPON_ART && tech.weaponArtType() != null) {
                setActiveWeaponArt(player, tech.weaponArtType(), id);
            }
        });
        return true;
    }

    /** 散功忘却已学功法，移除激活槽位并保留 50% 历史熟练度底蕴以便日后重修。 */
    public static boolean forgetTechnique(PlayerEntity player, String id) {
        List<String> current = techniques(player);
        if (!current.contains(id)) {
            return false;
        }
        List<String> next = new ArrayList<>(current);
        next.remove(id);
        player.setAttached(TECHNIQUES, List.copyOf(next));

        // 保留 50% 感悟底蕴
        Map<String, Integer> profMap = player.getAttached(TECHNIQUE_PROFICIENCY);
        if (profMap != null && profMap.containsKey(id)) {
            Map<String, Integer> nextProf = new HashMap<>(profMap);
            int half = nextProf.getOrDefault(id, 0) / 2;
            if (half > 0) {
                nextProf.put(id, half);
            } else {
                nextProf.remove(id);
            }
            player.setAttached(TECHNIQUE_PROFICIENCY, Map.copyOf(nextProf));
        }

        // 若遗忘的是当前主运心法，自动切至下一门已学心法
        String activeMind = player.getAttached(ACTIVE_TECHNIQUE);
        if (id.equals(activeMind)) {
            String fallback = "";
            for (String remain : next) {
                var opt = CultivationTechniques.findByString(remain);
                if (opt.isPresent() && opt.get().category() == CultivationTechniques.Category.INNER_MIND) {
                    fallback = remain;
                    break;
                }
            }
            setActiveTechnique(player, fallback);
        }

        // 清理兵诀激活映射
        Map<String, String> weaponMap = player.getAttached(ACTIVE_WEAPON_ARTS);
        if (weaponMap != null && weaponMap.containsValue(id)) {
            Map<String, String> nextMap = new HashMap<>(weaponMap);
            nextMap.entrySet().removeIf(e -> id.equals(e.getValue()));
            player.setAttached(ACTIVE_WEAPON_ARTS, Map.copyOf(nextMap));
        }
        return true;
    }

    /** 返回当前主运心法 ID（仅限 INNER_MIND 类别）。 */
    public static String activeMindTechnique(PlayerEntity player) {
        String id = player.getAttached(ACTIVE_TECHNIQUE);
        if (id != null && !id.isEmpty() && knowsTechnique(player, id)) {
            var opt = CultivationTechniques.findByString(id);
            if (opt.isPresent() && opt.get().category() == CultivationTechniques.Category.INNER_MIND) {
                return id;
            }
        }
        for (String learned : techniques(player)) {
            var opt = CultivationTechniques.findByString(learned);
            if (opt.isPresent() && opt.get().category() == CultivationTechniques.Category.INNER_MIND) {
                return learned;
            }
        }
        return "";
    }

    /** 获取指定心法的共鸣系数：主运心法 = 1.0，其余已学心法 = 0.35，未学 = 0.0。 */
    public static double mindTechniqueResonance(PlayerEntity player, CultivationTechniques.Technique mindTech) {
        if (mindTech == null || mindTech.category() != CultivationTechniques.Category.INNER_MIND) {
            return 0.0;
        }
        String tid = mindTech.id().toString();
        if (!knowsTechnique(player, tid)) {
            return 0.0;
        }
        return tid.equals(activeMindTechnique(player)) ? 1.0 : 0.35;
    }

    /** 返回指定兵器类别的当前运使兵诀 ID（若未显式设置，则回落至已学的该类兵诀）。 */
    public static String activeWeaponArt(PlayerEntity player, CultivationTechniques.WeaponArtType type) {
        if (type == null) {
            return "";
        }
        Map<String, String> map = player.getAttached(ACTIVE_WEAPON_ARTS);
        if (map != null) {
            String mapped = map.get(type.id());
            if (mapped != null && !mapped.isEmpty() && knowsTechnique(player, mapped)) {
                var opt = CultivationTechniques.findByString(mapped);
                if (opt.isPresent() && opt.get().weaponArtType() == type) {
                    return mapped;
                }
            }
        }
        for (String learned : techniques(player)) {
            var opt = CultivationTechniques.findByString(learned);
            if (opt.isPresent() && opt.get().category() == CultivationTechniques.Category.WEAPON_ART
                    && opt.get().weaponArtType() == type) {
                return learned;
            }
        }
        return "";
    }

    public static void setActiveWeaponArt(PlayerEntity player, CultivationTechniques.WeaponArtType type, String techId) {
        if (type == null) {
            return;
        }
        Map<String, String> cur = player.getAttached(ACTIVE_WEAPON_ARTS);
        Map<String, String> next = cur == null ? new HashMap<>() : new HashMap<>(cur);
        if (techId == null || techId.isEmpty()) {
            next.remove(type.id());
        } else {
            next.put(type.id(), techId);
        }
        player.setAttached(ACTIVE_WEAPON_ARTS, Map.copyOf(next));
    }

    public static int techniqueProficiency(PlayerEntity player, String id) {
        Map<String, Integer> map = player.getAttached(TECHNIQUE_PROFICIENCY);
        return map == null ? 0 : map.getOrDefault(id, 0);
    }

    public static TechniqueMastery techniqueMastery(PlayerEntity player, String id) {
        return TechniqueMastery.fromProficiency(techniqueProficiency(player, id));
    }

    /** 增加功法熟练度；若本次突破了功法阶段（如入门→小成），返回新阶段，否则返回 null。 */
    public static TechniqueMastery addTechniqueProficiency(PlayerEntity player, String id, int delta) {
        if (delta <= 0) {
            return null;
        }
        Map<String, Integer> current = player.getAttached(TECHNIQUE_PROFICIENCY);
        Map<String, Integer> next = current == null ? new HashMap<>() : new HashMap<>(current);
        int before = next.getOrDefault(id, 0);
        int after = Math.min(1000, before + delta);
        next.put(id, after);
        player.setAttached(TECHNIQUE_PROFICIENCY, Map.copyOf(next));

        TechniqueMastery prevM = TechniqueMastery.fromProficiency(before);
        TechniqueMastery nextM = TechniqueMastery.fromProficiency(after);
        return nextM != prevM ? nextM : null;
    }

    public static String activeTechnique(PlayerEntity player) {
        String mind = activeMindTechnique(player);
        if (!mind.isEmpty()) {
            return mind;
        }
        String id = player.getAttached(ACTIVE_TECHNIQUE);
        if (id != null && !id.isEmpty() && knowsTechnique(player, id)) {
            return id;
        }
        List<String> all = techniques(player);
        return all.isEmpty() ? "" : all.get(0);
    }

    public static void setActiveTechnique(PlayerEntity player, String id) {
        player.setAttached(ACTIVE_TECHNIQUE, id == null ? "" : id);
    }

    // ---------------------------------------------------------------- 五行灵根
    public static int spiritRoots(PlayerEntity player) {
        Integer mask = player.getAttached(SPIRIT_ROOTS);
        return mask == null ? 0 : (mask & SpiritElement.ALL_MASK);
    }

    public static void setSpiritRoots(PlayerEntity player, int mask) {
        int cleaned = mask & SpiritElement.ALL_MASK;
        if (cleaned == 0) {
            cleaned = SpiritElement.WOOD.bit();
        }
        player.setAttached(SPIRIT_ROOTS, cleaned);
    }

    /** 若玩家尚未觉醒灵根（或旧存档尚未觉醒独立品阶），按权重随机觉醒并保存。 */
    public static int ensureSpiritRoots(PlayerEntity player) {
        int current = spiritRoots(player);
        if (current == 0) {
            current = SpiritElement.rollRandomMask(player.getRandom());
            player.setAttached(SPIRIT_ROOTS, current);
        }
        String gradeId = player.getAttached(SPIRIT_ROOT_GRADE);
        if (gradeId == null || gradeId.isEmpty()) {
            player.setAttached(SPIRIT_ROOT_GRADE, SpiritRootGrade.rollRandom(player.getRandom()).id());
        }
        return current;
    }

    public static SpiritRootGrade spiritRootGrade(PlayerEntity player) {
        String id = player.getAttached(SPIRIT_ROOT_GRADE);
        return (id == null || id.isEmpty()) ? SpiritRootGrade.SPIRIT : SpiritRootGrade.byId(id);
    }

    public static void setSpiritRootGrade(PlayerEntity player, SpiritRootGrade grade) {
        player.setAttached(SPIRIT_ROOT_GRADE, grade.id());
    }

    // ---------------------------------------------------------------- 药力饱和度与消化
    public static int pillSaturation(PlayerEntity player) {
        Integer v = player.getAttached(PILL_SATURATION);
        return v == null ? 0 : Math.clamp(v, 0, 100);
    }

    public static void setPillSaturation(PlayerEntity player, int value) {
        player.setAttached(PILL_SATURATION, Math.clamp(value, 0, 100));
    }

    public static void addPillSaturation(PlayerEntity player, int delta) {
        setPillSaturation(player, pillSaturation(player) + delta);
    }

    // ---------------------------------------------------------------- 小境分期、游历感悟与心性（占位）
    public static SubRealm subRealm(PlayerEntity player) {
        String id = player.getAttached(SUB_REALM);
        return SubRealm.byId(id);
    }

    public static void setSubRealm(PlayerEntity player, SubRealm subRealm) {
        player.setAttached(SUB_REALM, (subRealm == null ? SubRealm.EARLY : subRealm).id());
    }

    public static int insight(PlayerEntity player) {
        Integer v = player.getAttached(INSIGHT);
        return v == null ? 0 : Math.max(0, v);
    }

    public static void setInsight(PlayerEntity player, int value) {
        player.setAttached(INSIGHT, Math.max(0, value));
    }

    public static void addInsight(PlayerEntity player, int delta) {
        if (delta != 0) {
            setInsight(player, insight(player) + delta);
        }
    }

    public static int mindState(PlayerEntity player) {
        Integer v = player.getAttached(MIND_STATE);
        return v == null ? 0 : Math.clamp(v, -100, 100);
    }

    public static void setMindState(PlayerEntity player, int value) {
        player.setAttached(MIND_STATE, Math.clamp(value, -100, 100));
    }

    public static void addMindState(PlayerEntity player, int delta) {
        if (delta != 0) {
            setMindState(player, mindState(player) + delta);
        }
    }

    /** 温和涵养心性（向上微调但不超过 cap，用于游历、品茶、焚香、完美打坐等日常养心）。 */
    public static void nourishMindState(PlayerEntity player, int delta, int cap) {
        if (delta <= 0) {
            return;
        }
        int cur = mindState(player);
        if (cur < cap) {
            setMindState(player, Math.min(cap, cur + delta));
        }
    }

    /** 魔道行径导致心性向魔煞偏移（仅限主动残害灵智生灵等魔行，绝不因猎杀野兽触发）。 */
    public static void applyDemonicAct(PlayerEntity player, int amount) {
        if (amount > 0) {
            addMindState(player, -amount);
        }
    }

    public static boolean isRighteousMind(int mind) {
        return mind >= 40;
    }

    public static boolean isDemonicMind(int mind) {
        return mind <= -40;
    }

    public static String mindAlignmentTranslationKey(int mind) {
        if (isRighteousMind(mind)) {
            return "cultivation.mind_state.righteous";
        }
        if (isDemonicMind(mind)) {
            return "cultivation.mind_state.demonic";
        }
        return "cultivation.mind_state.neutral";
    }

    /** 宣纸卷轴上的心性文字色（清正青金 / 逍遥墨黑 / 魔煞暗红）。 */
    public static int mindAlignmentColor(int mind) {
        if (isRighteousMind(mind)) {
            return 0xFF1A7A70;
        }
        if (isDemonicMind(mind)) {
            return 0xFF8F1428;
        }
        return 0xFF3B2818;
    }

    /** 记录新踏足的群系；若为首次造访则自动赠予游历感悟并返回 true。 */
    public static boolean recordVisitedBiome(PlayerEntity player, String biomeId, int insightReward) {
        if (biomeId == null || biomeId.isEmpty()) {
            return false;
        }
        List<String> cur = player.getAttached(VISITED_BIOMES);
        if (cur != null && cur.contains(biomeId)) {
            return false;
        }
        List<String> next = cur == null ? new ArrayList<>() : new ArrayList<>(cur);
        next.add(biomeId);
        player.setAttached(VISITED_BIOMES, List.copyOf(next));
        if (insightReward > 0) {
            addInsight(player, insightReward);
        }
        return true;
    }

    public static GoldenCoreGrade goldenCoreGrade(PlayerEntity player) {
        String id = player.getAttached(GOLDEN_CORE_GRADE);
        return GoldenCoreGrade.byId(id);
    }

    public static void setGoldenCoreGrade(PlayerEntity player, GoldenCoreGrade grade) {
        player.setAttached(GOLDEN_CORE_GRADE, (grade == null ? GoldenCoreGrade.NONE : grade).id());
    }

    public static int nascentEscapeCooldown(PlayerEntity player) {
        Integer v = player.getAttached(NASCENT_ESCAPE_COOLDOWN);
        return v == null ? 0 : Math.max(0, v);
    }

    public static void setNascentEscapeCooldown(PlayerEntity player, int seconds) {
        player.setAttached(NASCENT_ESCAPE_COOLDOWN, Math.max(0, seconds));
    }

    public static int nascentEscapeTicks(PlayerEntity player) {
        Integer v = player.getAttached(NASCENT_ESCAPE_TICKS);
        return v == null ? 0 : Math.max(0, v);
    }

    public static void setNascentEscapeTicks(PlayerEntity player, int ticks) {
        player.setAttached(NASCENT_ESCAPE_TICKS, Math.max(0, ticks));
    }

    public static boolean isNascentEscaping(PlayerEntity player) {
        return nascentEscapeTicks(player) > 0;
    }

    /** 根据当前体内淤积药力（0..100）计算本次修为类丹药的修为吸收率。 */
    public static double pillDigestionMultiplier(int saturation) {
        if (saturation < 25) {
            return 1.00;
        }
        if (saturation < 50) {
            return 0.58;
        }
        if (saturation < 75) {
            return 0.28;
        }
        return 0.10;
    }
}
