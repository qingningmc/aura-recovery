package com.qingning.aura_recovery.fauna.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.client.bedrock.BedrockEntityRenderer;
import com.qingning.aura_recovery.client.bedrock.BedrockGeometry;
import com.qingning.aura_recovery.client.bedrock.BedrockRenderState;
import com.qingning.aura_recovery.fauna.SikaDeerEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import java.util.Map;

/** 梅花鹿 Bedrock `.geo.json` 渲染器（动态显示/隐藏鹿角 + 轻盈四足步态）。 */
@Environment(EnvType.CLIENT)
public class SikaDeerRenderer extends BedrockEntityRenderer<SikaDeerEntity, BedrockRenderState> {

    private static final Identifier GEO = Identifier.of(Aura_Recovery.MOD_ID, "models/entity/fauna/sika_deer.geo.json");
    private static final Identifier ANIM = Identifier.of(Aura_Recovery.MOD_ID, "animations/fauna/sika_deer.animation.json");
    private static final Identifier TEX = Identifier.of(Aura_Recovery.MOD_ID, "textures/entity/fauna/sika_deer.png");

    public SikaDeerRenderer(EntityRendererFactory.Context context) {
        super(context, 0.58F);
    }

    @Override
    public BedrockRenderState createRenderState() {
        return new BedrockRenderState();
    }

    @Override
    public void updateRenderState(SikaDeerEntity entity, BedrockRenderState state, float tickProgress) {
        super.updateRenderState(entity, state, tickProgress);
        state.variant = entity.hasAntlers() ? 1 : 0;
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
        float swing = MathHelper.cos(walk * 0.6662F) * 34.0F * amp;

        if (geo.hasBone("Neck")) {
            poses.computeIfAbsent("Neck", k -> new BedrockGeometry.BonePose())
                    .addRotation(state.pitch * 0.45F, state.relativeHeadYaw * 0.55F, 0.0F);
        }
        if (geo.hasBone("Head")) {
            poses.computeIfAbsent("Head", k -> new BedrockGeometry.BonePose())
                    .addRotation(state.pitch * 0.5F, state.relativeHeadYaw * 0.45F, 0.0F);
        }
        // 无角（幼崽/刚刷完鹿角）时自然隐藏 Antlers 骨骼
        if (state.variant == 0 && geo.hasBone("Antlers")) {
            poses.computeIfAbsent("Antlers", k -> new BedrockGeometry.BonePose()).mulScale(0.0F, 0.0F, 0.0F);
        }
        if (geo.hasBone("LegFL")) poses.computeIfAbsent("LegFL", k -> new BedrockGeometry.BonePose()).addRotation(swing, 0.0F, 0.0F);
        if (geo.hasBone("LegBR")) poses.computeIfAbsent("LegBR", k -> new BedrockGeometry.BonePose()).addRotation(swing, 0.0F, 0.0F);
        if (geo.hasBone("LegFR")) poses.computeIfAbsent("LegFR", k -> new BedrockGeometry.BonePose()).addRotation(-swing, 0.0F, 0.0F);
        if (geo.hasBone("LegBL")) poses.computeIfAbsent("LegBL", k -> new BedrockGeometry.BonePose()).addRotation(-swing, 0.0F, 0.0F);
        if (geo.hasBone("Tail")) {
            poses.computeIfAbsent("Tail", k -> new BedrockGeometry.BonePose())
                    .addRotation(0.0F, MathHelper.sin(state.age * 0.14F) * 10.0F, 0.0F);
        }
    }
}
