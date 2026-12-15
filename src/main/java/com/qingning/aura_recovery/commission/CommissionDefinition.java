package com.qingning.aura_recovery.commission;

import net.minecraft.item.Item;

import java.util.function.Supplier;

/**
 * 单条委托 / 悬赏条目定义（支持发布者 {@code issuerId} 与归属组织/宗门 {@code factionId}）。
 */
public record CommissionDefinition(
        String id,
        String issuerId,
        String factionId,
        String title,
        String briefing,
        Supplier<Item> requiredItem,
        int requiredCount,
        Supplier<Item> rewardItem,
        int rewardCount,
        int trustReward,
        int insightReward
) {
}
