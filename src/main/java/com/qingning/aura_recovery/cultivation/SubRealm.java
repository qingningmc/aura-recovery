package com.qingning.aura_recovery.cultivation;

import com.qingning.aura_recovery.Aura_Recovery;

/**
 * 修真大境界下的统一四小境分期：前期 → 中期 → 后期 → 圆满（大瓶颈）。
 * <p>
 * 每个小境均有独立修为上限，抵达后触发小境界瓶颈，须凭借游历感悟与心性破关，方可继续攀升，避免纯靠堆数值一步登天。
 */
public enum SubRealm {
    EARLY("early", 0.00, 0.30, 0.42F),
    MIDDLE("middle", 0.30, 0.65, 0.66F),
    LATE("late", 0.65, 1.00, 0.88F),
    PEAK("peak", 1.00, 1.00, 1.00F);

    private final String id;
    private final double minRatio;
    private final double capRatio;
    private final float qiCapacityRatio;

    SubRealm(String id, double minRatio, double capRatio, float qiCapacityRatio) {
        this.id = id;
        this.minRatio = minRatio;
        this.capRatio = capRatio;
        this.qiCapacityRatio = qiCapacityRatio;
    }

    public String id() {
        return this.id;
    }

    public double minRatio() {
        return this.minRatio;
    }

    /** 当前小境允许修为推进到的本大境比例上限（抵达即进入小境界瓶颈）。 */
    public double capRatio() {
        return this.capRatio;
    }

    /** 当前小境可容纳的丹田灵气占本大境满额的比例。 */
    public float qiCapacityRatio() {
        return this.qiCapacityRatio;
    }

    public boolean isPeak() {
        return this == PEAK;
    }

    public SubRealm next() {
        SubRealm[] values = values();
        int n = ordinal() + 1;
        return n < values.length ? values[n] : this;
    }

    public String translationKey() {
        return "sub_realm." + Aura_Recovery.MOD_ID + "." + this.id;
    }

    public static SubRealm byId(String id) {
        if (id != null) {
            for (SubRealm sr : values()) {
                if (sr.id.equals(id)) {
                    return sr;
                }
            }
        }
        return EARLY;
    }
}
