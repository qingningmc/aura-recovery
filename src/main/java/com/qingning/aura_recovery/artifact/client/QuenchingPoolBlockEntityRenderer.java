package com.qingning.aura_recovery.artifact.client;

import com.qingning.aura_recovery.block.custom.QuenchingPoolBlock;
import com.qingning.aura_recovery.block.entity.custom.QuenchingPoolBlockEntity;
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
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.jspecify.annotations.Nullable;

/**
 * 通用玄石灵池动态液面渲染器：
 * <ul>
 *   <li>根据东南西北连接状态无缝拼接相邻池格液面，合成一整片连续液池；</li>
 *   <li>清水/灵泉模式渲染原版 32 帧动态水波 + 灵石调色发光；岩浆模式渲染原版 20 帧全亮熔岩液面！</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class QuenchingPoolBlockEntityRenderer implements BlockEntityRenderer<QuenchingPoolBlockEntity, QuenchingPoolBlockEntityRenderer.RenderState> {

    private static final Identifier WATER_STILL_TEX = Identifier.ofVanilla("textures/block/water_still.png");
    private static final Identifier LAVA_STILL_TEX = Identifier.ofVanilla("textures/block/lava_still.png");
    private static final int WATER_FRAMES = 32;
    private static final int LAVA_FRAMES = 20;

    public static class RenderState extends BlockEntityRenderState {
        public int fluidType = QuenchingPoolBlockEntity.FLUID_EMPTY;
        public float waterFraction = 0.0F;
        public boolean north = false;
        public boolean south = false;
        public boolean east = false;
        public boolean west = false;
        public int waterTint = QuenchingPoolBlockEntity.DEFAULT_WATER_TINT;
        public int spiritPower = 0;
        public long worldTime = 0L;
    }

    public QuenchingPoolBlockEntityRenderer(BlockEntityRendererFactory.Context ctx) {
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void updateRenderState(QuenchingPoolBlockEntity entity, RenderState state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(entity, state, tickProgress, cameraPos, crumblingOverlay);
        BlockState bs = entity.getCachedState();
        if (bs.getBlock() instanceof QuenchingPoolBlock) {
            state.fluidType = entity.getFluidType();
            if (state.fluidType == QuenchingPoolBlockEntity.FLUID_EMPTY) {
                state.fluidType = bs.get(QuenchingPoolBlock.FLUID_TYPE);
            }
            state.waterFraction = entity.getWaterFraction();
            if (state.waterFraction <= 0.0F && bs.get(QuenchingPoolBlock.WATER_LEVEL) > 0) {
                state.waterFraction = bs.get(QuenchingPoolBlock.WATER_LEVEL) / (float) QuenchingPoolBlock.MAX_WATER_LEVEL;
            }
            state.north = bs.get(QuenchingPoolBlock.NORTH);
            state.south = bs.get(QuenchingPoolBlock.SOUTH);
            state.east = bs.get(QuenchingPoolBlock.EAST);
            state.west = bs.get(QuenchingPoolBlock.WEST);
        } else {
            state.fluidType = QuenchingPoolBlockEntity.FLUID_EMPTY;
            state.waterFraction = 0.0F;
        }
        state.waterTint = entity.getWaterTint();
        state.spiritPower = entity.getSpiritPower();
        state.worldTime = entity.getWorld() != null ? entity.getWorld().getTime() : 0L;
    }

    @Override
    public void render(RenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        if (state.fluidType == QuenchingPoolBlockEntity.FLUID_EMPTY || state.waterFraction <= 0.001F) {
            return;
        }

        float y = (2.4F + state.waterFraction * 9.0F) / 16.0F;

        float x0 = state.west ? 0.0F : 1.95F / 16.0F;
        float x1 = state.east ? 1.0F : 14.05F / 16.0F;
        float z0 = state.north ? 0.0F : 1.95F / 16.0F;
        float z1 = state.south ? 1.0F : 14.05F / 16.0F;

        boolean isLava = state.fluidType == QuenchingPoolBlockEntity.FLUID_LAVA;
        int totalFrames = isLava ? LAVA_FRAMES : WATER_FRAMES;
        long frameSpeed = isLava ? 3L : 2L;
        int frame = (int) ((state.worldTime / frameSpeed) % totalFrames);
        float vBase = frame / (float) totalFrames;
        float vStep = 1.0F / totalFrames;
        float u0 = x0;
        float u1 = x1;
        float v0 = vBase + z0 * vStep;
        float v1 = vBase + z1 * vStep;

        int r, g, b, alpha, light;
        RenderLayer layer;
        if (isLava) {
            r = 255;
            g = 255;
            b = 255;
            alpha = 255;
            light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
            layer = RenderLayers.entityTranslucentEmissive(LAVA_STILL_TEX);
        } else {
            r = (state.waterTint >> 16) & 0xFF;
            g = (state.waterTint >> 8) & 0xFF;
            b = state.waterTint & 0xFF;
            alpha = state.spiritPower > 0 ? 215 : 195;
            light = state.spiritPower > 0 ? LightmapTextureManager.MAX_LIGHT_COORDINATE : state.lightmapCoordinates;
            layer = state.spiritPower > 0
                    ? RenderLayers.entityTranslucentEmissive(WATER_STILL_TEX)
                    : RenderLayers.entityTranslucent(WATER_STILL_TEX);
        }

        queue.submitCustom(matrices, layer, (entry, vc) ->
                putFluidTop(entry, vc, x0, x1, y, z0, z1, u0, u1, v0, v1, r, g, b, alpha, light));
    }

    private static void putFluidTop(MatrixStack.Entry entry, VertexConsumer vc,
                                    float x0, float x1, float y, float z0, float z1,
                                    float u0, float u1, float v0, float v1,
                                    int r, int g, int b, int a, int light) {
        vc.vertex(entry, x0, y, z0).color(r, g, b, a).texture(u0, v0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x0, y, z1).color(r, g, b, a).texture(u0, v1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x1, y, z1).color(r, g, b, a).texture(u1, v1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
        vc.vertex(entry, x1, y, z0).color(r, g, b, a).texture(u1, v0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0F, 1F, 0F);
    }
}
