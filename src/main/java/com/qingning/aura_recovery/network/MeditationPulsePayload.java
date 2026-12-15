package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** quality: 1 = 气海命中（150%），2 = 丹田正中完美周天（250%） */
public record MeditationPulsePayload(int quality) implements CustomPayload {

    public static final CustomPayload.Id<MeditationPulsePayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "meditation_pulse"));

    public static final PacketCodec<PacketByteBuf, MeditationPulsePayload> CODEC =
            CustomPayload.codecOf(
                    (p, buf) -> buf.writeVarInt(p.quality()),
                    buf -> new MeditationPulsePayload(buf.readVarInt()));

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
