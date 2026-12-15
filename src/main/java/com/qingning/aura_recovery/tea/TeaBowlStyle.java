package com.qingning.aura_recovery.tea;

import com.qingning.aura_recovery.item.ModItems;
import net.minecraft.item.Item;
import net.minecraft.util.StringIdentifiable;

/**
 * 建盏釉色规格：对应古窑窑变烧出的三种建盏，决定盏壁色调、击拂起沫加成与放置形态。
 */
public enum TeaBowlStyle implements StringIdentifiable {
    BLACK("black", "乌金建盏", 0xFF1A181C, 0xFF3F3530, 0xFF5A4E47, 1.00F),
    HARE_FUR("hare_fur", "兔毫建盏", 0xFF1F1918, 0xFF7B6554, 0xFFB8A38F, 1.20F),
    YOBEN("yoben", "曜变金毫盏", 0xFF14182C, 0xFF2E4E7E, 0xFFD9AE54, 1.45F);

    private final String id;
    private final String displayName;
    private final int bodyColor;
    private final int rimColor;
    private final int highlightColor;
    private final float whiskBonus;

    TeaBowlStyle(String id, String displayName, int bodyColor, int rimColor, int highlightColor, float whiskBonus) {
        this.id = id;
        this.displayName = displayName;
        this.bodyColor = bodyColor;
        this.rimColor = rimColor;
        this.highlightColor = highlightColor;
        this.whiskBonus = whiskBonus;
    }

    public String id() {
        return this.id;
    }

    @Override
    public String asString() {
        return this.id;
    }

    public String displayName() {
        return this.displayName;
    }

    public int bodyColor() {
        return this.bodyColor;
    }

    public int rimColor() {
        return this.rimColor;
    }

    public int highlightColor() {
        return this.highlightColor;
    }

    public float whiskBonus() {
        return this.whiskBonus;
    }

    public Item emptyBowlItem() {
        return switch (this) {
            case BLACK -> ModItems.JIANZHAN_BLACK;
            case HARE_FUR -> ModItems.JIANZHAN_HARE_FUR;
            case YOBEN -> ModItems.JIANZHAN_YOBEN;
        };
    }

    public static TeaBowlStyle byId(String id) {
        if (id != null) {
            for (TeaBowlStyle s : values()) {
                if (s.id.equals(id)) {
                    return s;
                }
            }
        }
        return BLACK;
    }
}
