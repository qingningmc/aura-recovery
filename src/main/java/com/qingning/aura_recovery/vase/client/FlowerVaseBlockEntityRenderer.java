package com.qingning.aura_recovery.vase.client;

import com.qingning.aura_recovery.vase.FlowerVaseBlock;
import com.qingning.aura_recovery.vase.FlowerVaseBlockEntity;
import com.qingning.aura_recovery.vase.FlowerVaseStyle;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CactusBlock;
import net.minecraft.block.LeavesBlock;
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
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.jspecify.annotations.Nullable;

/**
 * 雅室插花实时 3D 渲染器：
 * 将插入三才花位（主枝 / 客枝 / 衬花）的花木、灵草、竹枝与莲荷实时渲染于花瓶瓶口，
 * 精准响应每支花枝的高低、倾角与 8 向朝向微调，并以立体十字交错呈现扁平花瓣，360° 环视皆灵动舒展。
 */
@Environment(EnvType.CLIENT)
public class FlowerVaseBlockEntityRenderer
        implements BlockEntityRenderer<FlowerVaseBlockEntity, FlowerVaseBlockEntityRenderer.RenderState> {

    private static final float[] SLOT_SCALE = {0.72F, 0.62F, 0.54F};
    private static final float[] SLOT_OFFSET_X = {0.0F, 0.035F, -0.032F};
    private static final float[] SLOT_OFFSET_Z = {0.0F, -0.020F, 0.028F};

    private final ItemModelManager itemModelManager;

    public static class RenderState extends BlockEntityRenderState {
        public final ItemRenderState[] items = {
                new ItemRenderState(),
                new ItemRenderState(),
                new ItemRenderState()
        };
        public final boolean[] isCubeFoliage = new boolean[3];
        public final int[] heights = new int[3];
        public final int[] tilts = new int[3];
        public final int[] yaws = new int[3];
        public float mouthY = FlowerVaseStyle.CELADON.mouthY();
        public Direction facing = Direction.NORTH;
    }

    public FlowerVaseBlockEntityRenderer(BlockEntityRendererFactory.Context ctx) {
        this.itemModelManager = ctx.itemModelManager();
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void updateRenderState(FlowerVaseBlockEntity entity, RenderState state, float tickProgress, Vec3d cameraPos,
                                  ModelCommandRenderer.@Nullable CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(entity, state, tickProgress, cameraPos, crumblingOverlay);
        BlockState bs = entity.getCachedState();
        state.mouthY = entity.getVaseStyle().mouthY();
        state.facing = bs.contains(FlowerVaseBlock.FACING) ? bs.get(FlowerVaseBlock.FACING) : Direction.NORTH;
        int seed = (int) entity.getPos().asLong();

        for (int i = 0; i < FlowerVaseBlockEntity.SLOT_COUNT; i++) {
            state.items[i].clear();
            state.heights[i] = entity.getHeightOffset(i);
            state.tilts[i] = entity.getTiltStep(i);
            state.yaws[i] = entity.getYawStep(i);
            ItemStack stack = entity.getStack(i);
            state.isCubeFoliage[i] = isCubeBlockPlant(stack);
            if (!stack.isEmpty()) {
                this.itemModelManager.clearAndUpdate(
                        state.items[i],
                        stack,
                        ItemDisplayContext.FIXED,
                        entity.getWorld(),
                        null,
                        seed + i * 31
                );
            }
        }
    }

    @Override
    public void render(RenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        matrices.push();
        matrices.translate(0.5F, state.mouthY, 0.5F);
        float blockYaw = switch (state.facing) {
            case SOUTH -> 180.0F;
            case WEST -> 90.0F;
            case EAST -> -90.0F;
            default -> 0.0F;
        };
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(blockYaw));

        for (int i = 0; i < FlowerVaseBlockEntity.SLOT_COUNT; i++) {
            ItemRenderState itemState = state.items[i];
            if (itemState.isEmpty()) {
                continue;
            }
            matrices.push();
            float dy = state.heights[i] * 0.055F;
            matrices.translate(SLOT_OFFSET_X[i], dy, SLOT_OFFSET_Z[i]);
            // 先按朝向旋转，再绕局部 X 轴向外自然倾斜，使花茎稳插于瓶口
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(state.yaws[i] * 45.0F));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(state.tilts[i] * 11.0F));

            float scale = state.isCubeFoliage[i] ? SLOT_SCALE[i] * 0.56F : SLOT_SCALE[i];
            // 将花茎底端抬至瓶口略深处，使花朵舒展挺立于瓶口之上
            matrices.translate(0.0F, 0.36F * scale, 0.0F);
            matrices.scale(scale, scale, scale);

            itemState.render(matrices, queue, state.lightmapCoordinates, OverlayTexture.DEFAULT_UV, 0);
            if (!state.isCubeFoliage[i]) {
                // 扁平花叶类叠加 90° 十字立体交错面，360° 环视皆饱满优雅
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0F));
                itemState.render(matrices, queue, state.lightmapCoordinates, OverlayTexture.DEFAULT_UV, 0);
            }
            matrices.pop();
        }

        matrices.pop();
    }

    private static boolean isCubeBlockPlant(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem bi)) {
            return false;
        }
        Block b = bi.getBlock();
        return b instanceof LeavesBlock || b instanceof CactusBlock;
    }
}
