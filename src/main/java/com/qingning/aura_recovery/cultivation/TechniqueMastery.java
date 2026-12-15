package com.qingning.aura_recovery.cultivation;

import com.qingning.aura_recovery.Aura_Recovery;

/**
 * 功法熟练度阶段：入门 → 小成 → 大成 → 圆满。
 * 随着打坐运功、实战施放或重复参悟玉简不断提升熟练度，逐步发掘功法潜力。
 */
public enum TechniqueMastery {
    NOVICE("novice", 0, 1.00, 0x6E5740),
    MINOR("minor", 100, 1.25, 0x2E8A57),
    MAJOR("major", 300, 1.55, 0x2277BB),
    PERFECTION("perfection", 700, 2.00, 0xC88A14);

    private final String id;
    private final int minProficiency;
    private final double powerMultiplier;
    private final int color;

    TechniqueMastery(String id, int minProficiency, double powerMultiplier, int color) {
        this.id = id;
        this.minProficiency = minProficiency;
        this.powerMultiplier = powerMultiplier;
        this.color = color;
    }

    public String id() {
        return this.id;
    }

    public int minProficiency() {
        return this.minProficiency;
    }

    public double powerMultiplier() {
        return this.powerMultiplier;
    }

    public int color() {
        return this.color;
    }

    public String translationKey() {
        return "technique.mastery." + Aura_Recovery.MOD_ID + "." + this.id;
    }

    public TechniqueMastery next() {
        TechniqueMastery[] all = values();
        int idx = ordinal() + 1;
        return idx < all.length ? all[idx] : this;
    }

    public static TechniqueMastery fromProficiency(int proficiency) {
        TechniqueMastery result = NOVICE;
        for (TechniqueMastery m : values()) {
            if (proficiency >= m.minProficiency) {
                result = m;
            }
        }
        return result;
    }
}
