package com.qingning.aura_recovery.mixin.client;

import com.qingning.aura_recovery.animation.EntityAnimationController;
import com.qingning.aura_recovery.cultivation.client.ShenShiFreecam;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 相机接管 Mixin：
 * <ul>
 *   <li>神识离体模式（{@link ShenShiFreecam}）；</li>
 *   <li>演武动作调整器 3D 轨道相机（支持滚轮无级缩放、360° 自由旋转与左侧构图偏移）。</li>
 * </ul>
 */
@Mixin(Camera.class)
public class CameraFreecamMixin {

    @Inject(method = "update", at = @At("RETURN"))
    private void aura_recovery$freecam(World area, Entity focusedEntity, boolean thirdPerson, boolean inverseView,
                                       float tickProgress, CallbackInfo ci) {
        CameraAccessor camera = (CameraAccessor) (Object) this;
        if (com.qingning.aura_recovery.vase.client.VaseCameraController.isActive()) {
            // 设为 false 不绘制玩家第三人称身体（避免角色挡在花瓶前），同时由 HeldItemRendererMixin 隐藏第一人称双手
            camera.aura_recovery$setThirdPerson(false);
            camera.aura_recovery$setPos(com.qingning.aura_recovery.vase.client.VaseCameraController.renderPos());
            camera.aura_recovery$invokeSetRotation(
                    com.qingning.aura_recovery.vase.client.VaseCameraController.renderYaw(),
                    com.qingning.aura_recovery.vase.client.VaseCameraController.renderPitch()
            );
            return;
        }
        if (com.qingning.aura_recovery.cultivation.client.MeditationCameraController.isActive() && focusedEntity != null) {
            com.qingning.aura_recovery.cultivation.client.MeditationCameraController.updateCamera(focusedEntity, tickProgress);
            camera.aura_recovery$setThirdPerson(true);
            camera.aura_recovery$setPos(com.qingning.aura_recovery.cultivation.client.MeditationCameraController.renderPos());
            camera.aura_recovery$invokeSetRotation(
                    com.qingning.aura_recovery.cultivation.client.MeditationCameraController.renderYaw(),
                    com.qingning.aura_recovery.cultivation.client.MeditationCameraController.renderPitch()
            );
            return;
        }
        if (EntityAnimationController.isEditorCameraActive() && focusedEntity != null) {
            float yaw = EntityAnimationController.editorOrbitYaw();
            float pitch = EntityAnimationController.editorOrbitPitch();
            float dist = EntityAnimationController.editorOrbitDistance();
            float side = EntityAnimationController.editorOrbitSideOffset();
            float panX = EntityAnimationController.editorOrbitPanX();
            float panY = EntityAnimationController.editorOrbitPanY();

            double fx = MathHelper.lerp(tickProgress, focusedEntity.lastX, focusedEntity.getX());
            double fy = MathHelper.lerp(tickProgress, focusedEntity.lastY, focusedEntity.getY()) + 1.05 + panY;
            double fz = MathHelper.lerp(tickProgress, focusedEntity.lastZ, focusedEntity.getZ());

            float yawRad = yaw * (float) (Math.PI / 180.0);
            float pitchRad = pitch * (float) (Math.PI / 180.0);
            double fwdX = -MathHelper.sin(yawRad) * MathHelper.cos(pitchRad);
            double fwdY = -MathHelper.sin(pitchRad);
            double fwdZ = MathHelper.cos(yawRad) * MathHelper.cos(pitchRad);
            // 相机屏幕正右向量（fwd × worldUp = (-cos(yaw), 0, -sin(yaw))）：
            // 相机向右移 +side，玩家自然稳稳居中在屏幕左侧 3D 视口正中央！
            double rightX = -MathHelper.cos(yawRad);
            double rightZ = -MathHelper.sin(yawRad);

            double totalSide = side + panX;
            Vec3d camPos = new Vec3d(
                    fx - fwdX * dist + rightX * totalSide,
                    fy - fwdY * dist,
                    fz - fwdZ * dist + rightZ * totalSide
            );
            camera.aura_recovery$setThirdPerson(true);
            camera.aura_recovery$setPos(camPos);
            camera.aura_recovery$invokeSetRotation(yaw, pitch);
            return;
        }
        if (!ShenShiFreecam.isActive()) {
            return;
        }
        camera.aura_recovery$setPos(ShenShiFreecam.getRenderPos(tickProgress));
        camera.aura_recovery$setThirdPerson(true);
        camera.aura_recovery$invokeSetRotation(ShenShiFreecam.getRenderYaw(tickProgress), ShenShiFreecam.getRenderPitch(tickProgress));
    }
}
