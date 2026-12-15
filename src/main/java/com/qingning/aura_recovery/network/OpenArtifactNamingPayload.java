package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * S2C：重要法宝成器时或后续以灵笔/笔砚重题时，弹出「题铭赐名 / 抹去名号」小界面。
 */
public record OpenArtifactNamingPayload(
        String itemId,
        int gradeOrdinal,
        int accentColor,
        String currentName,
        boolean canClear
) implements CustomPayload {

    public static final CustomPayload.Id<OpenArtifactNamingPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "open_artifact_naming"));

    public static final PacketCodec<PacketByteBuf, OpenArtifactNamingPayload> CODEC =
            CustomPayload.codecOf(
                    (p, buf) -> {
                        buf.writeString(p.itemId(), 64);
                        buf.writeVarInt(p.gradeOrdinal());
                        buf.writeInt(p.accentColor());
                        buf.writeString(p.currentName() == null ? "" : p.currentName(), 32);
                        buf.writeBoolean(p.canClear());
                    },
                    buf -> new OpenArtifactNamingPayload(
                            buf.readString(64),
                            buf.readVarInt(),
                            buf.readInt(),
                            buf.readString(32),
                            buf.readBoolean()));

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
