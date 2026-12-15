package com.qingning.aura_recovery.artifact;

import net.minecraft.util.StringIdentifiable;

/**
 * 百工灵案可雕琢的风雅法宝品类：
 * <ul>
 *   <li>{@link #GUQIN}：流云古琴（丝桐拨弦雅器，范围天音震波与抚琴定心）；</li>
 *   <li>{@link #JADE_FLUTE}：清音玉笛（竹玉吹管雅器，长音绵延与裂空穿透笛芒）；</li>
 *   <li>{@link #SPIRIT_FAN}：逍遥折扇（御风奇宝，低头振风冲霄缓降、平推万里破妄罡风）。</li>
 * </ul>
 */
public enum ArtisanRecipeType implements StringIdentifiable {
    GUQIN("guqin", "block.aura_recovery.guqin", 0xFFE8C67A),
    JADE_FLUTE("jade_flute", "item.aura_recovery.jade_flute", 0xFF7CE8C6),
    SPIRIT_FAN("spirit_fan", "item.aura_recovery.spirit_fan", 0xFF9ED8FF);

    private final String id;
    private final String translationKey;
    private final int accentColor;

    ArtisanRecipeType(String id, String translationKey, int accentColor) {
        this.id = id;
        this.translationKey = translationKey;
        this.accentColor = accentColor;
    }

    public String id() {
        return this.id;
    }

    public String translationKey() {
        return this.translationKey;
    }

    public int accentColor() {
        return this.accentColor;
    }

    @Override
    public String asString() {
        return this.id;
    }

    public static ArtisanRecipeType byId(String id) {
        for (ArtisanRecipeType t : values()) {
            if (t.id.equals(id)) {
                return t;
            }
        }
        return GUQIN;
    }
}
