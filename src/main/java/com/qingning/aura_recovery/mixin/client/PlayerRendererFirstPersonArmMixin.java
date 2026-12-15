package com.qingning.aura_recovery.mixin.client;

import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.PlayerLikeEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 保障第一人称空手手臂渲染不受第三人称多关节隐藏原版手臂的影响。
 */
@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerRendererFirstPersonArmMixin<T extends PlayerLikeEntity & net.minecraft.client.network.ClientPlayerLikeEntity>
        extends LivingEntityRenderer<T, PlayerEntityRenderState, PlayerEntityModel> {

    protected PlayerRendererFirstPersonArmMixin(EntityRendererFactory.Context ctx, PlayerEntityModel model, float shadowRadius) {
        super(ctx, model, shadowRadius);
    }

    @Inject(method = "renderRightArm", at = @At("HEAD"))
    private void auraRecovery$ensureFirstPersonRightArmVisible(MatrixStack matrices, OrderedRenderCommandQueue queue,
                                                               int light, Identifier skinTexture, boolean sleeveVisible, CallbackInfo ci) {
        this.model.rightArm.visible = true;
    }

    @Inject(method = "renderLeftArm", at = @At("HEAD"))
    private void auraRecovery$ensureFirstPersonLeftArmVisible(MatrixStack matrices, OrderedRenderCommandQueue queue,
                                                              int light, Identifier skinTexture, boolean sleeveVisible, CallbackInfo ci) {
        this.model.leftArm.visible = true;
    }
}
