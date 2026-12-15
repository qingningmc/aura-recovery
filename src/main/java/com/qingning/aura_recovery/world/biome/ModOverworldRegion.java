package com.qingning.aura_recovery.world.biome;

import com.mojang.datafixers.util.Pair;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;
import terrablender.api.Region;
import terrablender.api.RegionType;
import terrablender.worldgen.RegionUtils;

import java.util.function.Consumer;

public class ModOverworldRegion extends Region {

    public ModOverworldRegion(Identifier name, int weight) {
        super(name, RegionType.OVERWORLD, weight);
    }

    @Override
    public void addBiomes(Registry<Biome> registry, Consumer<Pair<MultiNoiseUtil.NoiseHypercube, RegistryKey<Biome>>> mapper) {

        MultiNoiseUtil.ParameterRange temperate = MultiNoiseUtil.ParameterRange.of(0.2F, 0.6F);
        this.addModifiedVanillaOverworldBiomes(mapper, builder -> {
            for (MultiNoiseUtil.NoiseHypercube point : RegionUtils.getVanillaParameterPoints(BiomeKeys.MEADOW)) {
                MultiNoiseUtil.ParameterRange temperature = point.temperature();
                boolean overlapsTemperate =
                        Math.max(temperature.min(), temperate.min()) <= Math.min(temperature.max(), temperate.max());
                if (overlapsTemperate) {
                    builder.replaceBiome(point, ModBiomes.TAO_YUAN);
                }
            }
            // 青崖剑冢：仅接管内陆真正高耸的三大主峰群系，保持名山稀有度，
            // 彻底避免在零碎低矮的风袭丘陵上分散生成。
            for (RegistryKey<Biome> peakBiome : java.util.List.of(
                    BiomeKeys.JAGGED_PEAKS,
                    BiomeKeys.STONY_PEAKS,
                    BiomeKeys.FROZEN_PEAKS
            )) {
                for (MultiNoiseUtil.NoiseHypercube point : RegionUtils.getVanillaParameterPoints(peakBiome)) {
                    builder.replaceBiome(point, ModBiomes.AZURE_CLIFF_SWORD_GRAVE);
                }
            }
        });
    }
}
