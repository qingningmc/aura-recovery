package com.qingning.aura_recovery.fauna.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.client.bedrock.BedrockEntityRenderer;
import com.qingning.aura_recovery.client.bedrock.BedrockGeometry;
import com.qingning.aura_recovery.client.bedrock.BedrockRenderState;
import com.qingning.aura_recovery.fauna.RockLizardEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import java.util.Map;

/** 岩蜥 Bedrock `.geo.json` 渲染器（爬行扭身、晒石伏卧，以及断尾逃生时动态隐藏 Tail 骨骼！）。 */
@Environment(EnvType.CLIENT)
public class RockLizardRenderer extends BedrockEntityRenderer<RockLizardEntity, BedrockRenderState> {

    private static final Identifier GEO = Identifier.of(Aura_Recovery.MOD_ID, "models/entity/fauna/rock_lizard.geo.json");
    private static final Identifier ANIM = Identifier.of(Aura_Recovery.MOD_ID, "animations/fauna/rock_lizard.animation.json");
    private static final Identifier TEX = Identifier.of(Aura_Recovery.MOD_ID, "textures/entity/fauna/rock_lizard.png");

    public RockLizardRenderer(EntityRendererFactory.Context context) {
        super(context, 0.32F);
    }

    @Override
    public BedrockRenderState createRenderState() {
        return new BedrockRenderState();
    }

    @Override
    public void updateRenderState(RockLizardEntity entity, BedrockRenderState state, float tickProgress) {
        super.updateRenderState(entity, state, tickProgress);
        state.tailDetached = entity.isTailDetached();
        state.sleeping = entity.isBasking();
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
        float scurry = MathHelper.cos(walk * 1.15F) * 32.0F * amp;

        if (geo.hasBone("Body") && state.sleeping) {
            poses.computeIfAbsent("Body", k -> new BedrockGeometry.BonePose()).addPosition(0.0F, -0.8F, 0.0F);
        }
        if (geo.hasBone("Head")) {
            poses.computeIfAbsent("Head", k -> new BedrockGeometry.BonePose())
                    .addRotation(state.pitch * 0.5F, state.relativeHeadYaw * 0.7F, 0.0F);
        }
        if (geo.hasBone("LegFL")) poses.computeIfAbsent("LegFL", k -> new BedrockGeometry.BonePose()).addRotation(0.0F, scurry, 0.0F);
        if (geo.hasBone("LegBR")) poses.computeIfAbsent("LegBR", k -> new BedrockGeometry.BonePose()).addRotation(0.0F, scurry, 0.0F);
        if (geo.hasBone("LegFR")) poses.computeIfAbsent("LegFR", k -> new BedrockGeometry.BonePose()).addRotation(0.0F, -scurry, 0.0F);
        if (geo.hasBone("LegBL")) poses.computeIfAbsent("LegBL", k -> new BedrockGeometry.BonePose()).addRotation(0.0F, -scurry, 0.0F);
        if (geo.hasBone("Tail")) {
            if (state.tailDetached) {
                poses.computeIfAbsent("Tail", k -> new BedrockGeometry.BonePose()).mulScale(0.0F, 0.0F, 0.0F);
            } else {
                poses.computeIfAbsent("Tail", k -> new BedrockGeometry.BonePose())
                        .addRotation(0.0F, -scurry * 0.75F + MathHelper.sin(state.age * 0.1F) * 6.0F, 0.0F);
            }
        }
    }
}
