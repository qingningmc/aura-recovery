package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SkillCooldownSyncPayload(Identifier skillId, int remainingTicks, int totalTicks) implements CustomPayload {

    public static final CustomPayload.Id<SkillCooldownSyncPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "skill_cooldown_sync"));

    public static final PacketCodec<PacketByteBuf, SkillCooldownSyncPayload> CODEC =
            CustomPayload.codecOf(
                    (p, buf) -> {
                        buf.writeIdentifier(p.skillId());
                        buf.writeVarInt(p.remainingTicks());
                        buf.writeVarInt(p.totalTicks());
                    },
                    buf -> new SkillCooldownSyncPayload(buf.readIdentifier(), buf.readVarInt(), buf.readVarInt()));

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
