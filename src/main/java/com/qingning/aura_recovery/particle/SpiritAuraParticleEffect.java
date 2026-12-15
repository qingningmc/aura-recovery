package com.qingning.aura_recovery.particle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleType;

/**
 * 携带五行灵石 RGB 颜色的灵气粒子参数。
 */
public record SpiritAuraParticleEffect(int color) implements ParticleEffect {

    public static final MapCodec<SpiritAuraParticleEffect> CODEC = Codec.INT
            .fieldOf("color")
            .xmap(SpiritAuraParticleEffect::new, SpiritAuraParticleEffect::color);

    public static final PacketCodec<RegistryByteBuf, SpiritAuraParticleEffect> PACKET_CODEC = PacketCodecs.INTEGER
            .xmap(SpiritAuraParticleEffect::new, SpiritAuraParticleEffect::color)
            .cast();

    @Override
    public ParticleType<SpiritAuraParticleEffect> getType() {
        return ModParticles.SPIRIT_AURA;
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
