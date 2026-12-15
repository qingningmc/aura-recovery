package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * 客户端按下「御剑飞行」键（默认 X）发往服务端，切换踏剑升空 / 收剑落地状态。
 */
public record ToggleSwordFlightPayload() implements CustomPayload {
    public static final CustomPayload.Id<ToggleSwordFlightPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "toggle_sword_flight"));

    public static final PacketCodec<RegistryByteBuf, ToggleSwordFlightPayload> CODEC =
            PacketCodec.unit(new ToggleSwordFlightPayload());

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
