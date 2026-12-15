package com.qingning.aura_recovery.entity.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.entity.custom.WanderingCultivatorEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.util.Identifier;

/**
 * 云游修士人形渲染器：使用标准 64×64 玩家人形模型（可直接替换任意标准 MC 皮肤）。
 */
@Environment(EnvType.CLIENT)
public class WanderingCultivatorRenderer
        extends BipedEntityRenderer<WanderingCultivatorEntity, BipedEntityRenderState, BipedEntityModel<BipedEntityRenderState>> {

    private static final Identifier TEXTURE =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/entity/cultivator/wandering_cultivator.png");

    public WanderingCultivatorRenderer(EntityRendererFactory.Context context) {
        super(context, new BipedEntityModel<>(context.getPart(EntityModelLayers.PLAYER)), 0.5F);
    }

    @Override
    public BipedEntityRenderState createRenderState() {
        return new BipedEntityRenderState();
    }

    @Override
    public Identifier getTexture(BipedEntityRenderState state) {
        return TEXTURE;
    }
}
