package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * C2S：玩家为法宝确认题铭赐名，或抹去落款恢复朴素本名。
 */
public record NameArtifactPayload(String customName, boolean clearName) implements CustomPayload {

    public static final CustomPayload.Id<NameArtifactPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "name_artifact"));

    public static final PacketCodec<PacketByteBuf, NameArtifactPayload> CODEC =
            CustomPayload.codecOf(
                    (p, buf) -> {
                        buf.writeString(p.customName() == null ? "" : p.customName(), 32);
                        buf.writeBoolean(p.clearName());
                    },
                    buf -> new NameArtifactPayload(buf.readString(32), buf.readBoolean()));

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
