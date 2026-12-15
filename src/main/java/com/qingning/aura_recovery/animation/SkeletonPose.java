package com.qingning.aura_recovery.animation;

import net.minecraft.util.math.MathHelper;

/**
 * 一帧完整的 11 节多关节姿态（外加左右手持物独立变换与整体根偏移），
 * 全部角度以弧度存储（与 Minecraft {@code ModelPart} 坐标系一致）。
 */
public final class SkeletonPose {

    public static final class BoneTransform {
        public float pitch;
        public float yaw;
        public float roll;
        public float offsetX;
        public float offsetY;
        public float offsetZ;

        public void reset() {
            this.pitch = 0.0F;
            this.yaw = 0.0F;
            this.roll = 0.0F;
            this.offsetX = 0.0F;
            this.offsetY = 0.0F;
            this.offsetZ = 0.0F;
        }

        public void setAngles(float pitch, float yaw, float roll) {
            this.pitch = pitch;
            this.yaw = yaw;
            this.roll = roll;
        }

        public void addAngles(float pitch, float yaw, float roll) {
            this.pitch += pitch;
            this.yaw += yaw;
            this.roll += roll;
        }

        public void copyFrom(BoneTransform other) {
            this.pitch = other.pitch;
            this.yaw = other.yaw;
            this.roll = other.roll;
            this.offsetX = other.offsetX;
            this.offsetY = other.offsetY;
            this.offsetZ = other.offsetZ;
        }

        public void lerpFrom(BoneTransform a, BoneTransform b, float t) {
            this.pitch = MathHelper.lerp(t, a.pitch, b.pitch);
            this.yaw = MathHelper.lerp(t, a.yaw, b.yaw);
            this.roll = MathHelper.lerp(t, a.roll, b.roll);
            this.offsetX = MathHelper.lerp(t, a.offsetX, b.offsetX);
            this.offsetY = MathHelper.lerp(t, a.offsetY, b.offsetY);
            this.offsetZ = MathHelper.lerp(t, a.offsetZ, b.offsetZ);
        }
    }

    private final BoneTransform[] bones;

    public SkeletonPose() {
        BoneId[] all = BoneId.values();
        this.bones = new BoneTransform[all.length];
        for (int i = 0; i < all.length; i++) {
            this.bones[i] = new BoneTransform();
        }
    }

    public BoneTransform get(BoneId bone) {
        return this.bones[bone.ordinal()];
    }

    public void reset() {
        for (BoneTransform bt : this.bones) {
            bt.reset();
        }
    }

    public void copyFrom(SkeletonPose other) {
        for (int i = 0; i < this.bones.length; i++) {
            this.bones[i].copyFrom(other.bones[i]);
        }
    }

    public void lerpFrom(SkeletonPose a, SkeletonPose b, float t) {
        for (int i = 0; i < this.bones.length; i++) {
            this.bones[i].lerpFrom(a.bones[i], b.bones[i], t);
        }
    }
}
