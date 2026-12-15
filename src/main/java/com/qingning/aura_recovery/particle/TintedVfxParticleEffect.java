package com.qingning.aura_recovery.particle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleType;

/**
 * 通用可染色、可缩放东方意境粒子参数（携带粒子类型、24-bit RGB 颜色与基础缩放倍率）。
 */
public record TintedVfxParticleEffect(
        ParticleType<TintedVfxParticleEffect> type,
        int color,
        float scale
) implements ParticleEffect {

    public TintedVfxParticleEffect(ParticleType<TintedVfxParticleEffect> type, int color) {
        this(type, color, 1.0F);
    }

    public static MapCodec<TintedVfxParticleEffect> createCodec(ParticleType<TintedVfxParticleEffect> type) {
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.INT.fieldOf("color").forGetter(TintedVfxParticleEffect::color),
                Codec.FLOAT.optionalFieldOf("scale", 1.0F).forGetter(TintedVfxParticleEffect::scale)
        ).apply(instance, (color, scale) -> new TintedVfxParticleEffect(type, color, scale)));
    }

    public static PacketCodec<RegistryByteBuf, TintedVfxParticleEffect> createPacketCodec(ParticleType<TintedVfxParticleEffect> type) {
        return PacketCodec.tuple(
                PacketCodecs.INTEGER, TintedVfxParticleEffect::color,
                PacketCodecs.FLOAT, TintedVfxParticleEffect::scale,
                (color, scale) -> new TintedVfxParticleEffect(type, color, scale)
        );
    }

    @Override
    public ParticleType<TintedVfxParticleEffect> getType() {
        return this.type;
    }

    public float red() {
        return ((this.color >> 16) & 0xFF) / 255.0F;
    }

    public float green() {
        return ((this.color >> 8) & 0xFF) / 255.0F;
    }

    public float blue() {
        return (this.color & 0xFF) / 255.0F;
    }
}
