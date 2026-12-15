package com.qingning.aura_recovery.sword;

import com.mojang.serialization.Codec;
import com.qingning.aura_recovery.Aura_Recovery;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * 剑修专属玩家附加数据：剑心感悟、当前剑意、已解锁剑意、剑势与养剑进度。
 */
public final class SwordData {

    private SwordData() {
    }

    public static final AttachmentType<Integer> SWORD_HEART_XP = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "sword_heart_xp"),
            builder -> builder
                    .initializer(() -> 0)
                    .persistent(Codec.INT)
                    .syncWith(PacketCodecs.INTEGER, AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    public static final AttachmentType<String> SWORD_INTENT_STYLE = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "sword_intent_style"),
            builder -> builder
                    .initializer(() -> SwordIntentStyle.SHARP.id())
                    .persistent(Codec.STRING)
                    .syncWith(PacketCodecs.STRING, AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    public static final AttachmentType<List<String>> UNLOCKED_INTENTS = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "unlocked_sword_intents"),
            builder -> builder
                    .initializer(() -> List.of(SwordIntentStyle.SHARP.id()))
                    .persistent(Codec.STRING.listOf())
                    .syncWith(PacketCodecs.STRING.collect(PacketCodecs.toList()), AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    public static final AttachmentType<Integer> SWORD_MOMENTUM = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "sword_momentum"),
            builder -> builder
                    .initializer(() -> 0)
                    .syncWith(PacketCodecs.INTEGER, AttachmentSyncPredicate.targetOnly()));

    public static final AttachmentType<Integer> SWORD_NURTURE = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "sword_nurture"),
            builder -> builder
                    .initializer(() -> 0)
                    .syncWith(PacketCodecs.INTEGER, AttachmentSyncPredicate.targetOnly()));

    public static void register() {
        // 触发静态初始化完成 Attachment 注册
    }

    public static int swordHeartXp(PlayerEntity player) {
        return Math.max(0, player.getAttachedOrCreate(SWORD_HEART_XP));
    }

    public static SwordHeartRealm realm(PlayerEntity player) {
        return SwordHeartRealm.fromXp(swordHeartXp(player));
    }

    public static void setSwordHeartXp(PlayerEntity player, int xp) {
        player.setAttached(SWORD_HEART_XP, Math.max(0, xp));
    }

    /** 增加剑心感悟，若突破至更高剑心境则返回新境界，否则返回 null。 */
    public static SwordHeartRealm addSwordHeartXp(PlayerEntity player, int delta) {
        if (delta <= 0) {
            return null;
        }
        SwordHeartRealm before = realm(player);
        int nextXp = swordHeartXp(player) + delta;
        setSwordHeartXp(player, nextXp);
        SwordHeartRealm after = SwordHeartRealm.fromXp(nextXp);
        return after.ordinal() > before.ordinal() ? after : null;
    }

    public static SwordIntentStyle intent(PlayerEntity player) {
        return SwordIntentStyle.byId(player.getAttachedOrCreate(SWORD_INTENT_STYLE));
    }

    public static void setIntent(PlayerEntity player, SwordIntentStyle style) {
        if (style == null) {
            return;
        }
        unlockIntent(player, style);
        player.setAttached(SWORD_INTENT_STYLE, style.id());
    }

    public static List<String> unlockedIntents(PlayerEntity player) {
        List<String> list = player.getAttachedOrCreate(UNLOCKED_INTENTS);
        if (list.isEmpty()) {
            return List.of(SwordIntentStyle.SHARP.id());
        }
        return list;
    }

    public static boolean isIntentUnlocked(PlayerEntity player, SwordIntentStyle style) {
        return unlockedIntents(player).contains(style.id());
    }

    public static boolean unlockIntent(PlayerEntity player, SwordIntentStyle style) {
        List<String> cur = new ArrayList<>(unlockedIntents(player));
        if (cur.contains(style.id())) {
            return false;
        }
        cur.add(style.id());
        player.setAttached(UNLOCKED_INTENTS, List.copyOf(cur));
        return true;
    }

    /** 解锁下一个尚未掌握的剑意，若全部已掌握则返回 null。 */
    public static SwordIntentStyle unlockNextIntent(PlayerEntity player) {
        for (SwordIntentStyle style : SwordIntentStyle.values()) {
            if (!isIntentUnlocked(player, style)) {
                unlockIntent(player, style);
                return style;
            }
        }
        return null;
    }

    /** 在已解锁剑意中循环切换。 */
    public static SwordIntentStyle cycleIntent(PlayerEntity player) {
        List<String> unlocked = unlockedIntents(player);
        if (unlocked.size() <= 1) {
            return intent(player);
        }
        String curId = intent(player).id();
        int idx = unlocked.indexOf(curId);
        String nextId = unlocked.get((idx + 1) % unlocked.size());
        SwordIntentStyle next = SwordIntentStyle.byId(nextId);
        player.setAttached(SWORD_INTENT_STYLE, next.id());
        return next;
    }

    public static int momentum(PlayerEntity player) {
        return Math.max(0, Math.min(100, player.getAttachedOrCreate(SWORD_MOMENTUM)));
    }

    public static void setMomentum(PlayerEntity player, int value) {
        player.setAttached(SWORD_MOMENTUM, Math.max(0, Math.min(100, value)));
    }

    public static int nurture(PlayerEntity player) {
        return Math.max(0, Math.min(100, player.getAttachedOrCreate(SWORD_NURTURE)));
    }

    public static void setNurture(PlayerEntity player, int value) {
        player.setAttached(SWORD_NURTURE, Math.max(0, Math.min(100, value)));
    }
}
