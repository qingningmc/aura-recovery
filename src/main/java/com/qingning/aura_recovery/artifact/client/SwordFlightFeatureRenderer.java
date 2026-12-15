package com.qingning.aura_recovery.artifact.client;

import com.qingning.aura_recovery.artifact.SwordFlightManager;
import com.qingning.aura_recovery.item.ModItems;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/**
 * 脚下 3D 流光飞剑渲染层：
 * 当玩家处于御剑飞行状态时，在双足下方水平悬停一把放大后的本命 3D 飞剑（剑尖朝前，随呼吸轻盈浮沉）。
 */
@Environment(EnvType.CLIENT)
public class SwordFlightFeatureRenderer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {

    private final ItemRenderState itemRenderState = new ItemRenderState();

    public SwordFlightFeatureRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                       PlayerEntityRenderState state, float limbAngle, float limbDistance) {
        if (!SwordFlightManager.isClientFlying(state.id)) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) {
            return;
        }

        ItemStack swordStack = ItemStack.EMPTY;
        Entity entity = client.world.getEntityById(state.id);
        if (entity instanceof PlayerEntity player) {
            swordStack = SwordFlightManager.findHeldFlyingSword(player);
        }
        if (swordStack.isEmpty()) {
            swordStack = ModItems.FLYING_SWORD.getDefaultStack();
        }

        client.getItemModelManager().clearAndUpdate(
                this.itemRenderState, swordStack, ItemDisplayContext.NONE, client.world, null, state.id);

        float bob = MathHelper.sin(state.age * 0.16F) * 0.045F;

        matrices.push();
        // PlayerEntityModel 坐标系中：+Y 向下（脚底位于 y ≈ 1.50），-Z 朝前
        matrices.translate(0.0F, 1.56F + bob, 0.05F);
        // 放平飞剑并令剑尖朝向角色前方 (-Z)，微微上仰 5° 呈现御风之势
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-85.0F));
        // 放大成可供双足稳立其上的仙家御空巨剑
        matrices.scale(1.85F, 1.85F, 1.85F);
        // 模型自身剑身沿 +Y 延伸，将其重心微调回脚底正中
        matrices.translate(0.0F, -0.35F, 0.0F);

        this.itemRenderState.render(matrices, queue, LightmapTextureManager.MAX_LIGHT_COORDINATE,
                OverlayTexture.DEFAULT_UV, 0);
        matrices.pop();
    }
}
