package com.qingning.aura_recovery.cultivation;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.artifact.ForgingWeaponType;
import com.qingning.aura_recovery.item.custom.FlyingSwordItem;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 功法三维注册表（心法 {@link Category#INNER_MIND} / 兵诀 {@link Category#WEAPON_ART} / 术法 {@link Category#SPELL_ART}）：
 * 每门功法可挂载 0~2 个独立主动招式（{@link SkillDefinition}），并拥有独立冷却与元素触媒校验。
 */
public final class CultivationTechniques {

    private CultivationTechniques() {
    }

    public enum Category {
        INNER_MIND("inner_mind"),
        WEAPON_ART("weapon_art"),
        SPELL_ART("spell_art");

        private final String id;

        Category(String id) {
            this.id = id;
        }

        public String id() {
            return this.id;
        }

        public String translationKey() {
            return "technique.category." + Aura_Recovery.MOD_ID + "." + this.id;
        }
    }

    public enum WeaponArtType {
        SWORD("sword", "剑"),
        SABER("saber", "刀"),
        SPEAR("spear", "枪"),
        HAMMER("hammer", "锤"),
        BARE_FIST("bare_fist", "拳");

        private final String id;
        private final String shortLabel;

        WeaponArtType(String id, String shortLabel) {
            this.id = id;
            this.shortLabel = shortLabel;
        }

        public String id() {
            return this.id;
        }

        public String shortLabel() {
            return this.shortLabel;
        }

        public String translationKey() {
            return "technique.weapon_type." + Aura_Recovery.MOD_ID + "." + this.id;
        }

        public boolean matchesMainHand(ItemStack mainHand) {
            if (mainHand == null || mainHand.isEmpty()) {
                return this == BARE_FIST;
            }
            if (mainHand.getItem() instanceof FlyingSwordItem weapon) {
                return switch (weapon.getWeaponType()) {
                    case FLYING_SWORD -> this == SWORD;
                    case SPIRIT_SABER -> this == SABER;
                    case SPIRIT_SPEAR -> this == SPEAR;
                    case SPIRIT_HAMMER -> this == HAMMER;
                };
            }
            if (this == SWORD && mainHand.isIn(ItemTags.SWORDS)) {
                return true;
            }
            return false;
        }

        public static @Nullable WeaponArtType fromMainHand(ItemStack mainHand) {
            for (WeaponArtType t : values()) {
                if (t.matchesMainHand(mainHand)) {
                    return t;
                }
            }
            return null;
        }

        public static @Nullable WeaponArtType fromForgingType(ForgingWeaponType type) {
            if (type == null) {
                return null;
            }
            return switch (type) {
                case FLYING_SWORD -> SWORD;
                case SPIRIT_SABER -> SABER;
                case SPIRIT_SPEAR -> SPEAR;
                case SPIRIT_HAMMER -> HAMMER;
            };
        }

        public static @Nullable WeaponArtType byId(String id) {
            if (id == null || id.isEmpty()) {
                return null;
            }
            for (WeaponArtType t : values()) {
                if (t.id.equals(id)) {
                    return t;
                }
            }
            return null;
        }
    }

    /**
     * 功法挂载的独立主动招式定义（支持 0~2 个招式 / 每招独立冷却 / 元素触媒要求）。
     */
    public record SkillDefinition(
            Identifier id,
            Identifier techniqueId,
            String glyph,
            int color,
            double qiCost,
            int cooldownTicks,
            @Nullable SpiritElement requiredElement,
            @Nullable WeaponArtType weaponArtType
    ) {
        public String translationKey() {
            return "skill." + this.id.getNamespace() + "." + this.id.getPath();
        }

        public boolean isWeaponSkill() {
            return this.weaponArtType != null;
        }

        public boolean isSpellSkill() {
            return this.weaponArtType == null;
        }
    }

    public record Technique(
            Identifier id,
            CultivationStage minStage,
            double realmPerPractice,
            double physiquePerPractice,
            double qiPerPractice,
            int particleColor,
            Category category,
            @Nullable WeaponArtType weaponArtType,
            @Nullable SpiritElement element,
            List<SkillDefinition> skills
    ) {
        public String translationKey() {
            return "technique." + this.id.getNamespace() + "." + this.id.getPath();
        }

        public boolean hasActiveSkill() {
            return !this.skills.isEmpty();
        }

        public @Nullable SkillDefinition primarySkill() {
            return this.skills.isEmpty() ? null : this.skills.get(0);
        }

        public double castQiCost() {
            return this.skills.isEmpty() ? 0.0 : this.skills.get(0).qiCost();
        }

        public int castCooldownTicks() {
            return this.skills.isEmpty() ? 0 : this.skills.get(0).cooldownTicks();
        }
    }

    private static Identifier id(String path) {
        return Identifier.of(Aura_Recovery.MOD_ID, path);
    }

    private static SkillDefinition weaponSkill(String skillPath, String techPath, String glyph, int color,
                                               double qiCost, int cooldownTicks, WeaponArtType weaponType) {
        return new SkillDefinition(id(skillPath), id(techPath), glyph, color, qiCost, cooldownTicks, null, weaponType);
    }

    private static SkillDefinition spellSkill(String skillPath, String techPath, String glyph, int color,
                                              double qiCost, int cooldownTicks, SpiritElement element) {
        return new SkillDefinition(id(skillPath), id(techPath), glyph, color, qiCost, cooldownTicks, element, null);
    }

    // ==================== 一、心法池（INNER_MIND，7 门 —— 绝不占快捷栏） ====================

    public static final Technique BASIC_BODY_TEMPERING = new Technique(
            id("basic_body_tempering"), CultivationStage.MORTAL,
            1.2, 1.8, 0.0, 0xE89B38,
            Category.INNER_MIND, null, null, List.of());

    public static final Technique QI_GATHERING = new Technique(
            id("qi_gathering"), CultivationStage.QI_REFINING,
            2.0, 0.0, 4.2, 0x38D8FF,
            Category.INNER_MIND, null, null, List.of());

    public static final Technique SHANGQING_PRIMORDIAL = new Technique(
            id("shangqing_primordial"), CultivationStage.QI_REFINING,
            2.8, 0.6, 5.5, 0x7BF2DE,
            Category.INNER_MIND, null, null, List.of());

    public static final Technique TAIBAI_GOLD_SWORD = new Technique(
            id("taibai_gold_sword"), CultivationStage.QI_REFINING,
            2.6, 0.4, 4.8, 0xF5D77F,
            Category.INNER_MIND, null, SpiritElement.GOLD, List.of());

    public static final Technique EVERGREEN_WOOD = new Technique(
            id("evergreen_wood"), CultivationStage.QI_REFINING,
            2.5, 0.8, 5.0, 0x4CD964,
            Category.INNER_MIND, null, SpiritElement.WOOD, List.of());

    public static final Technique XUANMING_WAVE = new Technique(
            id("xuanming_wave"), CultivationStage.FOUNDATION_ESTABLISHMENT,
            3.6, 0.5, 7.2, 0x38B6FF,
            Category.INNER_MIND, null, SpiritElement.WATER, List.of());

    public static final Technique LIHUO_NINE_SUNS = new Technique(
            id("lihuo_nine_suns"), CultivationStage.FOUNDATION_ESTABLISHMENT,
            3.8, 1.0, 6.5, 0xFF5A2E,
            Category.INNER_MIND, null, SpiritElement.FIRE, List.of());

    // ==================== 二、兵诀池（WEAPON_ART，7 门 —— 改左键平 A + 挂载专属武技） ====================

    public static final SkillDefinition SKILL_AZURE_LOTUS_BEAM = weaponSkill(
            "azure_lotus_beam", "azure_sword_art", "莲", 0x4CE09B, 30.0, 50, WeaponArtType.SWORD);
    public static final SkillDefinition SKILL_LOTUS_STEP_BACK = weaponSkill(
            "lotus_step_back", "azure_sword_art", "步", 0x58EFC0, 22.0, 100, WeaponArtType.SWORD);

    public static final Technique AZURE_SWORD_ART = new Technique(
            id("azure_sword_art"), CultivationStage.QI_REFINING,
            2.0, 0.0, 2.5, 0x4CE09B,
            Category.WEAPON_ART, WeaponArtType.SWORD, null,
            List.of(SKILL_AZURE_LOTUS_BEAM, SKILL_LOTUS_STEP_BACK));

    public static final SkillDefinition SKILL_THUNDER_FLASH_SLASH = weaponSkill(
            "thunder_flash_slash", "thunder_swift_sword", "雷", 0xB86BFF, 38.0, 110, WeaponArtType.SWORD);

    public static final Technique THUNDER_SWIFT_SWORD = new Technique(
            id("thunder_swift_sword"), CultivationStage.FOUNDATION_ESTABLISHMENT,
            2.4, 0.2, 3.0, 0xB86BFF,
            Category.WEAPON_ART, WeaponArtType.SWORD, SpiritElement.LIGHTNING,
            List.of(SKILL_THUNDER_FLASH_SLASH));

    public static final SkillDefinition SKILL_WILD_SABER_CYCLONE = weaponSkill(
            "wild_saber_cyclone", "raging_wave_saber", "澜", 0xFF7828, 35.0, 120, WeaponArtType.SABER);

    public static final Technique RAGING_WAVE_SABER = new Technique(
            id("raging_wave_saber"), CultivationStage.QI_REFINING,
            1.8, 1.0, 2.2, 0xFF7828,
            Category.WEAPON_ART, WeaponArtType.SABER, null,
            List.of(SKILL_WILD_SABER_CYCLONE));

    public static final SkillDefinition SKILL_HUNDRED_BIRDS_SPEAR = weaponSkill(
            "hundred_birds_spear", "roaming_dragon_spear", "龙", 0x66E0FF, 36.0, 110, WeaponArtType.SPEAR);

    public static final Technique ROAMING_DRAGON_SPEAR = new Technique(
            id("roaming_dragon_spear"), CultivationStage.QI_REFINING,
            1.9, 0.8, 2.4, 0x66E0FF,
            Category.WEAPON_ART, WeaponArtType.SPEAR, null,
            List.of(SKILL_HUNDRED_BIRDS_SPEAR));

    public static final SkillDefinition SKILL_METEOR_HAMMER_FALL = weaponSkill(
            "meteor_hammer_fall", "mountain_shaker_hammer", "岳", 0xD89638, 45.0, 160, WeaponArtType.HAMMER);

    public static final Technique MOUNTAIN_SHAKER_HAMMER = new Technique(
            id("mountain_shaker_hammer"), CultivationStage.FOUNDATION_ESTABLISHMENT,
            2.1, 1.6, 2.0, 0xD89638,
            Category.WEAPON_ART, WeaponArtType.HAMMER, SpiritElement.DIRT,
            List.of(SKILL_METEOR_HAMMER_FALL));

    public static final SkillDefinition SKILL_VAJRA_DEMON_FIST = weaponSkill(
            "vajra_demon_fist", "eight_wastes_fist", "崩", 0xFF622E, 25.0, 140, WeaponArtType.BARE_FIST);

    public static final Technique EIGHT_WASTES_FIST = new Technique(
            id("eight_wastes_fist"), CultivationStage.MORTAL,
            1.5, 2.6, 0.5, 0xFF622E,
            Category.WEAPON_ART, WeaponArtType.BARE_FIST, null,
            List.of(SKILL_VAJRA_DEMON_FIST));

    public static final SkillDefinition SKILL_NINE_TURNS_QUAKE = weaponSkill(
            "nine_turns_quake", "nine_turns_body", "玄", 0xFF7A2E, 25.0, 80, WeaponArtType.BARE_FIST);

    public static final Technique NINE_TURNS_BODY = new Technique(
            id("nine_turns_body"), CultivationStage.QI_REFINING,
            1.8, 3.0, 0.0, 0xFF7A2E,
            Category.WEAPON_ART, WeaponArtType.BARE_FIST, null,
            List.of(SKILL_NINE_TURNS_QUAKE));

    // ==================== 三、八灵根正道代表术法池（SPELL_ART，8 门 —— 常驻快捷栏） ====================

    public static final SkillDefinition SKILL_GOLD_MYRIAD_BLADES = spellSkill(
            "gold_myriad_blades", "gold_myriad_blades", "金", SpiritElement.GOLD.color(), 32.0, 90, SpiritElement.GOLD);
    public static final Technique GOLD_MYRIAD_BLADES = new Technique(
            id("gold_myriad_blades"), CultivationStage.QI_REFINING,
            1.4, 0.0, 2.0, SpiritElement.GOLD.color(),
            Category.SPELL_ART, null, SpiritElement.GOLD, List.of(SKILL_GOLD_MYRIAD_BLADES));

    public static final SkillDefinition SKILL_WOOD_VINE_BIND = spellSkill(
            "wood_vine_bind", "wood_vine_bind", "木", SpiritElement.WOOD.color(), 30.0, 130, SpiritElement.WOOD);
    public static final Technique WOOD_VINE_BIND = new Technique(
            id("wood_vine_bind"), CultivationStage.QI_REFINING,
            1.4, 0.0, 2.0, SpiritElement.WOOD.color(),
            Category.SPELL_ART, null, SpiritElement.WOOD, List.of(SKILL_WOOD_VINE_BIND));

    public static final SkillDefinition SKILL_WATER_MIRROR_SHIELD = spellSkill(
            "water_mirror_shield", "water_mirror_shield", "水", SpiritElement.WATER.color(), 34.0, 160, SpiritElement.WATER);
    public static final Technique WATER_MIRROR_SHIELD = new Technique(
            id("water_mirror_shield"), CultivationStage.QI_REFINING,
            1.4, 0.0, 2.2, SpiritElement.WATER.color(),
            Category.SPELL_ART, null, SpiritElement.WATER, List.of(SKILL_WATER_MIRROR_SHIELD));

    public static final SkillDefinition SKILL_FIRE_CRIMSON_LOTUS = spellSkill(
            "fire_crimson_lotus", "fire_crimson_lotus", "火", SpiritElement.FIRE.color(), 35.0, 90, SpiritElement.FIRE);
    public static final Technique FIRE_CRIMSON_LOTUS = new Technique(
            id("fire_crimson_lotus"), CultivationStage.QI_REFINING,
            1.4, 0.0, 2.0, SpiritElement.FIRE.color(),
            Category.SPELL_ART, null, SpiritElement.FIRE, List.of(SKILL_FIRE_CRIMSON_LOTUS));

    public static final SkillDefinition SKILL_DIRT_EARTH_RIDGE = spellSkill(
            "dirt_earth_ridge", "dirt_earth_ridge", "土", SpiritElement.DIRT.color(), 34.0, 110, SpiritElement.DIRT);
    public static final Technique DIRT_EARTH_RIDGE = new Technique(
            id("dirt_earth_ridge"), CultivationStage.QI_REFINING,
            1.4, 0.3, 1.8, SpiritElement.DIRT.color(),
            Category.SPELL_ART, null, SpiritElement.DIRT, List.of(SKILL_DIRT_EARTH_RIDGE));

    public static final SkillDefinition SKILL_WIND_SOARING_GALE = spellSkill(
            "wind_soaring_gale", "wind_soaring_gale", "风", SpiritElement.WIND.color(), 28.0, 100, SpiritElement.WIND);
    public static final Technique WIND_SOARING_GALE = new Technique(
            id("wind_soaring_gale"), CultivationStage.QI_REFINING,
            1.4, 0.0, 2.2, SpiritElement.WIND.color(),
            Category.SPELL_ART, null, SpiritElement.WIND, List.of(SKILL_WIND_SOARING_GALE));

    public static final SkillDefinition SKILL_LIGHTNING_NINE_HEAVENS = spellSkill(
            "lightning_nine_heavens", "lightning_nine_heavens", "霄", SpiritElement.LIGHTNING.color(), 42.0, 120, SpiritElement.LIGHTNING);
    public static final Technique LIGHTNING_NINE_HEAVENS = new Technique(
            id("lightning_nine_heavens"), CultivationStage.FOUNDATION_ESTABLISHMENT,
            1.8, 0.0, 2.5, SpiritElement.LIGHTNING.color(),
            Category.SPELL_ART, null, SpiritElement.LIGHTNING, List.of(SKILL_LIGHTNING_NINE_HEAVENS));

    public static final SkillDefinition SKILL_ICE_FROST_CONES = spellSkill(
            "ice_frost_cones", "ice_frost_cones", "霜", SpiritElement.ICE.color(), 36.0, 100, SpiritElement.ICE);
    public static final Technique ICE_FROST_CONES = new Technique(
            id("ice_frost_cones"), CultivationStage.FOUNDATION_ESTABLISHMENT,
            1.8, 0.0, 2.5, SpiritElement.ICE.color(),
            Category.SPELL_ART, null, SpiritElement.ICE, List.of(SKILL_ICE_FROST_CONES));

    private static final List<Technique> ALL = List.of(
            // 心法 (7)
            BASIC_BODY_TEMPERING,
            QI_GATHERING,
            SHANGQING_PRIMORDIAL,
            TAIBAI_GOLD_SWORD,
            EVERGREEN_WOOD,
            XUANMING_WAVE,
            LIHUO_NINE_SUNS,
            // 兵诀 (7)
            AZURE_SWORD_ART,
            THUNDER_SWIFT_SWORD,
            RAGING_WAVE_SABER,
            ROAMING_DRAGON_SPEAR,
            MOUNTAIN_SHAKER_HAMMER,
            EIGHT_WASTES_FIST,
            NINE_TURNS_BODY,
            // 术法 (8)
            GOLD_MYRIAD_BLADES,
            WOOD_VINE_BIND,
            WATER_MIRROR_SHIELD,
            FIRE_CRIMSON_LOTUS,
            DIRT_EARTH_RIDGE,
            WIND_SOARING_GALE,
            LIGHTNING_NINE_HEAVENS,
            ICE_FROST_CONES
    );

    private static final Map<Identifier, Technique> BY_ID = new LinkedHashMap<>();
    private static final Map<Identifier, SkillDefinition> SKILLS_BY_ID = new LinkedHashMap<>();

    static {
        for (Technique t : ALL) {
            BY_ID.put(t.id(), t);
            for (SkillDefinition s : t.skills()) {
                SKILLS_BY_ID.put(s.id(), s);
            }
        }
    }

    public static List<Technique> all() {
        return ALL;
    }

    public static Optional<Technique> find(Identifier id) {
        return Optional.ofNullable(BY_ID.get(id));
    }

    public static Optional<Technique> findByString(String id) {
        if (id == null || id.isEmpty()) {
            return Optional.empty();
        }
        Identifier parsed = Identifier.tryParse(id);
        return parsed == null ? Optional.empty() : find(parsed);
    }

    public static Optional<SkillDefinition> findSkill(Identifier skillId) {
        return Optional.ofNullable(SKILLS_BY_ID.get(skillId));
    }

    public static Optional<SkillDefinition> findSkillByString(String skillId) {
        if (skillId == null || skillId.isEmpty()) {
            return Optional.empty();
        }
        Identifier parsed = Identifier.tryParse(skillId);
        return parsed == null ? Optional.empty() : findSkill(parsed);
    }

    /**
     * 动态构建玩家当前在左下角快捷招式栏中可见的招式列表（最多 8 格）：
     * 1. 最左侧：若主手握持对应武器（或空手且已学拳诀），挂载当前生效兵诀的 1~2 个专属武技；
     * 2. 紧随其后：按学习顺序排列所有已学的 {@link Category#SPELL_ART} 术法。
     */
    public static List<SkillDefinition> buildVisibleSkillBar(PlayerEntity player) {
        List<SkillDefinition> out = new ArrayList<>(8);
        WeaponArtType heldType = WeaponArtType.fromMainHand(player.getMainHandStack());
        if (heldType != null) {
            String activeArtId = CultivationData.activeWeaponArt(player, heldType);
            findByString(activeArtId).ifPresent(tech -> {
                if (tech.category() == Category.WEAPON_ART && tech.weaponArtType() == heldType) {
                    for (SkillDefinition sk : tech.skills()) {
                        if (out.size() < 8) {
                            out.add(sk);
                        }
                    }
                }
            });
        }
        for (String learnedId : CultivationData.techniques(player)) {
            if (out.size() >= 8) {
                break;
            }
            findByString(learnedId).ifPresent(tech -> {
                if (tech.category() == Category.SPELL_ART) {
                    for (SkillDefinition sk : tech.skills()) {
                        if (out.size() < 8) {
                            out.add(sk);
                        }
                    }
                }
            });
        }
        return out;
    }
}
