package com.qingning.aura_recovery.incense.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.incense.IncensePattern;
import com.qingning.aura_recovery.incense.IncenseScent;
import com.qingning.aura_recovery.incense.SealIncenseBurnerBlockEntity;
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

import java.util.List;

/**
 * 宣德篆香炉 3D 立体香篆渲染器：
 * 严丝合缝铺展在宽阔 10×10 炉灰床上，未燃粉条饱满鲜明、火星自发光步步推进、燃过处平整银白。
 */
@Environment(EnvType.CLIENT)
public class SealIncenseBurnerBlockEntityRenderer
        implements BlockEntityRenderer<SealIncenseBurnerBlockEntity, SealIncenseBurnerBlockEntityRenderer.RenderState> {

    private static final Identifier WHITE_TEX = Identifier.of(Aura_Recovery.MOD_ID, "textures/misc/white.png");
    private static final float BED_MIN = (float) SealIncenseBurnerBlockEntity.BED_MIN;
    private static final float BED_SPAN = (float) SealIncenseBurnerBlockEntity.BED_SPAN;
    private static final float BED_Y = (float) SealIncenseBurnerBlockEntity.BED_Y;

    public static class RenderState extends BlockEntityRenderState {
        public boolean hasSeal = false;
        public boolean burning = false;
        public IncensePattern pattern = IncensePattern.HUIWEN;
        public IncenseScent scent = IncenseScent.CYPRESS;
        public int emberIndex = 0;
        public int burnTick = 0;
    }

    public SealIncenseBurnerBlockEntityRenderer(BlockEntityRendererFactory.Context ctx) {
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void updateRenderState(SealIncenseBurnerBlockEntity entity, RenderState state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(entity, state, tickProgress, cameraPos, crumblingOverlay);
        state.hasSeal = entity.hasSeal();
        state.burning = entity.isBurning();
        state.pattern = entity.pattern();
        state.scent = entity.scent();
        state.emberIndex = entity.currentEmberIndex();
        state.burnTick = entity.burnTick();
    }

    @Override
    public void render(RenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        if (!state.hasSeal) {
            return;
        }
        List<int[]> path = state.pattern.orderedCells();
        if (path.isEmpty()) {
            return;
        }

        float step = BED_SPAN / IncensePattern.GRID_SIZE;
        int powderRgb = state.scent.powderColor();
        int pr = (powderRgb >> 16) & 0xFF;
        int pg = (powderRgb >> 8) & 0xFF;
        int pb = powderRgb & 0xFF;
        int light = state.lightmapCoordinates;

        // 1. 无缝连续渲染未燃香粉与已燃银白香灰
        RenderLayer matteLayer = RenderLayers.entityTranslucent(WHITE_TEX);
        queue.submitCustom(matrices, matteLayer, (entry, vc) -> {
            for (int i = 0; i < path.size(); i++) {
                if (state.burning && i == state.emberIndex) {
                    continue;
                }
                int[] cell = path.get(i);
                float x0 = BED_MIN + cell[0] * step;
                float x1 = BED_MIN + (cell[0] + 1) * step;
                float z0 = BED_MIN + cell[1] * step;
                float z1 = BED_MIN + (cell[1] + 1) * step;

                boolean burned = i < state.emberIndex;
                if (burned) {
                    putBox(entry, vc, x0, BED_Y, z0, x1, BED_Y + 0.012F, z1, 188, 185, 178, 248, light);
                } else {
                    putBox(entry, vc, x0, BED_Y, z0, x1, BED_Y + 0.026F, z1, pr, pg, pb, 255, light);
                }
            }
        });

        // 2. 点燃时，当前燃点呈现自发光橘红火星（微微呼吸明灭）
        if (state.burning && state.emberIndex >= 0 && state.emberIndex < path.size()) {
            int[] ember = path.get(state.emberIndex);
            float x0 = BED_MIN + ember[0] * step;
            float x1 = BED_MIN + (ember[0] + 1) * step;
            float z0 = BED_MIN + ember[1] * step;
            float z1 = BED_MIN + (ember[1] + 1) * step;
            float pulse = 0.85F + 0.15F * (float) Math.sin(state.burnTick * 0.35F);
            int er = 255;
            int eg = Math.clamp((int) (140 * pulse), 95, 215);
            int eb = Math.clamp((int) (48 * pulse), 22, 85);

            RenderLayer emissiveLayer = RenderLayers.entityTranslucentEmissive(WHITE_TEX);
            queue.submitCustom(matrices, emissiveLayer, (entry, vc) ->
                    putBox(entry, vc, x0, BED_Y, z0, x1, BED_Y + 0.030F, z1, er, eg, eb, 255,
                            LightmapTextureManager.MAX_LIGHT_COORDINATE));
        }
    }

    private static void putBox(MatrixStack.Entry entry, VertexConsumer vc,
                               float x0, float y0, float z0, float x1, float y1, float z1,
                               int r, int g, int b, int a, int light) {
        vc.vertex(entry, x0, y1, z0).color(r, g, b, a).texture(0F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x0, y1, z1).color(r, g, b, a).texture(0F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x1, y1, z1).color(r, g, b, a).texture(1F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x1, y1, z0).color(r, g, b, a).texture(1F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);

        int sr = (int) (r * 0.82F);
        int sg = (int) (g * 0.82F);
        int sb = (int) (b * 0.82F);
        vc.vertex(entry, x0, y0, z0).color(sr, sg, sb, a).texture(0F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, -1F);
        vc.vertex(entry, x0, y1, z0).color(sr, sg, sb, a).texture(0F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, -1F);
        vc.vertex(entry, x1, y1, z0).color(sr, sg, sb, a).texture(1F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, -1F);
        vc.vertex(entry, x1, y0, z0).color(sr, sg, sb, a).texture(1F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, -1F);

        vc.vertex(entry, x1, y0, z1).color(sr, sg, sb, a).texture(0F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, 1F);
        vc.vertex(entry, x1, y1, z1).color(sr, sg, sb, a).texture(0F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, 1F);
        vc.vertex(entry, x0, y1, z1).color(sr, sg, sb, a).texture(1F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, 1F);
        vc.vertex(entry, x0, y0, z1).color(sr, sg, sb, a).texture(1F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 0F, 1F);

        vc.vertex(entry, x0, y0, z1).color(sr, sg, sb, a).texture(0F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, -1F, 0F, 0F);
        vc.vertex(entry, x0, y1, z1).color(sr, sg, sb, a).texture(0F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, -1F, 0F, 0F);
        vc.vertex(entry, x0, y1, z0).color(sr, sg, sb, a).texture(1F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, -1F, 0F, 0F);
        vc.vertex(entry, x0, y0, z0).color(sr, sg, sb, a).texture(1F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, -1F, 0F, 0F);

        vc.vertex(entry, x1, y0, z0).color(sr, sg, sb, a).texture(0F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 1F, 0F, 0F);
        vc.vertex(entry, x1, y1, z0).color(sr, sg, sb, a).texture(0F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 1F, 0F, 0F);
        vc.vertex(entry, x1, y1, z1).color(sr, sg, sb, a).texture(1F, 1F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 1F, 0F, 0F);
        vc.vertex(entry, x1, y0, z1).color(sr, sg, sb, a).texture(1F, 0F).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 1F, 0F, 0F);
    }
}
