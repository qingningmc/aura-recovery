package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record CastSkillPayload(Identifier skillId) implements CustomPayload {

    public static final CustomPayload.Id<CastSkillPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "cast_skill"));

    public static final PacketCodec<PacketByteBuf, CastSkillPayload> CODEC =
            CustomPayload.codecOf(
                    (p, buf) -> buf.writeIdentifier(p.skillId()),
                    buf -> new CastSkillPayload(buf.readIdentifier()));

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
