package com.qingning.aura_recovery.npc.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.client.bedrock.BedrockEntityRenderer;
import com.qingning.aura_recovery.client.bedrock.BedrockGeometry;
import com.qingning.aura_recovery.client.bedrock.BedrockRenderState;
import com.qingning.aura_recovery.npc.ArtisanNpcEntity;
import com.qingning.aura_recovery.npc.ArtisanProfile;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import java.util.Map;

/**
 * 九州六位匠人的 YSM 规范 Bedrock `.geo.json` 渲染器：
 * <ul>
 *   <li>每个匠人拥有独立的 {@code models/entity/artisan/<id>.geo.json} 与 {@code textures/entity/artisan/<id>.png}；</li>
 *   <li>自动遵循 YSM 骨骼命名规范（Head/Body/RightArm/LeftArm/RightLeg/LeftLeg + HairBack/Skirt/Ribbon 子骨骼），
 *       将 Blockbench 导出的二次元精模丢入对应路径按 F3+T 即可热替换！</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class ArtisanNpcRenderer extends BedrockEntityRenderer<ArtisanNpcEntity, BedrockRenderState> {

    private static final Identifier COMMON_ANIM =
            Identifier.of(Aura_Recovery.MOD_ID, "animations/artisan/artisan_common.animation.json");

    public ArtisanNpcRenderer(EntityRendererFactory.Context context) {
        super(context, 0.48F);
    }

    @Override
    public BedrockRenderState createRenderState() {
        return new BedrockRenderState();
    }

    @Override
    public void updateRenderState(ArtisanNpcEntity entity, BedrockRenderState state, float tickProgress) {
        super.updateRenderState(entity, state, tickProgress);
        state.variant = entity.getProfile().ordinal();
        state.actionProgress = entity.getWaveTicks() > 0 ? (entity.getWaveTicks() / 22.0F) : 0.0F;
        state.primaryAnim = state.actionProgress > 0.01F ? "wave" : "idle";
    }

    @Override
    protected boolean useHumanoidProceduralBase() {
        return true;
    }

    @Override
    protected Identifier getGeometryId(BedrockRenderState state) {
        ArtisanProfile[] all = ArtisanProfile.values();
        return all[Math.clamp(state.variant, 0, all.length - 1)].geometryId();
    }

    @Override
    protected Identifier getAnimationId(BedrockRenderState state) {
        return COMMON_ANIM;
    }

    @Override
    protected Identifier getTextureId(BedrockRenderState state) {
        ArtisanProfile[] all = ArtisanProfile.values();
        return all[Math.clamp(state.variant, 0, all.length - 1)].textureId();
    }

    @Override
    protected void applyExtraBonePoses(BedrockRenderState state, BedrockGeometry geo, Map<String, BedrockGeometry.BonePose> poses) {
        // 玩家交互时友善抬手打招呼
        if (state.actionProgress > 0.01F) {
            String rArm = findBone(geo, "RightArm", "right_arm", "ArmR");
            if (rArm != null) {
                float p = MathHelper.sin(state.actionProgress * (float) Math.PI);
                float wave = MathHelper.sin(state.age * 0.75F) * 16.0F * p;
                poses.computeIfAbsent(rArm, k -> new BedrockGeometry.BonePose())
                        .addRotation(-115.0F * p, 0.0F, 18.0F * p + wave);
            }
        }
    }
}
