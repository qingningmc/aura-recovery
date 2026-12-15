package com.qingning.aura_recovery.alchemy;

/**
 * 基础丹药大类（6 种核心丹型，拒绝穷举配方）：
 * 5 种基础主药性各对应一种，另加三味以上灵草阴阳圆满时触发的「破境丹」。
 */
public enum PillType {
    QI_GATHERING("qi_gathering", 0x6EEAD6),
    REJUVENATION("rejuvenation", 0xF06A7E),
    BODY_TEMPERING("body_tempering", 0xF2A649),
    SOUL_NOURISHING("soul_nourishing", 0xB88CFF),
    HARMONY("harmony", 0xF5DD8A),
    FOUNDATION("foundation", 0xFFE37A);

    private final String id;
    private final int particleColor;

    PillType(String id, int particleColor) {
        this.id = id;
        this.particleColor = particleColor;
    }

    public String id() {
        return this.id;
    }

    public int particleColor() {
        return this.particleColor;
    }

    public String usedMessageKey() {
        return "cultivation.pill." + this.id + "_used";
    }
}
