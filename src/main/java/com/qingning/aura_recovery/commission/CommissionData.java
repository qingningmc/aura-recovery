package com.qingning.aura_recovery.commission;

import com.mojang.serialization.Codec;
import com.qingning.aura_recovery.Aura_Recovery;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * 通用委托 / 悬赏系统玩家持久化数据：
 * 当前服务于 6 位九州匠人的每日小委托，数据结构原生以 {@code issuerId}（发布者 / 宗门 / 组织）为键，
 * 未来扩展「各州悬赏榜」「宗门历练任务」时无需迁移存档即可无缝复用！
 */
public final class CommissionData {

    private CommissionData() {
    }

    /** 当前已接取的委托：issuerId -> "commissionId|acceptedDay" */
    public static final AttachmentType<Map<String, String>> ACTIVE_COMMISSIONS = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "active_commissions"),
            builder -> builder
                    .initializer(Map::of)
                    .persistent(Codec.unboundedMap(Codec.STRING, Codec.STRING))
                    .copyOnDeath());

    /** 每个发布者最近一次完成委托的游戏日：issuerId -> day */
    public static final AttachmentType<Map<String, Long>> LAST_COMPLETED_DAY = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "commission_completed_day"),
            builder -> builder
                    .initializer(Map::of)
                    .persistent(Codec.unboundedMap(Codec.STRING, Codec.LONG))
                    .copyOnDeath());

    /** 玩家历史累计完成委托总数（用于未来宗门声望与称号解锁）。 */
    public static final AttachmentType<Integer> TOTAL_COMPLETED = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "commission_total_completed"),
            builder -> builder
                    .initializer(() -> 0)
                    .persistent(Codec.INT)
                    .copyOnDeath());

    public static void register() {
    }

    public static String activeEntry(PlayerEntity player, String issuerId) {
        Map<String, String> map = player.getAttached(ACTIVE_COMMISSIONS);
        return map == null ? null : map.get(issuerId);
    }

    public static void setActive(PlayerEntity player, String issuerId, String commissionId, long day) {
        Map<String, String> cur = player.getAttached(ACTIVE_COMMISSIONS);
        Map<String, String> next = cur == null ? new HashMap<>() : new HashMap<>(cur);
        next.put(issuerId, commissionId + "|" + day);
        player.setAttached(ACTIVE_COMMISSIONS, Map.copyOf(next));
    }

    public static void clearActive(PlayerEntity player, String issuerId) {
        Map<String, String> cur = player.getAttached(ACTIVE_COMMISSIONS);
        if (cur == null || !cur.containsKey(issuerId)) {
            return;
        }
        Map<String, String> next = new HashMap<>(cur);
        next.remove(issuerId);
        player.setAttached(ACTIVE_COMMISSIONS, Map.copyOf(next));
    }

    public static boolean completedToday(PlayerEntity player, String issuerId, long today) {
        Map<String, Long> map = player.getAttached(LAST_COMPLETED_DAY);
        if (map == null) {
            return false;
        }
        Long last = map.get(issuerId);
        return last != null && last == today;
    }

    public static void markCompleted(PlayerEntity player, String issuerId, long today) {
        clearActive(player, issuerId);
        Map<String, Long> cur = player.getAttached(LAST_COMPLETED_DAY);
        Map<String, Long> next = cur == null ? new HashMap<>() : new HashMap<>(cur);
        next.put(issuerId, today);
        player.setAttached(LAST_COMPLETED_DAY, Map.copyOf(next));
        int total = totalCompleted(player) + 1;
        player.setAttached(TOTAL_COMPLETED, total);
    }

    public static int totalCompleted(PlayerEntity player) {
        Integer v = player.getAttached(TOTAL_COMPLETED);
        return v == null ? 0 : Math.max(0, v);
    }
}
