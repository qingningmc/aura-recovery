package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * C2S：客户端请求开启与指定角色（例如 {@code "remnant_soul"}）的对话。
 */
public record DialogueRequestPayload(String speakerId) implements CustomPayload {

    public static final CustomPayload.Id<DialogueRequestPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "dialogue_request"));

    public static final PacketCodec<PacketByteBuf, DialogueRequestPayload> CODEC =
            CustomPayload.codecOf(
                    (payload, buf) -> buf.writeString(payload.speakerId(), 64),
                    buf -> new DialogueRequestPayload(buf.readString(64))
            );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
