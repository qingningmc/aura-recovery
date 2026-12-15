package com.qingning.aura_recovery.alchemy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;

import java.util.List;

/**
 * 丹药物品的自定义数据组件：记录品阶、副药性词条（最多 2 条）及成丹时的阴阳偏离度。
 */
public record PillData(PillGrade grade, List<HerbProperty> bonusProperties, int yinYangOffset) {

    public static final PillData DEFAULT = new PillData(PillGrade.MORTAL, List.of(), 0);

    public static final Codec<PillData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            PillGrade.CODEC.optionalFieldOf("grade", PillGrade.MORTAL).forGetter(PillData::grade),
            HerbProperty.CODEC.listOf().optionalFieldOf("bonus_properties", List.of()).forGetter(PillData::bonusProperties),
            Codec.INT.optionalFieldOf("yin_yang_offset", 0).forGetter(PillData::yinYangOffset)
    ).apply(instance, PillData::new));

    public static final PacketCodec<ByteBuf, PillData> PACKET_CODEC = PacketCodec.tuple(
            PillGrade.PACKET_CODEC, PillData::grade,
            HerbProperty.PACKET_CODEC.collect(PacketCodecs.toList()), PillData::bonusProperties,
            PacketCodecs.VAR_INT, PillData::yinYangOffset,
            PillData::new
    );

    public PillData {
        grade = grade == null ? PillGrade.MORTAL : grade;
        bonusProperties = bonusProperties == null ? List.of() : List.copyOf(bonusProperties);
        yinYangOffset = Math.max(0, yinYangOffset);
    }

    public boolean isPerfectBalance() {
        return this.yinYangOffset == 0;
    }
}
