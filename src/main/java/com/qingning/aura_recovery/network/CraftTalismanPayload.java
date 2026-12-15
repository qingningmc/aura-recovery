package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.talisman.TalismanKind;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * C2S：客户端提交一次画符结算请求，服务端校验耗材与静案范围后发放出成品符箓。
 */
public record CraftTalismanPayload(
        TalismanKind kind,
        String elementId,
        int score,
        boolean blindTraced,
        boolean onDesk
) implements CustomPayload {

    public static final CustomPayload.Id<CraftTalismanPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "craft_talisman"));

    public static final PacketCodec<PacketByteBuf, CraftTalismanPayload> CODEC =
            CustomPayload.codecOf(
                    (p, buf) -> {
                        TalismanKind.PACKET_CODEC.encode(buf, p.kind());
                        buf.writeString(p.elementId(), 16);
                        buf.writeVarInt(p.score());
                        buf.writeBoolean(p.blindTraced());
                        buf.writeBoolean(p.onDesk());
                    },
                    buf -> new CraftTalismanPayload(
                            TalismanKind.PACKET_CODEC.decode(buf),
                            buf.readString(16),
                            buf.readVarInt(),
                            buf.readBoolean(),
                            buf.readBoolean()
                    ));

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
