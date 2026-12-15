package com.qingning.aura_recovery.body.client;

import com.qingning.aura_recovery.block.entity.custom.MedicinalBathTubBlockEntity;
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
 * 2×2×2 灵药浴桶动态药汤液面渲染器：在主控角绘制横跨 2×2 桶腔的彩色动态水波。
 */
@Environment(EnvType.CLIENT)
public class MedicinalBathTubBlockEntityRenderer implements BlockEntityRenderer<MedicinalBathTubBlockEntity, MedicinalBathTubBlockEntityRenderer.RenderState> {

    private static final Identifier WATER_STILL_TEX = Identifier.ofVanilla("textures/block/water_still.png");
    private static final int WATER_FRAMES = 32;

    public static class RenderState extends BlockEntityRenderState {
        public int waterLevel = 0;
        public int herbSeconds = 0;
        public int soupColor = MedicinalBathTubBlockEntity.DEFAULT_WATER_COLOR;
        public long worldTime = 0L;
    }

    public MedicinalBathTubBlockEntityRenderer(BlockEntityRendererFactory.Context ctx) {
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void updateRenderState(MedicinalBathTubBlockEntity entity, RenderState state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(entity, state, tickProgress, cameraPos, crumblingOverlay);
        state.waterLevel = entity.getWaterLevel();
        state.herbSeconds = entity.getHerbSeconds();
        state.soupColor = entity.getSoupColor();
        state.worldTime = entity.getWorld() != null ? entity.getWorld().getTime() : 0L;
    }

    @Override
    public void render(RenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        if (state.waterLevel <= 0) {
            return;
        }
        float frac = state.waterLevel / (float) MedicinalBathTubBlockEntity.MAX_WATER;
        float y = (4.0F + frac * 20.0F) / 16.0F; // 满水时液面在 1.5 格高（没过胸口！）

        float min = 2.4F / 16.0F;
        float max = 29.6F / 16.0F;

        int frame = (int) ((state.worldTime / 2L) % WATER_FRAMES);
        float vBase = frame / (float) WATER_FRAMES;
        float vStep = 1.0F / WATER_FRAMES;

        int r = (state.soupColor >> 16) & 0xFF;
        int g = (state.soupColor >> 8) & 0xFF;
        int b = state.soupColor & 0xFF;
        boolean glowing = state.herbSeconds > 0;
        int alpha = glowing ? 220 : 185;
        int light = glowing ? LightmapTextureManager.MAX_LIGHT_COORDINATE : state.lightmapCoordinates;
        RenderLayer layer = glowing
                ? RenderLayers.entityTranslucentEmissive(WATER_STILL_TEX)
                : RenderLayers.entityTranslucent(WATER_STILL_TEX);

        queue.submitCustom(matrices, layer, (entry, vc) ->
                putTop(entry, vc, min, max, y, min, max, 0.0F, 1.0F, vBase, vBase + vStep, r, g, b, alpha, light));
    }

    private static void putTop(MatrixStack.Entry entry, VertexConsumer vc,
                               float x0, float x1, float y, float z0, float z1,
                               float u0, float u1, float v0, float v1,
                               int r, int g, int b, int a, int light) {
        vc.vertex(entry, x0, y, z0).color(r, g, b, a).texture(u0, v0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x0, y, z1).color(r, g, b, a).texture(u0, v1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x1, y, z1).color(r, g, b, a).texture(u1, v1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x1, y, z0).color(r, g, b, a).texture(u1, v0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
    }
}
