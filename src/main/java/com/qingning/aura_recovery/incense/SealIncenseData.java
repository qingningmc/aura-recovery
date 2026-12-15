package com.qingning.aura_recovery.incense;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;

/**
 * 成品「篆香」携带的数据组件：花纹、香型与打篆品相（1=凡、2=雅、3=绝）。
 */
public record SealIncenseData(String patternId, String scentId, int quality) {

    public static final SealIncenseData DEFAULT = new SealIncenseData(
            IncensePattern.HUIWEN.id(), IncenseScent.CYPRESS.id(), 2);

    public static final Codec<SealIncenseData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("pattern").forGetter(SealIncenseData::patternId),
            Codec.STRING.fieldOf("scent").forGetter(SealIncenseData::scentId),
            Codec.INT.fieldOf("quality").forGetter(SealIncenseData::quality)
    ).apply(instance, SealIncenseData::new));

    public static final PacketCodec<RegistryByteBuf, SealIncenseData> PACKET_CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, SealIncenseData::patternId,
            PacketCodecs.STRING, SealIncenseData::scentId,
            PacketCodecs.VAR_INT, SealIncenseData::quality,
            SealIncenseData::new
    );

    public IncensePattern pattern() {
        return IncensePattern.byId(this.patternId);
    }

    public IncenseScent scent() {
        return IncenseScent.byId(this.scentId);
    }

    public String qualityLabel() {
        return switch (this.quality) {
            case 3 -> "极品";
            case 2 -> "雅品";
            default -> "清品";
        };
    }
}
