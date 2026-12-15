package com.qingning.aura_recovery.world.feature;

import com.mojang.serialization.Codec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.SingleStateFeatureConfig;
import net.minecraft.world.gen.feature.util.FeatureContext;

/**
 * 地表嵌入点位地物：
 * 将指定方块（如丹霞「地火气眼」、枯脉「涸泉眼」）直接齐平嵌入可见地表表层（或浅水河床底），
 * 彻底避免传统 {@code Feature.ORE} 大量埋在地下几十格难以发现的问题！
 */
public class SurfaceSpotFeature extends Feature<SingleStateFeatureConfig> {

    public SurfaceSpotFeature(Codec<SingleStateFeatureConfig> configCodec) {
        super(configCodec);
    }

    @Override
    public boolean generate(FeatureContext<SingleStateFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        BlockPos origin = context.getOrigin();
        BlockPos surface = origin.down();

        // 若落在水面，向下探至浅水河床（最多 4 格深）
        int waterDepth = 0;
        while (world.getBlockState(surface).isOf(Blocks.WATER) && waterDepth < 4) {
            surface = surface.down();
            waterDepth++;
        }

        BlockState target = world.getBlockState(surface);
        BlockState above = world.getBlockState(surface.up());
        if (!target.isSolidBlock(world, surface)) {
            return false;
        }
        if (!above.isAir() && !above.isOf(Blocks.WATER) && !above.isReplaceable()) {
            return false;
        }

        world.setBlockState(surface, context.getConfig().state, Block.NOTIFY_LISTENERS);
        return true;
    }
}
