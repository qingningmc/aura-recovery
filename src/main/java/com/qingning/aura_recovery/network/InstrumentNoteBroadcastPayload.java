package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.UUID;

/**
 * S2C：向周围玩家广播古琴拨弦、玉笛起音与玉笛收音事件（驱动客户端高保真多音区采样/物理弦管音源与持续长音）。
 * <ul>
 *   <li>{@code action}：0 = 古琴拨弦，1 = 玉笛吹响（持续长音直至收音），3 = 玉笛松键柔和收音</li>
 * </ul>
 */
public record InstrumentNoteBroadcastPayload(
        UUID playerUuid,
        double x,
        double y,
        double z,
        int action,
        int semitoneOffset
) implements CustomPayload {

    public static final CustomPayload.Id<InstrumentNoteBroadcastPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "instrument_note_broadcast"));

    public static final PacketCodec<PacketByteBuf, InstrumentNoteBroadcastPayload> CODEC =
            CustomPayload.codecOf(
                    (p, buf) -> {
                        buf.writeUuid(p.playerUuid());
                        buf.writeDouble(p.x());
                        buf.writeDouble(p.y());
                        buf.writeDouble(p.z());
                        buf.writeVarInt(p.action());
                        buf.writeVarInt(p.semitoneOffset());
                    },
                    buf -> new InstrumentNoteBroadcastPayload(
                            buf.readUuid(),
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readDouble(),
                            buf.readVarInt(),
                            buf.readVarInt()));

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
