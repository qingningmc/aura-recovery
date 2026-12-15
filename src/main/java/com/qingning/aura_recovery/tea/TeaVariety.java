package com.qingning.aura_recovery.tea;

import com.qingning.aura_recovery.item.ModItems;
import net.minecraft.item.Item;

/**
 * 四味九州点茶茶末：分别取材墨竹沥、夜荷露、百花蜜与玄冰晶屑。
 */
public enum TeaVariety {
    BAMBOO_DEW("bamboo_dew", "墨竹清露茶", "涤荡药力淤积 · 清心提速", 0x4E7D4A, 0x9CD18E),
    LOTUS_FOAM("lotus_foam", "夜荷雪沫茶", "凝神补气 · 夜明生辉", 0x467670, 0xA8DDD4),
    FLOWER_HONEY("flower_honey", "百花蜜香茶", "甘润生津 · 舒缓回血", 0x9F6E34, 0xE8C37D),
    FROST_FRUIT("frost_fruit", "玄冰冷萃茶", "寒玉醒神 · 抗火轻身", 0x4F7AA0, 0xB8E2FC);

    private final String id;
    private final String displayName;
    private final String effectDesc;
    private final int soupColor;
    private final int foamTintColor;

    TeaVariety(String id, String displayName, String effectDesc, int soupColor, int foamTintColor) {
        this.id = id;
        this.displayName = displayName;
        this.effectDesc = effectDesc;
        this.soupColor = soupColor;
        this.foamTintColor = foamTintColor;
    }

    public String id() {
        return this.id;
    }

    public String displayName() {
        return this.displayName;
    }

    public String effectDesc() {
        return this.effectDesc;
    }

    public int soupColor() {
        return this.soupColor;
    }

    public int foamTintColor() {
        return this.foamTintColor;
    }

    public Item powderItem() {
        return switch (this) {
            case BAMBOO_DEW -> ModItems.BAMBOO_TEA_POWDER;
            case LOTUS_FOAM -> ModItems.LOTUS_TEA_POWDER;
            case FLOWER_HONEY -> ModItems.HONEY_TEA_POWDER;
            case FROST_FRUIT -> ModItems.FROST_TEA_POWDER;
        };
    }

    public static TeaVariety byId(String id) {
        if (id != null) {
            for (TeaVariety v : values()) {
                if (v.id.equals(id)) {
                    return v;
                }
            }
        }
        return BAMBOO_DEW;
    }
}
