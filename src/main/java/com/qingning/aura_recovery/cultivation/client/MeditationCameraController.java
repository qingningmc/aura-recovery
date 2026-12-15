package com.qingning.aura_recovery.cultivation.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * 打坐内观第二人称正面摄像机控制器：
 * <ul>
 *   <li>打开 {@link com.qingning.aura_recovery.screen.MeditationScreen} 时丝滑切入正对玩家正面的内观机位，
 *       焦点稳稳锁定盘膝入定的角色胸腹丹田处；</li>
 *   <li>支持鼠标拖拽轻微环视与滚轮无级缩放景别（1.6 ~ 3.8 格）；</li>
 *   <li>内置精准 3D → 2D 屏幕投影，供无窗口经脉环与三才悬浮灵石阵眼直接贴合角色身体投影！</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class MeditationCameraController {

    private static boolean active = false;
    private static float targetYaw = 0.0F;
    private static float targetPitch = 11.5F;
    private static float targetDist = 2.35F;

    private static float curYaw = 0.0F;
    private static float curPitch = 11.5F;
    private static float curDist = 2.35F;

    private static Vec3d lastCamPos = Vec3d.ZERO;
    private static Vec3d lastFocusPos = Vec3d.ZERO;
    private static float lastAppliedYaw = 0.0F;
    private static float lastAppliedPitch = 11.5F;

    private MeditationCameraController() {
    }

    public static boolean isActive() {
        return active;
    }

    public static void activate(ClientPlayerEntity player) {
        if (player == null) {
            return;
        }
        // 默认正对玩家正面：相机位于玩家正前方，朝向玩家（yaw = player.bodyYaw/yaw + 180°）
        float bodyYaw = player.getBodyYaw();
        float frontYaw = MathHelper.wrapDegrees(bodyYaw + 180.0F);
        targetYaw = frontYaw;
        targetPitch = 11.5F;
        targetDist = 2.35F;

        curYaw = frontYaw;
        curPitch = 11.5F;
        curDist = 2.65F; // 初始略远一点点，形成丝滑推近入定感
        active = true;
    }

    public static void deactivate() {
        active = false;
    }

    /** 鼠标拖拽微调环视观赏角度。 */
    public static void onMouseDrag(double dx, double dy) {
        if (!active) {
            return;
        }
        targetYaw = MathHelper.wrapDegrees(targetYaw + (float) dx * 0.42F);
        targetPitch = MathHelper.clamp(targetPitch + (float) dy * 0.30F, -10.0F, 48.0F);
    }

    /** 滚轮在 1.6F ~ 3.8F 间无级缩放景别。 */
    public static void onMouseScroll(double verticalAmount) {
        if (!active) {
            return;
        }
        targetDist = MathHelper.clamp(targetDist - (float) verticalAmount * 0.20F, 1.60F, 3.80F);
    }

    /** 供 {@link com.qingning.aura_recovery.mixin.client.CameraFreecamMixin} 在每帧计算最新正面内观机位。 */
    public static void updateCamera(Entity focused, float tickProgress) {
        // 帧率无关的顺滑阻尼插值
        float yawDiff = MathHelper.wrapDegrees(targetYaw - curYaw);
        curYaw = MathHelper.wrapDegrees(curYaw + yawDiff * 0.16F);
        curPitch = MathHelper.lerp(0.16F, curPitch, targetPitch);
        curDist = MathHelper.lerp(0.16F, curDist, targetDist);

        double fx = MathHelper.lerp(tickProgress, focused.lastX, focused.getX());
        double fy = MathHelper.lerp(tickProgress, focused.lastY, focused.getY()) + 0.85;
        double fz = MathHelper.lerp(tickProgress, focused.lastZ, focused.getZ());
        lastFocusPos = new Vec3d(fx, fy, fz);

        float yawRad = curYaw * (float) (Math.PI / 180.0);
        float pitchRad = curPitch * (float) (Math.PI / 180.0);
        double fwdX = -MathHelper.sin(yawRad) * MathHelper.cos(pitchRad);
        double fwdY = -MathHelper.sin(pitchRad);
        double fwdZ = MathHelper.cos(yawRad) * MathHelper.cos(pitchRad);

        lastCamPos = new Vec3d(
                fx - fwdX * curDist,
                fy - fwdY * curDist,
                fz - fwdZ * curDist
        );
        lastAppliedYaw = curYaw;
        lastAppliedPitch = curPitch;
    }

    public static Vec3d renderPos() {
        return lastCamPos;
    }

    public static Vec3d focusPos() {
        return lastFocusPos;
    }

    public static float renderYaw() {
        return lastAppliedYaw;
    }

    public static float renderPitch() {
        return lastAppliedPitch;
    }

    /**
     * 将任意 3D 世界坐标精确投影到当前 GUI 缩放后的屏幕 2D 像素坐标。
     * 若位于相机背后则返回 {@code null}。
     */
    public static float[] projectToScreen(Vec3d worldPos, int screenW, int screenH) {
        MinecraftClient mc = MinecraftClient.getInstance();
        double fovDeg = mc != null && mc.options != null ? mc.options.getFov().getValue() : 70.0;
        double halfFovRad = Math.toRadians(fovDeg * 0.5);
        double tanHalfFov = Math.tan(halfFovRad);
        double aspect = (double) screenW / Math.max(1.0, (double) screenH);

        float yawRad = lastAppliedYaw * (float) (Math.PI / 180.0);
        float pitchRad = lastAppliedPitch * (float) (Math.PI / 180.0);

        // 相机局部三轴基向量（fwd 指向屏幕内，right 指向屏幕右，up 指向屏幕上）
        Vec3d fwd = new Vec3d(
                -MathHelper.sin(yawRad) * MathHelper.cos(pitchRad),
                -MathHelper.sin(pitchRad),
                MathHelper.cos(yawRad) * MathHelper.cos(pitchRad)
        ).normalize();
        Vec3d right = new Vec3d(-MathHelper.cos(yawRad), 0.0, -MathHelper.sin(yawRad)).normalize();
        Vec3d up = right.crossProduct(fwd).normalize();

        Vec3d rel = worldPos.subtract(lastCamPos);
        double z = rel.dotProduct(fwd);
        if (z <= 0.05) {
            return null;
        }
        double x = rel.dotProduct(right);
        double y = rel.dotProduct(up);

        double ndcX = x / (z * tanHalfFov * aspect);
        double ndcY = y / (z * tanHalfFov);

        float sx = (float) ((ndcX * 0.5 + 0.5) * screenW);
        float sy = (float) ((0.5 - ndcY * 0.5) * screenH);
        return new float[]{sx, sy, (float) z};
    }

    /**
     * 计算玩家盘膝状态下丹田（小腹）与三才悬浮灵石的 3D 世界坐标。
     * slotIndex: 0 = 左膝外侧, 1 = 右膝外侧, 2 = 身前下方。
     */
    public static Vec3d getSpiritStoneWorldPos(ClientPlayerEntity player, int slotIndex, float timeSec) {
        float bodyYawRad = player.getBodyYaw() * (float) (Math.PI / 180.0);
        // 玩家面向方向（前向）与右侧方向
        Vec3d pFwd = new Vec3d(-MathHelper.sin(bodyYawRad), 0.0, MathHelper.cos(bodyYawRad));
        Vec3d pRight = new Vec3d(-MathHelper.cos(bodyYawRad), 0.0, -MathHelper.sin(bodyYawRad));
        double bob = Math.sin(timeSec * 2.4 + slotIndex * 2.1) * 0.055;
        double baseY = player.getY() + (player.hasVehicle() ? 0.65 : 0.42);

        return switch (slotIndex) {
            case 0 -> new Vec3d(player.getX(), baseY + 0.16 + bob, player.getZ())
                    .add(pRight.multiply(-0.76)).add(pFwd.multiply(0.28)); // 左膝外侧
            case 1 -> new Vec3d(player.getX(), baseY + 0.16 + bob, player.getZ())
                    .add(pRight.multiply(0.76)).add(pFwd.multiply(0.28));  // 右膝外侧
            default -> new Vec3d(player.getX(), baseY - 0.02 + bob, player.getZ())
                    .add(pFwd.multiply(0.82));                             // 身前下方
        };
    }

    /** 计算盘膝状态下玩家丹田的 3D 世界坐标。 */
    public static Vec3d getDantianWorldPos(ClientPlayerEntity player) {
        float bodyYawRad = player.getBodyYaw() * (float) (Math.PI / 180.0);
        Vec3d pFwd = new Vec3d(-MathHelper.sin(bodyYawRad), 0.0, MathHelper.cos(bodyYawRad));
        double y = player.getY() + (player.hasVehicle() ? 0.92 : 0.72);
        return new Vec3d(player.getX(), y, player.getZ()).add(pFwd.multiply(0.14));
    }
}
