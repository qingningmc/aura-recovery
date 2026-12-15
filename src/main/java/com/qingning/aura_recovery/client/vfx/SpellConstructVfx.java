package com.qingning.aura_recovery.client.vfx;

import com.qingning.aura_recovery.network.SpawnVfxPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/**
 * 5. 立体法术造物渲染器（{@code SpellConstructVfx}）：
 * <ul>
 *   <li>支持三种仙侠立体法术实体表现：冰锥飞射（{@code ICE_SHARD}）、破土岩晶刺（{@code EARTH_SPIKE}）、半透明分化飞剑虚影（{@code PHANTOM_SWORD}）；</li>
 *   <li>按契约检测 {@code bedrock/vfx/*.geo.json} 是否存在；在模型类暂未制作时无缝使用内置高精度程序化多面棱锥/剑形几何体与炽白棱脊发光渲染。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class SpellConstructVfx implements VfxInstance {

    private final int constructType;
    private final Vec3d start;
    private final Vec3d end;
    private final int color;
    private final float scale;
    private final int maxAge;
    private int age = 0;

    public SpellConstructVfx(int constructType, Vec3d start, Vec3d end, int color, float scale, int durationTicks) {
        this.constructType = constructType;
        this.start = start;
        this.end = end;
        this.color = color & 0xFFFFFF;
        this.scale = Math.max(0.35F, scale);
        this.maxAge = Math.max(6, durationTicks);
    }

    @Override
    public boolean tick(ClientWorld world) {
        this.age++;
        return this.age < this.maxAge;
    }

    @Override
    public void render(ClientWorld world, MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, float tickDelta) {
        float ageF = this.age + tickDelta;
        float life = MathHelper.clamp(ageF / (float) this.maxAge, 0.0F, 1.0F);
        float fadeOut = life > 0.72F ? MathHelper.clamp(1.0F - (life - 0.72F) / 0.28F, 0.0F, 1.0F) : 1.0F;
        if (fadeOut <= 0.02F) return;

        // 契约检测（当前模型类暂不做，预留无冲突扩展点）
        Identifier geoId = switch (this.constructType) {
            case SpawnVfxPayload.CONSTRUCT_ICE_SHARD -> VfxTextureHelper.GEO_ICE_SHARD;
            case SpawnVfxPayload.CONSTRUCT_EARTH_SPIKE -> VfxTextureHelper.GEO_EARTH_SPIKE;
            default -> VfxTextureHelper.GEO_PHANTOM_SWORD;
        };
        boolean hasCustomGeo = VfxTextureHelper.hasResource(geoId);
        // 无论是否加载外部 geo，均使用纯白发光层进行炽白核心 + 灵根外辉的立体程序化渲染
        RenderLayer layer = VfxTextureHelper.emissiveTranslucent(hasCustomGeo ? VfxTextureHelper.WHITE_TEX : VfxTextureHelper.WHITE_TEX);
        VertexConsumer vc = consumers.getBuffer(layer);

        Vec3d delta = this.end.subtract(this.start);
        Vec3d pos;
        if (this.constructType == SpawnVfxPayload.CONSTRUCT_EARTH_SPIKE) {
            // 岩晶刺从地下疾速破土冲出并驻留
            float pop = MathHelper.clamp(life / 0.22F, 0.0F, 1.0F);
            float easedPop = 1.0F - (1.0F - pop) * (1.0F - pop);
            pos = this.start.lerp(this.end, easedPop);
        } else {
            // 飞剑虚影 / 冰锥：起手微蓄力，随后疾速贯射向目标
            float travel = MathHelper.clamp(life / 0.78F, 0.0F, 1.0F);
            float eased = travel * travel * (3.0F - 2.0F * travel);
            pos = this.start.lerp(this.end, eased);
        }

        double horiz = Math.hypot(delta.x, delta.z);
        float yawDeg = (float) Math.toDegrees(Math.atan2(delta.x, delta.z));
        float pitchDeg = (float) -Math.toDegrees(Math.atan2(delta.y, Math.max(1e-4, horiz)));

        matrices.push();
        matrices.translate(pos.x, pos.y, pos.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yawDeg));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitchDeg));
        matrices.scale(this.scale, this.scale, this.scale);

        int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        int baseR = (this.color >> 16) & 0xFF;
        int baseG = (this.color >> 8) & 0xFF;
        int baseB = this.color & 0xFF;
        int coreR = VfxTextureHelper.coreMixR(this.color, 0.75F);
        int coreG = VfxTextureHelper.coreMixG(this.color, 0.75F);
        int coreB = VfxTextureHelper.coreMixB(this.color, 0.75F);
        int coreA = MathHelper.clamp(Math.round(238.0F * fadeOut), 0, 255);
        int bodyA = MathHelper.clamp(Math.round(188.0F * fadeOut), 0, 255);

        MatrixStack.Entry entry = matrices.peek();
        switch (this.constructType) {
            case SpawnVfxPayload.CONSTRUCT_ICE_SHARD ->
                    renderCrystalPrism(entry, vc, 0.16F, 1.15F, 6, coreR, coreG, coreB, coreA, baseR, baseG, baseB, bodyA, light);
            case SpawnVfxPayload.CONSTRUCT_EARTH_SPIKE ->
                    renderCrystalPrism(entry, vc, 0.28F, 1.45F, 5, coreR, coreG, coreB, coreA, baseR, baseG, baseB, bodyA, light);
            default ->
                    renderPhantomSword(entry, vc, coreR, coreG, coreB, coreA, baseR, baseG, baseB, bodyA, light);
        }

        matrices.pop();
    }

    /** 多面立体棱锥（冰锥 / 岩晶刺）：沿 +Z 指向锋尖。 */
    private static void renderCrystalPrism(
            MatrixStack.Entry entry, VertexConsumer vc,
            float radius, float length, int sides,
            int coreR, int coreG, int coreB, int coreA,
            int baseR, int baseG, int baseB, int bodyA,
            int light
    ) {
        float tipZ = length * 0.65F;
        float midZ = -length * 0.15F;
        float tailZ = -length * 0.45F;

        for (int i = 0; i < sides; i++) {
            float a0 = i * MathHelper.TAU / sides;
            float a1 = (i + 1) * MathHelper.TAU / sides;
            float x0 = MathHelper.cos(a0) * radius;
            float y0 = MathHelper.sin(a0) * radius;
            float x1 = MathHelper.cos(a1) * radius;
            float y1 = MathHelper.sin(a1) * radius;

            // 前棱锥（锋尖炽白 → 中腰灵色）
            VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                    0F, 0F, tipZ, 0.5F, 0F, coreR, coreG, coreB, coreA,
                    0F, 0F, tipZ, 0.5F, 0F, coreR, coreG, coreB, coreA,
                    x1, y1, midZ, 1F, 1F, baseR, baseG, baseB, bodyA,
                    x0, y0, midZ, 0F, 1F, baseR, baseG, baseB, bodyA,
                    light);
            // 后收尾锥
            VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                    x0, y0, midZ, 0F, 0F, baseR, baseG, baseB, bodyA,
                    x1, y1, midZ, 1F, 0F, baseR, baseG, baseB, bodyA,
                    0F, 0F, tailZ, 0.5F, 1F, baseR, baseG, baseB, bodyA / 2,
                    0F, 0F, tailZ, 0.5F, 1F, baseR, baseG, baseB, bodyA / 2,
                    light);
        }
    }

    /** 立体半透明分化飞剑虚影（沿 +Z 剑尖，带剑脊、格手护耳、剑柄与尾部流光尾羽）。 */
    private static void renderPhantomSword(
            MatrixStack.Entry entry, VertexConsumer vc,
            int coreR, int coreG, int coreB, int coreA,
            int baseR, int baseG, int baseB, int bodyA,
            int light
    ) {
        float tipZ = 0.95F;
        float shoulderZ = 0.72F;
        float guardZ = -0.35F;
        float hiltEndZ = -0.68F;
        float bladeW = 0.11F;
        float ridgeH = 0.042F;

        // 1. 立体双斜面剑身（上脊 + 下脊，左右双翼）
        // 右上斜面
        VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                0F, 0F, tipZ, 0.5F, 0F, coreR, coreG, coreB, coreA,
                bladeW, 0F, shoulderZ, 1F, 0.25F, baseR, baseG, baseB, bodyA,
                bladeW * 0.92F, 0F, guardZ, 1F, 1F, baseR, baseG, baseB, bodyA,
                0F, ridgeH, guardZ, 0.5F, 1F, coreR, coreG, coreB, coreA, light);
        // 左上斜面
        VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                0F, 0F, tipZ, 0.5F, 0F, coreR, coreG, coreB, coreA,
                0F, ridgeH, guardZ, 0.5F, 1F, coreR, coreG, coreB, coreA,
                -bladeW * 0.92F, 0F, guardZ, 0F, 1F, baseR, baseG, baseB, bodyA,
                -bladeW, 0F, shoulderZ, 0F, 0.25F, baseR, baseG, baseB, bodyA, light);
        // 右下斜面
        VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                0F, 0F, tipZ, 0.5F, 0F, coreR, coreG, coreB, coreA,
                0F, -ridgeH, guardZ, 0.5F, 1F, coreR, coreG, coreB, coreA,
                bladeW * 0.92F, 0F, guardZ, 1F, 1F, baseR, baseG, baseB, bodyA,
                bladeW, 0F, shoulderZ, 1F, 0.25F, baseR, baseG, baseB, bodyA, light);
        // 左下斜面
        VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                0F, 0F, tipZ, 0.5F, 0F, coreR, coreG, coreB, coreA,
                -bladeW, 0F, shoulderZ, 0F, 0.25F, baseR, baseG, baseB, bodyA,
                -bladeW * 0.92F, 0F, guardZ, 0F, 1F, baseR, baseG, baseB, bodyA,
                0F, -ridgeH, guardZ, 0.5F, 1F, coreR, coreG, coreB, coreA, light);

        // 2. 东方云纹剑格（横向菱翼）
        float guardW = 0.28F;
        VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                -guardW, 0F, guardZ + 0.04F, 0F, 0F, coreR, coreG, coreB, coreA,
                guardW, 0F, guardZ + 0.04F, 1F, 0F, coreR, coreG, coreB, coreA,
                guardW * 0.75F, 0F, guardZ - 0.07F, 1F, 1F, baseR, baseG, baseB, bodyA,
                -guardW * 0.75F, 0F, guardZ - 0.07F, 0F, 1F, baseR, baseG, baseB, bodyA, light);

        // 3. 剑柄 + 拖尾流光尾羽
        float hiltW = 0.045F;
        VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                -hiltW, 0F, guardZ - 0.04F, 0F, 0F, baseR, baseG, baseB, bodyA,
                hiltW, 0F, guardZ - 0.04F, 1F, 0F, baseR, baseG, baseB, bodyA,
                hiltW * 0.8F, 0F, hiltEndZ, 1F, 1F, coreR, coreG, coreB, bodyA,
                -hiltW * 0.8F, 0F, hiltEndZ, 0F, 1F, coreR, coreG, coreB, bodyA, light);

        // 十字流光剑气拖尾（向 -Z 渐隐）
        float tailEndZ = -1.65F;
        VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                -bladeW * 1.15F, 0F, guardZ, 0F, 0F, baseR, baseG, baseB, bodyA * 3 / 4,
                bladeW * 1.15F, 0F, guardZ, 1F, 0F, baseR, baseG, baseB, bodyA * 3 / 4,
                0F, 0F, tailEndZ, 0.5F, 1F, baseR, baseG, baseB, 0,
                0F, 0F, tailEndZ, 0.5F, 1F, baseR, baseG, baseB, 0, light);
        VfxTextureHelper.putDoubleSidedQuad(entry, vc,
                0F, -bladeW * 0.9F, guardZ, 0F, 0F, baseR, baseG, baseB, bodyA * 3 / 4,
                0F, bladeW * 0.9F, guardZ, 1F, 0F, baseR, baseG, baseB, bodyA * 3 / 4,
                0F, 0F, tailEndZ, 0.5F, 1F, baseR, baseG, baseB, 0,
                0F, 0F, tailEndZ, 0.5F, 1F, baseR, baseG, baseB, 0, light);
    }
}
