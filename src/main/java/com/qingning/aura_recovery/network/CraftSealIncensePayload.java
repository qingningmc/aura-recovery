package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * C2S：客户端完成宋代「打香篆」小游戏后提交成篆请求。
 */
public record CraftSealIncensePayload(
        String patternId,
        String scentId,
        int quality
) implements CustomPayload {

    public static final CustomPayload.Id<CraftSealIncensePayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "craft_seal_incense"));

    public static final PacketCodec<PacketByteBuf, CraftSealIncensePayload> CODEC =
            CustomPayload.codecOf(
                    (p, buf) -> {
                        buf.writeString(p.patternId(), 32);
                        buf.writeString(p.scentId(), 32);
                        buf.writeVarInt(p.quality());
                    },
                    buf -> new CraftSealIncensePayload(
                            buf.readString(32),
                            buf.readString(32),
                            buf.readVarInt()
                    ));

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
