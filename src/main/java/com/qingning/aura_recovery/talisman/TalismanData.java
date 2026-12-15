package com.qingning.aura_recovery.talisman;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import org.jspecify.annotations.Nullable;

/**
 * 成品符箓的自定义数据组件：记录符种、五行元素（元素符）、品阶、成符评分与是否盲画。
 */
public record TalismanData(TalismanKind kind, String elementId, PillGrade grade, int score, boolean blindTraced) {

    public static final TalismanData DEFAULT = new TalismanData(TalismanKind.QI_GATHER_FU, "", PillGrade.MORTAL, 50, false);

    public static final Codec<TalismanData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            TalismanKind.CODEC.optionalFieldOf("kind", TalismanKind.QI_GATHER_FU).forGetter(TalismanData::kind),
            Codec.STRING.optionalFieldOf("element", "").forGetter(TalismanData::elementId),
            PillGrade.CODEC.optionalFieldOf("grade", PillGrade.MORTAL).forGetter(TalismanData::grade),
            Codec.INT.optionalFieldOf("score", 50).forGetter(TalismanData::score),
            Codec.BOOL.optionalFieldOf("blind_traced", false).forGetter(TalismanData::blindTraced)
    ).apply(instance, TalismanData::new));

    public static final PacketCodec<ByteBuf, TalismanData> PACKET_CODEC = PacketCodec.tuple(
            TalismanKind.PACKET_CODEC, TalismanData::kind,
            PacketCodecs.STRING, TalismanData::elementId,
            PillGrade.PACKET_CODEC, TalismanData::grade,
            PacketCodecs.VAR_INT, TalismanData::score,
            PacketCodecs.BOOLEAN, TalismanData::blindTraced,
            TalismanData::new
    );

    public TalismanData {
        kind = kind == null ? TalismanKind.QI_GATHER_FU : kind;
        elementId = elementId == null ? "" : elementId;
        grade = grade == null ? PillGrade.MORTAL : grade;
        score = Math.clamp(score, 0, 100);
    }

    public @Nullable SpiritElement element() {
        if (this.elementId.isEmpty()) {
            return null;
        }
        for (SpiritElement el : SpiritElement.values()) {
            if (el.id().equals(this.elementId)) {
                return el;
            }
        }
        return null;
    }

    public static PillGrade gradeFromScore(int score) {
        if (score >= 93) {
            return PillGrade.INNATE;
        }
        if (score >= 82) {
            return PillGrade.HEAVEN;
        }
        if (score >= 66) {
            return PillGrade.EARTH;
        }
        if (score >= 48) {
            return PillGrade.SPIRIT;
        }
        return PillGrade.MORTAL;
    }
}
