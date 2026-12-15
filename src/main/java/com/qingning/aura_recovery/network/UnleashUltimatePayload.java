package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record UnleashUltimatePayload() implements CustomPayload {

    public static final CustomPayload.Id<UnleashUltimatePayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "unleash_ultimate"));

    public static final PacketCodec<PacketByteBuf, UnleashUltimatePayload> CODEC =
            CustomPayload.codecOf((p, buf) -> {}, buf -> new UnleashUltimatePayload());

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
