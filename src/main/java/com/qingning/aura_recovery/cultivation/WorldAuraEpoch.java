package com.qingning.aura_recovery.cultivation;

/**
 * 天地灵气复苏纪元：
 * <ol>
 *   <li>{@link #DEPLETED}：第一纪 · 末法枯竭（未解封任何上古灵脉，世界灵气受限于软上限，筑基遭遇末法天道压制）；</li>
 *   <li>{@link #FIRST_TIDE}：第二纪 · 灵脉初潮（解封首条上古灵脉，末法压制解除，灵气开始缓慢回涌）；</li>
 *   <li>{@link #RECOVERY}：第三纪 · 灵气复苏（解封多条灵脉或世界灵气显著抬升，天地灵韵渐复）；</li>
 *   <li>{@link #GOLDEN_AGE}：第四纪 · 灵气大世（天地大兴，灵气充盈四海）。</li>
 * </ol>
 */
public enum WorldAuraEpoch {
    DEPLETED("depleted", 0.45, 0xFF9AA3AD),
    FIRST_TIDE("first_tide", 1.50, 0xFF7BF2DE),
    RECOVERY("recovery", 3.00, 0xFF63D99B),
    GOLDEN_AGE("golden_age", 4.00, 0xFFFFD86B);

    /** 青崖剑冢 · 首条被封印的上古灵脉 ID。 */
    public static final String VEIN_AZURE_CLIFF_SWORD = "azure_cliff_sword_vein";

    private final String id;
    private final double softDensityCap;
    private final int color;

    WorldAuraEpoch(String id, double softDensityCap, int color) {
        this.id = id;
        this.softDensityCap = softDensityCap;
        this.color = color;
    }

    public String id() {
        return this.id;
    }

    /** 当前纪元下，常规行为可推动的世界灵气软上限。 */
    public double softDensityCap() {
        return this.softDensityCap;
    }

    public int color() {
        return this.color;
    }

    public String titleTranslationKey() {
        return "aura.epoch.aura_recovery." + this.id;
    }

    public String subtitleTranslationKey() {
        return "aura.epoch.aura_recovery." + this.id + ".desc";
    }

    public static WorldAuraEpoch resolve(double worldDensity, int unlockedVeinCount) {
        if (worldDensity >= 3.0 && unlockedVeinCount >= 1) {
            return GOLDEN_AGE;
        }
        if (unlockedVeinCount >= 2 || (unlockedVeinCount >= 1 && worldDensity >= 1.5)) {
            return RECOVERY;
        }
        if (unlockedVeinCount >= 1) {
            return FIRST_TIDE;
        }
        return DEPLETED;
    }
}
