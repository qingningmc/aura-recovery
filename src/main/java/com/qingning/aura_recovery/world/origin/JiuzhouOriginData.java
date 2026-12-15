package com.qingning.aura_recovery.world.origin;

import com.mojang.serialization.Codec;
import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.world.biome.JiuzhouRegion;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.Identifier;

/**
 * 玩家九州开局出身持久化数据：
 * <ul>
 *   <li>记录是否已完成入世择州与所属开局大州；</li>
 *   <li>预留出身势力（{@code origin_faction}）与先天体质（{@code origin_constitution}）扩展位，供后续无缝接入。</li>
 * </ul>
 */
public final class JiuzhouOriginData {

    public static final AttachmentType<Boolean> ORIGIN_CHOSEN = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "jiuzhou_origin_chosen"),
            builder -> builder
                    .initializer(() -> false)
                    .persistent(Codec.BOOL)
                    .syncWith(PacketCodecs.BOOLEAN, AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    public static final AttachmentType<String> ORIGIN_REGION = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "jiuzhou_origin_region"),
            builder -> builder
                    .initializer(() -> JiuzhouRegion.QINGYA.id())
                    .persistent(Codec.STRING)
                    .syncWith(PacketCodecs.STRING, AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    /** 预留扩展位：开局出身势力（默认散修）。 */
    public static final AttachmentType<String> ORIGIN_FACTION = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "jiuzhou_origin_faction"),
            builder -> builder
                    .initializer(() -> "wandering")
                    .persistent(Codec.STRING)
                    .syncWith(PacketCodecs.STRING, AttachmentSyncPredicate.targetOnly())
                    .copyOnDeath());

    private JiuzhouOriginData() {
    }

    public static void register() {
        // 触发静态初始化
    }

    public static boolean hasChosenOrigin(PlayerEntity player) {
        Boolean v = player.getAttached(ORIGIN_CHOSEN);
        return v != null && v;
    }

    public static void setOrigin(PlayerEntity player, JiuzhouRegion region) {
        player.setAttached(ORIGIN_CHOSEN, true);
        player.setAttached(ORIGIN_REGION, region.id());
    }

    public static JiuzhouRegion getOriginRegion(PlayerEntity player) {
        String id = player.getAttached(ORIGIN_REGION);
        return JiuzhouRegion.byId(id);
    }
}
