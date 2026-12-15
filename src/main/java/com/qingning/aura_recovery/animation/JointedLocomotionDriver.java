package com.qingning.aura_recovery.animation;

import com.qingning.aura_recovery.artifact.ArtifactPoseType;
import com.qingning.aura_recovery.artifact.PlayerArtifactPoseManager;
import com.qingning.aura_recovery.artifact.SwordFlightManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.util.Arm;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;

/**
 * 11 节黄金多关节骨架的基础运动与仙侠姿态驱动器：
 * <ul>
 *   <li>自然待机呼吸 + 屈膝屈肘行走/奔跑 + 潜行微弓腰 + 骑乘/打坐盘腿；</li>
 *   <li>无缝接管原版挥手、举弓/盾、以及 {@link PlayerArtifactPoseManager} 的乐器演奏、折扇与四兵武学动作，
 *       充分利用胸腰分离、屈肘与手腕持物挂点！</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class JointedLocomotionDriver {

    private static final float DEG = (float) (Math.PI / 180.0);

    private JointedLocomotionDriver() {
    }

    /** 驱动任意人形实体（玩家、陆青崖剑傀等）的基础多关节运动姿态。 */
    public static void applyBaseLocomotion(BipedEntityRenderState state, SkeletonPose pose) {
        pose.reset();

        float age = state.age;
        float walkPos = state.limbSwingAnimationProgress;
        float walkAmp = MathHelper.clamp(state.limbSwingAmplitude, 0.0F, 1.0F);
        float breath = MathHelper.sin(age * 0.075F);

        var pelvis = pose.get(BoneId.PELVIS);
        var chest = pose.get(BoneId.CHEST);
        var head = pose.get(BoneId.HEAD);
        var rUpper = pose.get(BoneId.RIGHT_UPPER_ARM);
        var rFore = pose.get(BoneId.RIGHT_FOREARM);
        var lUpper = pose.get(BoneId.LEFT_UPPER_ARM);
        var lFore = pose.get(BoneId.LEFT_FOREARM);
        var rThigh = pose.get(BoneId.RIGHT_THIGH);
        var rShin = pose.get(BoneId.RIGHT_SHIN);
        var lThigh = pose.get(BoneId.LEFT_THIGH);
        var lShin = pose.get(BoneId.LEFT_SHIN);

        // 0. 御剑飞行专属侧身踏剑站姿：双足稳立剑身、取消空中跑步机摆动、前手剑诀后手负背
        if (state instanceof PlayerEntityRenderState ps && SwordFlightManager.isClientFlying(ps.id)) {
            applySwordFlightPose(ps, pose);
            return;
        }

        // 0.5 打坐盘膝结印姿态（平地与蒲团均自动盘膝入定、双手小腹结定印、胸腹呼吸起伏）
        if (state instanceof PlayerEntityRenderState ps) {
            PlayerArtifactPoseManager.ActivePose active = PlayerArtifactPoseManager.getClientPose(ps.id);
            if (active != null && active.pose() == ArtifactPoseType.MEDITATING) {
                applyMeditatingPose(ps, active, pose);
                return;
            }
        }

        // 1. 头部朝向
        head.yaw = state.relativeHeadYaw * DEG;
        head.pitch = state.pitch * DEG;

        // 2. 待机呼吸 + 双臂放松微屈肘（告别僵尸直棍手）
        chest.pitch = breath * 0.025F;
        rUpper.roll = 0.05F + breath * 0.02F;
        lUpper.roll = -0.05F - breath * 0.02F;
        rFore.pitch = -0.14F - breath * 0.02F;
        lFore.pitch = -0.14F - breath * 0.02F;

        // 3. 骑乘 / 蒲团打坐（优雅屈膝盘腿）
        if (state.hasVehicle) {
            pelvis.offsetY = 2.0F;
            rThigh.pitch = -1.28F;
            rThigh.yaw = 0.36F;
            rShin.pitch = 1.45F;
            lThigh.pitch = -1.28F;
            lThigh.yaw = -0.36F;
            lShin.pitch = 1.45F;
            rUpper.pitch = -0.45F;
            rFore.pitch = -0.55F;
            lUpper.pitch = -0.45F;
            lFore.pitch = -0.55F;
        } else {
            // 4. 自然屈膝屈肘行走与奔跑
            float stride = walkPos * 0.6662F;
            float sinS = MathHelper.sin(stride);
            float cosS = MathHelper.cos(stride);

            // 腿部前后摆 + 后蹬抬脚自然向后屈膝
            float rLegSwing = cosS * 1.15F * walkAmp;
            float lLegSwing = -cosS * 1.15F * walkAmp;
            rThigh.pitch = rLegSwing;
            lThigh.pitch = lLegSwing;

            // 抬脚期（sinS 对应向后提腿过渡）明显屈膝，落地期自然伸展
            float rKneeBend = Math.max(0.0F, MathHelper.sin(stride + 0.55F)) * 0.88F * walkAmp;
            float lKneeBend = Math.max(0.0F, MathHelper.sin(stride + (float) Math.PI + 0.55F)) * 0.88F * walkAmp;
            rShin.pitch = 0.06F * walkAmp + rKneeBend;
            lShin.pitch = 0.06F * walkAmp + lKneeBend;

            // 胯部步频微幅上下弹性起伏 + 胸廓反向拧腰与奔跑前倾
            pelvis.offsetY = -Math.abs(sinS) * 0.85F * walkAmp;
            chest.yaw = -cosS * 0.14F * walkAmp;
            chest.pitch += 0.14F * walkAmp;
            // 补偿头部偏航以维持视线稳定
            head.yaw -= chest.yaw * 0.65F;

            // 双臂反向摆动 + 前摆时自然向前屈肘
            float rArmSwing = -cosS * 0.85F * walkAmp;
            float lArmSwing = cosS * 0.85F * walkAmp;
            rUpper.pitch = rArmSwing;
            lUpper.pitch = lArmSwing;
            rFore.pitch = -0.14F - Math.max(0.0F, -rArmSwing) * 0.58F - 0.16F * walkAmp;
            lFore.pitch = -0.14F - Math.max(0.0F, -lArmSwing) * 0.58F - 0.16F * walkAmp;
        }

        // 5. 潜行姿态（精确补偿原版 PlayerEntityRenderer 的 2px 下沉，确保脚底稳踩地面不埋地！）
        if (state.isInSneakingPose) {
            rThigh.pitch = rThigh.pitch * 0.65F - 0.52F;
            rShin.pitch = Math.max(0.0F, rShin.pitch * 0.5F) + 0.72F;
            lThigh.pitch = lThigh.pitch * 0.65F - 0.52F;
            lShin.pitch = Math.max(0.0F, lShin.pitch * 0.5F) + 0.72F;

            // 根据屈膝后的实际腿部垂直高度自动对齐地面（原版潜行已将实体模型下压 2.0px）
            float rLegH = 6.0F * MathHelper.cos(rThigh.pitch) + 6.0F * MathHelper.cos(rThigh.pitch + rShin.pitch);
            float lLegH = 6.0F * MathHelper.cos(lThigh.pitch) + 6.0F * MathHelper.cos(lThigh.pitch + lShin.pitch);
            float lowestFootH = Math.max(rLegH, lLegH);
            pelvis.offsetY = (12.0F - lowestFootH) - 2.0F;

            pelvis.pitch += 0.10F;
            chest.pitch += 0.34F;
            head.pitch -= 0.16F;
            rUpper.pitch += 0.18F;
            rFore.pitch -= 0.25F;
            lUpper.pitch += 0.18F;
            lFore.pitch -= 0.25F;
        }

        // 6. 原版举盾 / 拉弓 / 持物举臂姿态适配
        applyArmPoseHints(state.rightArmPose, rUpper, rFore, true);
        applyArmPoseHints(state.leftArmPose, lUpper, lFore, false);

        // 7. 原版普通挥手（拧腰 + 上臂挥斩 + 前臂随动）
        if (state.handSwingProgress > 0.0F) {
            float p = state.handSwingProgress;
            boolean rightMain = state.mainArm == Arm.RIGHT;
            var mainUpper = rightMain ? rUpper : lUpper;
            var mainFore = rightMain ? rFore : lFore;
            float dir = rightMain ? 1.0F : -1.0F;

            float swingWave = MathHelper.sin(MathHelper.sqrt(p) * (float) (Math.PI * 2.0));
            float slashArc = MathHelper.sin(p * (float) Math.PI);
            chest.yaw += dir * swingWave * 0.28F;
            mainUpper.pitch = MathHelper.lerp(slashArc, mainUpper.pitch, -1.35F);
            mainUpper.yaw += dir * (-0.45F * swingWave);
            mainFore.pitch = MathHelper.lerp(slashArc, mainFore.pitch, -0.45F);
        }
    }

    /**
     * 御剑飞行侧身站姿：
     * 身体侧转约 71° 横立于飞剑之上（左脚在前靠剑尖、右脚在后靠剑柄），双腿稳踏剑面不再摆动，
     * 头部回正望向飞行正前方，左手胸前掐剑诀、右手轻负身后，随脚下飞剑同步呼吸浮沉。
     */
    private static void applySwordFlightPose(PlayerEntityRenderState state, SkeletonPose pose) {
        float bob = MathHelper.sin(state.age * 0.16F);

        var pelvis = pose.get(BoneId.PELVIS);
        var chest = pose.get(BoneId.CHEST);
        var head = pose.get(BoneId.HEAD);
        var rUpper = pose.get(BoneId.RIGHT_UPPER_ARM);
        var rFore = pose.get(BoneId.RIGHT_FOREARM);
        var lUpper = pose.get(BoneId.LEFT_UPPER_ARM);
        var lFore = pose.get(BoneId.LEFT_FOREARM);
        var rThigh = pose.get(BoneId.RIGHT_THIGH);
        var rShin = pose.get(BoneId.RIGHT_SHIN);
        var lThigh = pose.get(BoneId.LEFT_THIGH);
        var lShin = pose.get(BoneId.LEFT_SHIN);

        // 与 SwordFlightFeatureRenderer 中的 bob (0.045 格 = 0.72px) 严格同步，脚底紧贴剑身
        pelvis.offsetY = 0.35F + bob * 0.72F;
        // 身体侧转 ~71°：+X(左肩/左脚) 旋至 -Z(剑尖前方)，-X(右肩/右脚) 旋至 +Z(剑柄后方)
        pelvis.yaw = 1.24F;
        pelvis.roll = -0.04F;

        // 上身微微向飞行方向敞开约 8°，挺拔御风；按 Shift 下降时仅微微前倾不蹲腿
        chest.yaw = -0.14F;
        chest.pitch = (state.isInSneakingPose ? 0.14F : 0.04F) + bob * 0.02F;

        // 头部抵消腰胸侧转，始终目视飞行正前方
        head.yaw = state.relativeHeadYaw * DEG - (pelvis.yaw + chest.yaw);
        head.pitch = state.pitch * DEG - chest.pitch;
        head.roll = -pelvis.roll;

        // 双足前后自然分开、稳踏剑脊（彻底取消跑步机步态摆动）
        lThigh.setAngles(-0.05F, 0.08F, -0.22F);
        lShin.setAngles(0.10F, 0.0F, 0.14F);
        rThigh.setAngles(0.04F, -0.08F, 0.22F);
        rShin.setAngles(0.08F, 0.0F, -0.14F);

        // 左手（前手）胸前轻抬掐御剑诀，右手（后手）潇洒负于身后/侧后保持平衡
        lUpper.setAngles(-0.72F + bob * 0.025F, 0.22F, -0.24F);
        lFore.setAngles(-0.92F, -0.18F, 0.0F);
        rUpper.setAngles(0.36F - bob * 0.02F, -0.22F, 0.24F);
        rFore.setAngles(-0.42F, 0.18F, 0.0F);
    }

    /**
     * 真·盘膝结印打坐姿态：
     * 双腿莲花盘坐（平地时腰胯自然下沉贴地绝不悬空）、双手合拢置于小腹丹田结定印、胸腹随吐纳微微起伏，
     * 并在周天命中瞬间产生细腻的结印微震。
     */
    private static void applyMeditatingPose(PlayerEntityRenderState state,
                                            PlayerArtifactPoseManager.ActivePose active,
                                            SkeletonPose pose) {
        float breath = MathHelper.sin(state.age * 0.085F);
        long now = Util.getMeasuringTimeMs();
        float pulse = MathHelper.clamp(1.0F - (now - active.lastPulseMs()) / 380.0F, 0.0F, 1.0F);
        float mudraTremor = pulse * 0.09F * MathHelper.sin(pulse * MathHelper.PI * 2.0F);

        var pelvis = pose.get(BoneId.PELVIS);
        var chest = pose.get(BoneId.CHEST);
        var head = pose.get(BoneId.HEAD);
        var rUpper = pose.get(BoneId.RIGHT_UPPER_ARM);
        var rFore = pose.get(BoneId.RIGHT_FOREARM);
        var lUpper = pose.get(BoneId.LEFT_UPPER_ARM);
        var lFore = pose.get(BoneId.LEFT_FOREARM);
        var rThigh = pose.get(BoneId.RIGHT_THIGH);
        var rShin = pose.get(BoneId.RIGHT_SHIN);
        var lThigh = pose.get(BoneId.LEFT_THIGH);
        var lShin = pose.get(BoneId.LEFT_SHIN);

        // 平地盘坐时模型 y 轴下沉约 7.5px 贴地，避免悬空盘腿；坐蒲团时保持蒲团贴合高度
        pelvis.offsetY = state.hasVehicle ? 2.0F : 7.5F;
        pelvis.pitch = -0.04F;

        // 脊背挺直入定，随吐纳节奏轻柔起伏
        chest.pitch = 0.04F + breath * 0.035F - pulse * 0.03F;
        head.pitch = 0.10F + breath * 0.018F;
        head.yaw = MathHelper.clamp(state.relativeHeadYaw * DEG * 0.25F, -0.35F, 0.35F);

        // 双腿莲花盘膝：大腿外展平抬，小腿向内交叉回折
        rThigh.setAngles(-1.42F, 0.68F, 0.22F);
        rShin.setAngles(1.92F, -0.45F, -0.26F);
        lThigh.setAngles(-1.42F, -0.68F, -0.22F);
        lShin.setAngles(1.92F, 0.45F, 0.26F);

        // 双手自然垂肘、前臂内合于小腹丹田结定印
        rUpper.setAngles(-0.56F - breath * 0.022F + mudraTremor, -0.26F, 0.22F);
        rFore.setAngles(-0.98F - pulse * 0.07F, -0.46F, 0.14F);
        lUpper.setAngles(-0.56F - breath * 0.022F + mudraTremor, 0.26F, -0.22F);
        lFore.setAngles(-0.98F - pulse * 0.07F, 0.46F, -0.14F);
    }

    private static void applyArmPoseHints(BipedEntityModel.ArmPose armPose,
                                          SkeletonPose.BoneTransform upper,
                                          SkeletonPose.BoneTransform fore,
                                          boolean isRight) {
        if (armPose == null) {
            return;
        }
        float dir = isRight ? 1.0F : -1.0F;
        switch (armPose) {
            case BLOCK -> {
                upper.pitch = -0.82F;
                upper.yaw = -dir * 0.45F;
                fore.pitch = -0.65F;
            }
            case BOW_AND_ARROW -> {
                upper.pitch = -1.45F;
                upper.yaw = -dir * 0.15F;
                fore.pitch = isRight ? -0.35F : -0.18F;
            }
            case THROW_TRIDENT -> {
                upper.pitch = -2.45F;
                fore.pitch = -0.35F;
            }
            case ITEM -> {
                upper.pitch = upper.pitch * 0.5F - 0.25F;
                fore.pitch = Math.min(fore.pitch, -0.30F);
            }
            default -> {
            }
        }
    }

    /**
     * 叠加玩家专属仙侠姿态（抚琴、玉笛、折扇、飞剑/灵刀/灵枪/灵锤三连段与横兵弹反），
     * 充分利用胸廓拧腰、前臂屈肘与独立手持物挂点！
     */
    public static void applyPlayerArtifactPose(PlayerEntityRenderState ps, SkeletonPose pose) {
        PlayerArtifactPoseManager.ActivePose active = PlayerArtifactPoseManager.getClientPose(ps.id);
        if (active == null || active.pose() == ArtifactPoseType.NONE) {
            return;
        }

        long now = Util.getMeasuringTimeMs();
        float elapsedSec = Math.max(0.0F, (now - active.startMs()) / 1000.0F);
        float notePulse = MathHelper.clamp(1.0F - (now - active.lastPulseMs()) / 320.0F, 0.0F, 1.0F);

        // 优先查找同名的 JSON 关键帧动作（如 sword_combo_1 / weapon_parry_guard）：
        // 玩家在演武动作调整器中保存覆盖后可实时热生效！
        String clipId = active.pose().name().toLowerCase(java.util.Locale.ROOT);
        AnimationClip jsonClip = AnimationRegistry.get(clipId);
        if (jsonClip != null) {
            float ticks = elapsedSec * 20.0F;
            float total = jsonClip.totalTicks();
            float weight = 1.0F;
            if (jsonClip.blendInTicks > 0.01F && ticks < jsonClip.blendInTicks) {
                weight = MathHelper.clamp(ticks / jsonClip.blendInTicks, 0.0F, 1.0F);
            }
            if (!jsonClip.loop && jsonClip.blendOutTicks > 0.01F && ticks > total - jsonClip.blendOutTicks) {
                weight = Math.min(weight, MathHelper.clamp((total - ticks) / jsonClip.blendOutTicks, 0.0F, 1.0F));
            }
            if (weight > 0.005F) {
                SkeletonPose sampled = new SkeletonPose();
                jsonClip.sample(ticks, sampled);
                EntityAnimationController.blendPoses(pose, sampled, weight, jsonClip.upperBodyOnly);
            }
            return;
        }

        boolean rightMain = ps.mainArm == Arm.RIGHT;
        var chest = pose.get(BoneId.CHEST);
        var mainUpper = pose.get(rightMain ? BoneId.RIGHT_UPPER_ARM : BoneId.LEFT_UPPER_ARM);
        var mainFore = pose.get(rightMain ? BoneId.RIGHT_FOREARM : BoneId.LEFT_FOREARM);
        var mainHand = pose.get(rightMain ? BoneId.RIGHT_HAND_ITEM : BoneId.LEFT_HAND_ITEM);
        var offUpper = pose.get(rightMain ? BoneId.LEFT_UPPER_ARM : BoneId.RIGHT_UPPER_ARM);
        var offFore = pose.get(rightMain ? BoneId.LEFT_FOREARM : BoneId.RIGHT_FOREARM);
        float dir = rightMain ? 1.0F : -1.0F;

        float dur = Math.max(0.1F, active.pose().durationSeconds());
        float p = MathHelper.clamp(elapsedSec / dur, 0.0F, 1.0F);
        float bell = MathHelper.sin(p * (float) Math.PI);
        float arc = -MathHelper.cos(p * (float) Math.PI);

        switch (active.pose()) {
            case PLAYING_GUQIN -> {
                chest.pitch += 0.12F;
                pose.get(BoneId.LEFT_UPPER_ARM).setAngles(-0.52F, 0.22F + MathHelper.sin(elapsedSec * 2.8F) * 0.08F, -0.10F);
                pose.get(BoneId.LEFT_FOREARM).setAngles(-0.72F + MathHelper.sin(elapsedSec * 4.2F) * 0.06F, 0.0F, 0.0F);
                pose.get(BoneId.RIGHT_UPPER_ARM).setAngles(-0.50F, -0.22F, 0.10F);
                pose.get(BoneId.RIGHT_FOREARM).setAngles(-0.72F - notePulse * 0.22F, 0.0F, 0.0F);
            }
            case PLAYING_JADE_FLUTE -> {
                float breath = MathHelper.sin(elapsedSec * 4.8F) * 0.03F;
                pose.get(BoneId.LEFT_UPPER_ARM).setAngles(-0.82F + breath, 0.56F, -0.18F);
                pose.get(BoneId.LEFT_FOREARM).setAngles(-0.98F, 0.18F, 0.0F);
                pose.get(BoneId.RIGHT_UPPER_ARM).setAngles(-0.88F - breath, -0.18F, 0.26F);
                pose.get(BoneId.RIGHT_FOREARM).setAngles(-0.95F, -0.22F, 0.0F);
            }
            case WAVING_FAN -> {
                chest.yaw += dir * 0.16F * arc * bell;
                mainUpper.pitch = MathHelper.lerp(bell, mainUpper.pitch, -0.78F);
                mainUpper.yaw = dir * (0.48F * arc) * bell;
                mainFore.pitch = -0.68F * bell;
                mainHand.roll = dir * 0.45F * arc * bell;
            }
            case SWORD_COMBO_1 -> {
                chest.yaw += dir * (-0.34F * arc * bell);
                mainUpper.setAngles(-1.18F + 0.48F * arc, dir * (-0.48F * arc), dir * 0.25F * bell);
                mainFore.setAngles(-0.42F + 0.25F * arc, 0.0F, 0.0F);
                mainHand.pitch = 0.28F * bell;
                offUpper.setAngles(-0.45F * bell, -dir * 0.25F * bell, 0.0F);
                offFore.setAngles(-0.75F * bell, 0.0F, 0.0F);
            }
            case SWORD_COMBO_2 -> {
                chest.yaw += dir * (0.36F * arc * bell);
                mainUpper.setAngles(-0.85F - 0.52F * arc, dir * (0.52F * arc), -dir * 0.26F * bell);
                mainFore.setAngles(-0.48F, 0.0F, 0.0F);
                mainHand.roll = -dir * 0.35F * bell;
                offUpper.setAngles(-0.55F * bell, dir * 0.18F * bell, 0.0F);
                offFore.setAngles(-0.80F * bell, 0.0F, 0.0F);
            }
            case SWORD_COMBO_3, SWORD_SKILL_SLASH -> {
                chest.yaw += dir * (-0.48F * arc * bell);
                chest.pitch += 0.15F * bell;
                mainUpper.setAngles(-1.15F, dir * (-0.75F * arc), dir * 0.38F * bell);
                mainFore.setAngles(-0.32F, 0.0F, 0.0F);
                mainHand.pitch = 0.42F * bell;
                offUpper.setAngles(-0.68F * bell, dir * (-0.28F * arc), 0.0F);
                offFore.setAngles(-0.88F * bell, 0.0F, 0.0F);
            }
            case SABER_COMBO_1, SABER_SKILL_CLEAVE, HAMMER_COMBO_1 -> {
                chest.yaw += dir * (-0.45F * arc * bell);
                mainUpper.setAngles(-1.12F, dir * (-0.78F * arc), dir * 0.36F * bell);
                mainFore.setAngles(-0.45F, 0.0F, 0.0F);
                offUpper.setAngles(-0.72F * bell, dir * (0.28F - 0.42F * arc) * bell, 0.0F);
                offFore.setAngles(-0.78F * bell, 0.0F, 0.0F);
            }
            case SABER_COMBO_2, HAMMER_COMBO_2 -> {
                chest.yaw += dir * (0.42F * arc * bell);
                mainUpper.setAngles(-0.85F - 0.52F * arc, dir * (0.68F * arc), -dir * 0.32F * bell);
                mainFore.setAngles(-0.45F, 0.0F, 0.0F);
            }
            case SABER_COMBO_3, HAMMER_COMBO_3, HAMMER_SKILL_SLAM -> {
                float cleave = p < 0.32F ? -(p / 0.32F) : MathHelper.clamp((p - 0.32F) / 0.42F, 0.0F, 1.0F);
                chest.pitch += 0.24F * cleave;
                mainUpper.setAngles(-1.75F + 1.35F * cleave, -dir * 0.16F, 0.0F);
                mainFore.setAngles(-0.55F + 0.35F * cleave, 0.0F, 0.0F);
                offUpper.setAngles(-1.65F + 1.25F * cleave, dir * 0.24F, 0.0F);
                offFore.setAngles(-0.55F + 0.35F * cleave, 0.0F, 0.0F);
            }
            case SPEAR_COMBO_1, SPEAR_COMBO_2, SPEAR_COMBO_3, SPEAR_SKILL_CHARGE -> {
                float thrust = MathHelper.sin(p * (float) Math.PI);
                chest.yaw += dir * (-0.28F * thrust);
                chest.pitch += 0.18F * thrust;
                mainUpper.setAngles(-1.15F, -dir * 0.12F, 0.0F);
                mainFore.setAngles(-0.65F * (1.0F - thrust), 0.0F, 0.0F);
                offUpper.setAngles(-0.95F, dir * 0.35F, 0.0F);
                offFore.setAngles(-0.75F * (1.0F - 0.6F * thrust), 0.0F, 0.0F);
            }
            case WEAPON_PARRY_GUARD -> {
                chest.yaw += -dir * 0.24F;
                mainUpper.setAngles(-0.92F, -dir * 0.52F, dir * 0.32F);
                mainFore.setAngles(-0.88F, 0.0F, 0.0F);
                mainHand.roll = -dir * 0.75F;
                offUpper.setAngles(-0.78F, dir * 0.42F, 0.0F);
                offFore.setAngles(-0.82F, 0.0F, 0.0F);
            }
            case WEAPON_PARRY_COUNTER -> {
                chest.yaw += dir * (0.48F * bell);
                chest.pitch += 0.16F * bell;
                mainUpper.setAngles(-1.25F, dir * (0.65F * arc), -dir * 0.35F * bell);
                mainFore.setAngles(-0.30F, 0.0F, 0.0F);
                mainHand.pitch = 0.45F * bell;
                offUpper.setAngles(-0.62F * bell, -dir * 0.32F * bell, 0.0F);
                offFore.setAngles(-0.75F * bell, 0.0F, 0.0F);
            }
            default -> {
            }
        }
    }

    /**
     * 供第一人称手臂/兵器渲染器采样骨骼动画：
     * 优先检查 {@link EntityAnimationController} 中正在播放的剪辑，其次查找与当前武学姿态同名的 JSON 关键帧动画
     * （例如玩家在演武动作编辑器里保存覆盖的 {@code sword_combo_1} 等），返回混合权重（0 表示无 JSON 覆盖）。
     */
    public static float sampleFirstPersonJsonClip(int entityId, ArtifactPoseType pose, float elapsedSec, SkeletonPose outPose) {
        outPose.reset();
        if (EntityAnimationController.blendInto(entityId, outPose)) {
            return 1.0F;
        }
        if (pose == null || pose == ArtifactPoseType.NONE) {
            return 0.0F;
        }
        String clipId = pose.name().toLowerCase(java.util.Locale.ROOT);
        AnimationClip jsonClip = AnimationRegistry.get(clipId);
        if (jsonClip == null) {
            return 0.0F;
        }
        float ticks = elapsedSec * 20.0F;
        float total = jsonClip.totalTicks();
        float weight = 1.0F;
        if (jsonClip.blendInTicks > 0.01F && ticks < jsonClip.blendInTicks) {
            weight = MathHelper.clamp(ticks / jsonClip.blendInTicks, 0.0F, 1.0F);
        }
        if (!jsonClip.loop && jsonClip.blendOutTicks > 0.01F && ticks > total - jsonClip.blendOutTicks) {
            weight = Math.min(weight, MathHelper.clamp((total - ticks) / jsonClip.blendOutTicks, 0.0F, 1.0F));
        }
        if (weight <= 0.005F) {
            return 0.0F;
        }
        jsonClip.sample(ticks, outPose);
        return weight;
    }
}
