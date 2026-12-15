package com.qingning.aura_recovery.mixin.client;

import com.qingning.aura_recovery.animation.BoneId;
import com.qingning.aura_recovery.animation.JointedLocomotionDriver;
import com.qingning.aura_recovery.animation.SkeletonPose;
import com.qingning.aura_recovery.artifact.ArtifactPoseType;
import com.qingning.aura_recovery.artifact.PlayerArtifactPoseManager;
import com.qingning.aura_recovery.item.custom.FlyingSwordItem;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderManager;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerModelPart;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 第一人称灵石吸收与四类锻造灵兵「手臂 + 骨骼动作系统」联动渲染：
 * <ul>
 *   <li>支持外部自定义动作系统通过 {@link PlayerArtifactPoseManager#setExternalFirstPersonHook} 无缝接管；</li>
 *   <li>直接接入 11 节骨骼动画系统（含演武动作编辑器热重载的 JSON 关键帧），在第一人称下同步渲染真实玩家手臂（含皮肤与外层袖子）握持兵器挥斩、突刺、横架招架与双手砸地，彻底告别“只有物品在眼前飘”的抽象感！</li>
 * </ul>
 */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {

    @Shadow
    @Final
    private MinecraftClient client;

    @Shadow
    @Final
    private EntityRenderManager entityRenderDispatcher;

    @Shadow
    public abstract void renderItem(
            LivingEntity entity,
            ItemStack stack,
            ItemDisplayContext renderMode,
            MatrixStack matrices,
            OrderedRenderCommandQueue orderedRenderCommandQueue,
            int light
    );

    @Unique
    private final SkeletonPose auraRecovery$fpSkeletonBuf = new SkeletonPose();

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
    private void auraRecovery$renderCustomFirstPerson(
            AbstractClientPlayerEntity player,
            float tickProgress,
            float pitch,
            Hand hand,
            float swingProgress,
            ItemStack item,
            float equipProgress,
            MatrixStack matrices,
            OrderedRenderCommandQueue orderedRenderCommandQueue,
            int light,
            CallbackInfo ci
    ) {
        // 0. 雅室插花独立特写镜头或打坐正面内观镜头开启时，隐藏第一人称双手与手持物
        if (com.qingning.aura_recovery.vase.client.VaseCameraController.isActive()
                || com.qingning.aura_recovery.cultivation.client.MeditationCameraController.isActive()) {
            ci.cancel();
            return;
        }

        // 1. 灵石吸收悬浮内敛动画
        if (player.isUsingItem()
                && player.getItemUseTimeLeft() > 0
                && player.getActiveHand() == hand
                && item.getItem() instanceof SpiritStoneItem) {
            int maxUse = item.getMaxUseTime(player);
            if (maxUse > 0) {
                auraRecovery$renderSpiritStoneFloat(player, tickProgress, hand, item, maxUse, matrices, orderedRenderCommandQueue, light);
                ci.cancel();
                return;
            }
        }

        // 2. 四类锻造灵兵：第一人称手臂 + 骨骼动作系统全流程接管（含待机握持、连招、战技与横兵招架）
        if (hand == Hand.MAIN_HAND && item.getItem() instanceof FlyingSwordItem) {
            PlayerArtifactPoseManager.ActivePose active = PlayerArtifactPoseManager.getClientPose(player.getId());
            ArtifactPoseType pose = (active != null && active.pose().isWeaponAction())
                    ? active.pose()
                    : ArtifactPoseType.NONE;
            float elapsedSec = active != null
                    ? Math.max(0.0F, (Util.getMeasuringTimeMs() - active.startMs()) / 1000.0F)
                    : 0.0F;
            float dur = pose != ArtifactPoseType.NONE ? Math.max(0.1F, pose.durationSeconds()) : 1.0F;
            float progress = pose != ArtifactPoseType.NONE ? MathHelper.clamp(elapsedSec / dur, 0.0F, 1.0F) : 0.0F;

            if (pose != ArtifactPoseType.NONE) {
                com.qingning.aura_recovery.artifact.client.ArtifactFirstPersonHookRegistry.ExternalFirstPersonHook extHook =
                        com.qingning.aura_recovery.artifact.client.ArtifactFirstPersonHookRegistry.getExternalFirstPersonHook();
                if (extHook != null) {
                    matrices.push();
                    boolean handled = extHook.applyCustomFirstPerson(player, hand, item, pose, progress, matrices);
                    if (handled) {
                        ItemDisplayContext ctx = player.getMainArm() == Arm.RIGHT
                                ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                                : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
                        this.renderItem(player, item, ctx, matrices, orderedRenderCommandQueue, light);
                        matrices.pop();
                        ci.cancel();
                        return;
                    }
                    matrices.pop();
                }
            }

            auraRecovery$renderWeaponWithArm(player, item, pose, elapsedSec, progress, equipProgress, tickProgress,
                    matrices, orderedRenderCommandQueue, light);
            ci.cancel();
        }
    }

    @Unique
    private void auraRecovery$renderWeaponWithArm(
            AbstractClientPlayerEntity player,
            ItemStack item,
            ArtifactPoseType pose,
            float elapsedSec,
            float p,
            float equipProgress,
            float tickProgress,
            MatrixStack matrices,
            OrderedRenderCommandQueue queue,
            int light
    ) {
        Arm mainArm = player.getMainArm();
        boolean rightArm = mainArm == Arm.RIGHT;
        float side = rightArm ? 1.0F : -1.0F;
        ItemDisplayContext displayCtx = rightArm
                ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;

        // 优先采样 11 骨骼 JSON 动作（含演武编辑器实时热保存），无缝联动第一人称手部与腕部！
        float jsonWeight = JointedLocomotionDriver.sampleFirstPersonJsonClip(
                player.getId(), pose, elapsedSec, this.auraRecovery$fpSkeletonBuf);

        // 基础持兵待机坐标 + 自然呼吸感（切武器时保留装备升起过渡）
        float breath = MathHelper.sin((player.age + tickProgress) * 0.075F);
        float tx = side * 0.56F;
        float ty = -0.52F - equipProgress * 0.55F + breath * 0.012F;
        float tz = -0.72F;
        float rx = breath * 1.4F;
        float ry = 0.0F;
        float rz = 0.0F;
        float wristRx = 0.0F;
        float wristRy = 0.0F;
        float wristRz = 0.0F;
        boolean showOffhandSupport = false;
        float offhandBlend = 0.0F;

        if (pose != ArtifactPoseType.NONE) {
            // 「前慢蓄势 -> 中快爆发 -> 后稳回位」三段律动曲线
            float snap = p < 0.42F
                    ? 1.0F - (float) Math.pow(1.0F - p / 0.42F, 3.0)
                    : 1.0F;
            float settle = p < 0.42F ? 0.0F : (p - 0.42F) / 0.58F;
            float returnEnv = 1.0F - settle * settle;
            float slashArc = MathHelper.lerp(snap, -1.0F, 1.0F) * returnEnv;
            float bell = MathHelper.sin(p * (float) Math.PI);
            // 出招时将动作中轴平滑拉向屏幕正中，避免挥砍/突刺/下砸偏移到最右侧
            tx -= side * 0.34F * bell;

            switch (pose) {
                case SWORD_COMBO_1 -> {
                    tx += side * (-0.42F * slashArc);
                    ty += -0.14F * slashArc + 0.08F * bell;
                    tz += -0.22F * bell;
                    rx += -58.0F * bell;
                    ry += side * (52.0F * slashArc);
                    rz += side * (-48.0F * slashArc - 28.0F * bell);
                    wristRx = -16.0F * bell;
                }
                case SWORD_COMBO_2 -> {
                    tx += side * (0.44F * slashArc);
                    ty += 0.18F * slashArc + 0.06F * bell;
                    tz += -0.24F * bell;
                    rx += -52.0F * bell;
                    ry += side * (-56.0F * slashArc);
                    rz += side * (54.0F * slashArc + 32.0F * bell);
                    wristRz = side * 18.0F * bell;
                }
                case SWORD_COMBO_3, SWORD_SKILL_SLASH -> {
                    tx += side * (-0.58F * slashArc - 0.08F * bell);
                    ty += 0.06F * bell;
                    tz += -0.32F * bell;
                    rx += -76.0F * bell;
                    ry += side * (74.0F * slashArc);
                    rz += side * (-78.0F * bell);
                    wristRx = -24.0F * bell;
                }
                case SABER_COMBO_1, SABER_SKILL_CLEAVE -> {
                    tx += side * (-0.58F * slashArc - 0.06F * bell);
                    ty += -0.06F * slashArc;
                    tz += -0.28F * bell;
                    rx += -72.0F * bell;
                    ry += side * (68.0F * slashArc);
                    rz += side * (-82.0F * bell);
                }
                case SABER_COMBO_2 -> {
                    tx += side * (0.50F * slashArc - 0.06F * bell);
                    ty += 0.24F * slashArc;
                    tz += -0.26F * bell;
                    rx += -62.0F * bell;
                    ry += side * (-62.0F * slashArc);
                    rz += side * (66.0F * bell);
                }
                case SABER_COMBO_3 -> {
                    float windup = p < 0.30F ? (p / 0.30F) : 1.0F;
                    float cleave = p < 0.30F ? 0.0F : MathHelper.clamp((p - 0.30F) / 0.30F, 0.0F, 1.0F);
                    float rec = p < 0.65F ? 1.0F : 1.0F - (p - 0.65F) / 0.35F;
                    tx += side * (-0.18F * rec);
                    ty += (0.34F * windup - 0.66F * cleave) * rec;
                    tz += (-0.28F * cleave) * rec;
                    rx += (38.0F * windup - 120.0F * cleave) * rec;
                    rz += side * (-16.0F * rec);
                    showOffhandSupport = true;
                    offhandBlend = rec;
                }
                case SPEAR_COMBO_1 -> {
                    float pull = p < 0.22F ? (p / 0.22F) : 1.0F;
                    float thrust = p < 0.22F ? 0.0F : MathHelper.sin(MathHelper.clamp((p - 0.22F) / 0.78F, 0.0F, 1.0F) * (float) Math.PI);
                    tx += side * (-0.12F * thrust);
                    ty += -0.05F * thrust;
                    tz += 0.14F * pull * (1.0F - thrust) - 0.58F * thrust;
                    rx += -68.0F * thrust - 18.0F * pull * (1.0F - thrust);
                    ry += side * 8.0F * thrust;
                }
                case SPEAR_COMBO_2 -> {
                    tx += side * (-0.60F * slashArc - 0.06F * bell);
                    ty += 0.04F * bell;
                    tz += -0.30F * bell;
                    rx += -74.0F * bell;
                    ry += side * (72.0F * slashArc);
                    rz += side * (-76.0F * bell);
                }
                case SPEAR_COMBO_3, SPEAR_SKILL_CHARGE -> {
                    float surge = pose == ArtifactPoseType.SPEAR_SKILL_CHARGE
                            ? MathHelper.clamp(p / 0.20F, 0.0F, 1.0F) * (1.0F - MathHelper.clamp((p - 0.78F) / 0.22F, 0.0F, 1.0F))
                            : bell;
                    tx += side * (-0.14F * surge);
                    ty += 0.06F * surge;
                    tz += -0.60F * surge;
                    rx += -78.0F * surge;
                    rz += side * (-12.0F * surge + MathHelper.sin(elapsedSec * 28.0F) * 4.0F * surge);
                    showOffhandSupport = true;
                    offhandBlend = surge;
                }
                case HAMMER_COMBO_1 -> {
                    tx += side * (-0.54F * slashArc);
                    ty += -0.10F * bell;
                    tz += -0.26F * bell;
                    rx += -64.0F * bell;
                    ry += side * (62.0F * slashArc);
                    rz += side * (-70.0F * bell);
                }
                case HAMMER_COMBO_2 -> {
                    tx += side * (0.52F * slashArc);
                    ty += -0.06F * bell;
                    tz += -0.26F * bell;
                    rx += -60.0F * bell;
                    ry += side * (-60.0F * slashArc);
                    rz += side * (68.0F * bell);
                }
                case HAMMER_COMBO_3, HAMMER_SKILL_SLAM -> {
                    float lift = p < 0.36F ? (p / 0.36F) : 1.0F;
                    float slam = p < 0.36F ? 0.0F : MathHelper.clamp((p - 0.36F) / 0.24F, 0.0F, 1.0F);
                    float rec = p < 0.68F ? 1.0F : 1.0F - (p - 0.68F) / 0.32F;
                    tx += side * (-0.22F * rec);
                    ty += (0.44F * lift - 0.80F * slam) * rec;
                    tz += (0.12F * lift - 0.38F * slam) * rec;
                    rx += (46.0F * lift - 132.0F * slam) * rec;
                    rz += side * (-18.0F * rec);
                    showOffhandSupport = true;
                    offhandBlend = rec;
                }
                case WEAPON_PARRY_GUARD -> {
                    float raise = MathHelper.clamp(elapsedSec / 0.11F, 0.0F, 1.0F);
                    float ease = 1.0F - (1.0F - raise) * (1.0F - raise);
                    float guardBreath = MathHelper.sin(elapsedSec * 6.0F) * 0.01F;
                    tx = MathHelper.lerp(ease, side * 0.56F, side * 0.06F);
                    ty = MathHelper.lerp(ease, ty, -0.30F + guardBreath);
                    tz = MathHelper.lerp(ease, tz, -0.62F);
                    rx = -22.0F * ease;
                    ry = side * 32.0F * ease;
                    rz = side * 66.0F * ease;
                    showOffhandSupport = true;
                    offhandBlend = ease;
                }
                case WEAPON_PARRY_COUNTER -> {
                    float burst = MathHelper.sin(p * (float) Math.PI);
                    tx = MathHelper.lerp(burst, side * 0.08F, side * 0.34F);
                    ty = -0.28F + 0.14F * burst;
                    tz = -0.62F - 0.28F * burst;
                    rx = -48.0F * burst;
                    ry = side * (-42.0F * burst);
                    rz = side * (66.0F * (1.0F - p) - 36.0F * burst);
                    showOffhandSupport = true;
                    offhandBlend = 1.0F - p * 0.6F;
                }
                default -> {
                }
            }
        }

        // 若存在 11 骨骼 JSON 关键帧动画，则把上臂 / 前臂 / 手腕骨骼角度叠加入第一人称矩阵，实现所见即所得！
        if (jsonWeight > 0.01F) {
            var upper = this.auraRecovery$fpSkeletonBuf.get(rightArm ? BoneId.RIGHT_UPPER_ARM : BoneId.LEFT_UPPER_ARM);
            var fore = this.auraRecovery$fpSkeletonBuf.get(rightArm ? BoneId.RIGHT_FOREARM : BoneId.LEFT_FOREARM);
            var handItem = this.auraRecovery$fpSkeletonBuf.get(rightArm ? BoneId.RIGHT_HAND_ITEM : BoneId.LEFT_HAND_ITEM);
            float radToDeg = (float) (180.0 / Math.PI);
            // 当没有内置武学姿态（例如用 /aura_anim play 预览）时，完全由骨骼驱动；否则柔和叠加手腕与前臂细节
            float drive = pose == ArtifactPoseType.NONE ? jsonWeight : jsonWeight * 0.35F;
            rx += (upper.pitch + fore.pitch * 0.7F) * radToDeg * 0.35F * drive;
            ry += (upper.yaw + fore.yaw) * radToDeg * 0.55F * drive;
            rz += (upper.roll + fore.roll) * radToDeg * 0.55F * drive;
            wristRx += handItem.pitch * radToDeg * jsonWeight * 0.8F;
            wristRy += handItem.yaw * radToDeg * jsonWeight * 0.8F;
            wristRz += handItem.roll * radToDeg * jsonWeight * 0.8F;
        }

        matrices.push();
        matrices.translate(tx, ty, tz);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ry));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rx));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rz));

        // 1. 渲染真实玩家主手手臂（紧握在兵器握柄位置，带玩家皮肤与外层袖子！）
        if (!player.isInvisible()) {
            auraRecovery$renderGrippingArm(player, mainArm, matrices, queue, light);
            // 2. 双手重击 / 横兵架招时，若副手空着，渲染副手护柄辅助手臂
            if (showOffhandSupport && offhandBlend > 0.05F && player.getOffHandStack().isEmpty()) {
                matrices.push();
                matrices.translate(side * -0.26F * offhandBlend, -0.14F * offhandBlend, 0.10F * offhandBlend);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 22.0F * offhandBlend));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -18.0F * offhandBlend));
                auraRecovery$renderGrippingArm(player, mainArm.getOpposite(), matrices, queue, light);
                matrices.pop();
            }
        }

        // 3. 在手腕末端叠加腕部骨骼旋转并渲染兵器本体
        matrices.push();
        if (wristRy != 0.0F) {
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(wristRy));
        }
        if (wristRx != 0.0F) {
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(wristRx));
        }
        if (wristRz != 0.0F) {
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(wristRz));
        }
        this.renderItem(player, item, displayCtx, matrices, queue, light);
        matrices.pop();

        matrices.pop();
    }

    /**
     * 在当前兵器握柄的局部矩阵下渲染真实玩家手臂，使其自然伸向握柄并跟随所有骨骼挥斩动作！
     */
    @Unique
    private void auraRecovery$renderGrippingArm(
            AbstractClientPlayerEntity player,
            Arm arm,
            MatrixStack matrices,
            OrderedRenderCommandQueue queue,
            int light
    ) {
        if (this.client == null || this.client.player == null) {
            return;
        }
        PlayerEntityRenderer<AbstractClientPlayerEntity> renderer = this.entityRenderDispatcher.getPlayerRenderer(player);
        Identifier skin = player.getSkin().body().texturePath();
        float side = arm == Arm.RIGHT ? 1.0F : -1.0F;

        matrices.push();
        // 将手臂从肩部向前下方对齐至兵器握柄中心
        matrices.translate(side * 0.08F, -0.34F, 0.24F);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-74.0F));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * -12.0F));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 10.0F));
        matrices.scale(0.86F, 0.86F, 0.86F);

        if (arm == Arm.RIGHT) {
            renderer.renderRightArm(matrices, queue, light, skin, player.isModelPartVisible(PlayerModelPart.RIGHT_SLEEVE));
        } else {
            renderer.renderLeftArm(matrices, queue, light, skin, player.isModelPartVisible(PlayerModelPart.LEFT_SLEEVE));
        }
        matrices.pop();
    }

    @Unique
    private void auraRecovery$renderSpiritStoneFloat(
            AbstractClientPlayerEntity player,
            float tickProgress,
            Hand hand,
            ItemStack item,
            int maxUse,
            MatrixStack matrices,
            OrderedRenderCommandQueue orderedRenderCommandQueue,
            int light
    ) {
        float elapsed = maxUse - (player.getItemUseTimeLeft() - tickProgress + 1.0F);
        float progress = MathHelper.clamp(elapsed / (float) maxUse, 0.0F, 1.0F);

        boolean mainHand = hand == Hand.MAIN_HAND;
        Arm arm = mainHand ? player.getMainArm() : player.getMainArm().getOpposite();
        float side = arm == Arm.RIGHT ? 1.0F : -1.0F;

        float floatT = MathHelper.clamp(progress / 0.30F, 0.0F, 1.0F);
        float easedFloat = 1.0F - (1.0F - floatT) * (1.0F - floatT) * (1.0F - floatT);

        float absorbT = MathHelper.clamp((progress - 0.82F) / 0.18F, 0.0F, 1.0F);
        float easedAbsorb = absorbT * absorbT;

        float startX = side * 0.44F;
        float startY = -0.36F;
        float startZ = -0.78F;

        float bob = MathHelper.sin(elapsed * 0.35F) * 0.018F * (1.0F - easedAbsorb);
        float x = MathHelper.lerp(easedFloat, startX, 0.0F);
        float y = MathHelper.lerp(easedFloat, startY, -0.05F) + bob - easedAbsorb * 0.22F;
        float z = MathHelper.lerp(easedFloat, startZ, -0.82F) + easedAbsorb * 0.52F;

        float spinY = elapsed * 10.0F + elapsed * elapsed * 0.65F;
        float tiltX = MathHelper.sin(elapsed * 0.28F) * 14.0F;
        float tiltZ = MathHelper.cos(elapsed * 0.22F) * 10.0F;

        float shrinkT = MathHelper.clamp((progress - 0.20F) / 0.80F, 0.0F, 1.0F);
        float scale = 0.42F * (1.0F - shrinkT * 0.72F) * (1.0F - easedAbsorb);

        matrices.push();
        if (scale > 0.005F) {
            matrices.translate(x, y, z);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spinY));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(tiltX));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(tiltZ));
            matrices.scale(scale, scale, scale);
            this.renderItem(player, item, ItemDisplayContext.FIXED, matrices, orderedRenderCommandQueue, light);
        }
        matrices.pop();
    }
}
