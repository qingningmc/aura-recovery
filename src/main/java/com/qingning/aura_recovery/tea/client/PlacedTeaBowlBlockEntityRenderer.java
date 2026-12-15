package com.qingning.aura_recovery.tea.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.tea.PlacedTeaBowlBlock;
import com.qingning.aura_recovery.tea.PlacedTeaBowlBlockEntity;
import com.qingning.aura_recovery.tea.WhiskedTeaData;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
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
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

/**
 * 案头 3D【点茶盏】渲染器：
 * 在建盏内壁的雪沫液面上精确逐格渲染玩家亲笔自由手绘的 16×16「茶百戏」图案，
 * 并按方块朝向正确旋转，让案前宾客一眼便能赏鉴盏中丹青。
 */
@Environment(EnvType.CLIENT)
public class PlacedTeaBowlBlockEntityRenderer
        implements BlockEntityRenderer<PlacedTeaBowlBlockEntity, PlacedTeaBowlBlockEntityRenderer.RenderState> {

    private static final Identifier WHITE_TEX = Identifier.of(Aura_Recovery.MOD_ID, "textures/misc/white.png");

    /** 建盏雪沫面高度与圆形画布尺寸（对应 placed_tea_bowl 模型内径 4.8..11.2 / 16）。 */
    private static final float FOAM_Y = 4.55F / 16.0F;
    private static final float CANVAS_HALF = 3.05F / 16.0F;

    public static class RenderState extends BlockEntityRenderState {
        public WhiskedTeaData teaData = WhiskedTeaData.DEFAULT;
        public Direction facing = Direction.NORTH;
    }

    public PlacedTeaBowlBlockEntityRenderer(BlockEntityRendererFactory.Context ctx) {
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void updateRenderState(PlacedTeaBowlBlockEntity entity, RenderState state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(entity, state, tickProgress, cameraPos, crumblingOverlay);
        state.teaData = entity.getTeaData();
        BlockState bs = entity.getCachedState();
        state.facing = bs.contains(PlacedTeaBowlBlock.FACING) ? bs.get(PlacedTeaBowlBlock.FACING) : Direction.NORTH;
    }

    @Override
    public void render(RenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        WhiskedTeaData data = state.teaData;
        if (data == null) {
            return;
        }
        matrices.push();
        matrices.translate(0.5F, 0.0F, 0.5F);
        float rotDeg = switch (state.facing) {
            case SOUTH -> 180.0F;
            case WEST -> 90.0F;
            case EAST -> -90.0F;
            default -> 0.0F;
        };
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(rotDeg));

        RenderLayer layer = RenderLayers.entityCutoutNoCull(WHITE_TEX);
        int light = state.lightmapCoordinates;
        int tintFoam = blendFoamWithTea(0xF5F1E5, data.teaVariety().foamTintColor(), 0.14F);
        float step = (CANVAS_HALF * 2.0F) / WhiskedTeaData.ART_SIZE;

        queue.submitCustom(matrices, layer, (entry, vc) -> {
            Matrix4f mat = entry.getPositionMatrix();
            for (int gz = 0; gz < WhiskedTeaData.ART_SIZE; gz++) {
                for (int gx = 0; gx < WhiskedTeaData.ART_SIZE; gx++) {
                    if (!WhiskedTeaData.isInsideCircle(gx, gz)) {
                        continue;
                    }
                    int pal = data.pixelAt(gx, gz);
                    int rgb = (pal == 0) ? tintFoam : WhiskedTeaData.paletteRgb(pal);
                    // 靠近盏壁的边缘雪沫略带柔和咬盏微荫，立体感更佳
                    float dx = (gx + 0.5F) - WhiskedTeaData.ART_SIZE / 2.0F;
                    float dz = (gz + 0.5F) - WhiskedTeaData.ART_SIZE / 2.0F;
                    float dist = (float) Math.sqrt(dx * dx + dz * dz);
                    if (pal == 0 && dist > 6.2F) {
                        rgb = darkenRgb(rgb, 0.90F);
                    }
                    float x0 = -CANVAS_HALF + gx * step;
                    float z0 = -CANVAS_HALF + gz * step;
                    float y = FOAM_Y + (pal == 0 ? 0.0F : 0.0012F);
                    emitTopQuad(vc, entry, mat, x0, x0 + step, z0, z0 + step, y, rgb, light);
                }
            }
        });

        matrices.pop();
    }

    private static void emitTopQuad(VertexConsumer vc, MatrixStack.Entry entry, Matrix4f mat,
                                    float x0, float x1, float z0, float z1, float y, int rgb, int light) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        vc.vertex(mat, x0, y, z0).color(r, g, b, 255).texture(0, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 1, 0);
        vc.vertex(mat, x0, y, z1).color(r, g, b, 255).texture(0, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 1, 0);
        vc.vertex(mat, x1, y, z1).color(r, g, b, 255).texture(1, 1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 1, 0);
        vc.vertex(mat, x1, y, z0).color(r, g, b, 255).texture(1, 0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 1, 0);
    }

    private static int blendFoamWithTea(int foamRgb, int teaRgb, float t) {
        int r = (int) (((foamRgb >> 16) & 0xFF) * (1.0F - t) + ((teaRgb >> 16) & 0xFF) * t);
        int g = (int) (((foamRgb >> 8) & 0xFF) * (1.0F - t) + ((teaRgb >> 8) & 0xFF) * t);
        int b = (int) ((foamRgb & 0xFF) * (1.0F - t) + (teaRgb & 0xFF) * t);
        return (Math.clamp(r, 0, 255) << 16) | (Math.clamp(g, 0, 255) << 8) | Math.clamp(b, 0, 255);
    }

    private static int darkenRgb(int rgb, float factor) {
        int r = Math.clamp((int) (((rgb >> 16) & 0xFF) * factor), 0, 255);
        int g = Math.clamp((int) (((rgb >> 8) & 0xFF) * factor), 0, 255);
        int b = Math.clamp((int) ((rgb & 0xFF) * factor), 0, 255);
        return (r << 16) | (g << 8) | b;
    }
}
