package com.qingning.aura_recovery.artifact.client;

import com.qingning.aura_recovery.block.custom.TabletopOrnamentBlock;
import com.qingning.aura_recovery.block.custom.TabletopOrnamentType;
import com.qingning.aura_recovery.block.entity.custom.TabletopOrnamentBlockEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Item;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.jspecify.annotations.Nullable;

/**
 * 桌面四象限多摆件渲染器：
 * 将 NW / NE / SW / SE 四个象限中的每件摆件平移至各自象限中心（±0.25, 0, ±0.25），
 * 并按各自独立存储的 8 向（45° 步进）朝向角原地自转渲染！
 */
@Environment(EnvType.CLIENT)
public class TabletopOrnamentBlockEntityRenderer implements BlockEntityRenderer<TabletopOrnamentBlockEntity, TabletopOrnamentBlockEntityRenderer.RenderState> {

    private static final float[] QUAD_X = {0.25F, 0.75F, 0.25F, 0.75F};
    private static final float[] QUAD_Z = {0.25F, 0.25F, 0.75F, 0.75F};

    private final ItemModelManager itemModelManager;

    public static class RenderState extends BlockEntityRenderState {
        public final ItemRenderState[] quadrantItems = {
                new ItemRenderState(),
                new ItemRenderState(),
                new ItemRenderState(),
                new ItemRenderState()
        };
        public final int[] rotations = new int[4];
    }

    public TabletopOrnamentBlockEntityRenderer(BlockEntityRendererFactory.Context ctx) {
        this.itemModelManager = ctx.itemModelManager();
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void updateRenderState(TabletopOrnamentBlockEntity entity, RenderState state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(entity, state, tickProgress, cameraPos, crumblingOverlay);
        BlockState bs = entity.getCachedState();
        int seed = (int) entity.getPos().asLong();

        for (int q = 0; q < 4; q++) {
            state.quadrantItems[q].clear();
            state.rotations[q] = entity.getRotation(q);
            if (!(bs.getBlock() instanceof TabletopOrnamentBlock)) {
                continue;
            }
            TabletopOrnamentType type = bs.get(TabletopOrnamentBlock.QUADRANTS[q]);
            Item item = TabletopOrnamentBlock.itemFor(type);
            if (item != Items.AIR) {
                this.itemModelManager.clearAndUpdate(
                        state.quadrantItems[q],
                        new ItemStack(item),
                        ItemDisplayContext.NONE,
                        entity.getWorld(),
                        null,
                        seed + q
                );
            }
        }
    }

    @Override
    public void render(RenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        for (int q = 0; q < 4; q++) {
            ItemRenderState itemState = state.quadrantItems[q];
            if (!itemState.isEmpty()) {
                matrices.push();
                matrices.translate(QUAD_X[q], 0.5F, QUAD_Z[q]);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(state.rotations[q] * 45.0F));
                itemState.render(matrices, queue, state.lightmapCoordinates, OverlayTexture.DEFAULT_UV, 0);
                matrices.pop();
            }
        }
    }
}
