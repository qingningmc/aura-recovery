package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * 服务端定期同步给客户端的当前灵气浓度与天地灵潮纪元（世界浓度、区块灵物加成、总浓度、纪元序号）。
 */
public record AuraDensitySyncPayload(
        double worldDensity,
        double chunkBonus,
        double totalDensity,
        int epochOrdinal
) implements CustomPayload {

    public static final CustomPayload.Id<AuraDensitySyncPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "aura_density_sync"));

    public static final PacketCodec<PacketByteBuf, AuraDensitySyncPayload> CODEC =
            CustomPayload.codecOf(
                    (payload, buf) -> {
                        buf.writeDouble(payload.worldDensity());
                        buf.writeDouble(payload.chunkBonus());
                        buf.writeDouble(payload.totalDensity());
                        buf.writeVarInt(payload.epochOrdinal());
                    },
                    buf -> new AuraDensitySyncPayload(
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readVarInt()
                    )
            );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
