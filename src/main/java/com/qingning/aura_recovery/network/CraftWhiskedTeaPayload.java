package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * 客户端点茶并完成自由手绘「茶百戏」后，请求服务端消耗建盏与茶末并赐予成品点茶盏。
 */
public record CraftWhiskedTeaPayload(String bowlId, String teaId, int quality, String artPixels) implements CustomPayload {

    public static final Id<CraftWhiskedTeaPayload> ID =
            new Id<>(Identifier.of(Aura_Recovery.MOD_ID, "craft_whisked_tea"));

    public static final PacketCodec<ByteBuf, CraftWhiskedTeaPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, CraftWhiskedTeaPayload::bowlId,
            PacketCodecs.STRING, CraftWhiskedTeaPayload::teaId,
            PacketCodecs.VAR_INT, CraftWhiskedTeaPayload::quality,
            PacketCodecs.STRING, CraftWhiskedTeaPayload::artPixels,
            CraftWhiskedTeaPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
