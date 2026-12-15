package com.qingning.aura_recovery.particle.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.particle.BillboardParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleFactory;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;

/**
 * 青莲剑气刃光粒子：高速掠过的翠玉月牙剑弧，自带微旋与淡出消散。
 */
@Environment(EnvType.CLIENT)
public class SwordSlashParticle extends BillboardParticle {

    private final SpriteProvider spriteProvider;
    private final float baseScale;

    protected SwordSlashParticle(
            ClientWorld world,
            double x, double y, double z,
            double vx, double vy, double vz,
            SpriteProvider spriteProvider
    ) {
        super(world, x, y, z, vx, vy, vz, spriteProvider.getFirst());
        this.spriteProvider = spriteProvider;
        this.velocityX = vx;
        this.velocityY = vy;
        this.velocityZ = vz;
        this.velocityMultiplier = 0.88F;
        this.gravityStrength = 0.0F;
        this.collidesWithWorld = false;

        this.maxAge = 7 + this.random.nextInt(4);
        this.baseScale = 0.42F + this.random.nextFloat() * 0.16F;
        this.scale = this.baseScale;
        this.zRotation = this.random.nextFloat() * MathHelper.TAU;
        this.lastZRotation = this.zRotation;

        // 翠玉青莲剑光色（带微弱白玉高光变化）
        float bright = 0.90F + this.random.nextFloat() * 0.10F;
        this.red = 0.34F * bright;
        this.green = 0.94F * bright;
        this.blue = 0.68F * bright;
        this.alpha = 0.96F;
        this.updateSprite(spriteProvider);
    }

    @Override
    public void tick() {
        this.lastZRotation = this.zRotation;
        super.tick();
        if (this.dead) {
            return;
        }
        this.zRotation += 0.16F;
        float life = (float) this.age / (float) this.maxAge;
        this.scale = this.baseScale * MathHelper.lerp(life, 0.85F, 1.35F);
        this.alpha = MathHelper.clamp(1.0F - life * life, 0.0F, 0.96F);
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
    public static class Factory implements ParticleFactory<SimpleParticleType> {
        private final SpriteProvider spriteProvider;

        public Factory(SpriteProvider spriteProvider) {
            this.spriteProvider = spriteProvider;
        }

        @Override
        public Particle createParticle(
                SimpleParticleType parameters, ClientWorld world,
                double x, double y, double z,
                double vx, double vy, double vz, Random random
        ) {
            return new SwordSlashParticle(world, x, y, z, vx, vy, vz, this.spriteProvider);
        }
    }
}
