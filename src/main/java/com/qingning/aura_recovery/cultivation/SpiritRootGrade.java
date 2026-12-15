package com.qingning.aura_recovery.cultivation;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.util.math.random.Random;

/**
 * 灵根品阶（与五行元素数量相互独立）：
 * 凡品 → 灵品 → 地品 → 天品 → 先天品。
 * 决定基础修炼/吸纳效率以及与对应属性灵石的共鸣倍率。
 */
public enum SpiritRootGrade {
    MORTAL("mortal", 40, 0x8A8A8A, 0.90, 1.35),
    SPIRIT("spirit", 32, 0x2E9E5B, 1.00, 1.50),
    EARTH("earth", 18, 0x2288CC, 1.20, 1.65),
    HEAVEN("heaven", 8, 0xC88A14, 1.45, 1.85),
    CHAOS("chaos", 2, 0x9C3CE6, 1.80, 2.10);

    private final String id;
    private final int weight;
    private final int color;
    private final double efficiencyMultiplier;
    private final double matchingMultiplier;

    SpiritRootGrade(String id, int weight, int color, double efficiencyMultiplier, double matchingMultiplier) {
        this.id = id;
        this.weight = weight;
        this.color = color;
        this.efficiencyMultiplier = efficiencyMultiplier;
        this.matchingMultiplier = matchingMultiplier;
    }

    public String id() {
        return this.id;
    }

    public int color() {
        return this.color;
    }

    /** 修炼与灵气吸纳基础效率倍率。 */
    public double efficiencyMultiplier() {
        return this.efficiencyMultiplier;
    }

    /** 吸收与自身灵根属性匹配灵石时的共鸣倍率。 */
    public double matchingMultiplier() {
        return this.matchingMultiplier;
    }

    public String translationKey() {
        return "spirit_root.tier." + Aura_Recovery.MOD_ID + "." + this.id;
    }

    public static SpiritRootGrade byId(String id) {
        for (SpiritRootGrade grade : values()) {
            if (grade.id.equalsIgnoreCase(id)) {
                return grade;
            }
        }
        return SPIRIT;
    }

    public static SpiritRootGrade rollRandom(Random random) {
        int total = 0;
        for (SpiritRootGrade grade : values()) {
            total += grade.weight;
        }
        int roll = random.nextInt(total);
        int acc = 0;
        for (SpiritRootGrade grade : values()) {
            acc += grade.weight;
            if (roll < acc) {
                return grade;
            }
        }
        return SPIRIT;
    }
}
