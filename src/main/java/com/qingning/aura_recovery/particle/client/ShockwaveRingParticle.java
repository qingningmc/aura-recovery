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
 * 玄功震地 / 周天破境光环粒子：急速向外扩散的赤金符纹波环。
 */
@Environment(EnvType.CLIENT)
public class ShockwaveRingParticle extends BillboardParticle {

    private final SpriteProvider spriteProvider;

    protected ShockwaveRingParticle(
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
        this.velocityMultiplier = 0.90F;
        this.gravityStrength = 0.0F;
        this.collidesWithWorld = false;

        this.maxAge = 12 + this.random.nextInt(4);
        this.scale = 0.35F;
        this.zRotation = this.random.nextFloat() * MathHelper.TAU;
        this.lastZRotation = this.zRotation;

        // 炽金玄光色
        this.red = 1.0F;
        this.green = 0.68F + this.random.nextFloat() * 0.18F;
        this.blue = 0.22F;
        this.alpha = 0.92F;
        this.updateSprite(spriteProvider);
    }

    @Override
    public void tick() {
        this.lastZRotation = this.zRotation;
        super.tick();
        if (this.dead) {
            return;
        }
        this.zRotation += 0.08F;
        float life = (float) this.age / (float) this.maxAge;
        this.scale = MathHelper.lerp(life, 0.35F, 1.55F);
        this.alpha = MathHelper.clamp((1.0F - life) * 0.95F, 0.0F, 0.95F);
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
            return new ShockwaveRingParticle(world, x, y, z, vx, vy, vz, this.spriteProvider);
        }
    }
}
