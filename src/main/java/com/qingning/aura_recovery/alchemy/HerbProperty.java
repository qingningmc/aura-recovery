package com.qingning.aura_recovery.alchemy;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.StringIdentifiable;

/**
 * 药材主药性（功效分类）：与阴阳极性独立，决定成丹方向。
 */
public enum HerbProperty implements StringIdentifiable {
    QI_GATHER("qi_gather", 0xFF56D6B0),
    HEALING("healing", 0xFFE86A7A),
    BODY_TEMPER("body_temper", 0xFFE09F46),
    SOUL_NOURISH("soul_nourish", 0xFFB88CFF),
    HARMONY("harmony", 0xFFF2D48B);

    public static final Codec<HerbProperty> CODEC = StringIdentifiable.createCodec(HerbProperty::values);
    public static final PacketCodec<ByteBuf, HerbProperty> PACKET_CODEC = PacketCodecs.indexed(
            i -> values()[Math.clamp(i, 0, values().length - 1)],
            Enum::ordinal
    );

    private final String id;
    private final int color;

    HerbProperty(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public String id() {
        return this.id;
    }

    @Override
    public String asString() {
        return this.id;
    }

    public int color() {
        return this.color;
    }

    public String translationKey() {
        return "herb.property.aura_recovery." + this.id;
    }

    public String bonusTranslationKey() {
        return "pill.bonus.aura_recovery." + this.id;
    }
}
