package com.qingning.aura_recovery.planting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.qingning.aura_recovery.alchemy.PillGrade;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;

/**
 * 灵酒葫芦内存放的灵酒数据：记录灵酒品种、陈酿品阶与剩余可饮口数（0..8 口）。
 */
public record SpiritWineData(
        SpiritWineType wineType,
        PillGrade grade,
        int sips
) {
    public static final int MAX_SIPS = 8;

    public static final SpiritWineData EMPTY = new SpiritWineData(SpiritWineType.PEACH_BLOSSOM, PillGrade.MORTAL, 0);

    public static final Codec<SpiritWineData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            SpiritWineType.CODEC.optionalFieldOf("wine_type", SpiritWineType.PEACH_BLOSSOM).forGetter(SpiritWineData::wineType),
            PillGrade.CODEC.optionalFieldOf("grade", PillGrade.MORTAL).forGetter(SpiritWineData::grade),
            Codec.INT.optionalFieldOf("sips", 0).forGetter(SpiritWineData::sips)
    ).apply(instance, SpiritWineData::new));

    public static final PacketCodec<ByteBuf, SpiritWineData> PACKET_CODEC = PacketCodec.tuple(
            SpiritWineType.PACKET_CODEC, SpiritWineData::wineType,
            PillGrade.PACKET_CODEC, SpiritWineData::grade,
            PacketCodecs.VAR_INT, SpiritWineData::sips,
            SpiritWineData::new
    );

    public SpiritWineData {
        wineType = wineType == null ? SpiritWineType.PEACH_BLOSSOM : wineType;
        grade = grade == null ? PillGrade.MORTAL : grade;
        sips = Math.clamp(sips, 0, MAX_SIPS);
    }

    public boolean isEmpty() {
        return sips <= 0;
    }

    public SpiritWineData withSips(int nextSips) {
        return new SpiritWineData(this.wineType, this.grade, Math.clamp(nextSips, 0, MAX_SIPS));
    }
}
