package com.qingning.aura_recovery.particle.client;

import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.particle.BillboardParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleFactory;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;

/**
 * 灵气粒子：发光四芒星光点，自带缓慢自转、渐隐缩小，可按五行灵石染色。
 */
@Environment(EnvType.CLIENT)
public class SpiritAuraParticle extends BillboardParticle {

    private final SpriteProvider spriteProvider;
    private final float baseScale;
    private final float spinSpeed;

    protected SpiritAuraParticle(
            ClientWorld world,
            double x, double y, double z,
            double velocityX, double velocityY, double velocityZ,
            SpiritAuraParticleEffect effect,
            SpriteProvider spriteProvider
    ) {
        super(world, x, y, z, velocityX, velocityY, velocityZ, spriteProvider.getFirst());
        this.spriteProvider = spriteProvider;
        this.velocityX = velocityX;
        this.velocityY = velocityY;
        this.velocityZ = velocityZ;
        this.velocityMultiplier = 0.94F;
        this.gravityStrength = 0.0F;
        this.collidesWithWorld = false;

        this.maxAge = 14 + this.random.nextInt(10);
        this.baseScale = 0.09F + this.random.nextFloat() * 0.07F;
        this.scale = this.baseScale;
        this.zRotation = this.random.nextFloat() * MathHelper.TAU;
        this.lastZRotation = this.zRotation;
        this.spinSpeed = (this.random.nextBoolean() ? 1.0F : -1.0F) * (0.12F + this.random.nextFloat() * 0.14F);

        // 在灵石五行基色上做轻微明暗闪烁，更有灵韵层次
        float shimmer = 0.88F + this.random.nextFloat() * 0.22F;
        this.red = MathHelper.clamp(effect.red() * shimmer, 0.0F, 1.0F);
        this.green = MathHelper.clamp(effect.green() * shimmer, 0.0F, 1.0F);
        this.blue = MathHelper.clamp(effect.blue() * shimmer, 0.0F, 1.0F);
        this.alpha = 0.95F;

        this.updateSprite(spriteProvider);
    }

    @Override
    public void tick() {
        this.lastZRotation = this.zRotation;
        super.tick();
        if (this.dead) {
            return;
        }
        this.zRotation += this.spinSpeed;
        float life = (float) this.age / (float) this.maxAge;
        // 先略微膨胀发光，后半段平滑缩小消散
        float scaleFactor = life < 0.25F
                ? MathHelper.lerp(life / 0.25F, 0.65F, 1.15F)
                : MathHelper.lerp((life - 0.25F) / 0.75F, 1.15F, 0.1F);
        this.scale = this.baseScale * scaleFactor;
        this.alpha = MathHelper.clamp(1.0F - life * life, 0.0F, 0.95F);
        this.updateSprite(this.spriteProvider);
    }

    @Override
    protected int getBrightness(float tint) {
        return LightmapTextureManager.MAX_LIGHT_COORDINATE;
    }

    @Override
    protected BillboardParticle.RenderType getRenderType() {
        return BillboardParticle.RenderType.PARTICLE_ATLAS_TRANSLUCENT;
    }

    @Environment(EnvType.CLIENT)
    public static class Factory implements ParticleFactory<SpiritAuraParticleEffect> {
        private final SpriteProvider spriteProvider;

        public Factory(SpriteProvider spriteProvider) {
            this.spriteProvider = spriteProvider;
        }

        @Override
        public Particle createParticle(
                SpiritAuraParticleEffect parameters,
                ClientWorld world,
                double x, double y, double z,
                double velocityX, double velocityY, double velocityZ,
                Random random
        ) {
            return new SpiritAuraParticle(world, x, y, z, velocityX, velocityY, velocityZ, parameters, this.spriteProvider);
        }
    }
}
