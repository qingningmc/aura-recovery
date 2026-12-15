package com.qingning.aura_recovery.mixin.client;

import com.qingning.aura_recovery.animation.JointedBipedRig;
import com.qingning.aura_recovery.animation.JointedLocomotionDriver;
import com.qingning.aura_recovery.animation.SkeletonPose;
import com.qingning.aura_recovery.client.compat.YsmCompat;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 为原版 {@link PlayerEntityModel} 无缝注入 11 节黄金多关节骨架：
 * <ul>
 *   <li>在 {@code getTexturedModelData} 自动挂载精确拆分原版 64×64 皮肤 UV 的多关节骨骼树（兼容 Steve 与 Alex）；</li>
 *   <li>第三人称渲染时隐藏原版直筒肢体、启用 11 节父子多关节模型；第一人称手臂仍走原版部件不受影响；</li>
 *   <li>接管 {@code setArmAngle}，让手持飞剑/法宝/乐器 100% 紧贴弯曲的前臂与手腕挂点！</li>
 * </ul>
 */
@Mixin(PlayerEntityModel.class)
public abstract class PlayerModelJointedMixin extends BipedEntityModel<PlayerEntityRenderState> {

    @Shadow
    @Final
    private boolean thinArms;

    @Unique
    private JointedBipedRig aura$jointedRig;

    @Unique
    private final SkeletonPose aura$poseBuffer = new SkeletonPose();

    protected PlayerModelJointedMixin(ModelPart root) {
        super(root);
    }

    @Inject(method = "getTexturedModelData", at = @At("RETURN"))
    private static void auraRecovery$appendJointedRig(Dilation dilation, boolean slim, CallbackInfoReturnable<ModelData> cir) {
        ModelData data = cir.getReturnValue();
        if (data != null) {
            JointedBipedRig.addRigToRoot(data.getRoot(), dilation, slim);
        }
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void auraRecovery$bindJointedRig(ModelPart root, boolean thinArms, CallbackInfo ci) {
        if (root.hasChild(JointedBipedRig.ROOT_NAME)) {
            this.aura$jointedRig = new JointedBipedRig(root, thinArms);
            this.aura$jointedRig.root.visible = false;
        }
    }

    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;)V", at = @At("TAIL"))
    private void auraRecovery$updateJointedAngles(PlayerEntityRenderState state, CallbackInfo ci) {
        if (this.aura$jointedRig == null) {
            return;
        }
        // 旁观者、滑翔、游泳、睡眠，或检测到玩家安装了 YSM 等外部二次元玩家模型时礼貌让出骨骼控制权
        if (YsmCompat.shouldYieldPlayerModel()
                || state.spectator || state.isGliding || state.isSwimming || state.sleepingDirection != null) {
            this.aura$jointedRig.root.visible = false;
            return;
        }

        // 隐藏原版直筒肢体，启用 11 节多关节骨架
        this.head.visible = false;
        this.body.visible = false;
        this.rightArm.visible = false;
        this.leftArm.visible = false;
        this.rightLeg.visible = false;
        this.leftLeg.visible = false;

        this.aura$jointedRig.root.visible = true;
        this.aura$jointedRig.setOuterLayerVisibility(
                state.hatVisible,
                state.jacketVisible,
                state.leftSleeveVisible,
                state.rightSleeveVisible,
                state.leftPantsLegVisible,
                state.rightPantsLegVisible
        );

        JointedLocomotionDriver.applyBaseLocomotion(state, this.aura$poseBuffer);
        JointedLocomotionDriver.applyPlayerArtifactPose(state, this.aura$poseBuffer);
        com.qingning.aura_recovery.animation.EntityAnimationController.blendInto(state.id, this.aura$poseBuffer);
        this.aura$jointedRig.applyPose(this.aura$poseBuffer);
    }

    @Inject(method = "setArmAngle(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;Lnet/minecraft/util/Arm;Lnet/minecraft/client/util/math/MatrixStack;)V",
            at = @At("HEAD"), cancellable = true)
    private void auraRecovery$applyJointedArmAngle(PlayerEntityRenderState state, Arm arm, MatrixStack matrices, CallbackInfo ci) {
        if (this.aura$jointedRig != null && this.aura$jointedRig.root.visible) {
            this.getRootPart().applyTransform(matrices);
            this.aura$jointedRig.applyArmTransform(arm, matrices);
            ci.cancel();
        }
    }
}
