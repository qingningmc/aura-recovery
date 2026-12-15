package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * 客户端在修炼卷轴点击“破境 / 引动天劫”按钮时发给服务端的请求包。
 */
public record BreakthroughRequestPayload() implements CustomPayload {

    public static final CustomPayload.Id<BreakthroughRequestPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "breakthrough_request"));

    public static final PacketCodec<PacketByteBuf, BreakthroughRequestPayload> CODEC =
            CustomPayload.codecOf((payload, buf) -> {
            }, buf -> new BreakthroughRequestPayload());

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
