package com.qingning.aura_recovery.world;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.gen.GenerationStep;

public class ModTreeGeneration {
    public static void registerTrees() {
        // 蕴灵树：不再自然生成（只保留树苗种植，见 ModTreeGenerator.SPIRIT_TREE）。
        //
        // 桃树在主世界只在森林里"极其稀少"地生成，用的是独立的稀有变体
        // (PEACH_TREE_RARE_PLACED_KEY)；桃园里的"大量生成"由生物群系自己的特征列表负责
        // (ModBiomes -> PEACH_TREE_PLACED_KEY)，两者是不同的 placed feature，
        // 因此不会互相产生 "Feature order cycle"。
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(BiomeKeys.FOREST),
                GenerationStep.Feature.VEGETAL_DECORATION, ModPlacedFeatures.PEACH_TREE_RARE_PLACED_KEY);
    }
}
