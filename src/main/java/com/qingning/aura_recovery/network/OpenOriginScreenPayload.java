package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * S2C：通知客户端打开《九州舆图 · 入世择州》古卷开局选择界面。
 */
public record OpenOriginScreenPayload(boolean firstJoin) implements CustomPayload {

    public static final CustomPayload.Id<OpenOriginScreenPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "open_origin_screen"));

    public static final PacketCodec<RegistryByteBuf, OpenOriginScreenPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.BOOLEAN, OpenOriginScreenPayload::firstJoin, OpenOriginScreenPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
