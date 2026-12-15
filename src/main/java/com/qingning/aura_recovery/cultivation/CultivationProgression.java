package com.qingning.aura_recovery.cultivation;

/**
 * 境界数值、统一四小境分期、大小瓶颈上限及游历感悟/心性门槛换算表。
 */
public final class CultivationProgression {

    private CultivationProgression() {
    }

    /** 体魄属性满额上限（独立体修体质加成参考）。 */
    public static final double BODY_FULL_PHYSIQUE = 100.0;
    public static final double QI_BODY_BONUS_RATIO = 0.5;
    public static final int QI_MAX_LAYER = 10;

    /** 灵气被动吸收周期与基础速率。 */
    public static final int QI_ABSORB_INTERVAL_TICKS = 20;
    public static final double QI_ABSORB_PER_SECOND = 1.0;
    public static final double QI_ABSORB_FOUNDATION_MULTIPLIER = 4.0;

    /** 当前大境界 + 小境界所允许的修为上限（抵达即触及小境界瓶颈，不可越界溢出）。 */
    public static double subRealmCap(CultivationStage stage, SubRealm subRealm) {
        if (stage == CultivationStage.MORTAL) {
            return 0.0;
        }
        double start = stage.entryValue();
        double end = stage.fullTargetValue();
        double span = Math.max(1.0, end - start);
        return start + span * subRealm.capRatio();
    }

    /** 当前大境界 + 小境界的修为起点。 */
    public static double subRealmFloor(CultivationStage stage, SubRealm subRealm) {
        if (stage == CultivationStage.MORTAL) {
            return 0.0;
        }
        double start = stage.entryValue();
        double end = stage.fullTargetValue();
        double span = Math.max(1.0, end - start);
        return start + span * subRealm.minRatio();
    }

    /** 把修为值夹到当前大境界 + 小境界瓶颈允许范围内。 */
    public static double clampRealmValue(CultivationStage stage, SubRealm subRealm, double value) {
        if (stage == CultivationStage.MORTAL) {
            return 0.0;
        }
        double cap = subRealmCap(stage, subRealm);
        return Math.max(stage.entryValue(), Math.min(cap, value));
    }

    /** 兼容旧调用：未传小境时按当前大境绝对上限裁剪。 */
    public static double clampRealmValue(CultivationStage stage, double value) {
        if (stage == CultivationStage.MORTAL) {
            return 0.0;
        }
        return Math.max(stage.entryValue(), Math.min(stage.fullTargetValue(), value));
    }

    /** 突破当前小境界/大境界瓶颈所需的「游历感悟」门槛（鼓励踏足九州山海与历练）。 */
    public static int requiredInsightForNext(CultivationStage stage, SubRealm subRealm) {
        if (stage == CultivationStage.MORTAL) {
            return 0;
        }
        int stageTier = Math.max(1, stage.ordinal()); // 炼气=1, 筑基=2, 金丹=3...
        int subStep = subRealm.ordinal() + 1;         // 前=1, 中=2, 后=3, 圆满(大瓶颈)=4
        if (subRealm.isPeak()) {
            // 大境界圆满冲关：要求更厚实的游历感悟
            return stageTier * 60 + 20;
        }
        return (stageTier - 1) * 55 + subStep * 18;
    }

    /**
     * 已取消心性破境硬门槛：心性改为 {@code -100 ~ +100} 正魔双极轴，仅影响天劫形态与魔道强破机制。
     * 保留此方法恒返 {@code 0} 以维持兼容。
     */
    @Deprecated
    public static int requiredMindStateForNext(CultivationStage stage, SubRealm subRealm) {
        return 0;
    }

    /** 小境界破关所需少量灵气催化（大境界突破走 {@link SpiritElement#breakthroughQiCost}）。 */
    public static double minorBreakthroughQiCost(CultivationStage stage, SubRealm subRealm) {
        if (stage == CultivationStage.MORTAL || subRealm.isPeak()) {
            return 0.0;
        }
        return Math.round(stage.maxQi() * (0.12 + subRealm.ordinal() * 0.05));
    }

    /** 体魄进度（0..1）。 */
    public static double physiqueProgress(double physique) {
        return Math.max(0.0, Math.min(1.0, physique / BODY_FULL_PHYSIQUE));
    }

    /** 根据当前大境与小境计算单灵根基准灵气上限。 */
    public static double maxQi(CultivationStage stage, SubRealm subRealm) {
        if (stage == CultivationStage.MORTAL) {
            return 0.0;
        }
        return stage.maxQi() * subRealm.qiCapacityRatio();
    }

    /** 根据当前大境 + 小境 + 灵根数量计算实际灵气上限。 */
    public static double maxQi(CultivationStage stage, SubRealm subRealm, int rootMask) {
        return maxQi(stage, subRealm) * SpiritElement.qiCapacityMultiplier(rootMask);
    }

    /** 兼容旧调用：由修为推算近似进度档（1..10）。 */
    public static int qiLayer(double realmValue) {
        double ratio = Math.clamp(realmValue / Math.max(1.0, CultivationStage.FOUNDATION_ESTABLISHMENT.entryValue()), 0.0, 1.0);
        return Math.max(1, Math.min(QI_MAX_LAYER, 1 + (int) Math.floor(ratio * 9.0)));
    }

    /** 兼容旧调用：按旧 layer(1..10) 换算灵气上限。 */
    public static double maxQi(CultivationStage stage, int layer, int rootMask) {
        if (stage == CultivationStage.MORTAL) {
            return 0.0;
        }
        SubRealm sr = layer <= 3 ? SubRealm.EARLY : (layer <= 6 ? SubRealm.MIDDLE : (layer <= 9 ? SubRealm.LATE : SubRealm.PEAK));
        return maxQi(stage, sr, rootMask);
    }
}
