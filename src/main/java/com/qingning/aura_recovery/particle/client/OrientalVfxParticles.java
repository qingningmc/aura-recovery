package com.qingning.aura_recovery.particle.client;

import com.qingning.aura_recovery.particle.TintedVfxParticleEffect;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.particle.BillboardParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleFactory;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;

/**
 * 六大东方意境可染色粒子客户端表现合集：
 * <ol>
 *   <li>{@link InkWispParticle} — 水墨云烟雾缕</li>
 *   <li>{@link EmberSparkParticle} — 流火火星</li>
 *   <li>{@link FrostFlakeParticle} — 六角晶莹霜花</li>
 *   <li>{@link PetalLeafParticle} — 飘旋莲瓣/灵叶</li>
 *   <li>{@link RuneGlyphParticle} — 古篆道纹字符</li>
 *   <li>{@link SwordGlintParticle} — 十字寒芒闪光</li>
 * </ol>
 */
@Environment(EnvType.CLIENT)
public final class OrientalVfxParticles {

    private OrientalVfxParticles() {
    }

    private abstract static class BaseOrientalParticle extends BillboardParticle {
        protected final SpriteProvider spriteProvider;
        protected final float baseScale;
        protected final float baseR;
        protected final float baseG;
        protected final float baseB;

        protected BaseOrientalParticle(
                ClientWorld world,
                double x, double y, double z,
                double vx, double vy, double vz,
                TintedVfxParticleEffect effect,
                SpriteProvider spriteProvider,
                Sprite initialSprite,
                float baseScale
        ) {
            super(world, x, y, z, vx, vy, vz, initialSprite);
            this.spriteProvider = spriteProvider;
            this.velocityX = vx;
            this.velocityY = vy;
            this.velocityZ = vz;
            this.collidesWithWorld = false;
            this.baseScale = Math.max(0.02F, baseScale * Math.max(0.25F, effect.scale()));
            this.scale = this.baseScale;
            this.baseR = effect.red();
            this.baseG = effect.green();
            this.baseB = effect.blue();
            this.red = this.baseR;
            this.green = this.baseG;
            this.blue = this.baseB;
            this.alpha = 0.95F;
        }

        @Override
        protected int getBrightness(float tint) {
            return LightmapTextureManager.MAX_LIGHT_COORDINATE;
        }

        @Override
        protected BillboardParticle.RenderType getRenderType() {
            return BillboardParticle.RenderType.PARTICLE_ATLAS_TRANSLUCENT;
        }
    }

    // ---------------------------------------------------------------- 1. 水墨云烟雾缕
    public static class InkWispParticle extends BaseOrientalParticle {
        private final float spinSpeed;

        protected InkWispParticle(ClientWorld world, double x, double y, double z,
                                  double vx, double vy, double vz,
                                  TintedVfxParticleEffect effect, SpriteProvider sprites) {
            super(world, x, y, z, vx, vy, vz, effect, sprites, sprites.getFirst(),
                    0.18F + world.random.nextFloat() * 0.12F);
            this.maxAge = 24 + this.random.nextInt(14);
            this.velocityMultiplier = 0.95F;
            this.gravityStrength = -0.015F;
            this.zRotation = this.random.nextFloat() * MathHelper.TAU;
            this.lastZRotation = this.zRotation;
            this.spinSpeed = (this.random.nextBoolean() ? 1.0F : -1.0F) * (0.025F + this.random.nextFloat() * 0.03F);
            this.alpha = 0.0F;
            this.updateSprite(sprites);
        }

        @Override
        public void tick() {
            this.lastZRotation = this.zRotation;
            super.tick();
            if (this.dead) return;
            this.zRotation += this.spinSpeed;
            this.velocityY += 0.0022;
            float life = (float) this.age / (float) this.maxAge;
            this.scale = this.baseScale * MathHelper.lerp(life, 0.72F, 1.85F);
            float fadeIn = MathHelper.clamp(life / 0.18F, 0.0F, 1.0F);
            float fadeOut = MathHelper.clamp((1.0F - life) / 0.55F, 0.0F, 1.0F);
            this.alpha = 0.78F * fadeIn * fadeOut;
            this.updateSprite(this.spriteProvider);
        }

        public static class Factory implements ParticleFactory<TintedVfxParticleEffect> {
            private final SpriteProvider sprites;

            public Factory(SpriteProvider sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(TintedVfxParticleEffect p, ClientWorld w,
                                           double x, double y, double z, double vx, double vy, double vz, Random r) {
                return new InkWispParticle(w, x, y, z, vx, vy, vz, p, sprites);
            }
        }
    }

    // ---------------------------------------------------------------- 2. 流火火星
    public static class EmberSparkParticle extends BaseOrientalParticle {
        private final float flickerPhase;

        protected EmberSparkParticle(ClientWorld world, double x, double y, double z,
                                     double vx, double vy, double vz,
                                     TintedVfxParticleEffect effect, SpriteProvider sprites) {
            super(world, x, y, z, vx, vy, vz, effect, sprites, sprites.getFirst(),
                    0.09F + world.random.nextFloat() * 0.06F);
            this.maxAge = 14 + this.random.nextInt(12);
            this.velocityMultiplier = 0.94F;
            this.gravityStrength = -0.02F + this.random.nextFloat() * 0.045F;
            this.flickerPhase = this.random.nextFloat() * MathHelper.TAU;
            this.zRotation = (float) Math.atan2(vy, Math.hypot(vx, vz) + 1e-4) * 0.45F;
            this.lastZRotation = this.zRotation;
            this.updateSprite(sprites);
        }

        @Override
        public void tick() {
            this.lastZRotation = this.zRotation;
            super.tick();
            if (this.dead) return;
            this.velocityX += (this.random.nextDouble() - 0.5) * 0.008;
            this.velocityZ += (this.random.nextDouble() - 0.5) * 0.008;
            float life = (float) this.age / (float) this.maxAge;
            float flicker = 0.78F + 0.22F * MathHelper.sin(this.age * 1.45F + this.flickerPhase);
            this.scale = this.baseScale * MathHelper.lerp(life, 1.15F, 0.22F) * (0.85F + 0.25F * flicker);
            this.red = MathHelper.clamp(MathHelper.lerp(0.25F * flicker, this.baseR, 1.0F), 0.0F, 1.0F);
            this.green = MathHelper.clamp(MathHelper.lerp(0.20F * flicker, this.baseG, 1.0F), 0.0F, 1.0F);
            this.blue = MathHelper.clamp(MathHelper.lerp(0.15F * flicker, this.baseB, 1.0F), 0.0F, 1.0F);
            this.alpha = MathHelper.clamp((1.0F - life * life) * flicker, 0.0F, 1.0F);
            this.updateSprite(this.spriteProvider);
        }

        public static class Factory implements ParticleFactory<TintedVfxParticleEffect> {
            private final SpriteProvider sprites;

            public Factory(SpriteProvider sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(TintedVfxParticleEffect p, ClientWorld w,
                                           double x, double y, double z, double vx, double vy, double vz, Random r) {
                return new EmberSparkParticle(w, x, y, z, vx, vy, vz, p, sprites);
            }
        }
    }

    // ---------------------------------------------------------------- 3. 六角晶莹霜花
    public static class FrostFlakeParticle extends BaseOrientalParticle {
        private final float spinSpeed;
        private final float twinklePhase;

        protected FrostFlakeParticle(ClientWorld world, double x, double y, double z,
                                     double vx, double vy, double vz,
                                     TintedVfxParticleEffect effect, SpriteProvider sprites) {
            super(world, x, y, z, vx, vy, vz, effect, sprites, sprites.getFirst(),
                    0.12F + world.random.nextFloat() * 0.07F);
            this.maxAge = 24 + this.random.nextInt(16);
            this.velocityMultiplier = 0.93F;
            this.gravityStrength = 0.025F;
            this.zRotation = this.random.nextFloat() * MathHelper.TAU;
            this.lastZRotation = this.zRotation;
            this.spinSpeed = (this.random.nextBoolean() ? 1.0F : -1.0F) * (0.045F + this.random.nextFloat() * 0.045F);
            this.twinklePhase = this.random.nextFloat() * MathHelper.TAU;
            this.updateSprite(sprites);
        }

        @Override
        public void tick() {
            this.lastZRotation = this.zRotation;
            super.tick();
            if (this.dead) return;
            this.zRotation += this.spinSpeed;
            float life = (float) this.age / (float) this.maxAge;
            float glint = 0.85F + 0.15F * MathHelper.sin(this.age * 0.85F + this.twinklePhase);
            this.red = MathHelper.clamp(MathHelper.lerp(0.30F * glint, this.baseR, 1.0F), 0.0F, 1.0F);
            this.green = MathHelper.clamp(MathHelper.lerp(0.30F * glint, this.baseG, 1.0F), 0.0F, 1.0F);
            this.blue = MathHelper.clamp(MathHelper.lerp(0.35F * glint, this.baseB, 1.0F), 0.0F, 1.0F);
            this.scale = this.baseScale * (life < 0.2F
                    ? MathHelper.lerp(life / 0.2F, 0.55F, 1.1F)
                    : MathHelper.lerp((life - 0.2F) / 0.8F, 1.1F, 0.35F));
            this.alpha = MathHelper.clamp(1.0F - life * life, 0.0F, 0.98F);
            this.updateSprite(this.spriteProvider);
        }

        public static class Factory implements ParticleFactory<TintedVfxParticleEffect> {
            private final SpriteProvider sprites;

            public Factory(SpriteProvider sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(TintedVfxParticleEffect p, ClientWorld w,
                                           double x, double y, double z, double vx, double vy, double vz, Random r) {
                return new FrostFlakeParticle(w, x, y, z, vx, vy, vz, p, sprites);
            }
        }
    }

    // ---------------------------------------------------------------- 4. 飘旋莲瓣/灵叶
    public static class PetalLeafParticle extends BaseOrientalParticle {
        private final float spinSpeed;
        private final float swayPhase;
        private final float swayAmp;

        protected PetalLeafParticle(ClientWorld world, double x, double y, double z,
                                    double vx, double vy, double vz,
                                    TintedVfxParticleEffect effect, SpriteProvider sprites) {
            super(world, x, y, z, vx, vy, vz, effect, sprites, sprites.getFirst(),
                    0.11F + world.random.nextFloat() * 0.06F);
            this.maxAge = 30 + this.random.nextInt(18);
            this.velocityMultiplier = 0.96F;
            this.gravityStrength = 0.018F;
            this.zRotation = this.random.nextFloat() * MathHelper.TAU;
            this.lastZRotation = this.zRotation;
            this.spinSpeed = (this.random.nextBoolean() ? 1.0F : -1.0F) * (0.06F + this.random.nextFloat() * 0.06F);
            this.swayPhase = this.random.nextFloat() * MathHelper.TAU;
            this.swayAmp = 0.008F + this.random.nextFloat() * 0.008F;
            this.updateSprite(sprites);
        }

        @Override
        public void tick() {
            this.lastZRotation = this.zRotation;
            super.tick();
            if (this.dead) return;
            this.zRotation += this.spinSpeed;
            float sway = MathHelper.sin(this.age * 0.24F + this.swayPhase) * this.swayAmp;
            this.velocityX += sway;
            this.velocityZ += MathHelper.cos(this.age * 0.21F + this.swayPhase) * this.swayAmp * 0.75F;
            float life = (float) this.age / (float) this.maxAge;
            this.scale = this.baseScale * (life < 0.15F
                    ? MathHelper.lerp(life / 0.15F, 0.5F, 1.05F)
                    : MathHelper.lerp((life - 0.15F) / 0.85F, 1.05F, 0.55F));
            this.alpha = MathHelper.clamp(1.0F - (life * life * 0.95F), 0.0F, 0.95F);
            this.updateSprite(this.spriteProvider);
        }

        public static class Factory implements ParticleFactory<TintedVfxParticleEffect> {
            private final SpriteProvider sprites;

            public Factory(SpriteProvider sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(TintedVfxParticleEffect p, ClientWorld w,
                                           double x, double y, double z, double vx, double vy, double vz, Random r) {
                return new PetalLeafParticle(w, x, y, z, vx, vy, vz, p, sprites);
            }
        }
    }

    // ---------------------------------------------------------------- 5. 古篆道纹字符
    public static class RuneGlyphParticle extends BaseOrientalParticle {
        protected RuneGlyphParticle(ClientWorld world, double x, double y, double z,
                                    double vx, double vy, double vz,
                                    TintedVfxParticleEffect effect, SpriteProvider sprites, Random random) {
            super(world, x, y, z, vx, vy, vz, effect, sprites, sprites.getSprite(random),
                    0.18F + random.nextFloat() * 0.08F);
            this.maxAge = 28 + this.random.nextInt(16);
            this.velocityMultiplier = 0.94F;
            this.gravityStrength = -0.008F;
            this.zRotation = 0.0F;
            this.lastZRotation = 0.0F;
            this.alpha = 0.0F;
        }

        @Override
        public void tick() {
            super.tick();
            if (this.dead) return;
            this.velocityY += 0.0008;
            float life = (float) this.age / (float) this.maxAge;
            float fadeIn = MathHelper.clamp(life / 0.20F, 0.0F, 1.0F);
            float fadeOut = MathHelper.clamp((1.0F - life) / 0.45F, 0.0F, 1.0F);
            this.scale = this.baseScale * MathHelper.lerp(life, 0.85F, 1.18F);
            this.alpha = 0.96F * fadeIn * fadeOut;
            // 不调用 updateSprite，保持出生时随机选中的单枚古篆字符！
        }

        public static class Factory implements ParticleFactory<TintedVfxParticleEffect> {
            private final SpriteProvider sprites;

            public Factory(SpriteProvider sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(TintedVfxParticleEffect p, ClientWorld w,
                                           double x, double y, double z, double vx, double vy, double vz, Random r) {
                return new RuneGlyphParticle(w, x, y, z, vx, vy, vz, p, sprites, r);
            }
        }
    }

    // ---------------------------------------------------------------- 6. 十字寒芒闪光
    public static class SwordGlintParticle extends BaseOrientalParticle {
        protected SwordGlintParticle(ClientWorld world, double x, double y, double z,
                                     double vx, double vy, double vz,
                                     TintedVfxParticleEffect effect, SpriteProvider sprites) {
            super(world, x, y, z, vx, vy, vz, effect, sprites, sprites.getFirst(),
                    0.26F + world.random.nextFloat() * 0.14F);
            this.maxAge = 5 + this.random.nextInt(4); // 5~8 tick 瞬闪爆亮
            this.velocityMultiplier = 0.82F;
            this.gravityStrength = 0.0F;
            this.zRotation = (this.random.nextFloat() - 0.5F) * 0.55F;
            this.lastZRotation = this.zRotation;
            // 高亮混白，突出寒芒锐度
            this.red = MathHelper.clamp(MathHelper.lerp(0.45F, this.baseR, 1.0F), 0.0F, 1.0F);
            this.green = MathHelper.clamp(MathHelper.lerp(0.45F, this.baseG, 1.0F), 0.0F, 1.0F);
            this.blue = MathHelper.clamp(MathHelper.lerp(0.45F, this.baseB, 1.0F), 0.0F, 1.0F);
            this.scale = this.baseScale * 0.45F;
            this.alpha = 1.0F;
            this.updateSprite(sprites);
        }

        @Override
        public void tick() {
            this.lastZRotation = this.zRotation;
            super.tick();
            if (this.dead) return;
            float life = (float) this.age / (float) this.maxAge;
            // 第 1~2 刻迅猛放大爆亮，随后急速收束消失
            if (life <= 0.30F) {
                float t = life / 0.30F;
                this.scale = this.baseScale * MathHelper.lerp(t, 0.45F, 1.75F);
                this.alpha = 1.0F;
            } else {
                float t = (life - 0.30F) / 0.70F;
                this.scale = this.baseScale * MathHelper.lerp(t, 1.75F, 0.08F);
                this.alpha = MathHelper.clamp(1.0F - t * t, 0.0F, 1.0F);
            }
            this.updateSprite(this.spriteProvider);
        }

        public static class Factory implements ParticleFactory<TintedVfxParticleEffect> {
            private final SpriteProvider sprites;

            public Factory(SpriteProvider sprites) {
                this.sprites = sprites;
            }

            @Override
            public Particle createParticle(TintedVfxParticleEffect p, ClientWorld w,
                                           double x, double y, double z, double vx, double vy, double vz, Random r) {
                return new SwordGlintParticle(w, x, y, z, vx, vy, vz, p, sprites);
            }
        }
    }
}
