package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;

/**
 * C2S：乐器演奏音符与收音请求（声学音程【谐律 / 裂律】由服务端权威演算，无需客户端上报共鸣布尔位）。
 * <ul>
 *   <li>{@code action}：0 = 古琴拨弦，1 = 玉笛吹响（持续长音），3 = 玉笛松键收音，4 = 退出演奏收手归姿</li>
 *   <li>{@code semitoneOffset}：半音偏移（中音宫 C4 = +6）</li>
 *   <li>{@code placedPos}：若在桌案摆放的 1×2 古琴上弹奏，记录琴首坐标以便从琴身散出音符灵韵</li>
 * </ul>
 */
public record PlayInstrumentNotePayload(
        int action,
        int semitoneOffset,
        @Nullable BlockPos placedPos
) implements CustomPayload {

    public static final CustomPayload.Id<PlayInstrumentNotePayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "play_instrument_note"));

    public static final PacketCodec<PacketByteBuf, PlayInstrumentNotePayload> CODEC =
            CustomPayload.codecOf(
                    (p, buf) -> {
                        buf.writeVarInt(p.action());
                        buf.writeVarInt(p.semitoneOffset());
                        buf.writeBoolean(p.placedPos() != null);
                        if (p.placedPos() != null) {
                            buf.writeBlockPos(p.placedPos());
                        }
                    },
                    buf -> {
                        int act = buf.readVarInt();
                        int semi = buf.readVarInt();
                        BlockPos pos = buf.readBoolean() ? buf.readBlockPos() : null;
                        return new PlayInstrumentNotePayload(act, semi, pos);
                    });

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
