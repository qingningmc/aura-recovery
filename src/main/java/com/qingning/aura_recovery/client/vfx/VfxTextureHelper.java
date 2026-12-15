package com.qingning.aura_recovery.client.vfx;

import com.qingning.aura_recovery.Aura_Recovery;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/**
 * 仙侠 3D VFX 贴图与通用顶点渲染辅助类：
 * <ul>
 *   <li>对美术组产出的 {@code textures/vfx/*.png} 与 {@code bedrock/vfx/*.geo.json} 做存在性检测；</li>
 *   <li>存在则直接采样美术贴图，未合入时自动无缝降级至 {@code textures/misc/white.png}，确保零紫黑块。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class VfxTextureHelper {

    public static final Identifier WHITE_TEX = Identifier.of(Aura_Recovery.MOD_ID, "textures/misc/white.png");
    public static final Identifier RIBBON_SILK = Identifier.of(Aura_Recovery.MOD_ID, "textures/vfx/ribbon_silk.png");
    public static final Identifier GROUND_BAGUA_LOTUS = Identifier.of(Aura_Recovery.MOD_ID, "textures/vfx/ground_bagua_lotus.png");
    public static final Identifier WATER_RIPPLE_RING = Identifier.of(Aura_Recovery.MOD_ID, "textures/vfx/water_ripple_ring.png");
    public static final Identifier SHIELD_HEX_RIPPLE = Identifier.of(Aura_Recovery.MOD_ID, "textures/vfx/shield_hex_ripple.png");
    public static final Identifier SLASH_SWORD_SILK = Identifier.of(Aura_Recovery.MOD_ID, "textures/vfx/slash_sword_silk.png");
    public static final Identifier SLASH_SABER_FIERCE = Identifier.of(Aura_Recovery.MOD_ID, "textures/vfx/slash_saber_fierce.png");

    public static final Identifier GEO_ICE_SHARD = Identifier.of(Aura_Recovery.MOD_ID, "bedrock/vfx/ice_shard.geo.json");
    public static final Identifier GEO_EARTH_SPIKE = Identifier.of(Aura_Recovery.MOD_ID, "bedrock/vfx/earth_spike.geo.json");
    public static final Identifier GEO_PHANTOM_SWORD = Identifier.of(Aura_Recovery.MOD_ID, "bedrock/vfx/phantom_sword.geo.json");

    private VfxTextureHelper() {
    }

    public static boolean hasResource(Identifier id) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getResourceManager() == null) {
            return false;
        }
        return mc.getResourceManager().getResource(id).isPresent();
    }

    public static Identifier resolveTexture(Identifier preferred) {
        return hasResource(preferred) ? preferred : WHITE_TEX;
    }

    public static RenderLayer emissiveTranslucent(Identifier preferred) {
        return RenderLayers.entityTranslucentEmissive(resolveTexture(preferred));
    }

    public static int coreMixR(int rgb, float whiteMix) {
        int base = (rgb >> 16) & 0xFF;
        return MathHelper.clamp(Math.round(MathHelper.lerp(whiteMix, base, 255.0F)), 0, 255);
    }

    public static int coreMixG(int rgb, float whiteMix) {
        int base = (rgb >> 8) & 0xFF;
        return MathHelper.clamp(MathHelper.lerp(whiteMix, base, 255.0F) > 255 ? 255 : Math.round(MathHelper.lerp(whiteMix, base, 255.0F)), 0, 255);
    }

    public static int coreMixB(int rgb, float whiteMix) {
        int base = rgb & 0xFF;
        return MathHelper.clamp(Math.round(MathHelper.lerp(whiteMix, base, 255.0F)), 0, 255);
    }

    public static void putDoubleSidedQuad(
            MatrixStack.Entry entry, VertexConsumer vc,
            float x0, float y0, float z0, float u0, float v0, int r0, int g0, int b0, int a0,
            float x1, float y1, float z1, float u1, float v1, int r1, int g1, int b1, int a1,
            float x2, float y2, float z2, float u2, float v2, int r2, int g2, int b2, int a2,
            float x3, float y3, float z3, float u3, float v3, int r3, int g3, int b3, int a3,
            int light
    ) {
        vc.vertex(entry, x0, y0, z0).color(r0, g0, b0, a0).texture(u0, v0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x1, y1, z1).color(r1, g1, b1, a1).texture(u1, v1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x2, y2, z2).color(r2, g2, b2, a2).texture(u2, v2).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x3, y3, z3).color(r3, g3, b3, a3).texture(u3, v3).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);

        vc.vertex(entry, x3, y3, z3).color(r3, g3, b3, a3).texture(u3, v3).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, -1F, 0F);
        vc.vertex(entry, x2, y2, z2).color(r2, g2, b2, a2).texture(u2, v2).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, -1F, 0F);
        vc.vertex(entry, x1, y1, z1).color(r1, g1, b1, a1).texture(u1, v1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, -1F, 0F);
        vc.vertex(entry, x0, y0, z0).color(r0, g0, b0, a0).texture(u0, v0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, -1F, 0F);
    }
}
