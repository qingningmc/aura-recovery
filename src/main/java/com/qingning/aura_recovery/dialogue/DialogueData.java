package com.qingning.aura_recovery.dialogue;

import com.mojang.serialization.Codec;
import com.qingning.aura_recovery.Aura_Recovery;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 玩家与残魂 / 宗门修士等 NPC 的持久关系数据（信任度、每日论道冷却、已领取传承）。
 */
public final class DialogueData {

    public static final int MAX_TRUST = 100;

    private DialogueData() {
    }

    /** 玩家对各 NPC 的信任度/好感度（speakerId -> 0..100）。 */
    public static final AttachmentType<Map<String, Integer>> TRUST = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "dialogue_trust"),
            builder -> builder
                    .initializer(Map::of)
                    .persistent(Codec.unboundedMap(Codec.STRING, Codec.INT))
                    .copyOnDeath());

    /** 每日论道冷却记录（speakerId -> 上次论道的世界天数）。 */
    public static final AttachmentType<Map<String, Long>> DAILY_CHAT_DAY = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "dialogue_daily_day"),
            builder -> builder
                    .initializer(Map::of)
                    .persistent(Codec.unboundedMap(Codec.STRING, Codec.LONG))
                    .copyOnDeath());

    /** 已领取的传承/事件标记（例如 {@code "remnant_soul:qi_gathering"}）。 */
    public static final AttachmentType<List<String>> CLAIMED_REWARDS = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "dialogue_claimed"),
            builder -> builder
                    .initializer(List::of)
                    .persistent(Codec.STRING.listOf())
                    .copyOnDeath());

    /** 玩家当前拜入的师父/接引修士 ID（空字符串表示尚未拜师）。 */
    public static final AttachmentType<String> MASTER_ID = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "dialogue_master"),
            builder -> builder
                    .initializer(() -> "")
                    .persistent(Codec.STRING)
                    .copyOnDeath());

    public static void register() {
        // 触发静态初始化，确保 AttachmentType 在注册阶段完成注册
    }

    public static String getMasterId(PlayerEntity player) {
        String id = player.getAttached(MASTER_ID);
        return id == null ? "" : id;
    }

    public static void setMasterId(PlayerEntity player, String masterId) {
        player.setAttached(MASTER_ID, masterId == null ? "" : masterId);
    }

    public static int getTrust(PlayerEntity player, String speakerId) {
        return Math.max(0, Math.min(MAX_TRUST, player.getAttachedOrCreate(TRUST).getOrDefault(speakerId, 0)));
    }

    public static int setTrust(PlayerEntity player, String speakerId, int value) {
        int clamped = Math.max(0, Math.min(MAX_TRUST, value));
        Map<String, Integer> map = new HashMap<>(player.getAttachedOrCreate(TRUST));
        map.put(speakerId, clamped);
        player.setAttached(TRUST, Map.copyOf(map));
        return clamped;
    }

    public static int addTrust(PlayerEntity player, String speakerId, int delta) {
        return setTrust(player, speakerId, getTrust(player, speakerId) + delta);
    }

    public static boolean canDailyChat(PlayerEntity player, String speakerId, long currentDay) {
        long last = player.getAttachedOrCreate(DAILY_CHAT_DAY).getOrDefault(speakerId, -1L);
        return currentDay > last;
    }

    public static void markDailyChat(PlayerEntity player, String speakerId, long currentDay) {
        Map<String, Long> map = new HashMap<>(player.getAttachedOrCreate(DAILY_CHAT_DAY));
        map.put(speakerId, currentDay);
        player.setAttached(DAILY_CHAT_DAY, Map.copyOf(map));
    }

    public static boolean hasClaimed(PlayerEntity player, String rewardKey) {
        return player.getAttachedOrCreate(CLAIMED_REWARDS).contains(rewardKey);
    }

    public static void markClaimed(PlayerEntity player, String rewardKey) {
        List<String> list = new ArrayList<>(player.getAttachedOrCreate(CLAIMED_REWARDS));
        if (!list.contains(rewardKey)) {
            list.add(rewardKey);
            player.setAttached(CLAIMED_REWARDS, List.copyOf(list));
        }
    }

    public static String trustTierLabel(int trust) {
        if (trust >= 85) {
            return "托付传承";
        }
        if (trust >= 55) {
            return "忘年道友";
        }
        if (trust >= 25) {
            return "渐生信赖";
        }
        if (trust >= 10) {
            return "初识相谈";
        }
        return "萍水初逢";
    }
}
