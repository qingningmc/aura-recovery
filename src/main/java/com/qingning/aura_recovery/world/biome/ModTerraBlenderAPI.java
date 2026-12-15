package com.qingning.aura_recovery.world.biome;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.world.biome.surface.ModMaterialRules;
import net.minecraft.util.Identifier;
import terrablender.api.Region;
import terrablender.api.Regions;
import terrablender.api.SurfaceRuleManager;
import terrablender.api.TerraBlenderApi;
import terrablender.core.TerraBlender;

public class ModTerraBlenderAPI implements TerraBlenderApi {

    @Override
    public void onTerraBlenderInitialized() {
        // 入口点键名必须是全小写的 "terrablender"（见 fabric.mod.json），
        // 否则 TerraBlender 的 TerraBlenderFabric 找不到本类，这里永远不会执行，
        // 区域就不会注册，tao_yuan 也就不会出现在多噪声生物群系参数表里（locate 找不到、世界不生成）。
        Aura_Recovery.LOGGER.info("Registering TerraBlender region: {} / biome: {}",
                Identifier.of(Aura_Recovery.MOD_ID, "overworld"), ModBiomes.TAO_YUAN.getValue());
        // 权重决定"本区域占有多少比例的区块"：原版权重 10，这里 4 ≈ 全世界的 29%。
        // 桃园只替换温带草甸的点位（本来就很稀少），再乘这个比例就是它的实际出现频率。
        // 觉得还是太多就继续调小（例如 2），太少就调大。
        Regions.register(new ModOverworldRegion(Identifier.of(Aura_Recovery.MOD_ID,"overworld"),4));
        SurfaceRuleManager.addSurfaceRules(SurfaceRuleManager.RuleCategory.OVERWORLD,Aura_Recovery.MOD_ID,ModMaterialRules.makeRules());
    }
}
