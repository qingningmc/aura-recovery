package com.qingning.aura_recovery.world.feature;

import com.mojang.serialization.Codec;
import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BrushableBlockEntity;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/**
 * 枯脉荒原 / 青霖旱谷「古脉沉沙考古堆」地物：
 * 在干涸谷地与荒原表层生成小型风化沙堆，混杂 2~4 块带专属考古战利品表的「可疑的沙子」；
 * 用刷子清理可淘出「沉沙金屑」及上古奇珍！
 */
public class WitheredSuspiciousSandFeature extends Feature<DefaultFeatureConfig> {

    public static final RegistryKey<LootTable> WITHERED_SAND_LOOT_TABLE = RegistryKey.of(
            RegistryKeys.LOOT_TABLE,
            Identifier.of(Aura_Recovery.MOD_ID, "archaeology/withered_vein_sands")
    );

    public WitheredSuspiciousSandFeature(Codec<DefaultFeatureConfig> configCodec) {
        super(configCodec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        BlockPos origin = context.getOrigin();
        Random random = context.getRandom();

        BlockPos surface = origin.down();
        BlockState surfaceState = world.getBlockState(surface);
        if (!surfaceState.isSolidBlock(world, surface) || !world.isAir(origin)) {
            return false;
        }

        int placedSuspicious = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx * dx + dz * dz > 5) {
                    continue;
                }
                BlockPos target = surface.add(dx, 0, dz);
                if (!world.getBlockState(target).isSolidBlock(world, target) || !world.isAir(target.up())) {
                    continue;
                }
                if (random.nextFloat() < 0.35F && placedSuspicious < 4) {
                    world.setBlockState(target, Blocks.SUSPICIOUS_SAND.getDefaultState(), Block.NOTIFY_LISTENERS);
                    if (world.getBlockEntity(target) instanceof BrushableBlockEntity brushable) {
                        brushable.setLootTable(WITHERED_SAND_LOOT_TABLE, random.nextLong());
                    }
                    placedSuspicious++;
                } else if (random.nextFloat() < 0.65F) {
                    world.setBlockState(target, Blocks.SAND.getDefaultState(), Block.NOTIFY_LISTENERS);
                }
            }
        }
        return placedSuspicious > 0;
    }
}
