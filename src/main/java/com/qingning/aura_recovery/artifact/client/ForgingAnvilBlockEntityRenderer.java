package com.qingning.aura_recovery.artifact.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.artifact.HotBlankData;
import com.qingning.aura_recovery.block.custom.ForgingAnvilBlock;
import com.qingning.aura_recovery.block.entity.custom.ForgingAnvilBlockEntity;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.item.custom.HotSpiritBlankItem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.jspecify.annotations.Nullable;

/**
 * 锻灵砧 3D 动态器胚渲染器：
 * <ul>
 *   <li>在砧面（y = 14/16）实时渲染三段式立体金属器胚（锋 / 脊 / 柄）；</li>
 *   <li>每次轻敲/重锤都会肉眼可见地改变对应区段的长度、宽度与厚度，并随余温从炽白橙渐变至暗红冷却；</li>
 *   <li>在当前「会心一锻」热点区段上浮现脉动金光，指引最佳落锤点！</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class ForgingAnvilBlockEntityRenderer implements BlockEntityRenderer<ForgingAnvilBlockEntity, ForgingAnvilBlockEntityRenderer.RenderState> {

    private static final Identifier WHITE_TEX = Identifier.of(Aura_Recovery.MOD_ID, "textures/misc/white.png");

    public static class RenderState extends BlockEntityRenderState {
        public boolean hasBlank = false;
        public boolean hasOtherWeapon = false;
        public Direction facing = Direction.NORTH;
        public HotBlankData blank = HotBlankData.DEFAULT;
        public int hotspotZone = 0;
        public long worldTime = 0L;
    }

    public ForgingAnvilBlockEntityRenderer(BlockEntityRendererFactory.Context ctx) {
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void updateRenderState(ForgingAnvilBlockEntity entity, RenderState state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(entity, state, tickProgress, cameraPos, crumblingOverlay);
        BlockState bs = entity.getCachedState();
        state.facing = bs.getBlock() instanceof ForgingAnvilBlock ? bs.get(ForgingAnvilBlock.FACING) : Direction.NORTH;
        ItemStack held = entity.getHeldItem();
        if (held.isOf(ModItems.HOT_SPIRIT_BLANK)) {
            state.hasBlank = true;
            state.hasOtherWeapon = false;
            state.blank = HotSpiritBlankItem.getData(held);
        } else if (!held.isEmpty()) {
            state.hasBlank = false;
            state.hasOtherWeapon = true;
        } else {
            state.hasBlank = false;
            state.hasOtherWeapon = false;
        }
        state.hotspotZone = entity.getHotspotZone();
        state.worldTime = entity.getWorld() != null ? entity.getWorld().getTime() : 0L;
    }

    @Override
    public void render(RenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        if (!state.hasBlank && !state.hasOtherWeapon) {
            return;
        }

        matrices.push();
        matrices.translate(0.5F, 14.04F / 16.0F, 0.5F);
        float rotY = switch (state.facing) {
            case SOUTH -> 180.0F;
            case EAST -> 270.0F;
            case WEST -> 90.0F;
            default -> 0.0F;
        };
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(rotY));

        if (state.hasBlank) {
            renderDeformingBlank(state, matrices, queue);
        } else {
            renderStaticSwordOnAnvil(state, matrices, queue);
        }
        matrices.pop();
    }

    private static void renderDeformingBlank(RenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue) {
        HotBlankData b = state.blank;
        float temp = b.temperature() / 100.0F;
        int rgb = heatColor(temp);
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int bl = rgb & 0xFF;

        boolean glowing = temp >= 0.30F;
        RenderLayer layer = glowing
                ? RenderLayers.entityTranslucentEmissive(WHITE_TEX)
                : RenderLayers.entityTranslucent(WHITE_TEX);
        int light = glowing ? LightmapTextureManager.MAX_LIGHT_COORDINATE : state.lightmapCoordinates;

        float widthScale = 1.0F + b.widthBias() * 0.14F;

        // 三段动态几何（在局部 X 轴上：前端锋 -X，中段脊 0，后端柄 +X）
        float tipLen = (3.4F + b.tipShape() * 0.85F) / 16.0F;
        float tipW = Math.clamp((3.4F - b.tipShape() * 0.42F) * widthScale, 1.0F, 5.2F) / 16.0F;
        float tipH = Math.clamp(2.2F - b.tipShape() * 0.30F, 0.65F, 2.4F) / 16.0F;

        float bodyLen = (3.6F + b.bodyShape() * 0.55F) / 16.0F;
        float bodyW = Math.clamp((3.8F - b.bodyShape() * 0.25F) * widthScale, 1.4F, 5.4F) / 16.0F;
        float bodyH = Math.clamp(2.3F - b.bodyShape() * 0.28F, 0.75F, 2.5F) / 16.0F;

        float hiltLen = (2.8F + b.hiltShape() * 0.55F) / 16.0F;
        float hiltW = Math.clamp((3.2F - b.hiltShape() * 0.45F) * (1.0F + b.widthBias() * 0.06F), 1.1F, 4.0F) / 16.0F;
        float hiltH = Math.clamp(2.0F - b.hiltShape() * 0.25F, 0.7F, 2.2F) / 16.0F;

        float midX0 = -bodyLen * 0.5F;
        float midX1 = bodyLen * 0.5F;
        float tipX0 = midX0 - tipLen;
        float tipX1 = midX0;
        float hiltX0 = midX1;
        float hiltX1 = midX1 + hiltLen;

        queue.submitCustom(matrices, layer, (entry, vc) -> {
            putBox(entry, vc, tipX0, 0.0F, -tipW * 0.5F, tipX1, tipH, tipW * 0.5F, r, g, bl, 255, light);
            putBox(entry, vc, midX0, 0.0F, -bodyW * 0.5F, midX1, bodyH, bodyW * 0.5F, r, g, bl, 255, light);
            putBox(entry, vc, hiltX0, 0.0F, -hiltW * 0.5F, hiltX1, hiltH, hiltW * 0.5F,
                    Math.max(0, r - 18), Math.max(0, g - 18), Math.max(0, bl - 14), 255, light);

            // 若当前段有剑格雏形（柄段 >= 1），补一道立体的细护手横档
            if (b.hiltShape() >= 1) {
                float guardW = Math.min(6.4F / 16.0F, bodyW + 1.6F / 16.0F);
                putBox(entry, vc, hiltX0 - 0.035F, 0.0F, -guardW * 0.5F, hiltX0 + 0.035F, bodyH + 0.025F, guardW * 0.5F,
                        Math.min(255, r + 20), Math.min(255, g + 16), Math.min(255, bl + 10), 255, light);
            }
        });

        // 脉动金色「会心一锻」热点光纹
        if (!b.isTooCold()) {
            float pulse = 0.55F + 0.45F * (float) Math.sin(state.worldTime * 0.28);
            int alpha = (int) (135 * pulse);
            float hx0, hx1, hw, hh;
            if (state.hotspotZone == 0) {
                hx0 = tipX0; hx1 = tipX1; hw = tipW * 0.56F; hh = tipH + 0.018F;
            } else if (state.hotspotZone == 1) {
                hx0 = midX0; hx1 = midX1; hw = bodyW * 0.56F; hh = bodyH + 0.018F;
            } else {
                hx0 = hiltX0; hx1 = hiltX1; hw = hiltW * 0.56F; hh = hiltH + 0.018F;
            }
            RenderLayer glowLayer = RenderLayers.entityTranslucentEmissive(WHITE_TEX);
            queue.submitCustom(matrices, glowLayer, (entry, vc) ->
                    putBox(entry, vc, hx0, 0.005F, -hw, hx1, hh, hw, 255, 232, 110, alpha, LightmapTextureManager.MAX_LIGHT_COORDINATE));
        }
    }

    private static void renderStaticSwordOnAnvil(RenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue) {
        RenderLayer layer = RenderLayers.entityTranslucentEmissive(WHITE_TEX);
        int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        queue.submitCustom(matrices, layer, (entry, vc) -> {
            // 剑刃（青玉灵铁色）
            putBox(entry, vc, -0.44F, 0.0F, -0.055F, 0.16F, 0.045F, 0.055F, 170, 235, 228, 255, light);
            // 剑格（玄金）
            putBox(entry, vc, 0.16F, 0.0F, -0.15F, 0.22F, 0.065F, 0.15F, 232, 194, 96, 255, light);
            // 剑柄
            putBox(entry, vc, 0.22F, 0.0F, -0.042F, 0.42F, 0.05F, 0.042F, 88, 66, 52, 255, light);
        });
    }

    private static int heatColor(float t) {
        if (t >= 0.75F) {
            return lerpColor(0xFF942E, 0xFFF0A6, (t - 0.75F) / 0.25F);
        } else if (t >= 0.35F) {
            return lerpColor(0xC9341C, 0xFF942E, (t - 0.35F) / 0.40F);
        } else {
            return lerpColor(0x4E4A4C, 0xC9341C, t / 0.35F);
        }
    }

    private static int lerpColor(int c1, int c2, float f) {
        f = Math.clamp(f, 0.0F, 1.0F);
        int r = Math.round(((c1 >> 16) & 0xFF) + (((c2 >> 16) & 0xFF) - ((c1 >> 16) & 0xFF)) * f);
        int g = Math.round(((c1 >> 8) & 0xFF) + (((c2 >> 8) & 0xFF) - ((c1 >> 8) & 0xFF)) * f);
        int b = Math.round((c1 & 0xFF) + ((c2 & 0xFF) - (c1 & 0xFF)) * f);
        return (r << 16) | (g << 8) | b;
    }

    private static void putBox(MatrixStack.Entry entry, VertexConsumer vc,
                               float x0, float y0, float z0, float x1, float y1, float z1,
                               int r, int g, int b, int a, int light) {
        int tr = Math.min(255, r + 24), tg = Math.min(255, g + 22), tb = Math.min(255, b + 18);
        int sr = Math.max(0, r - 22), sg = Math.max(0, g - 22), sb = Math.max(0, b - 20);
        // Up
        vc.vertex(entry, x0, y1, z0).color(tr, tg, tb, a).texture(0F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x0, y1, z1).color(tr, tg, tb, a).texture(0F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x1, y1, z1).color(tr, tg, tb, a).texture(1F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x1, y1, z0).color(tr, tg, tb, a).texture(1F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        // North (-Z)
        vc.vertex(entry, x0, y0, z0).color(sr, sg, sb, a).texture(0F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, -1F);
        vc.vertex(entry, x0, y1, z0).color(r, g, b, a).texture(0F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, -1F);
        vc.vertex(entry, x1, y1, z0).color(r, g, b, a).texture(1F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, -1F);
        vc.vertex(entry, x1, y0, z0).color(sr, sg, sb, a).texture(1F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, -1F);
        // South (+Z)
        vc.vertex(entry, x1, y0, z1).color(sr, sg, sb, a).texture(0F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, 1F);
        vc.vertex(entry, x1, y1, z1).color(r, g, b, a).texture(0F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, 1F);
        vc.vertex(entry, x0, y1, z1).color(r, g, b, a).texture(1F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, 1F);
        vc.vertex(entry, x0, y0, z1).color(sr, sg, sb, a).texture(1F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, 1F);
        // West (-X)
        vc.vertex(entry, x0, y0, z1).color(sr, sg, sb, a).texture(0F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, -1F, 0F, 0F);
        vc.vertex(entry, x0, y1, z1).color(r, g, b, a).texture(0F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, -1F, 0F, 0F);
        vc.vertex(entry, x0, y1, z0).color(r, g, b, a).texture(1F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, -1F, 0F, 0F);
        vc.vertex(entry, x0, y0, z0).color(sr, sg, sb, a).texture(1F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, -1F, 0F, 0F);
        // East (+X)
        vc.vertex(entry, x1, y0, z0).color(sr, sg, sb, a).texture(0F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 1F, 0F, 0F);
        vc.vertex(entry, x1, y1, z0).color(r, g, b, a).texture(0F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 1F, 0F, 0F);
        vc.vertex(entry, x1, y1, z1).color(r, g, b, a).texture(1F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 1F, 0F, 0F);
        vc.vertex(entry, x1, y0, z1).color(sr, sg, sb, a).texture(1F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 1F, 0F, 0F);
    }
}
