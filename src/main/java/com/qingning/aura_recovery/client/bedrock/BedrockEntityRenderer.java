package com.qingning.aura_recovery.client.bedrock;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import java.util.HashMap;
import java.util.Map;

/**
 * 通用 YSM / Blockbench 规范 Bedrock `.geo.json` 实体渲染器基类：
 * <ul>
 *   <li>自动处理朝向、幼崽缩放、受击闪红、死亡倒伏与自定义名牌；</li>
 *   <li>先叠加标准 YSM 骨骼名（`Head`、`Body`、`RightArm`、`LeftArm`、`RightLeg`、`LeftLeg`）的自然转头与步伐，
 *       再叠加 `.animation.json` 关键帧动画，最后允许子类补充专属程序化微调！</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public abstract class BedrockEntityRenderer<T extends LivingEntity, S extends BedrockRenderState>
        extends EntityRenderer<T, S> {

    private final Map<String, BedrockGeometry.BonePose> poseMap = new HashMap<>();

    protected BedrockEntityRenderer(EntityRendererFactory.Context context, float shadowRadius) {
        super(context);
        this.shadowRadius = shadowRadius;
    }

    /** `.geo.json` 资源 ID（如 `aura_recovery:models/entity/fauna/white_crane.geo.json`）。 */
    protected abstract Identifier getGeometryId(S state);

    /** `.animation.json` 资源 ID（可返回 null 仅使用程序化骨骼驱动）。 */
    protected Identifier getAnimationId(S state) {
        return null;
    }

    /** 贴图资源 ID。 */
    protected abstract Identifier getTextureId(S state);

    /** 是否按标准 YSM 人形骨骼（Head/RightArm/LeftArm/RightLeg/LeftLeg）自动附加基础转头与行走摆动。 */
    protected boolean useHumanoidProceduralBase() {
        return false;
    }

    /** 子类可在 `.animation.json` 采样之后继续微调任意骨骼姿态（如摇尾巴、振翅、隐藏断尾等）。 */
    protected void applyExtraBonePoses(S state, BedrockGeometry geo, Map<String, BedrockGeometry.BonePose> poses) {
    }

    @Override
    public void updateRenderState(T entity, S state, float tickProgress) {
        super.updateRenderState(entity, state, tickProgress);
        state.bodyYaw = MathHelper.lerpAngleDegrees(tickProgress, entity.lastBodyYaw, entity.bodyYaw);
        float headYaw = MathHelper.lerpAngleDegrees(tickProgress, entity.lastHeadYaw, entity.headYaw);
        state.relativeHeadYaw = MathHelper.wrapDegrees(headYaw - state.bodyYaw);
        state.pitch = entity.getLerpedPitch(tickProgress);
        state.age = entity.age + tickProgress;
        state.deathTime = entity.deathTime > 0 ? Math.min(20.0F, entity.deathTime + tickProgress) : 0.0F;
        state.hurt = entity.hurtTime > 0 || entity.deathTime > 0;
        state.baby = entity.isBaby();
        state.touchingWater = entity.isTouchingWater();
        state.limbSwingAnimationProgress = entity.limbAnimator.getAnimationProgress(tickProgress);
        state.limbSwingAmplitude = Math.min(1.0F, entity.limbAnimator.getAmplitude(tickProgress));
    }

    @Override
    public void render(S state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState) {
        super.render(state, matrices, queue, cameraState);

        BedrockGeometry geo = BedrockModelRegistry.getGeometry(getGeometryId(state));
        if (geo == null) {
            return;
        }

        this.poseMap.clear();
        float timeSec = state.age / 20.0F;

        // 1) 若启用人形基座（所有 6 位特殊匠人 NPC & 任意替换进来的 YSM 二次元精模），自动支持自然转头/呼吸/行走摆臂
        if (useHumanoidProceduralBase()) {
            applyYsmHumanoidBase(state, geo, this.poseMap);
        }

        // 2) 叠加 `.animation.json` 关键帧动作（idle + walk/自定义主动作）
        Identifier animId = getAnimationId(state);
        if (animId != null) {
            BedrockAnimation anim = BedrockModelRegistry.getAnimation(animId);
            if (anim != null) {
                BedrockAnimation.Clip idleClip = anim.getClip("idle");
                if (idleClip != null) {
                    idleClip.apply(timeSec, 1.0F, this.poseMap);
                }
                if (state.primaryAnim != null && !"idle".equals(state.primaryAnim)) {
                    BedrockAnimation.Clip mainClip = anim.getClip(state.primaryAnim);
                    if (mainClip != null) {
                        mainClip.apply(timeSec, 1.0F, this.poseMap);
                    }
                }
                if (state.limbSwingAmplitude > 0.05F) {
                    BedrockAnimation.Clip walkClip = anim.getClip("walk");
                    if (walkClip != null) {
                        walkClip.apply(timeSec, state.limbSwingAmplitude, this.poseMap);
                    }
                }
            }
        }

        // 3) 子类专属细节（例如岩蜥断尾隐藏 Tail、白鹤扇翼、锦鲤摆尾）
        applyExtraBonePoses(state, geo, this.poseMap);

        // 复制一份快照给异步渲染队列闭包，防止帧内复用 poseMap 被后续实体覆写
        Map<String, BedrockGeometry.BonePose> snapshot = new HashMap<>(this.poseMap.size());
        for (Map.Entry<String, BedrockGeometry.BonePose> e : this.poseMap.entrySet()) {
            BedrockGeometry.BonePose src = e.getValue();
            BedrockGeometry.BonePose copy = new BedrockGeometry.BonePose();
            copy.posX = src.posX;
            copy.posY = src.posY;
            copy.posZ = src.posZ;
            copy.rotX = src.rotX;
            copy.rotY = src.rotY;
            copy.rotZ = src.rotZ;
            copy.scaleX = src.scaleX;
            copy.scaleY = src.scaleY;
            copy.scaleZ = src.scaleZ;
            snapshot.put(e.getKey(), copy);
        }

        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - state.bodyYaw));
        if (state.deathTime > 0.0F) {
            float f = Math.min(1.0F, MathHelper.sqrt((state.deathTime - 1.0F) / 20.0F * 1.6F));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(f * 90.0F));
        }
        if (state.baby) {
            matrices.scale(0.55F, 0.55F, 0.55F);
        }

        RenderLayer layer = RenderLayers.entityCutoutNoCull(getTextureId(state));
        int overlay = OverlayTexture.packUv(0, state.hurt ? 3 : 10);
        int light = state.light;

        queue.submitCustom(matrices, layer, (entry, vc) -> {
            // queue 回调内部传入的 entry 已包含上面的 matrices 变换，但需要一个局部 MatrixStack 来遍历骨骼层级
            MatrixStack boneStack = new MatrixStack();
            boneStack.peek().getPositionMatrix().set(entry.getPositionMatrix());
            boneStack.peek().getNormalMatrix().set(entry.getNormalMatrix());
            geo.render(boneStack, vc, light, overlay, 0xFFFFFFFF, snapshot);
        });

        matrices.pop();
    }

    /** 标准 YSM 骨骼约定驱动（同时兼容大小写 Head/head, RightArm/right_arm 等常见命名）。 */
    private static void applyYsmHumanoidBase(BedrockRenderState state, BedrockGeometry geo,
                                             Map<String, BedrockGeometry.BonePose> poses) {
        float walk = state.limbSwingAnimationProgress;
        float amp = state.limbSwingAmplitude;
        float breathe = MathHelper.sin(state.age * 0.09F);

        String headName = findBone(geo, "Head", "head");
        if (headName != null) {
            poses.computeIfAbsent(headName, k -> new BedrockGeometry.BonePose())
                    .addRotation(state.pitch, state.relativeHeadYaw, 0.0F);
        }

        String bodyName = findBone(geo, "Body", "body", "Torso");
        if (bodyName != null) {
            poses.computeIfAbsent(bodyName, k -> new BedrockGeometry.BonePose())
                    .addPosition(0.0F, breathe * 0.14F, 0.0F);
        }

        float swingDeg = MathHelper.cos(walk * 0.6662F) * 38.0F * amp;
        String rLeg = findBone(geo, "RightLeg", "right_leg", "LegR");
        String lLeg = findBone(geo, "LeftLeg", "left_leg", "LegL");
        String rArm = findBone(geo, "RightArm", "right_arm", "ArmR");
        String lArm = findBone(geo, "LeftArm", "left_arm", "ArmL");

        if (rLeg != null) {
            poses.computeIfAbsent(rLeg, k -> new BedrockGeometry.BonePose()).addRotation(swingDeg, 0.0F, 0.0F);
        }
        if (lLeg != null) {
            poses.computeIfAbsent(lLeg, k -> new BedrockGeometry.BonePose()).addRotation(-swingDeg, 0.0F, 0.0F);
        }
        if (rArm != null) {
            poses.computeIfAbsent(rArm, k -> new BedrockGeometry.BonePose())
                    .addRotation(-swingDeg * 0.72F + breathe * 1.6F, 0.0F, 2.5F + breathe * 1.2F);
        }
        if (lArm != null) {
            poses.computeIfAbsent(lArm, k -> new BedrockGeometry.BonePose())
                    .addRotation(swingDeg * 0.72F - breathe * 1.6F, 0.0F, -2.5F - breathe * 1.2F);
        }
        // 头发/衣摆微风自然飘动（若 YSM 模型自带 HairBack / Skirt / Ribbon 等子骨骼自动响应！）
        for (String swayBone : new String[]{"HairBack", "hair_back", "Ponytail", "Skirt", "Ribbon", "RobeBack", "Sash"}) {
            if (geo.hasBone(swayBone)) {
                poses.computeIfAbsent(swayBone, k -> new BedrockGeometry.BonePose())
                        .addRotation(4.0F + amp * 12.0F + MathHelper.sin(state.age * 0.11F) * 3.5F, 0.0F, 0.0F);
            }
        }
    }

    protected static String findBone(BedrockGeometry geo, String... candidates) {
        for (String c : candidates) {
            if (geo.hasBone(c)) {
                return c;
            }
        }
        return null;
    }
}
