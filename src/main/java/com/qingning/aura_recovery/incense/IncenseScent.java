package com.qingning.aura_recovery.incense;

import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.item.ModItems;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * 四大宋代雅香香型（不同香粉压出不同颜色、烟气与书房/洞府增益）：
 */
public enum IncenseScent {
    CYPRESS("cypress", "古柏沉香", 0xC89B54, 0xE6D8B8, "安神聚气 · 缓慢恢复灵气"),
    MAPLE("maple", "赤枫暖香", 0xD4623A, 0xF5B68C, "温阳回春 · 缓慢回复气血"),
    LOTUS("lotus", "荷露清香", 0x6EC8B4, 0xB8F5E6, "清心明神 · 身轻如燕"),
    GHOST("ghost", "幽灯安魂香", 0x7A9CE8, 0xA8D4FF, "宁魂破妄 · 清晰夜视");

    private final String id;
    private final String displayName;
    private final int powderColor;
    private final int smokeColor;
    private final String effectSummary;

    IncenseScent(String id, String displayName, int powderColor, int smokeColor, String effectSummary) {
        this.id = id;
        this.displayName = displayName;
        this.powderColor = powderColor;
        this.smokeColor = smokeColor;
        this.effectSummary = effectSummary;
    }

    public String id() {
        return this.id;
    }

    public String displayName() {
        return this.displayName;
    }

    public int powderColor() {
        return this.powderColor;
    }

    public int smokeColor() {
        return this.smokeColor;
    }

    public String effectSummary() {
        return this.effectSummary;
    }

    public String effectDesc() {
        return this.effectSummary;
    }

    public Item powderItem() {
        return switch (this) {
            case CYPRESS -> ModItems.CYPRESS_INCENSE_POWDER;
            case MAPLE -> ModItems.MAPLE_INCENSE_POWDER;
            case LOTUS -> ModItems.LOTUS_INCENSE_POWDER;
            case GHOST -> ModItems.GHOST_INCENSE_POWDER;
        };
    }

    /** 燃香期间每 2 秒为 10 格内修士施加对应雅香温润增益。 */
    public void applyAuraPulse(ServerPlayerEntity player, int quality) {
        double mult = 1.0 + Math.max(0, quality - 1) * 0.35;
        switch (this) {
            case CYPRESS -> CultivationData.setQi(player, CultivationData.qi(player) + 1.2 * mult);
            case MAPLE -> player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 65, 0, true, false));
            case LOTUS -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 75, 0, true, false));
                CultivationData.setQi(player, CultivationData.qi(player) + 0.6 * mult);
            }
            case GHOST -> player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 260, 0, true, false));
        }
        if (player.getRandom().nextFloat() < 0.05F) {
            CultivationData.nourishMindState(player, 1, 50);
        }
    }

    public static IncenseScent byId(String id) {
        for (IncenseScent s : values()) {
            if (s.id.equals(id)) {
                return s;
            }
        }
        return CYPRESS;
    }
}
