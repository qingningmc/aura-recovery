package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * 服务端同步玩家御剑飞行状态给客户端，用于渲染脚下 3D 流光飞剑。
 */
public record SwordFlightSyncPayload(int entityId, boolean flying) implements CustomPayload {
    public static final CustomPayload.Id<SwordFlightSyncPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "sword_flight_sync"));

    public static final PacketCodec<RegistryByteBuf, SwordFlightSyncPayload> CODEC =
            PacketCodec.tuple(
                    PacketCodecs.VAR_INT, SwordFlightSyncPayload::entityId,
                    PacketCodecs.BOOLEAN, SwordFlightSyncPayload::flying,
                    SwordFlightSyncPayload::new
            );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
