package com.qingning.aura_recovery.formation.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.block.entity.custom.ArrayInkBlockEntity;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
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
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.jspecify.annotations.Nullable;

/**
 * 16×16 子像素灵墨阵纹渲染器：
 * <ul>
 *   <li>将每行连续笔迹合并为贪心矩形片元（贴地 y=0.016），性能极高；</li>
 *   <li>阵法激活后切换为自发光灵纹层，并渲染镶嵌在阵纹上的五行灵石「阵脚节点」晶簇！</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class ArrayInkBlockEntityRenderer implements BlockEntityRenderer<ArrayInkBlockEntity, ArrayInkBlockEntityRenderer.RenderState> {

    private static final Identifier WHITE_TEX = Identifier.of(Aura_Recovery.MOD_ID, "textures/misc/white.png");
    private static final Identifier NODE_TEX = Identifier.of(Aura_Recovery.MOD_ID, "textures/block/array_node.png");

    public static class RenderState extends BlockEntityRenderState {
        public final int[] rows = new int[16];
        public int inkColor = ArrayInkBlockEntity.DEFAULT_INK_COLOR;
        public boolean active = false;
        public int nodeColor = 0;
    }

    public ArrayInkBlockEntityRenderer(BlockEntityRendererFactory.Context ctx) {
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void updateRenderState(ArrayInkBlockEntity entity, RenderState state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(entity, state, tickProgress, cameraPos, crumblingOverlay);
        System.arraycopy(entity.getRows(), 0, state.rows, 0, 16);
        state.inkColor = entity.getInkColor();
        state.active = entity.isActive();
        SpiritElement node = entity.getNodeElement();
        state.nodeColor = node == null ? 0 : (0xFF000000 | (node.color() & 0xFFFFFF));
    }

    @Override
    public void render(RenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        RenderLayer layer = state.active
                ? RenderLayers.entityTranslucentEmissive(WHITE_TEX)
                : RenderLayers.entityTranslucent(WHITE_TEX);

        int light = state.active ? LightmapTextureManager.MAX_LIGHT_COORDINATE : state.lightmapCoordinates;
        int r = (state.inkColor >> 16) & 0xFF;
        int g = (state.inkColor >> 8) & 0xFF;
        int b = state.inkColor & 0xFF;
        int a = state.active ? 245 : 225;

        queue.submitCustom(matrices, layer, (entry, vc) -> {
            float y = 0.016F;
            for (int gz = 0; gz < 16; gz++) {
                int mask = state.rows[gz] & 0xFFFF;
                if (mask == 0) {
                    continue;
                }
                int gx = 0;
                while (gx < 16) {
                    if ((mask & (1 << gx)) == 0) {
                        gx++;
                        continue;
                    }
                    int startX = gx;
                    while (gx < 16 && (mask & (1 << gx)) != 0) {
                        gx++;
                    }
                    float x0 = startX / 16.0F;
                    float x1 = gx / 16.0F;
                    float z0 = gz / 16.0F;
                    float z1 = (gz + 1) / 16.0F;
                    putTopQuad(entry, vc, x0, x1, y, z0, z1, r, g, b, a, light);
                }
            }
        });

        // 若此格镶嵌了阵脚灵石，使用独立可编辑贴图 textures/block/array_node.png 渲染悬浮五行晶簇
        if (state.nodeColor != 0) {
            int nr = (state.nodeColor >> 16) & 0xFF;
            int ng = (state.nodeColor >> 8) & 0xFF;
            int nb = state.nodeColor & 0xFF;
            RenderLayer nodeLayer = RenderLayers.entityTranslucentEmissive(NODE_TEX);
            queue.submitCustom(matrices, nodeLayer, (entry, vc) ->
                    putCrystalBox(entry, vc, 0.36F, 0.04F, 0.36F, 0.64F, 0.34F, 0.64F, nr, ng, nb, 245,
                            LightmapTextureManager.MAX_LIGHT_COORDINATE));
        }
    }

    private static void putTopQuad(MatrixStack.Entry entry, VertexConsumer vc,
                                   float x0, float x1, float y, float z0, float z1,
                                   int r, int g, int b, int a, int light) {
        vc.vertex(entry, x0, y, z0).color(r, g, b, a).texture(0F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x0, y, z1).color(r, g, b, a).texture(0F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x1, y, z1).color(r, g, b, a).texture(1F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x1, y, z0).color(r, g, b, a).texture(1F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
    }

    private static void putCrystalBox(MatrixStack.Entry entry, VertexConsumer vc,
                                      float x0, float y0, float z0, float x1, float y1, float z1,
                                      int r, int g, int b, int a, int light) {
        // Top
        putTopQuad(entry, vc, x0, x1, y1, z0, z1, Math.min(255, r + 35), Math.min(255, g + 35), Math.min(255, b + 35), a, light);
        // North (-Z)
        vc.vertex(entry, x0, y0, z0).color(r, g, b, a).texture(0F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, -1F);
        vc.vertex(entry, x0, y1, z0).color(r, g, b, a).texture(0F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, -1F);
        vc.vertex(entry, x1, y1, z0).color(r, g, b, a).texture(1F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, -1F);
        vc.vertex(entry, x1, y0, z0).color(r, g, b, a).texture(1F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, -1F);
        // South (+Z)
        vc.vertex(entry, x1, y0, z1).color(r, g, b, a).texture(0F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, 1F);
        vc.vertex(entry, x1, y1, z1).color(r, g, b, a).texture(0F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, 1F);
        vc.vertex(entry, x0, y1, z1).color(r, g, b, a).texture(1F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, 1F);
        vc.vertex(entry, x0, y0, z1).color(r, g, b, a).texture(1F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, 1F);
        // West (-X)
        vc.vertex(entry, x0, y0, z1).color(r, g, b, a).texture(0F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, -1F, 0F, 0F);
        vc.vertex(entry, x0, y1, z1).color(r, g, b, a).texture(0F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, -1F, 0F, 0F);
        vc.vertex(entry, x0, y1, z0).color(r, g, b, a).texture(1F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, -1F, 0F, 0F);
        vc.vertex(entry, x0, y0, z0).color(r, g, b, a).texture(1F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, -1F, 0F, 0F);
        // East (+X)
        vc.vertex(entry, x1, y0, z0).color(r, g, b, a).texture(0F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 1F, 0F, 0F);
        vc.vertex(entry, x1, y1, z0).color(r, g, b, a).texture(0F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 1F, 0F, 0F);
        vc.vertex(entry, x1, y1, z1).color(r, g, b, a).texture(1F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 1F, 0F, 0F);
        vc.vertex(entry, x1, y0, z1).color(r, g, b, a).texture(1F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 1F, 0F, 0F);
    }
}
