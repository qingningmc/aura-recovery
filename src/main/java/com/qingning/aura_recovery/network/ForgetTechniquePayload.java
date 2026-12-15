package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record ForgetTechniquePayload(String techniqueId) implements CustomPayload {

    public static final CustomPayload.Id<ForgetTechniquePayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "forget_technique"));

    public static final PacketCodec<PacketByteBuf, ForgetTechniquePayload> CODEC =
            CustomPayload.codecOf(
                    (p, buf) -> buf.writeString(p.techniqueId()),
                    buf -> new ForgetTechniquePayload(buf.readString()));

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
