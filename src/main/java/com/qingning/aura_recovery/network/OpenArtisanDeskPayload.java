package com.qingning.aura_recovery.network;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * S2C：打开百工灵案雕琢界面。
 * <ul>
 *   <li>{@code craftableMask}：背包当前材料可雕琢的品类掩码（bit0=古琴, bit1=玉笛, bit2=折扇）</li>
 *   <li>{@code elementMask}：背包中拥有的灵石元素掩码（bit0..4=五行，bit5=无属性纯净灵石）</li>
 *   <li>{@code maxGradeOrdinal}：玩家当前境界与材料可承载的最高品阶序号（0..4）</li>
 * </ul>
 */
public record OpenArtisanDeskPayload(int craftableMask, int elementMask, int maxGradeOrdinal) implements CustomPayload {

    public static final CustomPayload.Id<OpenArtisanDeskPayload> ID =
            new CustomPayload.Id<>(Identifier.of(Aura_Recovery.MOD_ID, "open_artisan_desk"));

    public static final PacketCodec<PacketByteBuf, OpenArtisanDeskPayload> CODEC =
            CustomPayload.codecOf(
                    (p, buf) -> {
                        buf.writeVarInt(p.craftableMask());
                        buf.writeVarInt(p.elementMask());
                        buf.writeVarInt(p.maxGradeOrdinal());
                    },
                    buf -> new OpenArtisanDeskPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
