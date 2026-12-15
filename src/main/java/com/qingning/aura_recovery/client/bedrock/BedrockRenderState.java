package com.qingning.aura_recovery.client.bedrock;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;

/**
 * 通用 Bedrock `.geo.json` 实体渲染状态（支持动作名、变体编号、羽翼/休憩/挥手等状态同步）。
 */
@Environment(EnvType.CLIENT)
public class BedrockRenderState extends LivingEntityRenderState {
    public int variant = 0;
    public boolean sleeping = false;
    public boolean airborne = false;
    public boolean swimming = false;
    public boolean tailDetached = false;
    public float actionProgress = 0.0F;
    public String primaryAnim = "idle";
}
