package com.qingning.aura_recovery.animation;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 客户端多关节关键帧动作播放、帧事件触发与编辑器 3D 轨道相机控制器。
 */
@Environment(EnvType.CLIENT)
public final class EntityAnimationController {

    private static final class PlayingClip {
        final AnimationClip clip;
        final long startedAtMs;
        final float speed;
        int lastDispatchedFrame = -1;

        PlayingClip(AnimationClip clip, long startedAtMs, float speed) {
            this.clip = clip;
            this.startedAtMs = startedAtMs;
            this.speed = speed;
        }
    }

    private static final Map<Integer, PlayingClip> ACTIVE = new ConcurrentHashMap<>();
    private static final SkeletonPose SAMPLE_BUF = new SkeletonPose();

    // ---- 演武动作调整器实时预览姿态 ----
    private static volatile int editorPreviewEntityId = -1;
    private static volatile boolean editorPreviewUpperOnly = false;
    private static final SkeletonPose EDITOR_PREVIEW_POSE = new SkeletonPose();

    // ---- 演武动作调整器 3D 轨道相机（支持无级滚轮放大缩小 + 360° 旋转 + 右键自由平移） ----
    private static volatile boolean editorCameraActive = false;
    private static volatile float orbitYaw = 180.0F;
    private static volatile float orbitPitch = 10.0F;
    private static volatile float orbitDistance = 3.2F;
    private static volatile float orbitSideOffset = 0.65F;
    private static volatile float orbitPanX = 0.0F;
    private static volatile float orbitPanY = 0.0F;

    private EntityAnimationController() {
    }

    public static void setEditorPreview(int entityId, SkeletonPose pose, boolean upperBodyOnly) {
        synchronized (EDITOR_PREVIEW_POSE) {
            EDITOR_PREVIEW_POSE.copyFrom(pose);
        }
        editorPreviewUpperOnly = upperBodyOnly;
        editorPreviewEntityId = entityId;
    }

    public static void setEditorCamera(boolean active, float yaw, float pitch, float distance,
                                       float sideOffset, float panX, float panY) {
        editorCameraActive = active;
        orbitYaw = yaw;
        orbitPitch = MathHelper.clamp(pitch, -65.0F, 65.0F);
        orbitDistance = MathHelper.clamp(distance, 1.15F, 9.0F);
        orbitSideOffset = sideOffset;
        orbitPanX = MathHelper.clamp(panX, -6.0F, 6.0F);
        orbitPanY = MathHelper.clamp(panY, -3.0F, 4.0F);
    }

    public static boolean isEditorCameraActive() {
        return editorCameraActive;
    }

    public static float editorOrbitYaw() {
        return orbitYaw;
    }

    public static float editorOrbitPitch() {
        return orbitPitch;
    }

    public static float editorOrbitDistance() {
        return orbitDistance;
    }

    public static float editorOrbitSideOffset() {
        return orbitSideOffset;
    }

    public static float editorOrbitPanX() {
        return orbitPanX;
    }

    public static float editorOrbitPanY() {
        return orbitPanY;
    }

    public static void clearEditorPreview() {
        editorPreviewEntityId = -1;
        editorCameraActive = false;
    }

    public static boolean play(int entityId, String clipId, float speed) {
        AnimationClip clip = AnimationRegistry.get(clipId);
        if (clip == null) {
            return false;
        }
        ACTIVE.put(entityId, new PlayingClip(clip, Util.getMeasuringTimeMs(), Math.max(0.05F, speed)));
        return true;
    }

    public static void stop(int entityId) {
        ACTIVE.remove(entityId);
    }

    public static boolean blendInto(int entityId, SkeletonPose basePose) {
        if (editorPreviewEntityId == entityId) {
            synchronized (EDITOR_PREVIEW_POSE) {
                blendPoses(basePose, EDITOR_PREVIEW_POSE, 1.0F, editorPreviewUpperOnly);
            }
            return true;
        }
        PlayingClip playing = ACTIVE.get(entityId);
        if (playing == null) {
            return false;
        }
        AnimationClip clip = playing.clip;
        float elapsedTicks = ((Util.getMeasuringTimeMs() - playing.startedAtMs) / 50.0F) * playing.speed;
        float total = clip.totalTicks();

        if (!clip.loop && elapsedTicks >= total) {
            ACTIVE.remove(entityId);
            return false;
        }

        // 检测关键帧推进并触发客户端帧事件（音效 / 粒子）
        int frameIdx = clip.frameIndexAt(elapsedTicks);
        if (frameIdx >= 0 && frameIdx != playing.lastDispatchedFrame) {
            playing.lastDispatchedFrame = frameIdx;
            AnimationEventDispatcher.dispatchClientEvents(clip.keyframes.get(frameIdx).events);
        }

        float weight = 1.0F;
        if (clip.blendInTicks > 0.01F && elapsedTicks < clip.blendInTicks) {
            weight = Math.min(weight, MathHelper.clamp(elapsedTicks / clip.blendInTicks, 0.0F, 1.0F));
        }
        if (!clip.loop && clip.blendOutTicks > 0.01F && elapsedTicks > total - clip.blendOutTicks) {
            weight = Math.min(weight, MathHelper.clamp((total - elapsedTicks) / clip.blendOutTicks, 0.0F, 1.0F));
        }
        if (weight <= 0.005F) {
            return false;
        }

        clip.sample(elapsedTicks, SAMPLE_BUF);
        blendPoses(basePose, SAMPLE_BUF, weight, clip.upperBodyOnly);
        return true;
    }

    public static void blendPoses(SkeletonPose base, SkeletonPose overlay, float weight, boolean upperBodyOnly) {
        float w = MathHelper.clamp(weight, 0.0F, 1.0F);
        for (BoneId bone : BoneId.values()) {
            if (upperBodyOnly && isLowerBody(bone)) {
                continue;
            }
            SkeletonPose.BoneTransform b = base.get(bone);
            SkeletonPose.BoneTransform o = overlay.get(bone);
            b.lerpFrom(b, o, w);
        }
    }

    private static boolean isLowerBody(BoneId bone) {
        return bone == BoneId.PELVIS
                || bone == BoneId.RIGHT_THIGH
                || bone == BoneId.RIGHT_SHIN
                || bone == BoneId.LEFT_THIGH
                || bone == BoneId.LEFT_SHIN;
    }
}
