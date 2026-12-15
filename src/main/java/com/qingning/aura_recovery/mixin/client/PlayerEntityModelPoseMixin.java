package com.qingning.aura_recovery.mixin.client;

import com.qingning.aura_recovery.artifact.ArtifactPoseType;
import com.qingning.aura_recovery.artifact.PlayerArtifactPoseManager;
import com.qingning.aura_recovery.artifact.SwordFlightManager;
import com.qingning.aura_recovery.client.compat.YsmCompat;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.util.Arm;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 第三人称（及袖摆、护甲层）乐器演奏、挥扇与四兵连段/战技/招架全身姿态注入：
 * <ul>
 *   <li>若外部自定义动作系统已通过 {@link PlayerArtifactPoseManager#setExternalAnimatorHook} 接管，则自动让出控制权；</li>
 *   <li>内置雅器抚琴/横笛、折扇挥风、以及剑/刀/枪/锤三段连招、主动战技与横兵招架弹反第三人称武学架势！</li>
 * </ul>
 */
@Mixin(BipedEntityModel.class)
public abstract class PlayerEntityModelPoseMixin<T extends BipedEntityRenderState> {

    @Shadow
    @Final
    public ModelPart head;

    @Shadow
    @Final
    public ModelPart body;

    @Shadow
    @Final
    public ModelPart rightArm;

    @Shadow
    @Final
    public ModelPart leftArm;

    @Shadow
    @Final
    public ModelPart rightLeg;

    @Shadow
    @Final
    public ModelPart leftLeg;

    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;)V", at = @At("TAIL"))
    private void auraRecovery$applyArtifactPose(T state, CallbackInfo ci) {
        if (!(state instanceof PlayerEntityRenderState ps) || YsmCompat.shouldYieldPlayerModel()) {
            return;
        }
        // 御剑飞行时同步定格原版模型/护甲层的双腿与侧身姿态，防止护甲层继续出现跑步机摆动
        if (SwordFlightManager.isClientFlying(ps.id)) {
            this.body.yaw = 1.10F;
            this.rightLeg.pitch = 0.04F;
            this.rightLeg.yaw = 1.10F;
            this.rightLeg.roll = 0.16F;
            this.leftLeg.pitch = -0.04F;
            this.leftLeg.yaw = 1.10F;
            this.leftLeg.roll = -0.16F;
            this.leftArm.pitch = -0.92F;
            this.leftArm.yaw = 0.85F;
            this.leftArm.roll = -0.18F;
            this.rightArm.pitch = 0.34F;
            this.rightArm.yaw = 0.85F;
            this.rightArm.roll = 0.20F;
        }
        PlayerArtifactPoseManager.ActivePose active = PlayerArtifactPoseManager.getClientPose(ps.id);
        if (active == null || active.pose() == ArtifactPoseType.NONE) {
            return;
        }

        long now = Util.getMeasuringTimeMs();
        float elapsedSec = Math.max(0.0F, (now - active.startMs()) / 1000.0F);
        float notePulse = MathHelper.clamp(1.0F - (now - active.lastPulseMs()) / 320.0F, 0.0F, 1.0F);

        PlayerArtifactPoseManager.ExternalAnimatorHook hook = PlayerArtifactPoseManager.getExternalAnimatorHook();
        if (hook != null && hook.applyCustomPose(ps.id, active.pose(), elapsedSec, notePulse)) {
            return;
        }

        float sneakOffset = ps.isInSneakingPose ? 0.28F : 0.0F;
        boolean rightMain = ps.mainArm == Arm.RIGHT;
        ModelPart mainArm = rightMain ? this.rightArm : this.leftArm;
        ModelPart offArm = rightMain ? this.leftArm : this.rightArm;
        float dir = rightMain ? 1.0F : -1.0F;

        float dur = Math.max(0.1F, active.pose().durationSeconds());
        float p = MathHelper.clamp(elapsedSec / dur, 0.0F, 1.0F);
        float bell = MathHelper.sin(p * (float) Math.PI);
        float arc = -MathHelper.cos(p * (float) Math.PI); // -1 -> +1

        switch (active.pose()) {
            case PLAYING_GUQIN -> {
                this.leftArm.pitch = -0.84F + sneakOffset + MathHelper.sin(elapsedSec * 4.2F) * 0.045F;
                this.leftArm.yaw = 0.24F + MathHelper.sin(elapsedSec * 2.8F) * 0.075F;
                this.leftArm.roll = -0.07F;

                this.rightArm.pitch = -0.82F + sneakOffset - notePulse * 0.16F;
                this.rightArm.yaw = -0.24F + notePulse * 0.10F;
                this.rightArm.roll = 0.07F;
            }
            case PLAYING_JADE_FLUTE -> {
                float headP = MathHelper.clamp(this.head.pitch, -0.45F, 0.45F) * 0.4F;
                float headY = MathHelper.clamp(this.head.yaw, -0.5F, 0.5F) * 0.35F;
                float breath = MathHelper.sin(elapsedSec * 5.0F) * 0.03F;

                this.leftArm.pitch = -1.34F + sneakOffset + headP + breath;
                this.leftArm.yaw = 0.54F + headY;
                this.leftArm.roll = -0.14F;

                this.rightArm.pitch = -1.40F + sneakOffset + headP - breath;
                this.rightArm.yaw = -0.20F + headY;
                this.rightArm.roll = 0.20F;
            }
            case WAVING_FAN -> {
                mainArm.pitch = MathHelper.lerp(bell, mainArm.pitch, -1.18F + sneakOffset);
                mainArm.yaw = dir * (0.58F * arc) * bell;
                mainArm.roll = dir * 0.30F * bell;
            }
            // === 飞剑：潇洒剑诀手 + 轻灵斜斩/反挑/横扫 ===
            case SWORD_COMBO_1 -> {
                this.body.yaw += dir * (-0.24F * arc * bell);
                mainArm.pitch = -1.45F + 0.55F * arc + sneakOffset;
                mainArm.yaw = dir * (-0.52F * arc);
                mainArm.roll = dir * 0.32F * bell;
                offArm.pitch = -0.65F * bell + sneakOffset;
                offArm.yaw = -dir * 0.28F * bell;
            }
            case SWORD_COMBO_2 -> {
                this.body.yaw += dir * (0.26F * arc * bell);
                mainArm.pitch = -1.10F - 0.48F * arc + sneakOffset;
                mainArm.yaw = dir * (0.56F * arc);
                mainArm.roll = -dir * 0.30F * bell;
                offArm.pitch = -0.75F * bell + sneakOffset;
            }
            case SWORD_COMBO_3, SWORD_SKILL_SLASH -> {
                this.body.yaw += dir * (-0.38F * arc * bell);
                mainArm.pitch = -1.32F + sneakOffset;
                mainArm.yaw = dir * (-0.82F * arc);
                mainArm.roll = dir * 0.45F * bell;
                offArm.pitch = -0.95F * bell + sneakOffset;
                offArm.yaw = dir * (-0.30F * arc);
            }
            // === 灵刀：拧腰跨步重横斩与双手下劈 ===
            case SABER_COMBO_1, SABER_SKILL_CLEAVE -> {
                this.body.yaw += dir * (-0.36F * arc * bell);
                mainArm.pitch = -1.35F + sneakOffset;
                mainArm.yaw = dir * (-0.85F * arc);
                mainArm.roll = dir * 0.42F * bell;
                offArm.pitch = -1.05F * bell + sneakOffset;
                offArm.yaw = dir * (0.32F - 0.45F * arc) * bell;
            }
            case SABER_COMBO_2 -> {
                this.body.yaw += dir * (0.34F * arc * bell);
                mainArm.pitch = -1.05F - 0.55F * arc + sneakOffset;
                mainArm.yaw = dir * (0.76F * arc);
                mainArm.roll = -dir * 0.35F * bell;
            }
            case SABER_COMBO_3 -> {
                float cleave = p < 0.30F ? -(p / 0.30F) : MathHelper.clamp((p - 0.30F) / 0.45F, 0.0F, 1.0F);
                mainArm.pitch = -1.65F + 1.35F * cleave + sneakOffset;
                mainArm.yaw = -dir * 0.18F;
                offArm.pitch = -1.55F + 1.25F * cleave + sneakOffset;
                offArm.yaw = dir * 0.26F;
            }
            // === 灵枪：双手握杆直刺、横扫千军与化龙冲锋 ===
            case SPEAR_COMBO_1 -> {
                this.body.yaw += dir * (-0.28F * bell);
                mainArm.pitch = -1.48F - 0.22F * bell + sneakOffset;
                mainArm.yaw = -dir * 0.12F * bell;
                offArm.pitch = -1.18F + sneakOffset;
                offArm.yaw = dir * 0.42F;
            }
            case SPEAR_COMBO_2 -> {
                this.body.yaw += dir * (-0.40F * arc * bell);
                mainArm.pitch = -1.28F + sneakOffset;
                mainArm.yaw = dir * (-0.88F * arc);
                offArm.pitch = -1.15F + sneakOffset;
                offArm.yaw = dir * (0.35F - 0.55F * arc);
            }
            case SPEAR_COMBO_3, SPEAR_SKILL_CHARGE -> {
                this.body.yaw += dir * (-0.34F * bell);
                mainArm.pitch = -1.62F + sneakOffset;
                mainArm.yaw = -dir * 0.10F;
                offArm.pitch = -1.32F + sneakOffset;
                offArm.yaw = dir * 0.48F;
            }
            // === 灵锤：沉钧抡摆与双手高擎轰地 ===
            case HAMMER_COMBO_1 -> {
                this.body.yaw += dir * (-0.38F * arc * bell);
                mainArm.pitch = -1.30F + sneakOffset;
                mainArm.yaw = dir * (-0.78F * arc);
                offArm.pitch = -1.15F + sneakOffset;
                offArm.yaw = dir * (0.38F - 0.45F * arc);
            }
            case HAMMER_COMBO_2 -> {
                this.body.yaw += dir * (0.38F * arc * bell);
                mainArm.pitch = -1.25F + sneakOffset;
                mainArm.yaw = dir * (0.78F * arc);
                offArm.pitch = -1.15F + sneakOffset;
                offArm.yaw = dir * (0.38F + 0.45F * arc);
            }
            case HAMMER_COMBO_3, HAMMER_SKILL_SLAM -> {
                float slam = p < 0.36F ? -(p / 0.36F) : MathHelper.clamp((p - 0.36F) / 0.35F, 0.0F, 1.0F);
                mainArm.pitch = -1.85F + 1.55F * slam + sneakOffset;
                mainArm.yaw = -dir * 0.22F;
                offArm.pitch = -1.85F + 1.55F * slam + sneakOffset;
                offArm.yaw = dir * 0.28F;
            }
            // === 独立按键横兵招架与精准弹反震击 ===
            case WEAPON_PARRY_GUARD -> {
                float raise = MathHelper.clamp(elapsedSec / 0.12F, 0.0F, 1.0F);
                this.body.yaw += dir * 0.22F * raise;
                mainArm.pitch = MathHelper.lerp(raise, mainArm.pitch, -1.22F + sneakOffset);
                mainArm.yaw = MathHelper.lerp(raise, mainArm.yaw, -dir * 0.46F);
                mainArm.roll = MathHelper.lerp(raise, mainArm.roll, dir * 0.42F);

                offArm.pitch = MathHelper.lerp(raise, offArm.pitch, -1.10F + sneakOffset);
                offArm.yaw = MathHelper.lerp(raise, offArm.yaw, dir * 0.48F);
            }
            case WEAPON_PARRY_COUNTER -> {
                this.body.yaw += -dir * 0.30F * bell;
                mainArm.pitch = -1.35F - 0.25F * bell + sneakOffset;
                mainArm.yaw = dir * (0.62F * bell);
                mainArm.roll = -dir * 0.35F * bell;
                offArm.pitch = -0.90F * bell + sneakOffset;
            }
            case MEDITATING -> {
                float breath = MathHelper.sin(elapsedSec * 1.7F);
                float dropY = ps.hasVehicle ? 0.0F : 7.5F;
                this.head.originY += dropY;
                this.body.originY += dropY;
                this.rightArm.originY += dropY;
                this.leftArm.originY += dropY;
                this.rightLeg.originY += dropY;
                this.leftLeg.originY += dropY;

                this.body.pitch = 0.03F + breath * 0.025F;
                this.head.pitch = 0.10F + breath * 0.015F;
                this.rightLeg.pitch = -1.38F;
                this.rightLeg.yaw = 0.58F;
                this.rightLeg.roll = 0.18F;
                this.leftLeg.pitch = -1.38F;
                this.leftLeg.yaw = -0.58F;
                this.leftLeg.roll = -0.18F;

                this.rightArm.pitch = -0.92F - breath * 0.02F - notePulse * 0.08F;
                this.rightArm.yaw = -0.44F;
                this.rightArm.roll = 0.14F;
                this.leftArm.pitch = -0.92F - breath * 0.02F - notePulse * 0.08F;
                this.leftArm.yaw = 0.44F;
                this.leftArm.roll = -0.14F;
            }
            case NONE -> {
            }
        }
    }
}
