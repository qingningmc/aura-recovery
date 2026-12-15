package com.qingning.aura_recovery.vase.client;

import com.qingning.aura_recovery.vase.FlowerVaseBlock;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * 雅室插花独立特写摄像机控制器：
 * <ul>
 *   <li>打开插花界面时，镜头丝滑切换至直对花瓶正面的近景构图；</li>
 *   <li>向右微偏镜头中心，使花瓶端正矗立于左侧 3D 观赏区中央，右侧自然留白给宣纸卷轴背包界面；</li>
 *   <li>支持在左侧视口拖拽 360° 环视赏花、滚轮缩放近景，关闭界面即刻无缝恢复玩家视角。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class VaseCameraController {

    private static boolean active = false;
    private static BlockPos targetPos = BlockPos.ORIGIN;
    private static float defaultFrontYaw = 180.0F;

    private static float targetYaw = 180.0F;
    private static float targetPitch = 11.0F;
    private static float targetDist = 1.48F;

    private static float currentYaw = 180.0F;
    private static float currentPitch = 11.0F;
    private static float currentDist = 1.48F;
    private static float blend = 0.0F;

    private VaseCameraController() {
    }

    public static void activate(BlockPos vasePos) {
        active = true;
        targetPos = vasePos.toImmutable();
        defaultFrontYaw = computeFrontYaw(vasePos);
        targetYaw = defaultFrontYaw;
        targetPitch = 11.0F;
        targetDist = 1.48F;
        currentYaw = targetYaw;
        currentPitch = targetPitch;
        currentDist = targetDist + 0.35F;
        blend = 0.0F;
    }

    public static void deactivate() {
        active = false;
        blend = 0.0F;
    }

    public static boolean isActive() {
        if (!active) {
            return false;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || !(mc.currentScreen instanceof FlowerVaseScreen)) {
            active = false;
            return false;
        }
        return true;
    }

    public static void resetFrontView() {
        targetYaw = defaultFrontYaw;
        targetPitch = 11.0F;
        targetDist = 1.48F;
    }

    public static void dragOrbit(double dx, double dy) {
        targetYaw = MathHelper.wrapDegrees(targetYaw + (float) (dx * 0.55));
        targetPitch = MathHelper.clamp(targetPitch + (float) (dy * 0.42), -10.0F, 42.0F);
    }

    public static void scrollZoom(double verticalAmount) {
        targetDist = MathHelper.clamp(targetDist - (float) (verticalAmount * 0.14), 0.95F, 2.35F);
    }

    public static void tickLerp() {
        if (!active) {
            return;
        }
        float yawDiff = MathHelper.wrapDegrees(targetYaw - currentYaw);
        currentYaw += yawDiff * 0.24F;
        currentPitch += (targetPitch - currentPitch) * 0.24F;
        currentDist += (targetDist - currentDist) * 0.24F;
        blend = Math.min(1.0F, blend + 0.16F);
    }

    public static float renderYaw() {
        return currentYaw;
    }

    public static float renderPitch() {
        return currentPitch;
    }

    public static Vec3d renderPos() {
        double fx = targetPos.getX() + 0.5;
        double fy = targetPos.getY() + 0.62;
        double fz = targetPos.getZ() + 0.5;

        float yawRad = currentYaw * (float) (Math.PI / 180.0);
        float pitchRad = currentPitch * (float) (Math.PI / 180.0);
        double fwdX = -MathHelper.sin(yawRad) * MathHelper.cos(pitchRad);
        double fwdY = -MathHelper.sin(pitchRad);
        double fwdZ = MathHelper.cos(yawRad) * MathHelper.cos(pitchRad);

        // 屏幕正右向量：相机略向右移，使花瓶稳居屏幕左半 3D 观赏区中心，避开右侧宣纸卷轴
        double rightX = -MathHelper.cos(yawRad);
        double rightZ = -MathHelper.sin(yawRad);
        double sideOffset = 0.44 * (currentDist / 1.48);

        return new Vec3d(
                fx - fwdX * currentDist + rightX * sideOffset,
                fy - fwdY * currentDist,
                fz - fwdZ * currentDist + rightZ * sideOffset
        );
    }

    /** 根据花瓶方块朝向计算直对花瓶正面的镜头朝向角。 */
    private static float computeFrontYaw(BlockPos pos) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world != null) {
            BlockState bs = mc.world.getBlockState(pos);
            if (bs.contains(FlowerVaseBlock.FACING)) {
                Direction front = bs.get(FlowerVaseBlock.FACING);
                // 站在花瓶正面方向外侧回望花瓶中心 -> 相机朝向为 front.getOpposite()
                return switch (front) {
                    case SOUTH -> 180.0F;
                    case NORTH -> 0.0F;
                    case EAST -> 90.0F;
                    case WEST -> -90.0F;
                    default -> 180.0F;
                };
            }
        }
        return 180.0F;
    }
}
