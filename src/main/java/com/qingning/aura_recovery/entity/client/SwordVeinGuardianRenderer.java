package com.qingning.aura_recovery.entity.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.animation.BoneId;
import com.qingning.aura_recovery.animation.JointedBipedRig;
import com.qingning.aura_recovery.animation.JointedLocomotionDriver;
import com.qingning.aura_recovery.animation.SkeletonPose;
import com.qingning.aura_recovery.entity.custom.SwordVeinGuardianEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import java.util.HashMap;
import java.util.Map;

/**
 * 守脉剑傀 · 陆青崖 渲染器（11 节黄金多关节骨架 + 动作间平滑 Crossfade 混合）：
 * 所有招式均采用「前慢蓄势预告 -> 中快凌厉爆发 -> 后稳收招留拍」的三段缓动节奏，
 * 并在任意动作切换之间自动进行约 0.2s 的骨骼姿态插值过渡，消除生硬跳帧。
 */
@Environment(EnvType.CLIENT)
public class SwordVeinGuardianRenderer
        extends BipedEntityRenderer<SwordVeinGuardianEntity, SwordVeinGuardianRenderer.GuardianRenderState, SwordVeinGuardianRenderer.GuardianModel> {

    private static final Identifier TEXTURE =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/entity/boss/sword_vein_guardian.png");

    public SwordVeinGuardianRenderer(EntityRendererFactory.Context context) {
        super(context, new GuardianModel(context.getPart(EntityModelLayers.PLAYER)), 0.55F);
    }

    @Override
    public GuardianRenderState createRenderState() {
        return new GuardianRenderState();
    }

    @Override
    public void updateRenderState(SwordVeinGuardianEntity entity, GuardianRenderState state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.entityId = entity.getId();
        state.phaseTwo = entity.isPhaseTwo();
        state.actionState = entity.getActionState();
        state.actionTicks = entity.getActionTicks() + tickDelta;
    }

    @Override
    public Identifier getTexture(GuardianRenderState state) {
        return TEXTURE;
    }

    public static class GuardianRenderState extends BipedEntityRenderState {
        public int entityId = 0;
        public boolean phaseTwo = false;
        public int actionState = SwordVeinGuardianEntity.ACTION_IDLE;
        public float actionTicks = 0.0F;
    }

    public static class GuardianModel extends BipedEntityModel<GuardianRenderState> {

        private static final class BlendBuffer {
            int lastActionState = -1;
            float transitionAge = 0.0F;
            float blendDurationTicks = 4.0F;
            final SkeletonPose sourcePose = new SkeletonPose();
            final SkeletonPose lastOutputPose = new SkeletonPose();
            boolean initialized = false;
        }

        private final JointedBipedRig jointedRig;
        private final SkeletonPose targetPose = new SkeletonPose();
        private final SkeletonPose blendedPose = new SkeletonPose();
        private final Map<Integer, BlendBuffer> blendBuffers = new HashMap<>();

        public GuardianModel(ModelPart root) {
            super(root);
            this.jointedRig = root.hasChild(JointedBipedRig.ROOT_NAME)
                    ? new JointedBipedRig(root, false)
                    : null;
        }

        @Override
        public void setAngles(GuardianRenderState state) {
            super.setAngles(state);
            if (this.jointedRig == null) {
                return;
            }

            // 隐藏原版直筒部件，启用 11 节多关节骨架
            this.head.visible = false;
            this.body.visible = false;
            this.rightArm.visible = false;
            this.leftArm.visible = false;
            this.rightLeg.visible = false;
            this.leftLeg.visible = false;
            this.jointedRig.root.visible = true;
            this.jointedRig.setOuterLayerVisibility(true, true, true, true, true, true);

            // 1. 计算当前动作的目标姿态
            JointedLocomotionDriver.applyBaseLocomotion(state, this.targetPose);
            applyGuardianActionPose(state, this.targetPose);

            // 2. 动作切换平滑 Crossfade 混合（消除生硬跳帧）
            BlendBuffer buf = this.blendBuffers.computeIfAbsent(state.entityId, id -> new BlendBuffer());
            if (!buf.initialized) {
                buf.lastActionState = state.actionState;
                buf.lastOutputPose.copyFrom(this.targetPose);
                buf.sourcePose.copyFrom(this.targetPose);
                buf.transitionAge = state.age - 10.0F;
                buf.initialized = true;
            } else if (buf.lastActionState != state.actionState) {
                buf.sourcePose.copyFrom(buf.lastOutputPose);
                buf.transitionAge = state.age;
                // 爆发攻击衔接略快（3.2t ≈ 0.16s），回待机/蓄势略柔（4.6t ≈ 0.23s）
                buf.blendDurationTicks = isBurstState(state.actionState) ? 3.2F : 4.6F;
                buf.lastActionState = state.actionState;
            }

            float elapsedSinceSwitch = Math.max(0.0F, state.age - buf.transitionAge);
            if (elapsedSinceSwitch < buf.blendDurationTicks) {
                float alpha = easeOutCubic(MathHelper.clamp(elapsedSinceSwitch / buf.blendDurationTicks, 0.0F, 1.0F));
                this.blendedPose.lerpFrom(buf.sourcePose, this.targetPose, alpha);
            } else {
                this.blendedPose.copyFrom(this.targetPose);
            }
            buf.lastOutputPose.copyFrom(this.blendedPose);

            // 避免极端情况下缓存无限增长
            if (this.blendBuffers.size() > 32) {
                this.blendBuffers.clear();
            }

            this.jointedRig.applyPose(this.blendedPose);
        }

        private static boolean isBurstState(int actionState) {
            return actionState == SwordVeinGuardianEntity.ACTION_HEAVY_SLASH
                    || actionState == SwordVeinGuardianEntity.ACTION_SLAM_IMPACT
                    || actionState == SwordVeinGuardianEntity.ACTION_TRIPLE_SLASH;
        }

        private void applyGuardianActionPose(GuardianRenderState state, SkeletonPose pose) {
            float t = state.actionTicks;
            var pelvis = pose.get(BoneId.PELVIS);
            var chest = pose.get(BoneId.CHEST);
            var head = pose.get(BoneId.HEAD);
            var rUpper = pose.get(BoneId.RIGHT_UPPER_ARM);
            var rFore = pose.get(BoneId.RIGHT_FOREARM);
            var rHand = pose.get(BoneId.RIGHT_HAND_ITEM);
            var lUpper = pose.get(BoneId.LEFT_UPPER_ARM);
            var lFore = pose.get(BoneId.LEFT_FOREARM);
            var rThigh = pose.get(BoneId.RIGHT_THIGH);
            var rShin = pose.get(BoneId.RIGHT_SHIN);
            var lThigh = pose.get(BoneId.LEFT_THIGH);
            var lShin = pose.get(BoneId.LEFT_SHIN);

            switch (state.actionState) {
                case SwordVeinGuardianEntity.ACTION_HEAVY_WINDUP -> {
                    // 26 tick：前 16t 高举蓄势，后 10t 悬停微颤预告即将劈落
                    float p = easeOutCubic(MathHelper.clamp(t / 16.0F, 0.0F, 1.0F));
                    float quiver = t > 16.0F ? MathHelper.sin((t - 16.0F) * 1.4F) * 0.035F : 0.0F;
                    pelvis.offsetY = 0.65F * p;
                    chest.pitch = -0.22F * p;
                    chest.yaw = -0.28F * p;
                    rUpper.setAngles(MathHelper.lerp(p, -0.45F, -2.62F) + quiver, -0.28F * p, 0.14F * p);
                    rFore.setAngles(-0.58F * p, 0.0F, 0.0F);
                    lUpper.setAngles(MathHelper.lerp(p, -0.30F, -2.22F) + quiver, 0.45F * p, -0.14F * p);
                    lFore.setAngles(-0.68F * p, 0.0F, 0.0F);
                }
                case SwordVeinGuardianEntity.ACTION_HEAVY_SLASH -> {
                    // 18 tick：前 4.5t 极速劈落，后 13.5t 稳稳压刀收势留反击窗口
                    float p = easeOutExpo(MathHelper.clamp(t / 4.5F, 0.0F, 1.0F));
                    float relax = easeInOutQuad(MathHelper.clamp((t - 10.0F) / 8.0F, 0.0F, 1.0F));
                    pelvis.offsetY = MathHelper.lerp(relax, 1.25F * p, 0.35F);
                    chest.pitch = MathHelper.lerp(relax, 0.30F * p, 0.12F);
                    chest.yaw = MathHelper.lerp(p, -0.28F, 0.52F) * (1.0F - relax * 0.45F);
                    rUpper.setAngles(MathHelper.lerp(p, -2.55F, -0.22F), MathHelper.lerp(p, -0.28F, 0.68F), 0.24F);
                    rFore.setAngles(-0.22F, 0.0F, 0.0F);
                    rHand.pitch = 0.42F * p * (1.0F - relax * 0.4F);
                    lUpper.setAngles(-0.55F, 0.20F, 0.0F);
                    lFore.setAngles(-0.75F, 0.0F, 0.0F);
                }
                case SwordVeinGuardianEntity.ACTION_SLAM_LEAP -> {
                    float p = easeOutCubic(MathHelper.clamp(t / 10.0F, 0.0F, 1.0F));
                    chest.pitch = -0.22F * p;
                    rUpper.setAngles(MathHelper.lerp(p, -0.5F, -2.68F), 0.0F, 0.22F);
                    rFore.setAngles(-0.42F * p, 0.0F, 0.0F);
                    lUpper.setAngles(MathHelper.lerp(p, -0.4F, -2.58F), 0.0F, -0.22F);
                    lFore.setAngles(-0.42F * p, 0.0F, 0.0F);
                    rThigh.pitch = -0.55F * p;
                    rShin.pitch = 0.95F * p;
                    lThigh.pitch = -0.35F * p;
                    lShin.pitch = 0.75F * p;
                }
                case SwordVeinGuardianEntity.ACTION_SLAM_IMPACT -> {
                    float slam = easeOutExpo(MathHelper.clamp(t / 4.0F, 0.0F, 1.0F));
                    float recover = easeInOutQuad(MathHelper.clamp((t - 12.0F) / 8.0F, 0.0F, 1.0F));
                    pelvis.offsetY = MathHelper.lerp(recover, 2.2F * slam, 0.5F);
                    chest.pitch = MathHelper.lerp(recover, 0.45F * slam, 0.16F);
                    head.pitch = 0.22F * slam * (1.0F - recover * 0.5F);
                    rUpper.setAngles(-0.35F, 0.0F, 0.0F);
                    rFore.setAngles(-0.35F, 0.0F, 0.0F);
                    lUpper.setAngles(-0.45F, 0.0F, 0.0F);
                    lFore.setAngles(-0.35F, 0.0F, 0.0F);
                }
                case SwordVeinGuardianEntity.ACTION_DASH_CROSS -> {
                    // 24 tick：0-10 侧身蓄劲，10-16 瞬步落地凝势，16-24 疾斩双弧
                    if (t < 10.0F) {
                        float p = easeOutCubic(MathHelper.clamp(t / 10.0F, 0.0F, 1.0F));
                        pelvis.offsetY = 1.2F * p;
                        chest.pitch = 0.26F * p;
                        chest.yaw = -0.52F * p;
                        rUpper.setAngles(-0.85F * p, -0.82F * p, 0.22F * p);
                        rFore.setAngles(-0.85F * p, 0.0F, 0.0F);
                        lUpper.setAngles(-0.68F * p, 0.52F * p, -0.18F * p);
                        lFore.setAngles(-0.75F * p, 0.0F, 0.0F);
                    } else {
                        float p = easeOutExpo(MathHelper.clamp((t - 14.0F) / 5.0F, 0.0F, 1.0F));
                        chest.pitch = 0.24F;
                        chest.yaw = MathHelper.lerp(p, -0.52F, 0.58F);
                        rUpper.setAngles(-1.15F, MathHelper.lerp(p, -0.82F, 0.92F), 0.28F);
                        rFore.setAngles(-0.32F, 0.0F, 0.0F);
                        rHand.pitch = 0.35F * p;
                        lUpper.setAngles(-0.95F, MathHelper.lerp(p, 0.55F, -0.55F), -0.22F);
                        lFore.setAngles(-0.55F, 0.0F, 0.0F);
                    }
                }
                case SwordVeinGuardianEntity.ACTION_SWORD_RAIN_CAST -> {
                    float p = easeOutCubic(MathHelper.clamp(t / 10.0F, 0.0F, 1.0F));
                    chest.pitch = -0.16F * p;
                    head.pitch = -0.24F * p;
                    lUpper.setAngles(MathHelper.lerp(p, -0.3F, -2.38F), 0.0F, -0.16F);
                    lFore.setAngles(-0.42F * p, 0.0F, 0.0F);
                    rUpper.setAngles(0.42F * p, 0.0F, 0.26F * p);
                    rFore.setAngles(-0.55F * p, 0.0F, 0.0F);
                }
                case SwordVeinGuardianEntity.ACTION_TRIPLE_WINDUP -> {
                    // 16~18 tick：沉稳蓄势，给玩家清晰弹反节拍
                    float p = easeOutCubic(MathHelper.clamp(t / 10.0F, 0.0F, 1.0F));
                    chest.yaw = -0.52F * p;
                    chest.pitch = 0.14F * p;
                    rUpper.setAngles(-0.88F * p, -0.98F * p, 0.16F * p);
                    rFore.setAngles(-0.68F * p, 0.0F, 0.0F);
                    lUpper.setAngles(-0.72F * p, 0.45F * p, 0.0F);
                    lFore.setAngles(-0.85F * p, 0.0F, 0.0F);
                }
                case SwordVeinGuardianEntity.ACTION_TRIPLE_SLASH -> {
                    // 11 tick：前 4t 爆发快斩，后 7t 稳步刹住
                    float p = easeOutExpo(MathHelper.clamp(t / 4.2F, 0.0F, 1.0F));
                    chest.yaw = MathHelper.lerp(p, -0.52F, 0.62F);
                    rUpper.setAngles(-1.12F, MathHelper.lerp(p, -0.98F, 0.98F), 0.25F);
                    rFore.setAngles(-0.26F, 0.0F, 0.0F);
                    rHand.pitch = 0.36F * p;
                }
                case SwordVeinGuardianEntity.ACTION_STAGGERED -> {
                    float sway = MathHelper.sin(t * 0.35F) * 0.12F;
                    head.pitch = -0.42F;
                    chest.pitch = -0.22F;
                    rUpper.setAngles(0.28F + sway, 0.0F, 0.48F);
                    rFore.setAngles(-0.55F, 0.0F, 0.0F);
                    lUpper.setAngles(0.22F - sway, 0.0F, -0.48F);
                    lFore.setAngles(-0.55F, 0.0F, 0.0F);
                }
                // ==== 青崖剑法 · 普攻四连段（前慢蓄势 -> 中快爆发 -> 后稳收势） ====
                case SwordVeinGuardianEntity.ACTION_COMBO_1 -> {
                    // 20 tick：0-8.5 抬剑蓄势 -> 8.5-12 极速向左下斜挥 -> 12-20 收势稳身
                    if (t < 8.5F) {
                        float p = easeOutCubic(MathHelper.clamp(t / 7.5F, 0.0F, 1.0F));
                        chest.yaw = MathHelper.lerp(p, 0.0F, -0.48F);
                        chest.pitch = -0.12F * p;
                        rUpper.setAngles(MathHelper.lerp(p, -0.35F, -2.22F), -0.38F * p, 0.36F * p);
                        rFore.setAngles(-0.60F * p, 0.0F, 0.0F);
                        lUpper.setAngles(-0.48F * p, 0.34F * p, 0.0F);
                        lFore.setAngles(-0.74F * p, 0.0F, 0.0F);
                    } else {
                        float p = easeOutExpo(MathHelper.clamp((t - 8.5F) / 3.8F, 0.0F, 1.0F));
                        chest.yaw = MathHelper.lerp(p, -0.48F, 0.56F);
                        chest.pitch = MathHelper.lerp(p, -0.12F, 0.24F);
                        rUpper.setAngles(MathHelper.lerp(p, -2.22F, -0.34F), MathHelper.lerp(p, -0.38F, 0.82F), 0.32F);
                        rFore.setAngles(-0.22F, 0.0F, 0.0F);
                        rHand.pitch = 0.40F * p;
                        lUpper.setAngles(0.26F * p, -0.26F * p, -0.25F);
                        lFore.setAngles(-0.45F, 0.0F, 0.0F);
                    }
                }
                case SwordVeinGuardianEntity.ACTION_COMBO_2 -> {
                    // 20 tick：0-7.5 顺势拧腰收剑蓄劲 -> 7.5-11 凌厉弓步直刺 -> 11-20 稳步收势
                    if (t < 7.5F) {
                        float p = easeOutCubic(MathHelper.clamp(t / 6.5F, 0.0F, 1.0F));
                        pelvis.yaw = MathHelper.lerp(p, 0.42F, -0.58F);
                        chest.yaw = -0.38F * p;
                        rUpper.setAngles(-0.85F, -0.48F, 0.20F);
                        rFore.setAngles(-1.20F * p, 0.0F, 0.0F);
                    } else {
                        float p = easeOutExpo(MathHelper.clamp((t - 7.5F) / 3.5F, 0.0F, 1.0F));
                        pelvis.yaw = MathHelper.lerp(p, -0.58F, 0.36F);
                        pelvis.offsetY = 1.15F * p;
                        chest.yaw = MathHelper.lerp(p, -0.38F, 0.44F);
                        chest.pitch = 0.24F * p;
                        rUpper.setAngles(-1.46F, -0.08F, 0.0F);
                        rFore.setAngles(MathHelper.lerp(p, -1.20F, -0.05F), 0.0F, 0.0F);
                        rHand.pitch = 0.68F * p;
                        lUpper.setAngles(0.56F * p, 0.0F, -0.32F);
                        lFore.setAngles(-0.55F, 0.0F, 0.0F);
                        rThigh.pitch = -0.55F * p;
                        rShin.pitch = 0.65F * p;
                        lThigh.pitch = 0.48F * p;
                        lShin.pitch = 0.30F * p;
                    }
                }
                case SwordVeinGuardianEntity.ACTION_COMBO_3 -> {
                    // 24 tick：0-10.5 猛然撤步缩身、翻腕回身前 -> 10.5-15 上步自左下向右上反撩 -> 15-24 收招
                    if (t < 10.5F) {
                        float p = easeOutCubic(MathHelper.clamp(t / 8.5F, 0.0F, 1.0F));
                        pelvis.offsetY = 1.65F * p;
                        chest.pitch = 0.30F * p;
                        chest.yaw = 0.50F * p;
                        rUpper.setAngles(-0.52F, 0.74F * p, -0.18F);
                        rFore.setAngles(-1.18F * p, 0.0F, 0.0F);
                        rHand.roll = -1.38F * p;
                        rHand.pitch = -0.45F * p;
                        lUpper.setAngles(-0.76F * p, -0.44F * p, 0.0F);
                        lFore.setAngles(-0.96F * p, 0.0F, 0.0F);
                    } else {
                        float p = easeOutExpo(MathHelper.clamp((t - 10.5F) / 4.2F, 0.0F, 1.0F));
                        pelvis.offsetY = MathHelper.lerp(p, 1.65F, 0.0F);
                        chest.pitch = MathHelper.lerp(p, 0.30F, -0.20F);
                        chest.yaw = MathHelper.lerp(p, 0.50F, -0.64F);
                        rUpper.setAngles(MathHelper.lerp(p, -0.52F, -2.38F), MathHelper.lerp(p, 0.74F, -0.48F), 0.35F);
                        rFore.setAngles(MathHelper.lerp(p, -1.18F, -0.18F), 0.0F, 0.0F);
                        rHand.roll = MathHelper.lerp(p, -1.38F, 0.45F);
                        rHand.pitch = 0.30F * p;
                        lUpper.setAngles(0.32F * p, 0.25F, -0.28F);
                        lFore.setAngles(-0.45F, 0.0F, 0.0F);
                    }
                }
                case SwordVeinGuardianEntity.ACTION_COMBO_4 -> {
                    // 30 tick：0-6.5 屈膝蓄力预警 -> 6.5-18.5 腾空侧转 360° 剑舞 -> 18.5-21.5 狠狠下砸 -> 21.5-30 沉胯插地大后摇
                    if (t < 6.5F) {
                        float p = easeOutCubic(MathHelper.clamp(t / 6.0F, 0.0F, 1.0F));
                        pelvis.offsetY = 2.1F * p;
                        pelvis.yaw = 0.45F * p;
                        chest.pitch = 0.24F * p;
                        rUpper.setAngles(-0.65F * p, -0.45F * p, 0.35F * p);
                        rFore.setAngles(-0.95F * p, 0.0F, 0.0F);
                        lUpper.setAngles(-0.55F * p, 0.35F * p, -0.30F * p);
                        lFore.setAngles(-0.80F * p, 0.0F, 0.0F);
                        rThigh.pitch = -0.65F * p;
                        rShin.pitch = 0.95F * p;
                        lThigh.pitch = -0.55F * p;
                        lShin.pitch = 0.85F * p;
                    } else if (t < 18.5F) {
                        float p = easeInOutQuad(MathHelper.clamp((t - 6.5F) / 12.0F, 0.0F, 1.0F));
                        pelvis.roll = p * (float) (Math.PI * 2.0);
                        pelvis.yaw = 0.55F;
                        chest.pitch = -0.12F;
                        rUpper.setAngles(-1.85F, -0.25F, 0.65F);
                        rFore.setAngles(-0.35F, 0.0F, 0.0F);
                        rHand.pitch = 0.35F;
                        lUpper.setAngles(-1.25F, 0.35F, -0.65F);
                        lFore.setAngles(-0.55F, 0.0F, 0.0F);
                        rThigh.pitch = -0.55F;
                        rShin.pitch = 0.95F;
                        lThigh.pitch = -0.35F;
                        lShin.pitch = 0.75F;
                    } else {
                        float slam = easeOutExpo(MathHelper.clamp((t - 18.5F) / 3.2F, 0.0F, 1.0F));
                        float recover = easeInOutQuad(MathHelper.clamp((t - 24.0F) / 6.0F, 0.0F, 1.0F));
                        pelvis.offsetY = MathHelper.lerp(recover, 2.2F * slam, 0.65F);
                        chest.pitch = MathHelper.lerp(recover, 0.45F * slam, 0.18F);
                        head.pitch = 0.24F * slam * (1.0F - recover * 0.45F);
                        rUpper.setAngles(MathHelper.lerp(slam, -2.25F, -0.26F), 0.15F, 0.10F);
                        rFore.setAngles(-0.28F, 0.0F, 0.0F);
                        rHand.pitch = 0.48F * slam * (1.0F - recover * 0.35F);
                        lUpper.setAngles(MathHelper.lerp(slam, -1.95F, -0.36F), -0.15F, -0.10F);
                        lFore.setAngles(-0.35F, 0.0F, 0.0F);
                        rThigh.pitch = -0.65F * slam;
                        rShin.pitch = 0.85F * slam;
                        lThigh.pitch = 0.42F * slam;
                        lShin.pitch = 0.45F * slam;
                    }
                }
                default -> {
                    if (state.phaseTwo) {
                        rUpper.pitch = -0.28F + MathHelper.sin(state.age * 0.08F) * 0.05F;
                        rUpper.roll = 0.12F;
                        rFore.pitch = -0.32F;
                        lUpper.pitch = 0.12F;
                        lUpper.roll = -0.10F;
                        lFore.pitch = -0.25F;
                    }
                }
            }
        }

        private static float easeOutCubic(float x) {
            float inv = 1.0F - x;
            return 1.0F - inv * inv * inv;
        }

        private static float easeOutExpo(float x) {
            return x >= 1.0F ? 1.0F : 1.0F - (float) Math.pow(2.0, -9.0 * x);
        }

        private static float easeInOutQuad(float x) {
            return x < 0.5F ? 2.0F * x * x : 1.0F - (float) Math.pow(-2.0 * x + 2.0, 2.0) / 2.0F;
        }

        @Override
        public void setArmAngle(BipedEntityRenderState state, Arm arm, MatrixStack matrices) {
            if (this.jointedRig != null && this.jointedRig.root.visible) {
                this.getRootPart().applyTransform(matrices);
                this.jointedRig.applyArmTransform(arm, matrices);
                return;
            }
            super.setArmAngle(state, arm, matrices);
        }
    }
}
