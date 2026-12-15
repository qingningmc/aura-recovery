package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * S2C：打开画符界面。
 * <ul>
 *   <li>{@code onDesk}：是否在「画符案」旁挥毫（静案加持 +6 分）</li>
 *   <li>{@code elementMask}：背包中拥有的五行灵石位掩码（bit0..4 对应 {@code SpiritElement.values()}，创造模式全亮）</li>
 *   <li>{@code maxGradeOrdinal}：当前修为境界与灵根天赋允许凝成的最高符箓品阶序号（0..4）</li>
 * </ul>
 */
public record OpenTalismanScreenPayload(boolean onDesk, int elementMask, int maxGradeOrdinal) implements CustomPayload {

    public static final CustomPayload.Id<OpenTalismanScreenPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "open_talisman_screen"));

    public static final PacketCodec<PacketByteBuf, OpenTalismanScreenPayload> CODEC =
            CustomPayload.codecOf(
                    (p, buf) -> {
                        buf.writeBoolean(p.onDesk());
                        buf.writeVarInt(p.elementMask());
                        buf.writeVarInt(p.maxGradeOrdinal());
                    },
                    buf -> new OpenTalismanScreenPayload(buf.readBoolean(), buf.readVarInt(), buf.readVarInt()));

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
