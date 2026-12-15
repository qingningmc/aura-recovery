package com.qingning.aura_recovery.client.vfx;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 2. 分叉真雷电弧渲染器（{@code LightningArcVfx}）：
 * <ul>
 *   <li>纯程序化中点位移折线算法（Midpoint Displacement）+ 1~3 条次级分叉枝；</li>
 *   <li>双层立体十字交叉发光带：内芯高纯白（Alpha 245），外层包覆指定雷电色；</li>
 *   <li>每 2 tick 重新抖动折线顶点，呈现真正噼啪炸裂的仙侠雷电！</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class LightningArcVfx implements VfxInstance {

    private final Vec3d start;
    private final Vec3d end;
    private final int color;
    private final float thickness;
    private final int maxAge;
    private final int branchCount;
    private int age = 0;

    private List<Vec3d> mainPath = List.of();
    private final List<List<Vec3d>> branches = new ArrayList<>();
    private final Random rng = new Random();

    public LightningArcVfx(Vec3d start, Vec3d end, int color, float thickness, int durationTicks, int branchCount) {
        this.start = start;
        this.end = end;
        this.color = color & 0xFFFFFF;
        this.thickness = Math.max(0.03F, thickness);
        this.maxAge = Math.max(4, durationTicks);
        this.branchCount = Math.clamp(branchCount, 0, 4);
        regenerateBolt();
    }

    @Override
    public boolean tick(ClientWorld world) {
        this.age++;
        if (this.age % 2 == 0) {
            regenerateBolt();
        }
        return this.age < this.maxAge;
    }

    private void regenerateBolt() {
        double dist = Math.max(0.5, this.start.distanceTo(this.end));
        int subdivisions = dist > 12.0 ? 4 : 3; // 8 ~ 16 段
        double jitter = Math.min(2.2, dist * 0.16);
        this.mainPath = buildDisplacedPath(this.start, this.end, subdivisions, jitter);

        this.branches.clear();
        if (this.branchCount <= 0 || this.mainPath.size() < 4) {
            return;
        }
        Vec3d overallDir = this.end.subtract(this.start).normalize();
        for (int b = 0; b < this.branchCount; b++) {
            int anchorIdx = 1 + this.rng.nextInt(this.mainPath.size() - 2);
            Vec3d origin = this.mainPath.get(anchorIdx);
            double branchLen = dist * (0.22 + this.rng.nextDouble() * 0.24);
            Vec3d spread = new Vec3d(
                    (this.rng.nextDouble() - 0.5) * 1.35,
                    (this.rng.nextDouble() - 0.5) * 1.15,
                    (this.rng.nextDouble() - 0.5) * 1.35
            );
            Vec3d branchDir = overallDir.multiply(0.75).add(spread).normalize();
            Vec3d branchEnd = origin.add(branchDir.multiply(branchLen));
            this.branches.add(buildDisplacedPath(origin, branchEnd, 2, branchLen * 0.22));
        }
    }

    private List<Vec3d> buildDisplacedPath(Vec3d a, Vec3d b, int depth, double maxOffset) {
        List<Vec3d> pts = new ArrayList<>();
        pts.add(a);
        pts.add(b);
        double offset = maxOffset;
        for (int d = 0; d < depth; d++) {
            List<Vec3d> next = new ArrayList<>(pts.size() * 2 - 1);
            for (int i = 0; i < pts.size() - 1; i++) {
                Vec3d p0 = pts.get(i);
                Vec3d p1 = pts.get(i + 1);
                next.add(p0);
                Vec3d mid = p0.add(p1).multiply(0.5);
                Vec3d dir = p1.subtract(p0);
                // 垂直于连线方向随机位移
                Vec3d perp1 = dir.crossProduct(new Vec3d(0.0, 1.0, 0.0));
                if (perp1.lengthSquared() < 1e-5) {
                    perp1 = dir.crossProduct(new Vec3d(1.0, 0.0, 0.0));
                }
                perp1 = perp1.normalize();
                Vec3d perp2 = dir.crossProduct(perp1).normalize();
                double r1 = (this.rng.nextDouble() - 0.5) * 2.0 * offset;
                double r2 = (this.rng.nextDouble() - 0.5) * 2.0 * offset;
                next.add(mid.add(perp1.multiply(r1)).add(perp2.multiply(r2)));
            }
            next.add(pts.get(pts.size() - 1));
            pts = next;
            offset *= 0.54;
        }
        return pts;
    }

    @Override
    public void render(ClientWorld world, MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, float tickDelta) {
        float life = MathHelper.clamp((this.age + tickDelta) / (float) this.maxAge, 0.0F, 1.0F);
        float fade = life > 0.55F ? MathHelper.clamp(1.0F - (life - 0.55F) / 0.45F, 0.0F, 1.0F) : 1.0F;
        if (fade <= 0.02F) return;

        RenderLayer layer = VfxTextureHelper.emissiveTranslucent(VfxTextureHelper.WHITE_TEX);
        VertexConsumer vc = consumers.getBuffer(layer);
        MatrixStack.Entry entry = matrices.peek();

        int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        int outerR = (this.color >> 16) & 0xFF;
        int outerG = (this.color >> 8) & 0xFF;
        int outerB = this.color & 0xFF;
        int coreR = VfxTextureHelper.coreMixR(this.color, 0.88F);
        int coreG = VfxTextureHelper.coreMixG(this.color, 0.88F);
        int coreB = VfxTextureHelper.coreMixB(this.color, 0.88F);

        int outerA = MathHelper.clamp(Math.round(165.0F * fade), 0, 255);
        int coreA = MathHelper.clamp(Math.round(245.0F * fade), 0, 255);

        // 主电弧：外层雷电光晕 + 内芯炽白十字带
        drawCrossBeamPath(entry, vc, this.mainPath, this.thickness * 2.35F, outerR, outerG, outerB, outerA, light);
        drawCrossBeamPath(entry, vc, this.mainPath, this.thickness * 0.88F, coreR, coreG, coreB, coreA, light);

        // 次级分叉枝
        for (List<Vec3d> branch : this.branches) {
            drawCrossBeamPath(entry, vc, branch, this.thickness * 1.35F, outerR, outerG, outerB, Math.round(outerA * 0.82F), light);
            drawCrossBeamPath(entry, vc, branch, this.thickness * 0.50F, coreR, coreG, coreB, Math.round(coreA * 0.88F), light);
        }
    }

    private static void drawCrossBeamPath(
            MatrixStack.Entry entry, VertexConsumer vc,
            List<Vec3d> pts, float halfWidth,
            int r, int g, int b, int alpha, int light
    ) {
        if (pts.size() < 2 || alpha <= 2) return;
        for (int i = 0; i < pts.size() - 1; i++) {
            Vec3d p0 = pts.get(i);
            Vec3d p1 = pts.get(i + 1);
            Vec3d dir = p1.subtract(p0);
            if (dir.lengthSquared() < 1e-7) continue;

            Vec3d u = dir.crossProduct(new Vec3d(0.0, 1.0, 0.0));
            if (u.lengthSquared() < 1e-5) {
                u = dir.crossProduct(new Vec3d(1.0, 0.0, 0.0));
            }
            u = u.normalize().multiply(halfWidth);
            Vec3d v = dir.crossProduct(u).normalize().multiply(halfWidth);

            // 平面 1（沿 u 展开）
            emitBeamQuad(entry, vc, p0, p1, u, r, g, b, alpha, light);
            // 平面 2（沿 v 展开，十字交叉立体雷电）
            emitBeamQuad(entry, vc, p0, p1, v, r, g, b, alpha, light);
        }
    }

    private static void emitBeamQuad(
            MatrixStack.Entry entry, VertexConsumer vc,
            Vec3d p0, Vec3d p1, Vec3d side,
            int r, int g, int b, int a, int light
    ) {
        Vec3d a0 = p0.add(side);
        Vec3d b0 = p0.subtract(side);
        Vec3d a1 = p1.add(side);
        Vec3d b1 = p1.subtract(side);
        VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                (float) a0.x, (float) a0.y, (float) a0.z, 0F, 0F, r, g, b, a,
                (float) a1.x, (float) a1.y, (float) a1.z, 1F, 0F, r, g, b, a,
                (float) b1.x, (float) b1.y, (float) b1.z, 1F, 1F, r, g, b, a,
                (float) b0.x, (float) b0.y, (float) b0.z, 0F, 1F, r, g, b, a,
                light);
    }
}
