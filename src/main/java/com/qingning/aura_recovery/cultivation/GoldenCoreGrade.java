package com.qingning.aura_recovery.cultivation;

import net.minecraft.entity.player.PlayerEntity;

/**
 * 金丹成色品级：结丹成功时依据灵根数量、灵根品阶、心性与体魄根基评定，提供永久被动回气效率加成。
 */
public enum GoldenCoreGrade {
    NONE("none", "cultivation.golden_core.none", 0xFF9098A0, 1.00),
    LOW("low", "cultivation.golden_core.low", 0xFFC8A878, 1.12),
    MID("mid", "cultivation.golden_core.mid", 0xFF8EE0C8, 1.25),
    HIGH("high", "cultivation.golden_core.high", 0xFF78D2FF, 1.40),
    FLAWLESS("flawless", "cultivation.golden_core.flawless", 0xFFE6A8FF, 1.60),
    NINE_TURNS("nine_turns", "cultivation.golden_core.nine_turns", 0xFFFFDC66, 1.85);

    private final String id;
    private final String translationKey;
    private final int color;
    private final double qiRegenMultiplier;

    GoldenCoreGrade(String id, String translationKey, int color, double qiRegenMultiplier) {
        this.id = id;
        this.translationKey = translationKey;
        this.color = color;
        this.qiRegenMultiplier = qiRegenMultiplier;
    }

    public String id() {
        return this.id;
    }

    public String translationKey() {
        return this.translationKey;
    }

    public int color() {
        return this.color;
    }

    public double qiRegenMultiplier() {
        return this.qiRegenMultiplier;
    }

    public static GoldenCoreGrade byId(String id) {
        if (id == null || id.isEmpty()) {
            return NONE;
        }
        for (GoldenCoreGrade g : values()) {
            if (g.id.equals(id)) {
                return g;
            }
        }
        return NONE;
    }

    /** 结丹瞬间按灵根纯度、灵根品阶、道心稳固度与体魄根基综合评定金丹成色。 */
    public static GoldenCoreGrade evaluate(PlayerEntity player) {
        int roots = CultivationData.ensureSpiritRoots(player);
        int rootCount = Math.max(1, Integer.bitCount(roots & SpiritElement.ALL_MASK));
        SpiritRootGrade rootGrade = CultivationData.spiritRootGrade(player);
        int mind = CultivationData.mindState(player);
        double physique = CultivationData.physique(player);

        int score = 0;
        // 灵根纯度（单灵根/变异天灵根最高分）
        score += switch (rootCount) {
            case 1 -> 40;
            case 2 -> 30;
            case 3 -> 20;
            default -> 10;
        };
        // 灵根独立品阶
        score += rootGrade.ordinal() * 10; // 0..40
        // 心性澄明加分（清正道心额外 +12，极致魔心亦凭狠辣根基 +6）
        if (CultivationData.isRighteousMind(mind)) {
            score += 12;
        } else if (CultivationData.isDemonicMind(mind)) {
            score += 6;
        } else {
            score += 4;
        }
        // 体魄根基（最高 +14）
        score += (int) Math.min(14, physique / 60.0);

        if (score >= 88) {
            return NINE_TURNS;
        }
        if (score >= 70) {
            return FLAWLESS;
        }
        if (score >= 52) {
            return HIGH;
        }
        if (score >= 34) {
            return MID;
        }
        return LOW;
    }
}
