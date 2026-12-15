package com.qingning.aura_recovery.block.custom;

import net.minecraft.block.BlockState;
import net.minecraft.block.LilyPadBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * 云梦灵荷花：漂浮于水面的江南仙荷（荷叶托底 + 粉白莲瓣），偶有淡粉花瓣灵光浮升。
 */
public class SpiritLotusBlock extends LilyPadBlock {
    private static final VoxelShape SHAPE = createCuboidShape(1.0, 0.0, 1.0, 15.0, 6.0, 15.0);

    public SpiritLotusBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (random.nextInt(14) == 0) {
            double x = pos.getX() + 0.3 + random.nextDouble() * 0.4;
            double y = pos.getY() + 0.35 + random.nextDouble() * 0.15;
            double z = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
            world.addParticleClient(ParticleTypes.CHERRY_LEAVES, x, y, z, 0.0, 0.015, 0.0);
        }
    }
}
