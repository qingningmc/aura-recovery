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

/**
 * 3. 受击涟漪护体灵罩（{@code RippleShieldVfx}）：
 * <ul>
 *   <li>不在玩家周身常驻遮挡视线的光球，仅在护体真气抵消伤害的瞬间触发；</li>
 *   <li>朝来袭方向在半径约 {@code 0.95} 格处渲染一片持续 {@code 8~10 tick} 的球冠曲面护盾光斑与扩散波纹。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class RippleShieldVfx implements VfxInstance {

    private final int entityId;
    private Vec3d center;
    private final Vec3d normal;
    private final int color;
    private final float radius;
    private final int maxAge;
    private int age = 0;

    public RippleShieldVfx(int entityId, Vec3d center, Vec3d incomingDir, int color, float radius, int durationTicks) {
        this.entityId = entityId;
        this.center = center;
        this.normal = incomingDir.lengthSquared() < 1e-6 ? new Vec3d(0, 0, 1) : incomingDir.normalize();
        this.color = color & 0xFFFFFF;
        this.radius = Math.max(0.55F, radius);
        this.maxAge = Math.max(6, durationTicks);
    }

    @Override
    public boolean tick(ClientWorld world) {
        this.age++;
        if (this.entityId >= 0) {
            Entity e = world.getEntityById(this.entityId);
            if (e != null && e.isAlive()) {
                this.center = new Vec3d(e.getX(), e.getY() + e.getHeight() * 0.55, e.getZ());
            }
        }
        return this.age < this.maxAge;
    }

    @Override
    public void render(ClientWorld world, MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, float tickDelta) {
        float life = MathHelper.clamp((this.age + tickDelta) / (float) this.maxAge, 0.0F, 1.0F);
        float expand = 0.65F + 0.45F * (1.0F - (1.0F - life) * (1.0F - life));
        float fade = life < 0.20F ? (life / 0.20F) : MathHelper.clamp(1.0F - (life - 0.20F) / 0.80F, 0.0F, 1.0F);
        if (fade <= 0.02F) return;

        RenderLayer layer = VfxTextureHelper.emissiveTranslucent(VfxTextureHelper.SHIELD_HEX_RIPPLE);
        VertexConsumer vc = consumers.getBuffer(layer);
        MatrixStack.Entry entry = matrices.peek();

        // 构造以 incoming normal 为局部 +Z 轴的正交基底 (tangentU, tangentV, normal)
        Vec3d ref = Math.abs(this.normal.y) > 0.92 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0);
        Vec3d uAxis = this.normal.crossProduct(ref).normalize();
        Vec3d vAxis = this.normal.crossProduct(uAxis).normalize();

        int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        int r = VfxTextureHelper.coreMixR(this.color, 0.35F);
        int g = VfxTextureHelper.coreMixG(this.color, 0.35F);
        int b = VfxTextureHelper.coreMixB(this.color, 0.35F);
        int alpha = MathHelper.clamp(Math.round(235.0F * fade), 0, 255);

        // 5×5 曲面球冠网格（最大张角约 52°），精准贴合贴图 shield_hex_ripple.png 的 UV [0..1]
        int grid = 5;
        float maxTheta = (float) Math.toRadians(48.0) * expand;
        for (int iy = 0; iy < grid; iy++) {
            float v0 = iy / (float) grid;
            float v1 = (iy + 1) / (float) grid;
            for (int ix = 0; ix < grid; ix++) {
                float u0 = ix / (float) grid;
                float u1 = (ix + 1) / (float) grid;

                Vec3d p00 = capPoint(u0, v0, maxTheta, uAxis, vAxis);
                Vec3d p10 = capPoint(u1, v0, maxTheta, uAxis, vAxis);
                Vec3d p11 = capPoint(u1, v1, maxTheta, uAxis, vAxis);
                Vec3d p01 = capPoint(u0, v1, maxTheta, uAxis, vAxis);

                VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                        (float) p00.x, (float) p00.y, (float) p00.z, u0, v0, r, g, b, alpha,
                        (float) p10.x, (float) p10.y, (float) p10.z, u1, v0, r, g, b, alpha,
                        (float) p11.x, (float) p11.y, (float) p11.z, u1, v1, r, g, b, alpha,
                        (float) p01.x, (float) p01.y, (float) p01.z, u0, v1, r, g, b, alpha,
                        light);
            }
        }
    }

    private Vec3d capPoint(float u, float v, float maxTheta, Vec3d uAxis, Vec3d vAxis) {
        float du = (u - 0.5F) * 2.0F;
        float dv = (v - 0.5F) * 2.0F;
        float dist = MathHelper.sqrt(du * du + dv * dv);
        float theta = Math.min(1.0F, dist) * maxTheta;
        float sinT = MathHelper.sin(theta);
        float cosT = MathHelper.cos(theta);
        float nx = dist > 1e-4F ? (du / dist) * sinT : 0.0F;
        float ny = dist > 1e-4F ? (dv / dist) * sinT : 0.0F;
        return this.center
                .add(uAxis.multiply(nx * this.radius))
                .add(vAxis.multiply(ny * this.radius))
                .add(this.normal.multiply(cosT * this.radius));
    }
}
