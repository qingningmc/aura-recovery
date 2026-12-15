package com.qingning.aura_recovery.client.vfx;

import com.qingning.aura_recovery.entity.custom.SlashArcEntity;
import com.qingning.aura_recovery.particle.ModParticles;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/**
 * 近战贴身帧级挥斩弧光（{@code BladeSweepVfx}）：
 * <ul>
 *   <li>60+ FPS 帧级插值跟随挥砍玩家胸口位置与挥砍平面（{@code yaw / pitch / roll}），真正做到“人动刀光随，人刀合一”；</li>
 *   <li>36 段高细分平滑弧面 + 非对称「起刀→收刀」角度追尾扫掠（Angular Wipe）+ 前宽后细彗星流线包络；</li>
 *   <li>双层混合渲染：外层采样 {@code slash_sword_silk.png} / {@code slash_saber_fierce.png}（未合入时以高频拉丝飞白顶点色兜底），
 *       内层锋芒刃芯走加法发光层（{@link RenderLayers#lightning()}）确保炽白透亮；</li>
 *   <li>飞剑清冽极细并在收尾刀头爆开 {@code swordGlint} 十字寒芒；灵刀宽厚霸道（175°）带滞后 12° 外扩 1.08x 次级重影气浪与沿切线甩飞的 {@code emberSpark} 火星！</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class BladeSweepVfx implements VfxInstance {

    private static final int ARC_SEGMENTS = 36;

    private final int wielderEntityId;
    private final byte style;
    private final float yawDeg;
    private final float pitchDeg;
    private final float rollDeg;
    private final float radius;
    private final int comboStage;
    private final float sweepSign;
    private final int color;
    private final float chordScale;
    private final int maxAge;
    private final long createdMs;

    private int age = 0;
    private Vec3d fallbackPos = Vec3d.ZERO;
    private boolean glintSpawned = false;

    public BladeSweepVfx(int wielderEntityId, byte style,
                         float yawDeg, float pitchDeg, float rollDeg,
                         float radius, int comboStage, float sweepSign,
                         int color, float chordScale, int durationTicks) {
        this.wielderEntityId = wielderEntityId;
        this.style = style;
        this.yawDeg = yawDeg;
        this.pitchDeg = pitchDeg;
        this.rollDeg = rollDeg;
        this.radius = Math.max(1.1F, radius);
        this.comboStage = Math.clamp(comboStage, 1, 3);
        this.sweepSign = sweepSign >= 0.0F ? 1.0F : -1.0F;
        this.color = color & 0xFFFFFF;
        this.chordScale = Math.max(0.4F, chordScale);
        this.maxAge = Math.max(5, durationTicks);
        this.createdMs = Util.getMeasuringTimeMs();
    }

    /** 用于本地预测与服务端广播之间的短窗口去重，避免本地玩家挥刀出现双份重影。 */
    public boolean isRecentMatch(int entityId, int stage, byte targetStyle) {
        return this.wielderEntityId == entityId
                && this.comboStage == stage
                && this.style == targetStyle
                && (Util.getMeasuringTimeMs() - this.createdMs) < 160L;
    }

    private boolean isSaber() {
        return this.style == SlashArcEntity.STYLE_SABER_CLEAVE;
    }

    @Override
    public boolean tick(ClientWorld world) {
        this.age++;
        Entity wielder = world.getEntityById(this.wielderEntityId);
        Vec3d center = resolveCenter(wielder, 1.0F);
        float p = MathHelper.clamp(this.age / (float) this.maxAge, 0.0F, 1.0F);

        if (isSaber()) {
            // 灵刀：挥斩前 55% 期间沿当前刀头切线方向甩出拉长闪烁的 emberSpark 刀罡火星（累计约 5~7 颗）
            if (p <= 0.58F) {
                float headFrac = computeHeadFrac(p);
                float totalSpan = (float) Math.toRadians(175.0);
                float headAng = sweepAngle(headFrac, totalSpan);
                Vec3d tipWorld = localToWorld(center,
                        MathHelper.sin(headAng) * this.radius,
                        0.0F,
                        MathHelper.cos(headAng) * this.radius);
                // 切线方向（随 sweepSign 沿挥砍前进方向甩飞）
                float tanLocalX = MathHelper.cos(headAng) * this.sweepSign;
                float tanLocalZ = -MathHelper.sin(headAng) * this.sweepSign;
                Vec3d tangent = rotateLocalVector(tanLocalX, 0.0F, tanLocalZ).normalize();

                int sparks = (this.comboStage == 3 && this.age <= 3) ? 2 : 1;
                for (int i = 0; i < sparks; i++) {
                    double spd = 0.22 + world.random.nextDouble() * 0.14;
                    world.addParticleClient(
                            ModParticles.emberSpark(this.color, 0.95F + world.random.nextFloat() * 0.35F),
                            tipWorld.x + (world.random.nextDouble() - 0.5) * 0.16,
                            tipWorld.y + (world.random.nextDouble() - 0.5) * 0.14,
                            tipWorld.z + (world.random.nextDouble() - 0.5) * 0.16,
                            tangent.x * spd + (world.random.nextDouble() - 0.5) * 0.05,
                            tangent.y * spd + 0.04 + world.random.nextDouble() * 0.05,
                            tangent.z * spd + (world.random.nextDouble() - 0.5) * 0.05
                    );
                }
            }
        } else {
            // 飞剑：挥剑高速扫掠收尾瞬间，在刀头尖端精准爆开 1~2 颗十字寒芒 swordGlint！
            if (!this.glintSpawned && p >= 0.34F) {
                this.glintSpawned = true;
                float totalSpan = (float) Math.toRadians(156.0);
                float endAng = sweepAngle(0.96F, totalSpan);
                Vec3d tipWorld = localToWorld(center,
                        MathHelper.sin(endAng) * this.radius,
                        0.0F,
                        MathHelper.cos(endAng) * this.radius);
                int count = this.comboStage == 3 ? 2 : 1;
                for (int i = 0; i < count; i++) {
                    world.addParticleClient(
                            ModParticles.swordGlint(this.color, this.comboStage == 3 ? 1.45F : 1.15F),
                            tipWorld.x + (world.random.nextDouble() - 0.5) * 0.12,
                            tipWorld.y + (world.random.nextDouble() - 0.5) * 0.10,
                            tipWorld.z + (world.random.nextDouble() - 0.5) * 0.12,
                            0.0, 0.01, 0.0
                    );
                }
            }
        }

        return this.age < this.maxAge;
    }

    private Vec3d resolveCenter(Entity wielder, float tickDelta) {
        if (wielder != null && wielder.isAlive()) {
            double x = MathHelper.lerp(tickDelta, wielder.lastX, wielder.getX());
            double y = MathHelper.lerp(tickDelta, wielder.lastY, wielder.getY()) + wielder.getStandingEyeHeight() - 0.28;
            double z = MathHelper.lerp(tickDelta, wielder.lastZ, wielder.getZ());
            this.fallbackPos = new Vec3d(x, y, z);
        }
        return this.fallbackPos;
    }

    @Override
    public void render(ClientWorld world, MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, float tickDelta) {
        float ageF = this.age + tickDelta;
        float life = MathHelper.clamp(ageF / (float) this.maxAge, 0.0F, 1.0F);
        if (life >= 0.995F) {
            return;
        }

        Entity wielder = world.getEntityById(this.wielderEntityId);
        Vec3d center = resolveCenter(wielder, tickDelta);

        boolean saber = isSaber();
        float totalSpanRad = (float) Math.toRadians(saber ? 175.0 : 156.0);

        float headFrac = computeHeadFrac(life);
        float tailFrac = computeTailFrac(life);
        if (headFrac - tailFrac <= 0.02F) {
            return;
        }

        float fadeOut = life > 0.55F
                ? MathHelper.clamp(1.0F - (life - 0.55F) / 0.45F, 0.0F, 1.0F)
                : 1.0F;
        if (fadeOut <= 0.02F) {
            return;
        }

        // 刀剑性格分离：飞剑弦宽仅灵刀的 45%，清冽极细；灵刀宽厚霸道！
        float mainOuterR = this.radius * (1.0F + life * 0.07F);
        float mainChord = (saber ? 0.92F : 0.41F) * this.chordScale;

        int baseR = (this.color >> 16) & 0xFF;
        int baseG = (this.color >> 8) & 0xFF;
        int baseB = this.color & 0xFF;
        int midR = VfxTextureHelper.coreMixR(this.color, saber ? 0.26F : 0.42F);
        int midG = VfxTextureHelper.coreMixG(this.color, saber ? 0.26F : 0.42F);
        int midB = VfxTextureHelper.coreMixB(this.color, saber ? 0.26F : 0.42F);

        Identifier slashTex = saber ? VfxTextureHelper.SLASH_SABER_FIERCE : VfxTextureHelper.SLASH_SWORD_SILK;
        boolean hasArtTex = VfxTextureHelper.hasResource(slashTex);

        matrices.push();
        matrices.translate(center.x, center.y, center.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-this.yawDeg));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(this.pitchDeg));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(this.rollDeg));
        MatrixStack.Entry entry = matrices.peek();

        // 1. 外层纹理刀罡 / 剑气气浪
        RenderLayer bodyLayer = VfxTextureHelper.emissiveTranslucent(slashTex);
        VertexConsumer bodyVc = consumers.getBuffer(bodyLayer);
        emitSweepRibbon(entry, bodyVc,
                totalSpanRad, headFrac, tailFrac,
                mainOuterR, mainChord,
                saber ? 0.085F : 0.032F,
                baseR, baseG, baseB, midR, midG, midB,
                fadeOut * (saber ? 0.92F : 0.84F),
                hasArtTex, saber, ageF, 0.0F);

        // 2. 灵刀专属：滞后 12°、外扩 1.08x 的次级破风重影气浪层！
        if (saber) {
            float ghostLagRad = (float) Math.toRadians(12.0) * (-this.sweepSign);
            emitSweepRibbon(entry, bodyVc,
                    totalSpanRad, Math.max(tailFrac + 0.04F, headFrac - 0.06F), tailFrac,
                    mainOuterR * 1.08F, mainChord * 0.72F,
                    0.12F,
                    baseR, baseG, baseB, baseR, baseG, baseB,
                    fadeOut * 0.50F,
                    hasArtTex, true, ageF + 2.0F, ghostLagRad);
        }

        // 3. 内层加法高光炽白刃芯（RenderLayers.lightning()，锋芒刺眼透亮绝不发灰！）
        VertexConsumer addVc = consumers.getBuffer(RenderLayers.lightning());
        float edgeWidth = saber ? 0.115F * this.chordScale : 0.068F * this.chordScale;
        emitAdditiveEdgeCore(entry, addVc,
                totalSpanRad, headFrac, tailFrac,
                mainOuterR, edgeWidth,
                VfxTextureHelper.coreMixR(this.color, 0.86F),
                VfxTextureHelper.coreMixG(this.color, 0.86F),
                VfxTextureHelper.coreMixB(this.color, 0.86F),
                fadeOut);

        matrices.pop();
    }

    /** 前 35% 高速挥斩期：刀头前锋以指数缓出迅猛掠过全弧。 */
    private static float computeHeadFrac(float life) {
        if (life < 0.35F) {
            float t = life / 0.35F;
            return 1.0F - (float) Math.pow(1.0F - t, 2.5);
        }
        return 1.0F + 0.035F * ((life - 0.35F) / 0.65F);
    }

    /** 刀尾滞后追随并在后 65% 残影期加速向刀头收拢蒸发。 */
    private static float computeTailFrac(float life) {
        if (life < 0.35F) {
            float t = life / 0.35F;
            return (float) Math.pow(t, 2.1) * 0.20F;
        }
        float t = (life - 0.35F) / 0.65F;
        return MathHelper.lerp((float) Math.pow(t, 1.35), 0.20F, 1.0F);
    }

    /** 将归一化扫掠进度 frac ∈ [0..1] 映射到 [-span/2 .. +span/2]，按 sweepSign 决定从右向左或从左向右。 */
    private float sweepAngle(float frac, float totalSpanRad) {
        float signed = (frac - 0.5F) * totalSpanRad * this.sweepSign;
        return signed;
    }

    /** 前宽后窄彗星流线包络：u ≈ 0.78 靠近刀头处最宽厚炽亮，u → 0 拖出修长渐细尾翼。 */
    private static float cometWidthEnvelope(float u) {
        float clamped = MathHelper.clamp(u, 0.0F, 1.0F);
        return Math.max(0.0F, MathHelper.sin((float) Math.pow(clamped, 0.65) * MathHelper.PI * 0.88F));
    }

    private void emitSweepRibbon(MatrixStack.Entry entry, VertexConsumer vc,
                                 float totalSpanRad, float headFrac, float tailFrac,
                                 float outerR, float maxChord, float wingTiltY,
                                 int baseR, int baseG, int baseB,
                                 int midR, int midG, int midB,
                                 float alphaMult, boolean hasArtTex, boolean saber,
                                 float ageF, float extraAngleOffsetRad) {
        int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;

        for (int i = 0; i < ARC_SEGMENTS; i++) {
            float u0 = i / (float) ARC_SEGMENTS;
            float u1 = (i + 1) / (float) ARC_SEGMENTS;

            float f0 = MathHelper.lerp(u0, tailFrac, headFrac);
            float f1 = MathHelper.lerp(u1, tailFrac, headFrac);
            float a0 = sweepAngle(f0, totalSpanRad) + extraAngleOffsetRad;
            float a1 = sweepAngle(f1, totalSpanRad) + extraAngleOffsetRad;

            float env0 = cometWidthEnvelope(u0);
            float env1 = cometWidthEnvelope(u1);

            // 若美术贴图尚未合入，在顶点着色中叠加高频正弦流光条纹模拟拉丝飞白质感
            float streak0 = hasArtTex ? 1.0F : (0.76F + 0.24F * MathHelper.sin(u0 * (saber ? 34.0F : 22.0F) - ageF * 1.4F));
            float streak1 = hasArtTex ? 1.0F : (0.76F + 0.24F * MathHelper.sin(u1 * (saber ? 34.0F : 22.0F) - ageF * 1.4F));

            float innerR0 = Math.max(0.18F, outerR - maxChord * env0);
            float innerR1 = Math.max(0.18F, outerR - maxChord * env1);

            float sin0 = MathHelper.sin(a0), cos0 = MathHelper.cos(a0);
            float sin1 = MathHelper.sin(a1), cos1 = MathHelper.cos(a1);

            float ox0 = sin0 * outerR, oz0 = cos0 * outerR;
            float ox1 = sin1 * outerR, oz1 = cos1 * outerR;
            float ix0 = sin0 * innerR0, iz0 = cos0 * innerR0;
            float ix1 = sin1 * innerR1, iz1 = cos1 * innerR1;

            float headBoost0 = MathHelper.clamp((float) Math.pow(u0, 0.72) * 1.18F, 0.0F, 1.0F);
            float headBoost1 = MathHelper.clamp((float) Math.pow(u1, 0.72) * 1.18F, 0.0F, 1.0F);

            int outerA0 = MathHelper.clamp(Math.round(235.0F * alphaMult * headBoost0 * env0 * streak0), 0, 255);
            int outerA1 = MathHelper.clamp(Math.round(235.0F * alphaMult * headBoost1 * env1 * streak1), 0, 255);

            // 主弧面
            VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                    ox0, 0.0F, oz0, u0, 0.0F, midR, midG, midB, outerA0,
                    ox1, 0.0F, oz1, u1, 0.0F, midR, midG, midB, outerA1,
                    ix1, 0.0F, iz1, u1, 1.0F, baseR, baseG, baseB, 0,
                    ix0, 0.0F, iz0, u0, 1.0F, baseR, baseG, baseB, 0, light);

            // 轻微立体 V 翼面，确保第一人称平视与侧面视角同样饱满有厚度
            float wy0 = wingTiltY * env0;
            float wy1 = wingTiltY * env1;
            int wingA0 = outerA0 * 2 / 3;
            int wingA1 = outerA1 * 2 / 3;
            VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                    ox0, 0.0F, oz0, u0, 0.0F, baseR, baseG, baseB, wingA0,
                    ox1, 0.0F, oz1, u1, 0.0F, baseR, baseG, baseB, wingA1,
                    ix1, wy1, iz1, u1, 1.0F, baseR, baseG, baseB, 0,
                    ix0, wy0, iz0, u0, 1.0F, baseR, baseG, baseB, 0, light);
            VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                    ox0, 0.0F, oz0, u0, 0.0F, baseR, baseG, baseB, wingA0,
                    ox1, 0.0F, oz1, u1, 0.0F, baseR, baseG, baseB, wingA1,
                    ix1, -wy1, iz1, u1, 1.0F, baseR, baseG, baseB, 0,
                    ix0, -wy0, iz0, u0, 1.0F, baseR, baseG, baseB, 0, light);
        }
    }

    /** 加法发光内层炽白锋芒刃芯（RenderLayers.lightning 顶点格式：Position + Color）。 */
    private void emitAdditiveEdgeCore(MatrixStack.Entry entry, VertexConsumer vc,
                                      float totalSpanRad, float headFrac, float tailFrac,
                                      float outerR, float edgeWidth,
                                      int r, int g, int b, float fadeOut) {
        for (int i = 0; i < ARC_SEGMENTS; i++) {
            float u0 = i / (float) ARC_SEGMENTS;
            float u1 = (i + 1) / (float) ARC_SEGMENTS;
            float f0 = MathHelper.lerp(u0, tailFrac, headFrac);
            float f1 = MathHelper.lerp(u1, tailFrac, headFrac);
            float a0 = sweepAngle(f0, totalSpanRad);
            float a1 = sweepAngle(f1, totalSpanRad);

            float env0 = cometWidthEnvelope(u0);
            float env1 = cometWidthEnvelope(u1);
            float headBoost0 = MathHelper.clamp((float) Math.pow(u0, 0.85) * 1.25F, 0.0F, 1.0F);
            float headBoost1 = MathHelper.clamp((float) Math.pow(u1, 0.85) * 1.25F, 0.0F, 1.0F);

            int ca0 = MathHelper.clamp(Math.round(255.0F * fadeOut * headBoost0 * env0), 0, 255);
            int ca1 = MathHelper.clamp(Math.round(255.0F * fadeOut * headBoost1 * env1), 0, 255);
            if (ca0 <= 2 && ca1 <= 2) continue;

            float sin0 = MathHelper.sin(a0), cos0 = MathHelper.cos(a0);
            float sin1 = MathHelper.sin(a1), cos1 = MathHelper.cos(a1);

            float oR = outerR + 0.015F;
            float iR0 = Math.max(0.15F, oR - edgeWidth * (0.35F + 0.65F * env0));
            float iR1 = Math.max(0.15F, oR - edgeWidth * (0.35F + 0.65F * env1));

            float ox0 = sin0 * oR, oz0 = cos0 * oR;
            float ox1 = sin1 * oR, oz1 = cos1 * oR;
            float ix0 = sin0 * iR0, iz0 = cos0 * iR0;
            float ix1 = sin1 * iR1, iz1 = cos1 * iR1;

            // 正反双面，确保任意角度都能看到刺眼炽白刃线
            putAdditiveQuad(entry, vc,
                    ox0, 0.008F, oz0, 255, 255, 255, ca0,
                    ox1, 0.008F, oz1, 255, 255, 255, ca1,
                    ix1, 0.008F, iz1, r, g, b, ca1 / 4,
                    ix0, 0.008F, iz0, r, g, b, ca0 / 4);
            putAdditiveQuad(entry, vc,
                    ox0, -0.008F, oz0, 255, 255, 255, ca0,
                    ox1, -0.008F, oz1, 255, 255, 255, ca1,
                    ix1, -0.008F, iz1, r, g, b, ca1 / 4,
                    ix0, -0.008F, iz0, r, g, b, ca0 / 4);
        }
    }

    private static void putAdditiveQuad(MatrixStack.Entry entry, VertexConsumer vc,
                                        float x0, float y0, float z0, int r0, int g0, int b0, int a0,
                                        float x1, float y1, float z1, int r1, int g1, int b1, int a1,
                                        float x2, float y2, float z2, int r2, int g2, int b2, int a2,
                                        float x3, float y3, float z3, int r3, int g3, int b3, int a3) {
        vc.vertex(entry, x0, y0, z0).color(r0, g0, b0, a0);
        vc.vertex(entry, x1, y1, z1).color(r1, g1, b1, a1);
        vc.vertex(entry, x2, y2, z2).color(r2, g2, b2, a2);
        vc.vertex(entry, x3, y3, z3).color(r3, g3, b3, a3);

        vc.vertex(entry, x3, y3, z3).color(r3, g3, b3, a3);
        vc.vertex(entry, x2, y2, z2).color(r2, g2, b2, a2);
        vc.vertex(entry, x1, y1, z1).color(r1, g1, b1, a1);
        vc.vertex(entry, x0, y0, z0).color(r0, g0, b0, a0);
    }

    private Vec3d localToWorld(Vec3d origin, float lx, float ly, float lz) {
        return origin.add(rotateLocalVector(lx, ly, lz));
    }

    /** 按与渲染矩阵完全一致的顺序（Rz(roll) → Rx(pitch) → Ry(-yaw)）把局部弧坐标旋至世界坐标。 */
    private Vec3d rotateLocalVector(float lx, float ly, float lz) {
        float rr = (float) Math.toRadians(this.rollDeg);
        float cosR = MathHelper.cos(rr), sinR = MathHelper.sin(rr);
        float x1 = lx * cosR - ly * sinR;
        float y1 = lx * sinR + ly * cosR;
        float z1 = lz;

        float pr = (float) Math.toRadians(this.pitchDeg);
        float cosP = MathHelper.cos(pr), sinP = MathHelper.sin(pr);
        float x2 = x1;
        float y2 = y1 * cosP - z1 * sinP;
        float z2 = y1 * sinP + z1 * cosP;

        float yr = (float) Math.toRadians(-this.yawDeg);
        float cosY = MathHelper.cos(yr), sinY = MathHelper.sin(yr);
        float x3 = x2 * cosY + z2 * sinY;
        float y3 = y2;
        float z3 = -x2 * sinY + z2 * cosY;
        return new Vec3d(x3, y3, z3);
    }
}
