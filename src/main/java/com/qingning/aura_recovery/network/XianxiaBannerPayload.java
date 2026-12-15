package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;
import net.minecraft.util.Identifier;

/**
 * S2C：顶部非遮挡「水墨卷轴横幅」通知（用于破境、天劫、灵潮更迭、剑心/体修突破等重要播报），
 * 取代会遮挡画面中央与准星的原版 {@code TitleS2CPacket}。
 */
public record XianxiaBannerPayload(
        Text title,
        Text subtitle,
        int accentColor,
        int durationTicks
) implements CustomPayload {

    public static final CustomPayload.Id<XianxiaBannerPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "xianxia_banner"));

    public static final PacketCodec<RegistryByteBuf, XianxiaBannerPayload> CODEC = PacketCodec.tuple(
            TextCodecs.UNLIMITED_REGISTRY_PACKET_CODEC, XianxiaBannerPayload::title,
            TextCodecs.UNLIMITED_REGISTRY_PACKET_CODEC, XianxiaBannerPayload::subtitle,
            PacketCodecs.INTEGER, XianxiaBannerPayload::accentColor,
            PacketCodecs.VAR_INT, XianxiaBannerPayload::durationTicks,
            XianxiaBannerPayload::new
    );

    /** 标记位：附带该高位掩码时，客户端以「右上角宣纸手记提示卡」（类似神秘时代进度弹窗）展示，不占顶部中央横批。 */
    public static final int CORNER_TOAST_FLAG = 0x02000000;

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }

    /** 向单个玩家发送顶部仙侠水墨横幅（自动检查客户端支持）。 */
    public static void send(ServerPlayerEntity player, Text title, Text subtitle, int accentColor, int durationTicks) {
        if (player == null) {
            return;
        }
        if (ServerPlayNetworking.canSend(player, ID)) {
            ServerPlayNetworking.send(player, new XianxiaBannerPayload(
                    title == null ? Text.empty() : title,
                    subtitle == null ? Text.empty() : subtitle,
                    accentColor,
                    Math.max(40, durationTicks)
            ));
        }
    }

    /** 向单个玩家发送右上角「手记探索推进」宣纸侧边弹窗（不遮挡视野，不阻塞中央破境横幅）。 */
    public static void sendCornerToast(ServerPlayerEntity player, Text title, Text subtitle, int accentRgb, int durationTicks) {
        int tagged = CORNER_TOAST_FLAG | (accentRgb & 0x00FFFFFF);
        send(player, title, subtitle, tagged, Math.max(60, durationTicks));
    }
}
