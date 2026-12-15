package com.qingning.aura_recovery.body;

import com.mojang.serialization.Codec;
import com.qingning.aura_recovery.Aura_Recovery;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.Identifier;

/**
 * 体修专属玩家附加数据：肉身淬炼度、战意血气与药浴余韵时长。
 */
public final class BodyData {

    private BodyData() {
    }

    public static final AttachmentType<Integer> BODY_XP = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "body_xp"),
            builder -> builder
                    .initializer(() -> 0)
                    .persistent(Codec.INT)
                    .syncWith(PacketCodecs.INTEGER, AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    public static final AttachmentType<Integer> BLOOD_QI = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "blood_qi"),
            builder -> builder
                    .initializer(() -> 0)
                    .syncWith(PacketCodecs.INTEGER, AttachmentSyncPredicate.targetOnly()));

    public static final AttachmentType<Integer> BATH_AFTERGLOW_TICKS = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "bath_afterglow_ticks"),
            builder -> builder
                    .initializer(() -> 0)
                    .persistent(Codec.INT)
                    .syncWith(PacketCodecs.INTEGER, AttachmentSyncPredicate.targetOnly()));

    public static void register() {
        // 触发静态初始化
    }

    public static int bodyXp(PlayerEntity player) {
        return Math.max(0, player.getAttachedOrCreate(BODY_XP));
    }

    public static BodyRealm realm(PlayerEntity player) {
        return BodyRealm.fromXp(bodyXp(player));
    }

    public static void setBodyXp(PlayerEntity player, int xp) {
        player.setAttached(BODY_XP, Math.max(0, xp));
    }

    /**
     * 增加肉身淬炼度（若处于「药浴余韵」状态自动享双倍加成）；
     * 若突破至更高肉身境则返回新境界，否则返回 null。
     */
    public static BodyRealm addBodyXp(PlayerEntity player, int delta) {
        if (delta <= 0) {
            return null;
        }
        int mult = hasBathAfterglow(player) ? 2 : 1;
        BodyRealm before = realm(player);
        int nextXp = bodyXp(player) + delta * mult;
        setBodyXp(player, nextXp);
        BodyRealm after = BodyRealm.fromXp(nextXp);
        return after.ordinal() > before.ordinal() ? after : null;
    }

    public static int bloodQi(PlayerEntity player) {
        return Math.max(0, Math.min(100, player.getAttachedOrCreate(BLOOD_QI)));
    }

    public static void setBloodQi(PlayerEntity player, int value) {
        player.setAttached(BLOOD_QI, Math.max(0, Math.min(100, value)));
    }

    public static int bathAfterglowTicks(PlayerEntity player) {
        return Math.max(0, player.getAttachedOrCreate(BATH_AFTERGLOW_TICKS));
    }

    public static boolean hasBathAfterglow(PlayerEntity player) {
        return bathAfterglowTicks(player) > 0;
    }

    public static void setBathAfterglowTicks(PlayerEntity player, int ticks) {
        player.setAttached(BATH_AFTERGLOW_TICKS, Math.max(0, ticks));
    }
}
