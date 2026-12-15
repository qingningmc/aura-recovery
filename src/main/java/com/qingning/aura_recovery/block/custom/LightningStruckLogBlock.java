package com.qingning.aura_recovery.block.custom;

import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.BlockState;
import net.minecraft.block.PillarBlock;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/**
 * 苍冥雷击木：
 * 沧溟松涛区域内树木偶遭天雷劈中后整棵化成的焦黑裂纹古木，木纹间偶有微弱紫电跃动；
 * 砍伐掉落「雷击木芯」（精准采集可得雷击木原木）。
 */
public class LightningStruckLogBlock extends PillarBlock {

    public LightningStruckLogBlock(Settings settings) {
        super(settings);
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (random.nextInt(16) == 0) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 1.15;
            double y = pos.getY() + 0.2 + random.nextDouble() * 0.7;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 1.15;
            world.addParticleClient(ParticleTypes.ELECTRIC_SPARK, x, y, z, 0.0, 0.01, 0.0);
            if (random.nextInt(2) == 0) {
                world.addParticleClient(new SpiritAuraParticleEffect(0xA674FF), x, y, z, 0.0, 0.02, 0.0);
            }
        }
    }
}
