package com.qingning.aura_recovery.block.custom;

import net.minecraft.block.BlockState;
import net.minecraft.block.LilyPadBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * 云梦夜光莲叶：
 * 漂浮于水面的可踩踏宽大莲叶，自然以 2×2 或 3×3 成片舒展，
 * 每片大莲叶上有概率绽放至多一朵「夜光莲」，花叶可独立采集与摆放。
 */
public class NightLotusPadBlock extends LilyPadBlock {

    private static final VoxelShape SHAPE = createCuboidShape(0.0, 0.0, 0.0, 16.0, 1.5, 16.0);

    public NightLotusPadBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    public void onSteppedOn(World world, BlockPos pos, BlockState state, Entity entity) {
        if (world.isClient() && world.getRandom().nextInt(10) == 0) {
            world.addParticleClient(ParticleTypes.SPLASH,
                    entity.getX() + (world.getRandom().nextDouble() - 0.5) * 0.4,
                    pos.getY() + 0.12,
                    entity.getZ() + (world.getRandom().nextDouble() - 0.5) * 0.4,
                    0.0, 0.035, 0.0);
        }
        super.onSteppedOn(world, pos, state, entity);
    }
}
