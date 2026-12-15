package com.qingning.aura_recovery.artifact;

import org.jspecify.annotations.Nullable;

/**
 * 锻灵砧可塑形武器谱系（按「锋/脊/柄」三段塑形值与轻重锤宽窄倾向匹配）：
 * 未来新增任意武器种类时，只需在此新增一条三段目标配方即可无缝接入侧屏预览与锻打定型！
 */
public enum ForgingWeaponType {
    FLYING_SWORD("flying_sword", 3, 2, 1, -4, 0, 0xFF7BE8D8),
    SPIRIT_SABER("spirit_saber", 2, 3, 1, 1, 4, 0xFFFFB85C),
    SPIRIT_SPEAR("spirit_spear", 4, 1, 1, -4, -1, 0xFF8CC8FF),
    SPIRIT_HAMMER("spirit_hammer", 3, 1, 2, 2, 4, 0xFFE88A6B);

    private final String id;
    private final int targetTip;
    private final int targetBody;
    private final int targetHilt;
    private final int minWidthBias;
    private final int maxWidthBias;
    private final int accentColor;

    ForgingWeaponType(String id, int targetTip, int targetBody, int targetHilt,
                      int minWidthBias, int maxWidthBias, int accentColor) {
        this.id = id;
        this.targetTip = targetTip;
        this.targetBody = targetBody;
        this.targetHilt = targetHilt;
        this.minWidthBias = minWidthBias;
        this.maxWidthBias = maxWidthBias;
        this.accentColor = accentColor;
    }

    public String id() {
        return this.id;
    }

    public String translationKey() {
        return "artifact.aura_recovery.weapon." + this.id;
    }

    public int targetTip() {
        return this.targetTip;
    }

    public int targetBody() {
        return this.targetBody;
    }

    public int targetHilt() {
        return this.targetHilt;
    }

    public int minWidthBias() {
        return this.minWidthBias;
    }

    public int maxWidthBias() {
        return this.maxWidthBias;
    }

    public int accentColor() {
        return this.accentColor;
    }

    public boolean matches(HotBlankData data) {
        return data.tipShape() >= this.targetTip
                && data.bodyShape() >= this.targetBody
                && data.hiltShape() >= this.targetHilt
                && data.widthBias() >= this.minWidthBias
                && data.widthBias() <= this.maxWidthBias;
    }

    public int distance(HotBlankData data) {
        int dTip = Math.abs(this.targetTip - data.tipShape());
        int dBody = Math.abs(this.targetBody - data.bodyShape());
        int dHilt = Math.abs(this.targetHilt - data.hiltShape());
        int dWidth = 0;
        if (data.widthBias() < this.minWidthBias) dWidth = this.minWidthBias - data.widthBias();
        else if (data.widthBias() > this.maxWidthBias) dWidth = data.widthBias() - this.maxWidthBias;
        return dTip * 2 + dBody * 2 + dHilt * 2 + dWidth * 3;
    }

    public static @Nullable ForgingWeaponType matchExact(HotBlankData data) {
        for (ForgingWeaponType type : values()) {
            if (type.matches(data)) {
                return type;
            }
        }
        return null;
    }

    public static ForgingWeaponType closestMatch(HotBlankData data) {
        ForgingWeaponType exact = matchExact(data);
        if (exact != null) {
            return exact;
        }
        ForgingWeaponType best = FLYING_SWORD;
        int bestDist = Integer.MAX_VALUE;
        for (ForgingWeaponType type : values()) {
            int d = type.distance(data);
            if (d < bestDist) {
                bestDist = d;
                best = type;
            }
        }
        return best;
    }
}
