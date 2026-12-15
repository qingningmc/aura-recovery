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
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * 4. 贴地旋转道纹环（{@code GroundRuneRingVfx}）：
 * <ul>
 *   <li>法阵模式（{@code waterRipple=false}）：紧贴地面 {@code y + 0.03}，缓慢自转渲染太极八卦莲台道纹环（打坐/破境）；</li>
 *   <li>水波模式（{@code waterRipple=true}）：紧贴水面向外平滑扩开并淡出的水墨涟漪环（踏水无痕疾行）。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class GroundRuneRingVfx implements VfxInstance {

    private final boolean waterRipple;
    private final int followEntityId;
    private Vec3d pos;
    private int color;
    private final float targetRadius;
    private final int initialDuration;
    /** 单调递增总存活帧，永不因续期回退，确保旋转角与展开动画彻底丝滑无抽搐。 */
    private int totalAge = 0;
    /** 剩余存活倒计时，续期仅延长此值。 */
    private int remainingTicks;

    public GroundRuneRingVfx(boolean waterRipple, Vec3d pos, int color, float targetRadius, int durationTicks, int followEntityId) {
        this.waterRipple = waterRipple;
        this.pos = pos;
        this.color = color & 0xFFFFFF;
        this.targetRadius = Math.max(0.4F, targetRadius);
        this.initialDuration = Math.max(6, durationTicks);
        this.remainingTicks = this.initialDuration;
        this.followEntityId = followEntityId;
    }

    public boolean matchesFollowBagua(int entityId) {
        return !this.waterRipple && entityId >= 0 && this.followEntityId == entityId;
    }

    /** 续期仅延长剩余存活时间，绝对不触碰 totalAge！ */
    public void refresh(int ttl) {
        this.remainingTicks = Math.max(this.remainingTicks, Math.max(6, ttl));
    }

    public void refresh(int ttl, int newColor) {
        refresh(ttl);
        this.color = newColor & 0xFFFFFF;
    }

    @Override
    public boolean tick(ClientWorld world) {
        this.totalAge++;
        this.remainingTicks--;
        if (this.followEntityId >= 0) {
            Entity e = world.getEntityById(this.followEntityId);
            if (e != null && e.isAlive()) {
                this.pos = new Vec3d(e.getX(), e.getY(), e.getZ());
            }
        }
        return this.remainingTicks > 0;
    }

    @Override
    public void render(ClientWorld world, MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, float tickDelta) {
        float ageF = this.totalAge + tickDelta;
        float remF = Math.max(0.0F, this.remainingTicks - tickDelta);

        float alphaFrac;
        float radius;
        float spinRad;
        if (this.waterRipple) {
            float life = MathHelper.clamp(ageF / (float) this.initialDuration, 0.0F, 1.0F);
            float fadeIn = MathHelper.clamp(life / 0.16F, 0.0F, 1.0F);
            float fadeOut = MathHelper.clamp((1.0F - life) / 0.35F, 0.0F, 1.0F);
            alphaFrac = fadeIn * fadeOut;
            float ease = 1.0F - (1.0F - life) * (1.0F - life);
            radius = MathHelper.lerp(ease, this.targetRadius * 0.25F, this.targetRadius);
            spinRad = ageF * 0.025F;
        } else {
            // 法阵模式：totalAge 驱动一次性柔和展开与永久匀速旋转；打坐期间 remainingTicks > 14 保持满亮，收功后最后 10 tick 渐隐
            float fadeIn = MathHelper.clamp(ageF / 10.0F, 0.0F, 1.0F);
            float fadeOut = MathHelper.clamp(remF / 10.0F, 0.0F, 1.0F);
            alphaFrac = fadeIn * fadeOut;
            float openEase = MathHelper.clamp(ageF / 10.0F, 0.0F, 1.0F);
            radius = this.targetRadius * (0.45F + 0.55F * (1.0F - (1.0F - openEase) * (1.0F - openEase)));
            spinRad = ageF * 0.025F;
        }
        if (alphaFrac <= 0.02F) return;

        Identifier tex = this.waterRipple
                ? VfxTextureHelper.WATER_RIPPLE_RING
                : VfxTextureHelper.GROUND_BAGUA_LOTUS;
        RenderLayer layer = VfxTextureHelper.emissiveTranslucent(tex);
        VertexConsumer vc = consumers.getBuffer(layer);
        MatrixStack.Entry entry = matrices.peek();

        int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        int r = VfxTextureHelper.coreMixR(this.color, this.waterRipple ? 0.35F : 0.20F);
        int g = VfxTextureHelper.coreMixG(this.color, this.waterRipple ? 0.35F : 0.20F);
        int b = VfxTextureHelper.coreMixB(this.color, this.waterRipple ? 0.35F : 0.20F);
        int alpha = MathHelper.clamp(Math.round((this.waterRipple ? 210.0F : 225.0F) * alphaFrac), 0, 255);

        float cos = MathHelper.cos(spinRad);
        float sin = MathHelper.sin(spinRad);
        float cx = (float) this.pos.x;
        float cy = (float) this.pos.y + 0.035F;
        float cz = (float) this.pos.z;

        // 旋转后的四角顶点
        float x0 = cx + (-radius * cos - (-radius) * sin);
        float z0 = cz + (-radius * sin + (-radius) * cos);

        float x1 = cx + (radius * cos - (-radius) * sin);
        float z1 = cz + (radius * sin + (-radius) * cos);

        float x2 = cx + (radius * cos - radius * sin);
        float z2 = cz + (radius * sin + radius * cos);

        float x3 = cx + (-radius * cos - radius * sin);
        float z3 = cz + (-radius * sin + radius * cos);

        VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                x0, cy, z0, 0.0F, 0.0F, r, g, b, alpha,
                x1, cy, z1, 1.0F, 0.0F, r, g, b, alpha,
                x2, cy, z2, 1.0F, 1.0F, r, g, b, alpha,
                x3, cy, z3, 0.0F, 1.0F, r, g, b, alpha,
                light);
    }
}
