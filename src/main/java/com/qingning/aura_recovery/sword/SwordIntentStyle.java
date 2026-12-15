package com.qingning.aura_recovery.sword;

/**
 * 四大剑意流派：可于古剑碑参悟解锁，并在修炼卷轴中自由切换。
 */
public enum SwordIntentStyle {
    SHARP("sharp", 0xFFE6F4FF),
    AZURE_LOTUS("azure_lotus", 0xFF5AF2D6),
    FROST_THUNDER("frost_thunder", 0xFF80C8FF),
    RIGHTEOUS("righteous", 0xFFFFDC7A);

    private final String id;
    private final int accentColor;

    SwordIntentStyle(String id, int accentColor) {
        this.id = id;
        this.accentColor = accentColor;
    }

    public String id() {
        return id;
    }

    public int accentColor() {
        return accentColor;
    }

    public int rgb() {
        return accentColor & 0xFFFFFF;
    }

    public String translationKey() {
        return "sword.aura_recovery.intent." + id;
    }

    public String descKey() {
        return "sword.aura_recovery.intent." + id + ".desc";
    }

    public static SwordIntentStyle byId(String id) {
        if (id != null) {
            for (SwordIntentStyle s : values()) {
                if (s.id.equals(id)) {
                    return s;
                }
            }
        }
        return SHARP;
    }
}
