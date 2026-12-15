package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * C2S：百工灵案完成三道雕琢校音工序后请求凝器成宝。
 */
public record CraftArtisanArtifactPayload(String recipeId, String elementId, int score) implements CustomPayload {

    public static final CustomPayload.Id<CraftArtisanArtifactPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "craft_artisan_artifact"));

    public static final PacketCodec<PacketByteBuf, CraftArtisanArtifactPayload> CODEC =
            CustomPayload.codecOf(
                    (p, buf) -> {
                        buf.writeString(p.recipeId(), 32);
                        buf.writeString(p.elementId(), 16);
                        buf.writeVarInt(p.score());
                    },
                    buf -> new CraftArtisanArtifactPayload(
                            buf.readString(32),
                            buf.readString(16),
                            buf.readVarInt()));

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
