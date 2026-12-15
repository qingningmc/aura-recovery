package com.qingning.aura_recovery.client.vfx;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * 1. 流光绸带渲染器（{@code RibbonTrailVfx}）：
 * <ul>
 *   <li>模式 A（螺旋盘旋上升 {@code helix=true}）：围绕中心生成 1~4 股向上盘旋的丝滑发光绸带（打坐周天气旋 / 风系借风扩散）；</li>
 *   <li>模式 B（实体跟随拖尾 {@code helix=false}）：维护采样点队列生成面向相机（Camera-facing strip）的平滑拖尾绸带（御剑飞行 / 枪突刺）。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class RibbonTrailVfx implements VfxInstance {

    private final boolean helix;
    private Vec3d origin;
    private final float radius;
    private final float height;
    private final int strands;

    private final int entityId;
    private final double yOffset;
    private final float ribbonWidth;
    private int color;
    private int totalAge = 0;
    private int remainingTicks;

    private final Deque<Vec3d> trailPoints = new ArrayDeque<>();
    private static final int MAX_TRAIL_POINTS = 22;

    /** 创建螺旋盘旋上升流光绸带（entityId >= 0 时单例跟随该实体，避免打坐叠成光球）。 */
    public static RibbonTrailVfx createHelix(Vec3d center, float radius, float height, int color, int durationTicks, int strands, int followEntityId) {
        float width = followEntityId >= 0 ? 0.062F : 0.085F;
        return new RibbonTrailVfx(true, center, radius, height, strands, followEntityId, 0.0, width, color, durationTicks);
    }

    public static RibbonTrailVfx createHelix(Vec3d center, float radius, float height, int color, int durationTicks, int strands) {
        return createHelix(center, radius, height, color, durationTicks, strands, -1);
    }

    /** 创建实体移动跟随流光绸带。 */
    public static RibbonTrailVfx createEntityTrail(int entityId, double yOffset, float width, int color, int durationTicks) {
        return new RibbonTrailVfx(false, Vec3d.ZERO, 0.0F, 0.0F, 1, entityId, yOffset, width, color, durationTicks);
    }

    private RibbonTrailVfx(boolean helix, Vec3d origin, float radius, float height, int strands,
                           int entityId, double yOffset, float ribbonWidth, int color, int durationTicks) {
        this.helix = helix;
        this.origin = origin;
        this.radius = Math.max(0.25F, radius);
        this.height = Math.max(0.5F, height);
        this.strands = Math.clamp(strands, 1, 4);
        this.entityId = entityId;
        this.yOffset = yOffset;
        this.ribbonWidth = Math.max(0.045F, ribbonWidth);
        this.color = color & 0xFFFFFF;
        this.remainingTicks = Math.max(6, durationTicks);
    }

    public boolean matchesFollowHelix(int targetEntityId) {
        return this.helix && targetEntityId >= 0 && this.entityId == targetEntityId;
    }

    public boolean matchesEntityTrail(int targetEntityId) {
        return !this.helix && this.entityId == targetEntityId;
    }

    /** 单例续期仅延长 remainingTicks，永不重置 totalAge。 */
    public void extendDuration(int newRemainingTicks) {
        this.remainingTicks = Math.max(this.remainingTicks, Math.max(6, newRemainingTicks));
    }

    public void refresh(int newRemainingTicks, int newColor) {
        extendDuration(newRemainingTicks);
        this.color = newColor & 0xFFFFFF;
    }

    @Override
    public boolean tick(ClientWorld world) {
        this.totalAge++;
        this.remainingTicks--;
        if (this.helix) {
            if (this.entityId >= 0) {
                Entity e = world.getEntityById(this.entityId);
                if (e != null && e.isAlive()) {
                    this.origin = new Vec3d(e.getX(), e.getY(), e.getZ());
                }
            }
        } else {
            Entity e = world.getEntityById(this.entityId);
            if (e != null && e.isAlive()) {
                Vec3d sample = new Vec3d(e.getX(), e.getY() + this.yOffset, e.getZ());
                Vec3d last = this.trailPoints.peekLast();
                if (last == null || last.squaredDistanceTo(sample) >= 0.025) {
                    this.trailPoints.addLast(sample);
                    while (this.trailPoints.size() > MAX_TRAIL_POINTS) {
                        this.trailPoints.removeFirst();
                    }
                }
            }
        }
        return this.remainingTicks > 0;
    }

    @Override
    public void render(ClientWorld world, MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, float tickDelta) {
        float ageF = this.totalAge + tickDelta;
        float remF = Math.max(0.0F, this.remainingTicks - tickDelta);
        float fadeIn = MathHelper.clamp(ageF / 10.0F, 0.0F, 1.0F);
        float fadeOut = MathHelper.clamp(remF / 10.0F, 0.0F, 1.0F);
        float globalAlpha = fadeIn * fadeOut;
        if (globalAlpha <= 0.02F) {
            return;
        }

        RenderLayer layer = VfxTextureHelper.emissiveTranslucent(VfxTextureHelper.RIBBON_SILK);
        VertexConsumer vc = consumers.getBuffer(layer);
        MatrixStack.Entry entry = matrices.peek();

        if (this.helix) {
            renderHelix(entry, vc, camPos, ageF, globalAlpha);
        } else {
            renderEntityTrail(entry, vc, camPos, ageF, globalAlpha);
        }
    }

    /**
     * 空灵游走细气缕（留白美学）：
     * 仅绘制短促纤细的滑动窗口弧段（约 0.28 圈 / 100°、高度跨度 ~0.45 格），
     * 随 totalAge 沿 y = 0.15 → 1.95 轻盈盘旋上升，底端淡入、顶头淡出，绝不遮挡角色身姿与面部。
     */
    private void renderHelix(MatrixStack.Entry entry, VertexConsumer vc, Vec3d camPos,
                             float ageTicks, float globalAlpha) {
        int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        int r = VfxTextureHelper.coreMixR(this.color, 0.25F);
        int g = VfxTextureHelper.coreMixG(this.color, 0.25F);
        int b = VfxTextureHelper.coreMixB(this.color, 0.25F);

        int segments = 16;
        float arcTurns = 0.28F;       // 每缕仅占 0.28 圈（约 100.8°）
        float spanHeight = 0.45F;     // 高度跨度约 0.45 格
        float minY = 0.15F;
        float maxY = Math.max(1.25F, this.height);
        float cycleTicks = this.entityId >= 0 ? 72.0F : 28.0F;
        float spinRate = this.entityId >= 0 ? 0.055F : 0.16F;
        float maxAlphaByte = this.entityId >= 0 ? 155.0F : 195.0F;
        float uScroll = ageTicks * 0.06F;

        int drawStrands = this.entityId >= 0 ? Math.min(this.strands, 2) : this.strands;
        for (int s = 0; s < drawStrands; s++) {
            float phase = ((ageTicks / cycleTicks) + (s / (float) drawStrands)) % 1.0F;
            // 底端淡入、升至头顶淡出
            float cycleFade = MathHelper.clamp(phase / 0.18F, 0.0F, 1.0F)
                    * MathHelper.clamp((1.0F - phase) / 0.22F, 0.0F, 1.0F);
            float strandAlpha = globalAlpha * cycleFade;
            if (strandAlpha <= 0.02F) {
                continue;
            }

            float yStart = MathHelper.lerp(phase, minY, maxY - spanHeight * 0.5F);
            float baseAngle = ageTicks * spinRate + s * (MathHelper.TAU / drawStrands) + phase * MathHelper.TAU * 1.15F;

            List<Vec3d> pts = new ArrayList<>(segments + 1);
            for (int i = 0; i <= segments; i++) {
                float frac = i / (float) segments;
                float angle = baseAngle + frac * arcTurns * MathHelper.TAU;
                float yCur = yStart + frac * spanHeight;
                float heightFrac = MathHelper.clamp((yCur - minY) / Math.max(0.1F, maxY - minY), 0.0F, 1.0F);
                // 下舒展、上微收的修仙气缕轮廓
                float rCur = this.radius * (1.02F - heightFrac * 0.24F + 0.06F * MathHelper.sin(heightFrac * MathHelper.PI));
                pts.add(new Vec3d(
                        this.origin.x + MathHelper.cos(angle) * rCur,
                        this.origin.y + yCur,
                        this.origin.z + MathHelper.sin(angle) * rCur
                ));
            }
            emitCameraStrip(entry, vc, pts, camPos, this.ribbonWidth, uScroll, r, g, b, strandAlpha, maxAlphaByte, light);
        }
    }

    private void renderEntityTrail(MatrixStack.Entry entry, VertexConsumer vc, Vec3d camPos,
                                   float ageTicks, float globalAlpha) {
        if (this.trailPoints.size() < 2) {
            return;
        }
        int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        int r = VfxTextureHelper.coreMixR(this.color, 0.28F);
        int g = VfxTextureHelper.coreMixG(this.color, 0.28F);
        int b = VfxTextureHelper.coreMixB(this.color, 0.28F);

        List<Vec3d> pts = new ArrayList<>(this.trailPoints);
        emitCameraStrip(entry, vc, pts, camPos, this.ribbonWidth, ageTicks * 0.12F, r, g, b, globalAlpha, 220.0F, light);
    }

    private static void emitCameraStrip(
            MatrixStack.Entry entry, VertexConsumer vc,
            List<Vec3d> pts, Vec3d camPos,
            float halfWidthBase, float uScroll,
            int r, int g, int b, float globalAlpha, float maxAlphaByte, int light
    ) {
        int n = pts.size();
        if (n < 2) return;
        for (int i = 0; i < n - 1; i++) {
            float t0 = i / (float) (n - 1);
            float t1 = (i + 1) / (float) (n - 1);

            // 两端柔和收尖，中段饱满
            float env0 = MathHelper.sin(t0 * MathHelper.PI);
            float env1 = MathHelper.sin(t1 * MathHelper.PI);
            float w0 = halfWidthBase * (0.18F + 0.82F * env0);
            float w1 = halfWidthBase * (0.18F + 0.82F * env1);

            int a0 = MathHelper.clamp(Math.round(maxAlphaByte * globalAlpha * env0), 0, 255);
            int a1 = MathHelper.clamp(Math.round(maxAlphaByte * globalAlpha * env1), 0, 255);

            Vec3d p0 = pts.get(i);
            Vec3d p1 = pts.get(i + 1);
            Vec3d tangent = p1.subtract(p0);
            if (tangent.lengthSquared() < 1e-7) continue;

            Vec3d toCam0 = camPos.subtract(p0);
            Vec3d side0 = tangent.crossProduct(toCam0);
            if (side0.lengthSquared() < 1e-7) {
                side0 = new Vec3d(0.0, 1.0, 0.0);
            } else {
                side0 = side0.normalize();
            }

            Vec3d toCam1 = camPos.subtract(p1);
            Vec3d side1 = tangent.crossProduct(toCam1);
            if (side1.lengthSquared() < 1e-7) {
                side1 = side0;
            } else {
                side1 = side1.normalize();
            }

            Vec3d p0L = p0.add(side0.multiply(w0));
            Vec3d p0R = p0.subtract(side0.multiply(w0));
            Vec3d p1L = p1.add(side1.multiply(w1));
            Vec3d p1R = p1.subtract(side1.multiply(w1));

            float u0 = t0 * 2.5F - uScroll;
            float u1 = t1 * 2.5F - uScroll;

            VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                    (float) p0L.x, (float) p0L.y, (float) p0L.z, u0, 0.0F, r, g, b, a0,
                    (float) p1L.x, (float) p1L.y, (float) p1L.z, u1, 0.0F, r, g, b, a1,
                    (float) p1R.x, (float) p1R.y, (float) p1R.z, u1, 1.0F, r, g, b, a1,
                    (float) p0R.x, (float) p0R.y, (float) p0R.z, u0, 1.0F, r, g, b, a0,
                    light);
        }
    }
}
