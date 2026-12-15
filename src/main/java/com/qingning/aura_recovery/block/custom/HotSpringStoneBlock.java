package com.qingning.aura_recovery.block.custom;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.Fluids;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/**
 * 丹霞赤炎泉石：地火温润的赤岩泉底石，浸于水中或露天时持续升腾柔和的温泉水汽。
 */
public class HotSpringStoneBlock extends Block {
    public HotSpringStoneBlock(Settings settings) {
        super(settings);
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (random.nextInt(5) == 0) {
            BlockPos above = pos.up();
            boolean submerged = world.getFluidState(above).isOf(Fluids.WATER);
            double x = pos.getX() + 0.15 + random.nextDouble() * 0.7;
            double y = pos.getY() + (submerged ? 1.05 : 1.02);
            double z = pos.getZ() + 0.15 + random.nextDouble() * 0.7;
            world.addParticleClient(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y, z,
                    (random.nextDouble() - 0.5) * 0.008, 0.032 + random.nextDouble() * 0.015, (random.nextDouble() - 0.5) * 0.008);
            if (submerged && random.nextInt(3) == 0) {
                world.addParticleClient(ParticleTypes.BUBBLE, x, pos.getY() + 1.05, z, 0.0, 0.06, 0.0);
            }
        }
    }
}
