package com.qingning.aura_recovery.fauna.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.client.bedrock.BedrockEntityRenderer;
import com.qingning.aura_recovery.client.bedrock.BedrockGeometry;
import com.qingning.aura_recovery.client.bedrock.BedrockRenderState;
import com.qingning.aura_recovery.fauna.WhiteCraneEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import java.util.Map;

/** 白鹤 Bedrock `.geo.json` 渲染器（支持自然踱步、长颈微摆、落翼缓降与喂鱼起舞）。 */
@Environment(EnvType.CLIENT)
public class WhiteCraneRenderer extends BedrockEntityRenderer<WhiteCraneEntity, BedrockRenderState> {

    private static final Identifier GEO = Identifier.of(Aura_Recovery.MOD_ID, "models/entity/fauna/white_crane.geo.json");
    private static final Identifier ANIM = Identifier.of(Aura_Recovery.MOD_ID, "animations/fauna/white_crane.animation.json");
    private static final Identifier TEX = Identifier.of(Aura_Recovery.MOD_ID, "textures/entity/fauna/white_crane.png");

    public WhiteCraneRenderer(EntityRendererFactory.Context context) {
        super(context, 0.42F);
    }

    @Override
    public BedrockRenderState createRenderState() {
        return new BedrockRenderState();
    }

    @Override
    public void updateRenderState(WhiteCraneEntity entity, BedrockRenderState state, float tickProgress) {
        super.updateRenderState(entity, state, tickProgress);
        state.airborne = !entity.isOnGround() && !entity.isTouchingWater();
        state.actionProgress = entity.getDanceTicks() > 0 ? (entity.getDanceTicks() / 44.0F) : 0.0F;
        state.primaryAnim = (state.airborne || entity.isDancing()) ? "flap" : "idle";
    }

    @Override
    protected Identifier getGeometryId(BedrockRenderState state) {
        return GEO;
    }

    @Override
    protected Identifier getAnimationId(BedrockRenderState state) {
        return ANIM;
    }

    @Override
    protected Identifier getTextureId(BedrockRenderState state) {
        return TEX;
    }

    @Override
    protected void applyExtraBonePoses(BedrockRenderState state, BedrockGeometry geo, Map<String, BedrockGeometry.BonePose> poses) {
        float walk = state.limbSwingAnimationProgress;
        float amp = state.limbSwingAmplitude;
        float swing = MathHelper.cos(walk * 0.6662F) * 32.0F * amp;

        if (geo.hasBone("Neck")) {
            poses.computeIfAbsent("Neck", k -> new BedrockGeometry.BonePose())
                    .addRotation(state.pitch * 0.45F + MathHelper.sin(state.age * 0.08F) * 3.0F, state.relativeHeadYaw * 0.65F, 0.0F);
        }
        if (geo.hasBone("Head")) {
            poses.computeIfAbsent("Head", k -> new BedrockGeometry.BonePose())
                    .addRotation(state.pitch * 0.45F, state.relativeHeadYaw * 0.35F, 0.0F);
        }
        if (geo.hasBone("LeftLeg")) {
            poses.computeIfAbsent("LeftLeg", k -> new BedrockGeometry.BonePose()).addRotation(swing, 0.0F, 0.0F);
        }
        if (geo.hasBone("RightLeg")) {
            poses.computeIfAbsent("RightLeg", k -> new BedrockGeometry.BonePose()).addRotation(-swing, 0.0F, 0.0F);
        }
        // 滑翔或起舞时舒展双翼
        float flapDeg = (state.airborne || state.actionProgress > 0.01F)
                ? (32.0F + MathHelper.sin(state.age * 0.55F) * 38.0F)
                : (MathHelper.sin(state.age * 0.08F) * 2.5F);
        if (geo.hasBone("LeftWing")) {
            poses.computeIfAbsent("LeftWing", k -> new BedrockGeometry.BonePose()).addRotation(0.0F, 0.0F, -flapDeg);
        }
        if (geo.hasBone("RightWing")) {
            poses.computeIfAbsent("RightWing", k -> new BedrockGeometry.BonePose()).addRotation(0.0F, 0.0F, flapDeg);
        }
    }
}
