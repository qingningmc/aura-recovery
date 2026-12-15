package com.qingning.aura_recovery.entity.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.client.vfx.VfxTextureHelper;
import com.qingning.aura_recovery.entity.custom.SlashArcEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/**
 * 3D 发光半透明远程破空飞斩渲染器（36 段高细分非对称扫掠 + 加法炽白高光刃芯 + 刀剑性格彻底分离）：
 * <ul>
 *   <li>前 35% 生命周期呈非对称「起刀→收刀」角度追尾扫掠（Angular Wipe），搭配前宽后窄彗星流线包络；</li>
 *   <li>外层采样 {@code slash_sword_silk.png} / {@code slash_saber_fierce.png}（未合入时以高频拉丝飞白顶点色兜底），
 *       内层锋芒刃芯走加法发光层（{@link RenderLayers#lightning()}）确保刺眼透亮；</li>
 *   <li>飞剑轻灵极细（弦宽仅灵刀 45%），灵刀宽厚霸道（175° 深弧）并额外叠加滞后 12°、外扩 1.08x 次级破风重影气浪层！</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class SlashArcEntityRenderer extends EntityRenderer<SlashArcEntity, SlashArcEntityRenderer.SlashRenderState> {

    private static final Identifier WHITE_TEX = Identifier.of(Aura_Recovery.MOD_ID, "textures/misc/white.png");
    private static final int ARC_SEGMENTS = 36;

    public static class SlashRenderState extends EntityRenderState {
        public float yaw;
        public float pitch;
        public float tiltRoll;
        public float arcWidth = 2.8F;
        public int color = 0x6EEAD6;
        public byte style = SlashArcEntity.STYLE_SWORD_QI;
        public float ageTicks = 0.0F;
        public int maxAge = 14;
    }

    public SlashArcEntityRenderer(EntityRendererFactory.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public SlashRenderState createRenderState() {
        return new SlashRenderState();
    }

    @Override
    public void updateRenderState(SlashArcEntity entity, SlashRenderState state, float tickProgress) {
        super.updateRenderState(entity, state, tickProgress);
        state.yaw = entity.getYaw();
        state.pitch = entity.getPitch();
        state.tiltRoll = entity.getTiltRoll();
        state.arcWidth = entity.getArcWidth();
        state.color = entity.getArcColor();
        state.style = entity.getStyle();
        state.ageTicks = entity.age + tickProgress;
        state.maxAge = Math.max(3, entity.getMaxAge());
    }

    @Override
    public void render(SlashRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        float lifeFrac = MathHelper.clamp(state.ageTicks / (float) state.maxAge, 0.0F, 1.0F);
        // 初现 2.2 刻内迅猛展刃，末段 30% 平滑拉长淡出
        float spawnScale = MathHelper.clamp(state.ageTicks / 2.2F, 0.0F, 1.0F);
        float easedSpawn = 0.45F + 0.55F * (1.0F - (1.0F - spawnScale) * (1.0F - spawnScale));
        float fadeOut = lifeFrac > 0.68F ? MathHelper.clamp(1.0F - (lifeFrac - 0.68F) / 0.32F, 0.0F, 1.0F) : 1.0F;
        if (fadeOut <= 0.02F) {
            return;
        }

        boolean isSaber = state.style == SlashArcEntity.STYLE_SABER_CLEAVE;
        int baseR = (state.color >> 16) & 0xFF;
        int baseG = (state.color >> 8) & 0xFF;
        int baseB = state.color & 0xFF;
        // 炽白核心剑锋色（元素色与纯白 84% 融合）
        int coreR = Math.min(255, Math.round(MathHelper.lerp(0.84F, baseR, 255.0F)));
        int coreG = Math.min(255, Math.round(MathHelper.lerp(0.84F, baseG, 255.0F)));
        int coreB = Math.min(255, Math.round(MathHelper.lerp(0.84F, baseB, 255.0F)));
        // 亮彩外锋色
        int midR = Math.min(255, Math.round(MathHelper.lerp(isSaber ? 0.28F : 0.42F, baseR, 255.0F)));
        int midG = Math.min(255, Math.round(MathHelper.lerp(isSaber ? 0.28F : 0.42F, baseG, 255.0F)));
        int midB = Math.min(255, Math.round(MathHelper.lerp(isSaber ? 0.28F : 0.42F, baseB, 255.0F)));

        int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        RenderLayer whiteLayer = RenderLayers.entityTranslucentEmissive(WHITE_TEX);

        if (state.style == SlashArcEntity.STYLE_SPEAR_THRUST) {
            renderSpearThrustCone(state, lifeFrac, easedSpawn, fadeOut,
                    baseR, baseG, baseB, coreR, coreG, coreB, midR, midG, midB,
                    light, whiteLayer, matrices, queue);
            return;
        }
        if (state.style == SlashArcEntity.STYLE_HAMMER_SHOCKWAVE) {
            renderHammerShockwaveRing(state, lifeFrac, fadeOut,
                    baseR, baseG, baseB, coreR, coreG, coreB, midR, midG, midB,
                    light, whiteLayer, matrices, queue);
            return;
        }

        // === 飞剑 / 灵刀 36 段非对称扫掠远程飞斩 ===
        float sweepSign = state.tiltRoll >= 0.0F ? -1.0F : 1.0F;
        float totalSpanRad = (float) Math.toRadians(isSaber ? 175.0 : 156.0);
        // 前 35% 高速扫掠展刃，后 65% 尾翼向刀头加速收拢消散
        float headFrac = lifeFrac < 0.35F
                ? 1.0F - (float) Math.pow(1.0F - lifeFrac / 0.35F, 2.4)
                : 1.0F + 0.04F * ((lifeFrac - 0.35F) / 0.65F);
        float tailFrac = lifeFrac < 0.35F
                ? (float) Math.pow(lifeFrac / 0.35F, 2.2) * 0.16F
                : MathHelper.lerp((float) Math.pow((lifeFrac - 0.35F) / 0.65F, 1.5), 0.16F, 0.96F);
        if (headFrac - tailFrac <= 0.02F) {
            return;
        }

        // 刀剑视觉分离：飞剑弦宽仅灵刀 45%，轻灵清冽；灵刀宽厚霸道
        float outerR = state.arcWidth * 0.56F * (0.78F + 0.28F * easedSpawn);
        float mainChord = (isSaber ? 1.48F : 0.66F) * easedSpawn;
        float wingTiltY = (isSaber ? 0.14F : 0.055F) * easedSpawn;

        Identifier slashTex = isSaber ? VfxTextureHelper.SLASH_SABER_FIERCE : VfxTextureHelper.SLASH_SWORD_SILK;
        boolean hasArtTex = VfxTextureHelper.hasResource(slashTex);
        RenderLayer slashLayer = VfxTextureHelper.emissiveTranslucent(slashTex);

        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.yaw));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(state.pitch));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(state.tiltRoll));

        final float fHead = headFrac;
        final float fTail = tailFrac;
        final float fSweepSign = sweepSign;
        final float fAge = state.ageTicks;

        // 1. 外层纹理刀罡 / 剑气气浪（+ 灵刀次级滞后 12° 外扩 1.08x 破风重影层）
        queue.submitCustom(matrices, slashLayer, (entry, vc) -> {
            emitAsymmetricArcLayer(entry, vc, totalSpanRad, fHead, fTail, fSweepSign,
                    outerR, mainChord, wingTiltY,
                    baseR, baseG, baseB, midR, midG, midB,
                    fadeOut * (isSaber ? 0.94F : 0.86F), hasArtTex, isSaber, fAge, 0.0F, light);
            if (isSaber) {
                float ghostLag = (float) Math.toRadians(12.0) * (-fSweepSign);
                emitAsymmetricArcLayer(entry, vc, totalSpanRad, Math.max(fTail + 0.05F, fHead - 0.06F), fTail, fSweepSign,
                        outerR * 1.08F, mainChord * 0.72F, wingTiltY * 1.25F,
                        baseR, baseG, baseB, baseR, baseG, baseB,
                        fadeOut * 0.48F, hasArtTex, true, fAge + 2.5F, ghostLag, light);
            }
        });

        // 2. 内层加法高光炽白锋芒刃芯（RenderLayers.lightning()）
        float edgeWidth = (isSaber ? 0.16F : 0.09F) * easedSpawn;
        queue.submitCustom(matrices, RenderLayers.lightning(), (entry, vc) -> {
            for (int i = 0; i < ARC_SEGMENTS; i++) {
                float u0 = i / (float) ARC_SEGMENTS;
                float u1 = (i + 1) / (float) ARC_SEGMENTS;
                float a0 = (MathHelper.lerp(u0, fTail, fHead) - 0.5F) * totalSpanRad * fSweepSign;
                float a1 = (MathHelper.lerp(u1, fTail, fHead) - 0.5F) * totalSpanRad * fSweepSign;

                float env0 = cometEnvelope(u0);
                float env1 = cometEnvelope(u1);
                float boost0 = MathHelper.clamp((float) Math.pow(u0, 0.85) * 1.25F, 0.0F, 1.0F);
                float boost1 = MathHelper.clamp((float) Math.pow(u1, 0.85) * 1.25F, 0.0F, 1.0F);
                int ca0 = Math.clamp(Math.round(255.0F * fadeOut * boost0 * env0), 0, 255);
                int ca1 = Math.clamp(Math.round(255.0F * fadeOut * boost1 * env1), 0, 255);
                if (ca0 <= 2 && ca1 <= 2) continue;

                float sin0 = MathHelper.sin(a0), cos0 = MathHelper.cos(a0);
                float sin1 = MathHelper.sin(a1), cos1 = MathHelper.cos(a1);
                float oR = outerR + 0.02F;
                float iR0 = Math.max(0.15F, oR - edgeWidth * (0.35F + 0.65F * env0));
                float iR1 = Math.max(0.15F, oR - edgeWidth * (0.35F + 0.65F * env1));

                float ox0 = sin0 * oR, oz0 = (cos0 - 0.32F) * oR;
                float ox1 = sin1 * oR, oz1 = (cos1 - 0.32F) * oR;
                float ix0 = sin0 * iR0, iz0 = (cos0 - 0.32F) * iR0;
                float ix1 = sin1 * iR1, iz1 = (cos1 - 0.32F) * iR1;

                putAdditiveDoubleSidedQuad(entry, vc,
                        ox0, 0.01F, oz0, 255, 255, 255, ca0,
                        ox1, 0.01F, oz1, 255, 255, 255, ca1,
                        ix1, 0.01F, iz1, coreR, coreG, coreB, ca1 / 4,
                        ix0, 0.01F, iz0, coreR, coreG, coreB, ca0 / 4);
            }
        });

        matrices.pop();
    }

    private static float cometEnvelope(float u) {
        float c = MathHelper.clamp(u, 0.0F, 1.0F);
        return Math.max(0.0F, MathHelper.sin((float) Math.pow(c, 0.65) * MathHelper.PI * 0.88F));
    }

    private static void emitAsymmetricArcLayer(
            MatrixStack.Entry entry, VertexConsumer vc,
            float totalSpanRad, float headFrac, float tailFrac, float sweepSign,
            float outerR, float chord, float wingTiltY,
            int baseR, int baseG, int baseB, int midR, int midG, int midB,
            float alphaMult, boolean hasArtTex, boolean isSaber, float ageTicks,
            float extraAngleOffsetRad, int light
    ) {
        for (int i = 0; i < ARC_SEGMENTS; i++) {
            float u0 = i / (float) ARC_SEGMENTS;
            float u1 = (i + 1) / (float) ARC_SEGMENTS;
            float a0 = (MathHelper.lerp(u0, tailFrac, headFrac) - 0.5F) * totalSpanRad * sweepSign + extraAngleOffsetRad;
            float a1 = (MathHelper.lerp(u1, tailFrac, headFrac) - 0.5F) * totalSpanRad * sweepSign + extraAngleOffsetRad;

            float env0 = cometEnvelope(u0);
            float env1 = cometEnvelope(u1);
            float streak0 = hasArtTex ? 1.0F : (0.76F + 0.24F * MathHelper.sin(u0 * (isSaber ? 34.0F : 22.0F) - ageTicks * 1.4F));
            float streak1 = hasArtTex ? 1.0F : (0.76F + 0.24F * MathHelper.sin(u1 * (isSaber ? 34.0F : 22.0F) - ageTicks * 1.4F));

            float innerR0 = Math.max(0.12F, outerR - chord * env0);
            float innerR1 = Math.max(0.12F, outerR - chord * env1);

            float sin0 = MathHelper.sin(a0), cos0 = MathHelper.cos(a0);
            float sin1 = MathHelper.sin(a1), cos1 = MathHelper.cos(a1);

            float ox0 = sin0 * outerR, oz0 = (cos0 - 0.32F) * outerR;
            float ox1 = sin1 * outerR, oz1 = (cos1 - 0.32F) * outerR;
            float ix0 = sin0 * innerR0, iz0 = (cos0 - 0.32F) * innerR0;
            float ix1 = sin1 * innerR1, iz1 = (cos1 - 0.32F) * innerR1;

            float headBoost0 = MathHelper.clamp((float) Math.pow(u0, 0.72) * 1.18F, 0.0F, 1.0F);
            float headBoost1 = MathHelper.clamp((float) Math.pow(u1, 0.72) * 1.18F, 0.0F, 1.0F);
            int aOuter0 = Math.clamp(Math.round(235.0F * alphaMult * headBoost0 * env0 * streak0), 0, 255);
            int aOuter1 = Math.clamp(Math.round(235.0F * alphaMult * headBoost1 * env1 * streak1), 0, 255);

            VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                    ox0, 0.0F, oz0, u0, 0.0F, midR, midG, midB, aOuter0,
                    ox1, 0.0F, oz1, u1, 0.0F, midR, midG, midB, aOuter1,
                    ix1, 0.0F, iz1, u1, 1.0F, baseR, baseG, baseB, 0,
                    ix0, 0.0F, iz0, u0, 1.0F, baseR, baseG, baseB, 0, light);

            float wy0 = wingTiltY * env0;
            float wy1 = wingTiltY * env1;
            int wa0 = aOuter0 * 2 / 3;
            int wa1 = aOuter1 * 2 / 3;
            VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                    ox0, 0.0F, oz0, u0, 0.0F, baseR, baseG, baseB, wa0,
                    ox1, 0.0F, oz1, u1, 0.0F, baseR, baseG, baseB, wa1,
                    ix1, wy1, iz1, u1, 1.0F, baseR, baseG, baseB, 0,
                    ix0, wy0, iz0, u0, 1.0F, baseR, baseG, baseB, 0, light);
            VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                    ox0, 0.0F, oz0, u0, 0.0F, baseR, baseG, baseB, wa0,
                    ox1, 0.0F, oz1, u1, 0.0F, baseR, baseG, baseB, wa1,
                    ix1, -wy1, iz1, u1, 1.0F, baseR, baseG, baseB, 0,
                    ix0, -wy0, iz0, u0, 1.0F, baseR, baseG, baseB, 0, light);
        }
    }

    private static void putAdditiveDoubleSidedQuad(
            MatrixStack.Entry entry, VertexConsumer vc,
            float x0, float y0, float z0, int r0, int g0, int b0, int a0,
            float x1, float y1, float z1, int r1, int g1, int b1, int a1,
            float x2, float y2, float z2, int r2, int g2, int b2, int a2,
            float x3, float y3, float z3, int r3, int g3, int b3, int a3
    ) {
        vc.vertex(entry, x0, y0, z0).color(r0, g0, b0, a0);
        vc.vertex(entry, x1, y1, z1).color(r1, g1, b1, a1);
        vc.vertex(entry, x2, y2, z2).color(r2, g2, b2, a2);
        vc.vertex(entry, x3, y3, z3).color(r3, g3, b3, a3);

        vc.vertex(entry, x3, y3, z3).color(r3, g3, b3, a3);
        vc.vertex(entry, x2, y2, z2).color(r2, g2, b2, a2);
        vc.vertex(entry, x1, y1, z1).color(r1, g1, b1, a1);
        vc.vertex(entry, x0, y0, z0).color(r0, g0, b0, a0);
    }

    /**
     * 灵枪「穿空气流锥 + 枪尖寒芒贯束」3D 渲染：
     * 前伸炽白四棱枪芒贯束 + 双层 10 棱旋转半透明气流音爆锥。
     */
    private void renderSpearThrustCone(
            SlashRenderState state, float lifeFrac, float easedSpawn, float fadeOut,
            int baseR, int baseG, int baseB, int coreR, int coreG, int coreB, int midR, int midG, int midB,
            int light, RenderLayer layer, MatrixStack matrices, OrderedRenderCommandQueue queue
    ) {
        float length = state.arcWidth * 1.18F * (0.55F + 0.55F * easedSpawn);
        float tipZ = length * 0.62F;
        float tailZ = -length * 0.42F;
        float coreRadius = 0.095F * (1.0F - lifeFrac * 0.35F);
        float coneRadius1 = state.arcWidth * 0.24F * (0.65F + 0.55F * lifeFrac);
        float coneRadius2 = state.arcWidth * 0.36F * (0.55F + 0.65F * lifeFrac);
        float spin = state.ageTicks * 28.0F;

        int coreA = Math.clamp(Math.round(245.0F * fadeOut), 0, 255);
        int midA = Math.clamp(Math.round(190.0F * fadeOut), 0, 255);
        int outerA = Math.clamp(Math.round(145.0F * fadeOut), 0, 255);

        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-state.yaw));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(state.pitch));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(state.tiltRoll + spin));

        queue.submitCustom(matrices, layer, (entry, vc) -> {
            // 1) 炽白核心寒芒贯束（十字交叉双面光刃）
            putDoubleSidedQuad(entry, vc,
                    0.0F, 0.0F, tipZ, coreR, coreG, coreB, coreA,
                    coreRadius, 0.0F, tipZ * 0.35F, coreR, coreG, coreB, coreA,
                    coreRadius * 0.5F, 0.0F, tailZ, midR, midG, midB, 0,
                    -coreRadius * 0.5F, 0.0F, tailZ, midR, midG, midB, 0, light);
            putDoubleSidedQuad(entry, vc,
                    0.0F, 0.0F, tipZ, coreR, coreG, coreB, coreA,
                    -coreRadius, 0.0F, tipZ * 0.35F, coreR, coreG, coreB, coreA,
                    -coreRadius * 0.5F, 0.0F, tailZ, midR, midG, midB, 0,
                    coreRadius * 0.5F, 0.0F, tailZ, midR, midG, midB, 0, light);
            putDoubleSidedQuad(entry, vc,
                    0.0F, 0.0F, tipZ, coreR, coreG, coreB, coreA,
                    0.0F, coreRadius, tipZ * 0.35F, coreR, coreG, coreB, coreA,
                    0.0F, coreRadius * 0.5F, tailZ, midR, midG, midB, 0,
                    0.0F, -coreRadius * 0.5F, tailZ, midR, midG, midB, 0, light);
            putDoubleSidedQuad(entry, vc,
                    0.0F, 0.0F, tipZ, coreR, coreG, coreB, coreA,
                    0.0F, -coreRadius, tipZ * 0.35F, coreR, coreG, coreB, coreA,
                    0.0F, -coreRadius * 0.5F, tailZ, midR, midG, midB, 0,
                    0.0F, coreRadius * 0.5F, tailZ, midR, midG, midB, 0, light);

            // 2) 前后双层 10 棱穿空气流音爆锥
            int segs = 10;
            float cone1FrontZ = tipZ * 0.52F;
            float cone1BackZ = tipZ * 0.52F - length * 0.42F;
            float cone2FrontZ = tipZ * 0.14F;
            float cone2BackZ = tipZ * 0.14F - length * 0.52F;
            for (int i = 0; i < segs; i++) {
                float a0 = (float) (i * Math.PI * 2.0 / segs);
                float a1 = (float) ((i + 1) * Math.PI * 2.0 / segs);
                float c0 = MathHelper.cos(a0);
                float s0 = MathHelper.sin(a0);
                float c1 = MathHelper.cos(a1);
                float s1 = MathHelper.sin(a1);

                // 前锥（紧贴枪尖，亮白过渡到五行色）
                putDoubleSidedQuad(entry, vc,
                        c0 * 0.07F, s0 * 0.07F, cone1FrontZ, coreR, coreG, coreB, midA,
                        c1 * 0.07F, s1 * 0.07F, cone1FrontZ, coreR, coreG, coreB, midA,
                        c1 * coneRadius1, s1 * coneRadius1, cone1BackZ, baseR, baseG, baseB, 0,
                        c0 * coneRadius1, s0 * coneRadius1, cone1BackZ, baseR, baseG, baseB, 0, light);

                // 后锥（更宽阔的外扩气流环）
                putDoubleSidedQuad(entry, vc,
                        c0 * 0.16F, s0 * 0.16F, cone2FrontZ, midR, midG, midB, outerA,
                        c1 * 0.16F, s1 * 0.16F, cone2FrontZ, midR, midG, midB, outerA,
                        c1 * coneRadius2, s1 * coneRadius2, cone2BackZ, baseR, baseG, baseB, 0,
                        c0 * coneRadius2, s0 * coneRadius2, cone2BackZ, baseR, baseG, baseB, 0, light);
            }
        });
        matrices.pop();
    }

    /**
     * 重锤「千钧砸地 3D 立体扩散冲击波环 + 震荡光壁」渲染：
     * 16 段高速扩张的水平双层发光环带 + 垂直立起的半透明震荡气浪墙，彻底拉满重锤砸地气势！
     */
    private void renderHammerShockwaveRing(
            SlashRenderState state, float lifeFrac, float fadeOut,
            int baseR, int baseG, int baseB, int coreR, int coreG, int coreB, int midR, int midG, int midB,
            int light, RenderLayer layer, MatrixStack matrices, OrderedRenderCommandQueue queue
    ) {
        // 极速向外扩张的缓出曲线
        float expand = 1.0F - (float) Math.pow(1.0F - lifeFrac, 2.4);
        float maxRadius = Math.max(1.5F, state.arcWidth);
        float outerR = MathHelper.lerp(expand, maxRadius * 0.22F, maxRadius * 1.08F);
        float innerR = Math.max(0.15F, outerR - Math.max(0.55F, maxRadius * 0.28F) * (1.0F - lifeFrac * 0.35F));
        float wallHeight = MathHelper.lerp(lifeFrac, 0.85F, 0.24F) * (maxRadius / 3.2F);

        int coreA = Math.clamp(Math.round(235.0F * fadeOut), 0, 255);
        int wallA = Math.clamp(Math.round(185.0F * fadeOut), 0, 255);

        matrices.push();
        queue.submitCustom(matrices, layer, (entry, vc) -> {
            int segs = 16;
            for (int i = 0; i < segs; i++) {
                float a0 = (float) (i * Math.PI * 2.0 / segs);
                float a1 = (float) ((i + 1) * Math.PI * 2.0 / segs);
                float c0 = MathHelper.cos(a0);
                float s0 = MathHelper.sin(a0);
                float c1 = MathHelper.cos(a1);
                float s1 = MathHelper.sin(a1);

                float ox0 = c0 * outerR;
                float oz0 = s0 * outerR;
                float ox1 = c1 * outerR;
                float oz1 = s1 * outerR;

                float ix0 = c0 * innerR;
                float iz0 = s0 * innerR;
                float ix1 = c1 * innerR;
                float iz1 = s1 * innerR;

                // 1) 贴地水平扩散冲击环带（外缘炽白亮锋，内缘五行色渐隐）
                putDoubleSidedQuad(entry, vc,
                        ox0, 0.08F, oz0, coreR, coreG, coreB, coreA,
                        ox1, 0.08F, oz1, coreR, coreG, coreB, coreA,
                        ix1, 0.05F, iz1, baseR, baseG, baseB, 0,
                        ix0, 0.05F, iz0, baseR, baseG, baseB, 0, light);

                // 2) 外缘向上翻涌的立体震荡光壁（略向外倾斜，侧视与第一人称都极具压迫感！）
                float topR = outerR * 1.08F;
                putDoubleSidedQuad(entry, vc,
                        ox0, 0.04F, oz0, midR, midG, midB, wallA,
                        ox1, 0.04F, oz1, midR, midG, midB, wallA,
                        c1 * topR, wallHeight, s1 * topR, baseR, baseG, baseB, 0,
                        c0 * topR, wallHeight, s0 * topR, baseR, baseG, baseB, 0, light);
            }
        });
        matrices.pop();
    }

    private static void putDoubleSidedQuad(
            MatrixStack.Entry entry, VertexConsumer vc,
            float x0, float y0, float z0, int r0, int g0, int b0, int a0,
            float x1, float y1, float z1, int r1, int g1, int b1, int a1,
            float x2, float y2, float z2, int r2, int g2, int b2, int a2,
            float x3, float y3, float z3, int r3, int g3, int b3, int a3,
            int light
    ) {
        vc.vertex(entry, x0, y0, z0).color(r0, g0, b0, a0).texture(0F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x1, y1, z1).color(r1, g1, b1, a1).texture(1F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x2, y2, z2).color(r2, g2, b2, a2).texture(1F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x3, y3, z3).color(r3, g3, b3, a3).texture(0F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);

        // 背面双面渲染，确保任意俯仰与侧视视角无剔除消失
        vc.vertex(entry, x3, y3, z3).color(r3, g3, b3, a3).texture(0F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, -1F, 0F);
        vc.vertex(entry, x2, y2, z2).color(r2, g2, b2, a2).texture(1F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, -1F, 0F);
        vc.vertex(entry, x1, y1, z1).color(r1, g1, b1, a1).texture(1F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, -1F, 0F);
        vc.vertex(entry, x0, y0, z0).color(r0, g0, b0, a0).texture(0F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, -1F, 0F);
    }
}
