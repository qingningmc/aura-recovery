package com.qingning.aura_recovery.animation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.Direction;

import java.util.EnumSet;
import java.util.Set;

/**
 * 11 节父子层级多关节人形骨架（逐像素精确对齐原版 64×64 皮肤 UV，含内外层全向面过滤与无缝关节核）：
 * <ul>
 *   <li>内层与外层（外套/袖子/裤腿）在腰线、手肘、膝盖接缝处均不绘制错位横切面；</li>
 *   <li>拳头底面、鞋底板、胯底、肩顶全部独立映射原版 UV，彻底消除非原皮肤杂色像素线；</li>
 *   <li>胸腰腹部、手肘、膝盖均内置微缩同色关节核，任意前倾/拧腰/屈膝/屈肘均严丝合缝、绝无空洞。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class JointedBipedRig {

    public static final String ROOT_NAME = "aura_jointed_root";

    // 注意：Minecraft ModelPart 本地坐标系 +Y 向下，因此：
    // Direction.DOWN = minY（模型物理顶面：肩顶/胸顶/髋顶），Direction.UP = maxY（模型物理底面：拳心底/鞋底/胯底）！
    private static final Set<Direction> SIDES = EnumSet.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST);
    private static final Set<Direction> SIDES_AND_TOP = EnumSet.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.DOWN);
    private static final Set<Direction> MODEL_TOP = EnumSet.of(Direction.DOWN);
    private static final Set<Direction> MODEL_BOTTOM = EnumSet.of(Direction.UP);

    private final boolean slim;
    public final ModelPart root;
    public final ModelPart pelvis;
    public final ModelPart jacketLower;
    public final ModelPart chest;
    public final ModelPart jacketUpper;
    public final ModelPart head;
    public final ModelPart hat;

    public final ModelPart rightUpperArm;
    public final ModelPart rightUpperSleeve;
    public final ModelPart rightForearm;
    public final ModelPart rightLowerSleeve;
    public final ModelPart rightHandAnchor;

    public final ModelPart leftUpperArm;
    public final ModelPart leftUpperSleeve;
    public final ModelPart leftForearm;
    public final ModelPart leftLowerSleeve;
    public final ModelPart leftHandAnchor;

    public final ModelPart rightThigh;
    public final ModelPart rightUpperPants;
    public final ModelPart rightShin;
    public final ModelPart rightLowerPants;

    public final ModelPart leftThigh;
    public final ModelPart leftUpperPants;
    public final ModelPart leftShin;
    public final ModelPart leftLowerPants;

    public JointedBipedRig(ModelPart containerRoot, boolean slim) {
        this.slim = slim;
        this.root = containerRoot.getChild(ROOT_NAME);
        this.pelvis = this.root.getChild("pelvis");
        this.jacketLower = this.pelvis.getChild("jacket_lower");
        this.chest = this.pelvis.getChild("chest");
        this.jacketUpper = this.chest.getChild("jacket_upper");
        this.head = this.chest.getChild("head");
        this.hat = this.head.getChild("hat");

        this.rightUpperArm = this.chest.getChild("right_upper_arm");
        this.rightUpperSleeve = this.rightUpperArm.getChild("right_upper_sleeve");
        this.rightForearm = this.rightUpperArm.getChild("right_forearm");
        this.rightLowerSleeve = this.rightForearm.getChild("right_lower_sleeve");
        this.rightHandAnchor = this.rightForearm.getChild("right_hand_anchor");

        this.leftUpperArm = this.chest.getChild("left_upper_arm");
        this.leftUpperSleeve = this.leftUpperArm.getChild("left_upper_sleeve");
        this.leftForearm = this.leftUpperArm.getChild("left_forearm");
        this.leftLowerSleeve = this.leftForearm.getChild("left_lower_sleeve");
        this.leftHandAnchor = this.leftForearm.getChild("left_hand_anchor");

        this.rightThigh = this.pelvis.getChild("right_thigh");
        this.rightUpperPants = this.rightThigh.getChild("right_upper_pants");
        this.rightShin = this.rightThigh.getChild("right_shin");
        this.rightLowerPants = this.rightShin.getChild("right_lower_pants");

        this.leftThigh = this.pelvis.getChild("left_thigh");
        this.leftUpperPants = this.leftThigh.getChild("left_upper_pants");
        this.leftShin = this.leftThigh.getChild("left_shin");
        this.leftLowerPants = this.leftShin.getChild("left_lower_pants");
    }

    /**
     * 将 11 节多关节骨骼树追加到任意 {@link ModelPartData} 根节点。
     */
    public static void addRigToRoot(ModelPartData parentRoot, Dilation dilation, boolean slim) {
        Dilation hatDil = dilation.add(0.5F);
        float armW = slim ? 3.0F : 4.0F;
        float rightArmX = slim ? -2.0F : -3.0F;

        // 外层衣饰等距中心膨胀（围绕各肢体几何中心缩放，四面严格 +0.25px，大小臂粗细 100% 完全一致！）
        float armScaleX = (armW + 0.5F) / armW;
        float rightArmCenterX = rightArmX + armW * 0.5F;
        float leftArmCenterX = -1.0F + armW * 0.5F;
        ModelTransform bodyOuterTransform = ModelTransform.NONE.scaled(8.5F / 8.0F, 1.0F, 4.5F / 4.0F);
        ModelTransform rArmOuterTransform = ModelTransform.origin(rightArmCenterX, 0.0F, 0.0F).scaled(armScaleX, 1.0F, 4.5F / 4.0F);
        ModelTransform lArmOuterTransform = ModelTransform.origin(leftArmCenterX, 0.0F, 0.0F).scaled(armScaleX, 1.0F, 4.5F / 4.0F);
        ModelTransform legOuterTransform = ModelTransform.NONE.scaled(4.5F / 4.0F, 1.0F, 4.5F / 4.0F);

        ModelPartData jRoot = parentRoot.addChild(ROOT_NAME, ModelPartBuilder.create(), ModelTransform.NONE);

        // 1. 腰胯 Pelvis（下 5px：y=-5..0；四周用 v=27..32，底面精准用原版躯干底面，顶部封口不露空）
        ModelPartData pelvis = jRoot.addChild("pelvis",
                ModelPartBuilder.create()
                        .uv(16, 23).cuboid(-4.0F, -5.0F, -2.0F, 8.0F, 5.0F, 4.0F, SIDES)
                        .uv(16, 16).cuboid(-4.0F, -5.0F, -2.0F, 8.0F, 5.0F, 4.0F, MODEL_BOTTOM)
                        .uv(16, 16).cuboid(-4.0F, -5.0F, -2.0F, 8.0F, 5.0F, 4.0F, MODEL_TOP),
                ModelTransform.origin(0.0F, 12.0F, 0.0F));
        // 下半外套：仅画四周侧面 + 原版底面（腰线处无横切杂线！）
        pelvis.addChild("jacket_lower",
                ModelPartBuilder.create()
                        .uv(16, 39).cuboid(-4.0F, -5.0F, -2.0F, 8.0F, 5.0F, 4.0F, SIDES)
                        .uv(16, 32).cuboid(-4.0F, -5.0F, -2.0F, 8.0F, 5.0F, 4.0F, MODEL_BOTTOM),
                bodyOuterTransform);

        // 2. 胸廓 Chest（上 7px：y=-7..0；底部内嵌 2.5px 腰腹连接核深入腰胯，彻底消灭腹部/后背缝隙！）
        ModelPartData chest = pelvis.addChild("chest",
                ModelPartBuilder.create()
                        .uv(16, 16).cuboid(-4.0F, -7.0F, -2.0F, 8.0F, 7.0F, 4.0F, SIDES_AND_TOP)
                        .uv(16, 16).cuboid(-4.0F, -7.0F, -2.0F, 8.0F, 7.0F, 4.0F, MODEL_BOTTOM)
                        // 内嵌腰腹连接核心（仅微缩 -0.02F 贴合内层，前倾/后仰/拧腰均严丝合缝！）
                        .uv(16, 22).cuboid(-4.0F, -1.5F, -2.0F, 8.0F, 4.0F, 4.0F, new Dilation(-0.02F)),
                ModelTransform.origin(0.0F, -5.0F, 0.0F));
        // 上半外套：仅画四周侧面 + 顶部，并在腰际向下微延 1px 藏入下摆防弯腰露缝
        chest.addChild("jacket_upper",
                ModelPartBuilder.create()
                        .uv(16, 32).cuboid(-4.0F, -7.0F, -2.0F, 8.0F, 7.0F, 4.0F, SIDES_AND_TOP)
                        .uv(16, 38).cuboid(-4.0F, -0.5F, -2.0F, 8.0F, 1.5F, 4.0F, new Dilation(-0.04F)),
                bodyOuterTransform);

        // 3. 头部 Head + 帽子层
        ModelPartData head = chest.addChild("head",
                ModelPartBuilder.create().uv(0, 0).cuboid(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, dilation),
                ModelTransform.origin(0.0F, -7.0F, 0.0F));
        head.addChild("hat",
                ModelPartBuilder.create().uv(32, 0).cuboid(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, hatDil),
                ModelTransform.NONE);

        // 4. 右上臂 + 右前臂 + 右手挂点（外层袖子围绕手臂中心对称建盒，四面等距膨胀 +0.25px）
        ModelPartData rUpper = chest.addChild("right_upper_arm",
                ModelPartBuilder.create()
                        .uv(40, 16).cuboid(rightArmX, -2.0F, -2.0F, armW, 6.0F, 4.0F, SIDES_AND_TOP)
                        .uv(40, 16).cuboid(rightArmX, -2.0F, -2.0F, armW, 6.0F, 4.0F, MODEL_BOTTOM),
                ModelTransform.origin(-5.0F, slim ? -4.5F : -5.0F, 0.0F));
        rUpper.addChild("right_upper_sleeve",
                ModelPartBuilder.create().uv(40, 32).cuboid(-armW * 0.5F, -2.0F, -2.0F, armW, 6.0F, 4.0F, SIDES_AND_TOP),
                rArmOuterTransform);

        ModelPartData rFore = rUpper.addChild("right_forearm",
                buildLowerLimb(rightArmX, armW, 40, 16),
                ModelTransform.origin(0.0F, 4.0F, 0.0F));
        rFore.addChild("right_lower_sleeve",
                buildLowerOuterLimb(-armW * 0.5F, armW, 40, 32),
                rArmOuterTransform);
        rFore.addChild("right_hand_anchor", ModelPartBuilder.create(),
                ModelTransform.origin(slim ? -0.5F : -1.0F, 4.0F, 0.0F));

        // 5. 左上臂 + 左前臂 + 左手挂点
        ModelPartData lUpper = chest.addChild("left_upper_arm",
                ModelPartBuilder.create()
                        .uv(32, 48).cuboid(-1.0F, -2.0F, -2.0F, armW, 6.0F, 4.0F, SIDES_AND_TOP)
                        .uv(32, 48).cuboid(-1.0F, -2.0F, -2.0F, armW, 6.0F, 4.0F, MODEL_BOTTOM),
                ModelTransform.origin(5.0F, slim ? -4.5F : -5.0F, 0.0F));
        lUpper.addChild("left_upper_sleeve",
                ModelPartBuilder.create().uv(48, 48).cuboid(-armW * 0.5F, -2.0F, -2.0F, armW, 6.0F, 4.0F, SIDES_AND_TOP),
                lArmOuterTransform);

        ModelPartData lFore = lUpper.addChild("left_forearm",
                buildLowerLimb(-1.0F, armW, 32, 48),
                ModelTransform.origin(0.0F, 4.0F, 0.0F));
        lFore.addChild("left_lower_sleeve",
                buildLowerOuterLimb(-armW * 0.5F, armW, 48, 48),
                lArmOuterTransform);
        lFore.addChild("left_hand_anchor", ModelPartBuilder.create(),
                ModelTransform.origin(slim ? 0.5F : 1.0F, 4.0F, 0.0F));

        // 6. 右大腿 + 右小腿（髋关节处内嵌微缩封口核，高抬腿/潜行/盘腿绝不与胯部脱节）
        ModelPartData rThigh = pelvis.addChild("right_thigh",
                ModelPartBuilder.create()
                        .uv(0, 16).cuboid(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, SIDES_AND_TOP)
                        .uv(0, 16).cuboid(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, MODEL_BOTTOM)
                        .uv(0, 16).cuboid(-2.0F, -1.2F, -2.0F, 4.0F, 2.4F, 4.0F, new Dilation(-0.05F)),
                ModelTransform.origin(-1.9F, 0.0F, 0.0F));
        rThigh.addChild("right_upper_pants",
                ModelPartBuilder.create().uv(0, 32).cuboid(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, SIDES_AND_TOP),
                legOuterTransform);

        ModelPartData rShin = rThigh.addChild("right_shin",
                buildLowerLimb(-2.0F, 4.0F, 0, 16),
                ModelTransform.origin(0.0F, 6.0F, 0.0F));
        rShin.addChild("right_lower_pants",
                buildLowerOuterLimb(-2.0F, 4.0F, 0, 32),
                legOuterTransform);

        // 7. 左大腿 + 左小腿
        ModelPartData lThigh = pelvis.addChild("left_thigh",
                ModelPartBuilder.create()
                        .uv(16, 48).cuboid(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, SIDES_AND_TOP)
                        .uv(16, 48).cuboid(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, MODEL_BOTTOM)
                        .uv(16, 48).cuboid(-2.0F, -1.2F, -2.0F, 4.0F, 2.4F, 4.0F, new Dilation(-0.05F)),
                ModelTransform.origin(1.9F, 0.0F, 0.0F));
        lThigh.addChild("left_upper_pants",
                ModelPartBuilder.create().uv(0, 48).cuboid(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, SIDES_AND_TOP),
                legOuterTransform);

        ModelPartData lShin = lThigh.addChild("left_shin",
                buildLowerLimb(-2.0F, 4.0F, 16, 48),
                ModelTransform.origin(0.0F, 6.0F, 0.0F));
        lShin.addChild("left_lower_pants",
                buildLowerOuterLimb(-2.0F, 4.0F, 0, 48),
                legOuterTransform);
    }

    /**
     * 下段肢体内层（前臂 / 小腿，严格 6px 整数高度）：
     * 侧面取 {@code (baseU, baseV + 6)}，底面（拳心底 / 鞋底板）单独取原版 {@code (baseU, baseV)}，
     * 轴心内嵌微缩 {@code -0.12F} 同色关节核，弯折严丝合缝且无杂色线！
     */
    private static ModelPartBuilder buildLowerLimb(float x0, float width, int baseU, int baseV) {
        return ModelPartBuilder.create()
                .uv(baseU, baseV + 6).cuboid(x0, 0.0F, -2.0F, width, 6.0F, 4.0F, SIDES)
                .uv(baseU, baseV).cuboid(x0, 0.0F, -2.0F, width, 6.0F, 4.0F, MODEL_BOTTOM)
                .uv(baseU, baseV + 5).cuboid(x0, -1.6F, -2.0F, width, 3.2F, 4.0F, new Dilation(-0.12F));
    }

    /**
     * 下段肢体外层（下袖 / 下裤）：
     * 仅画四周侧面（{@code baseV + 6}）与精准原版底面（{@code baseV}），绝不在手肘/膝盖画出横切杂色像素线！
     */
    private static ModelPartBuilder buildLowerOuterLimb(float x0, float width, int baseU, int baseV) {
        return ModelPartBuilder.create()
                .uv(baseU, baseV + 6).cuboid(x0, 0.0F, -2.0F, width, 6.0F, 4.0F, SIDES)
                .uv(baseU, baseV).cuboid(x0, 0.0F, -2.0F, width, 6.0F, 4.0F, MODEL_BOTTOM);
    }

    public void applyPose(SkeletonPose pose) {
        this.root.resetTransform();
        applyBone(this.pelvis, pose.get(BoneId.PELVIS));
        applyBone(this.chest, pose.get(BoneId.CHEST));
        applyBone(this.head, pose.get(BoneId.HEAD));

        applyBone(this.rightUpperArm, pose.get(BoneId.RIGHT_UPPER_ARM));
        applyBone(this.rightForearm, pose.get(BoneId.RIGHT_FOREARM));
        applyBone(this.rightHandAnchor, pose.get(BoneId.RIGHT_HAND_ITEM));

        applyBone(this.leftUpperArm, pose.get(BoneId.LEFT_UPPER_ARM));
        applyBone(this.leftForearm, pose.get(BoneId.LEFT_FOREARM));
        applyBone(this.leftHandAnchor, pose.get(BoneId.LEFT_HAND_ITEM));

        applyBone(this.rightThigh, pose.get(BoneId.RIGHT_THIGH));
        applyBone(this.rightShin, pose.get(BoneId.RIGHT_SHIN));
        applyBone(this.leftThigh, pose.get(BoneId.LEFT_THIGH));
        applyBone(this.leftShin, pose.get(BoneId.LEFT_SHIN));
    }

    private static void applyBone(ModelPart part, SkeletonPose.BoneTransform bt) {
        part.resetTransform();
        part.pitch = bt.pitch;
        part.yaw = bt.yaw;
        part.roll = bt.roll;
        part.originX += bt.offsetX;
        part.originY += bt.offsetY;
        part.originZ += bt.offsetZ;
    }

    public void setOuterLayerVisibility(boolean hatVisible, boolean jacketVisible,
                                        boolean leftSleeve, boolean rightSleeve,
                                        boolean leftPants, boolean rightPants) {
        this.hat.visible = hatVisible;
        this.jacketLower.visible = jacketVisible;
        this.jacketUpper.visible = jacketVisible;
        this.leftUpperSleeve.visible = leftSleeve;
        this.leftLowerSleeve.visible = leftSleeve;
        this.rightUpperSleeve.visible = rightSleeve;
        this.rightLowerSleeve.visible = rightSleeve;
        this.leftUpperPants.visible = leftPants;
        this.leftLowerPants.visible = leftPants;
        this.rightUpperPants.visible = rightPants;
        this.rightLowerPants.visible = rightPants;
    }

    public void applyArmTransform(Arm arm, MatrixStack matrices) {
        this.root.applyTransform(matrices);
        this.pelvis.applyTransform(matrices);
        this.chest.applyTransform(matrices);
        if (arm == Arm.RIGHT) {
            this.rightUpperArm.applyTransform(matrices);
            this.rightForearm.applyTransform(matrices);
            this.rightHandAnchor.applyTransform(matrices);
        } else {
            this.leftUpperArm.applyTransform(matrices);
            this.leftForearm.applyTransform(matrices);
            this.leftHandAnchor.applyTransform(matrices);
        }
        matrices.translate(0.0F, -10.0F / 16.0F, 0.0F);
    }

    public boolean isSlim() {
        return this.slim;
    }
}
