package com.qingning.aura_recovery.artifact;

/**
 * 器修乐器演奏、折扇挥洒与四兵动作连段/招架同步枚举（同时作为日后独立骨骼/关键帧动作系统的标准剪辑 ID）。
 */
public enum ArtifactPoseType {
    NONE(0.0F, false, false),

    // 雅器与折扇
    PLAYING_GUQIN(1.0F, true, false),
    PLAYING_JADE_FLUTE(1.0F, true, false),
    WAVING_FAN(0.55F, false, false),

    // 本命飞剑：轻灵斜撩 -> 回风反挑 -> 惊鸿横扫 / 右键斩空剑气
    SWORD_COMBO_1(0.36F, false, true),
    SWORD_COMBO_2(0.36F, false, true),
    SWORD_COMBO_3(0.46F, false, true),
    SWORD_SKILL_SLASH(0.48F, false, true),

    // 灵刀：断岳横斩 -> 撩云逆劈 -> 裂地重劈 / 右键烈风踏斩
    SABER_COMBO_1(0.44F, false, true),
    SABER_COMBO_2(0.44F, false, true),
    SABER_COMBO_3(0.54F, false, true),
    SABER_SKILL_CLEAVE(0.56F, false, true),

    // 灵枪：点星直刺 -> 横扫千军 -> 挑龙破阵 / 右键游龙破阵突
    SPEAR_COMBO_1(0.38F, false, true),
    SPEAR_COMBO_2(0.44F, false, true),
    SPEAR_COMBO_3(0.48F, false, true),
    SPEAR_SKILL_CHARGE(0.55F, false, true),

    // 灵锤：开山右摆 -> 震岳左抡 -> 崩天撼地 / 右键撼岳崩山击
    HAMMER_COMBO_1(0.52F, false, true),
    HAMMER_COMBO_2(0.52F, false, true),
    HAMMER_COMBO_3(0.65F, false, true),
    HAMMER_SKILL_SLAM(0.68F, false, true),

    // 独立按键兵器招架与精准弹反震击
    WEAPON_PARRY_GUARD(1.80F, true, true),
    WEAPON_PARRY_COUNTER(0.42F, false, true),

    // 打坐盘膝结印入定态（平地与蒲团通用，全员可见）
    MEDITATING(2.00F, true, false);

    private final float durationSeconds;
    private final boolean continuousLoop;
    private final boolean weaponAction;

    ArtifactPoseType(float durationSeconds, boolean continuousLoop, boolean weaponAction) {
        this.durationSeconds = durationSeconds;
        this.continuousLoop = continuousLoop;
        this.weaponAction = weaponAction;
    }

    public float durationSeconds() {
        return this.durationSeconds;
    }

    /** 是否为持续维持态（如抚琴、吹笛、按住横兵架势），重复刷新时不重置起始时间戳。 */
    public boolean isContinuousLoop() {
        return this.continuousLoop;
    }

    /** 是否为四类锻造灵兵的连段、战技或招架动作。 */
    public boolean isWeaponAction() {
        return this.weaponAction;
    }

    public static ArtifactPoseType comboClipFor(ForgingWeaponType type, int comboStage) {
        int stage = Math.clamp(comboStage, 1, 3);
        return switch (type) {
            case FLYING_SWORD -> stage == 1 ? SWORD_COMBO_1 : (stage == 2 ? SWORD_COMBO_2 : SWORD_COMBO_3);
            case SPIRIT_SABER -> stage == 1 ? SABER_COMBO_1 : (stage == 2 ? SABER_COMBO_2 : SABER_COMBO_3);
            case SPIRIT_SPEAR -> stage == 1 ? SPEAR_COMBO_1 : (stage == 2 ? SPEAR_COMBO_2 : SPEAR_COMBO_3);
            case SPIRIT_HAMMER -> stage == 1 ? HAMMER_COMBO_1 : (stage == 2 ? HAMMER_COMBO_2 : HAMMER_COMBO_3);
        };
    }

    public static ArtifactPoseType skillClipFor(ForgingWeaponType type) {
        return switch (type) {
            case FLYING_SWORD -> SWORD_SKILL_SLASH;
            case SPIRIT_SABER -> SABER_SKILL_CLEAVE;
            case SPIRIT_SPEAR -> SPEAR_SKILL_CHARGE;
            case SPIRIT_HAMMER -> HAMMER_SKILL_SLAM;
        };
    }

    public static ArtifactPoseType byOrdinal(int ord) {
        ArtifactPoseType[] vals = values();
        return (ord >= 0 && ord < vals.length) ? vals[ord] : NONE;
    }
}
