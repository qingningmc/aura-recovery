package com.qingning.aura_recovery.fauna.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.client.bedrock.BedrockEntityRenderer;
import com.qingning.aura_recovery.client.bedrock.BedrockGeometry;
import com.qingning.aura_recovery.client.bedrock.BedrockRenderState;
import com.qingning.aura_recovery.fauna.KoiFishEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import java.util.Map;

/** 锦鲤 Bedrock `.geo.json` 渲染器（四色锦纹贴图 + 轻盈柔波摆尾泳姿）。 */
@Environment(EnvType.CLIENT)
public class KoiFishRenderer extends BedrockEntityRenderer<KoiFishEntity, BedrockRenderState> {

    private static final Identifier GEO = Identifier.of(Aura_Recovery.MOD_ID, "models/entity/fauna/koi_fish.geo.json");
    private static final Identifier ANIM = Identifier.of(Aura_Recovery.MOD_ID, "animations/fauna/koi_fish.animation.json");
    private static final Identifier[] TEXTURES = {
            Identifier.of(Aura_Recovery.MOD_ID, "textures/entity/fauna/koi_kohaku.png"),
            Identifier.of(Aura_Recovery.MOD_ID, "textures/entity/fauna/koi_gold.png"),
            Identifier.of(Aura_Recovery.MOD_ID, "textures/entity/fauna/koi_ink_calico.png"),
            Identifier.of(Aura_Recovery.MOD_ID, "textures/entity/fauna/koi_celadon.png")
    };

    public KoiFishRenderer(EntityRendererFactory.Context context) {
        super(context, 0.24F);
    }

    @Override
    public BedrockRenderState createRenderState() {
        return new BedrockRenderState();
    }

    @Override
    public void updateRenderState(KoiFishEntity entity, BedrockRenderState state, float tickProgress) {
        super.updateRenderState(entity, state, tickProgress);
        state.variant = entity.getPattern();
        state.swimming = entity.isTouchingWater();
        state.primaryAnim = state.swimming ? "swim" : "idle";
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
        return TEXTURES[Math.clamp(state.variant, 0, TEXTURES.length - 1)];
    }

    @Override
    protected void applyExtraBonePoses(BedrockRenderState state, BedrockGeometry geo, Map<String, BedrockGeometry.BonePose> poses) {
        float speed = state.swimming ? 0.34F : 0.72F;
        float sway = MathHelper.sin(state.age * speed);
        if (geo.hasBone("Body")) {
            BedrockGeometry.BonePose bp = poses.computeIfAbsent("Body", k -> new BedrockGeometry.BonePose());
            bp.addRotation(0.0F, sway * 7.0F, state.swimming ? 0.0F : 90.0F);
        }
        if (geo.hasBone("Tail")) {
            poses.computeIfAbsent("Tail", k -> new BedrockGeometry.BonePose())
                    .addRotation(0.0F, MathHelper.sin(state.age * speed - 0.8F) * 26.0F, 0.0F);
        }
        if (geo.hasBone("FinL")) {
            poses.computeIfAbsent("FinL", k -> new BedrockGeometry.BonePose())
                    .addRotation(0.0F, sway * 12.0F, 0.0F);
        }
        if (geo.hasBone("FinR")) {
            poses.computeIfAbsent("FinR", k -> new BedrockGeometry.BonePose())
                    .addRotation(0.0F, -sway * 12.0F, 0.0F);
        }
    }
}
