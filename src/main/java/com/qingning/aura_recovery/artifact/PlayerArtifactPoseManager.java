package com.qingning.aura_recovery.artifact;

import com.qingning.aura_recovery.network.ArtifactPoseSyncPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 演奏、折扇与四兵连段/招架动作状态同步管理器（同时作为后续独立骨骼/关键帧动作系统的标准钩子接口）：
 * <ul>
 *   <li>服务端在玩家出招、招架、抚琴、吹笛或挥扇时调用 {@link #broadcastPose} 同步至周围可见玩家；</li>
 *   <li>客户端缓存每位玩家实体当前的 {@link ActivePose}（含动作剪辑 ID、起始时间戳、脉冲时间）；</li>
 *   <li>若日后接入专属自定义动作模组/系统，只需调用 {@link #setExternalAnimatorHook}（第三人称全身骨骼）
 *       或 {@link #setExternalFirstPersonHook}（第一人称手臂持器）注册接管器，即可无缝屏蔽默认程序化轨迹并移交控制权！</li>
 * </ul>
 */
public final class PlayerArtifactPoseManager {

    @FunctionalInterface
    public interface ExternalAnimatorHook {
        /**
         * @return 返回 {@code true} 表示外部自定义动作系统已接管该玩家的第三人称骨骼动画，内置默认手臂姿态将自动让出。
         */
        boolean applyCustomPose(int entityId, ArtifactPoseType pose, float elapsedSeconds, float notePulse);
    }

    @FunctionalInterface
    public interface ExternalFirstPersonHook {
        /**
         * @return 返回 {@code true} 表示外部自定义动作系统已接管第一人称武器/法宝动作矩阵。
         */
        boolean applyCustomFirstPerson(PlayerEntity player, Hand hand, ItemStack stack,
                                       ArtifactPoseType pose, float progress, MatrixStack matrices);
    }

    public record ActivePose(
            ArtifactPoseType pose,
            long startMs,
            long expiresAtMs,
            long lastPulseMs
    ) {
    }

    private static final Map<Integer, ActivePose> CLIENT_POSES = new ConcurrentHashMap<>();
    private static volatile @Nullable ExternalAnimatorHook externalHook = null;
    private static volatile @Nullable ExternalFirstPersonHook externalFirstPersonHook = null;

    private PlayerArtifactPoseManager() {
    }

    /** 供日后自定义动作系统注册第三人称全身骨骼接管钩子。 */
    public static void setExternalAnimatorHook(@Nullable ExternalAnimatorHook hook) {
        externalHook = hook;
    }

    public static @Nullable ExternalAnimatorHook getExternalAnimatorHook() {
        return externalHook;
    }

    /** 供日后自定义动作系统注册第一人称持器接管钩子。 */
    public static void setExternalFirstPersonHook(@Nullable ExternalFirstPersonHook hook) {
        externalFirstPersonHook = hook;
    }

    public static @Nullable ExternalFirstPersonHook getExternalFirstPersonHook() {
        return externalFirstPersonHook;
    }

    /** 服务端广播玩家当前的持器/连招/招架/演奏姿态。 */
    public static void broadcastPose(ServerWorld world, ServerPlayerEntity performer,
                                     ArtifactPoseType pose, int durationTicks) {
        ArtifactPoseSyncPayload payload = new ArtifactPoseSyncPayload(
                performer.getId(), pose.ordinal(), Math.max(0, durationTicks));
        double maxDistSq = 48.0 * 48.0;
        for (ServerPlayerEntity viewer : world.getPlayers()) {
            if (viewer == performer || viewer.squaredDistanceTo(performer) <= maxDistSq) {
                if (ServerPlayNetworking.canSend(viewer, ArtifactPoseSyncPayload.ID)) {
                    ServerPlayNetworking.send(viewer, payload);
                }
            }
        }
    }

    /** 客户端接收姿态同步或本地零延迟触发。 */
    public static void updateClientPose(int entityId, ArtifactPoseType pose, int durationTicks) {
        if (pose == ArtifactPoseType.NONE || durationTicks <= 0) {
            CLIENT_POSES.remove(entityId);
            return;
        }
        long now = Util.getMeasuringTimeMs();
        long durationMs = durationTicks * 50L;
        CLIENT_POSES.compute(entityId, (id, prev) -> {
            // 若是单次挥砍剪辑，且本地刚刚在 90ms 内已先行触发同一招（零延迟预测），保留本地起始时间避免网包回弹抖动；
            // 否则单次挥砍总是从头播放，持续循环姿态则保持原起始时间。
            boolean keepStart = false;
            if (prev != null && prev.pose() == pose && now < prev.expiresAtMs()) {
                if (pose.isContinuousLoop() || (now - prev.startMs() < 90L)) {
                    keepStart = true;
                }
            }
            long start = keepStart ? prev.startMs() : now;
            return new ActivePose(pose, start, now + durationMs, now);
        });
    }

    public static @Nullable ActivePose getClientPose(int entityId) {
        ActivePose active = CLIENT_POSES.get(entityId);
        if (active == null) {
            return null;
        }
        if (Util.getMeasuringTimeMs() > active.expiresAtMs()) {
            CLIENT_POSES.remove(entityId);
            return null;
        }
        return active;
    }

    public static void clearClient() {
        CLIENT_POSES.clear();
    }
}
