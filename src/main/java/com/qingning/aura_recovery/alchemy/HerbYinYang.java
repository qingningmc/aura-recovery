package com.qingning.aura_recovery.alchemy;

/**
 * 药材阴阳属性（寒热极性）：与主药性独立，用于炼丹炉阴阳配平。
 */
public enum HerbYinYang {
    PURE_YIN("pure_yin", -2, 0xFF5CC8FF),
    MINOR_YIN("minor_yin", -1, 0xFF8BE0E8),
    BALANCED("balanced", 0, 0xFFD8D6C8),
    MINOR_YANG("minor_yang", 1, 0xFFFFB86C),
    PURE_YANG("pure_yang", 2, 0xFFFF6B57);

    private final String id;
    private final int polarity;
    private final int color;

    HerbYinYang(String id, int polarity, int color) {
        this.id = id;
        this.polarity = polarity;
        this.color = color;
    }

    public String id() {
        return this.id;
    }

    public int polarity() {
        return this.polarity;
    }

    public int color() {
        return this.color;
    }

    public String translationKey() {
        return "herb.yinyang.aura_recovery." + this.id;
    }

    public String signedString() {
        if (this.polarity > 0) {
            return "+" + this.polarity;
        }
        return String.valueOf(this.polarity);
    }
}
