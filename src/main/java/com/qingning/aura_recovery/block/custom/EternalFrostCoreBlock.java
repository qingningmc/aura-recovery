package com.qingning.aura_recovery.block.custom;

import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.BlockState;
import net.minecraft.block.TranslucentBlock;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/**
 * 玄霜万年冰髓：
 * 藏于自然生成的大型玄冰晶柱内部核心，通透泛冷蓝微光且永不融化；
 * 普通镐挖掘掉落「玄冰晶屑」，精准采集可直接获取整块「万年冰髓」。
 */
public class EternalFrostCoreBlock extends TranslucentBlock {

    public EternalFrostCoreBlock(Settings settings) {
        super(settings);
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (random.nextInt(10) == 0) {
            double x = pos.getX() + random.nextDouble();
            double y = pos.getY() + random.nextDouble();
            double z = pos.getZ() + random.nextDouble();
            world.addParticleClient(ParticleTypes.SNOWFLAKE, x, y, z, 0.0, -0.01, 0.0);
        } else if (random.nextInt(14) == 0) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 1.1;
            double y = pos.getY() + 0.5 + (random.nextDouble() - 0.5) * 1.1;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 1.1;
            world.addParticleClient(new SpiritAuraParticleEffect(0x88E2FF), x, y, z, 0.0, 0.015, 0.0);
        }
    }
}
