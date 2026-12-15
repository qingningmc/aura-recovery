package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

/**
 * 宗门石灯笼：传统中式多段石灯 3D 模型（支持落地立灯与屋檐悬挂两种形态），15 级照明并间歇飘散淡青灵火微粒。
 */
public class SectStoneLanternBlock extends Block {

    public static final MapCodec<SectStoneLanternBlock> CODEC = createCodec(SectStoneLanternBlock::new);
    public static final BooleanProperty HANGING = Properties.HANGING;

    private static final VoxelShape STANDING_SHAPE = VoxelShapes.union(
            Block.createCuboidShape(3.0, 0.0, 3.0, 13.0, 2.0, 13.0),
            Block.createCuboidShape(6.0, 2.0, 6.0, 10.0, 6.0, 10.0),
            Block.createCuboidShape(4.0, 6.0, 4.0, 12.0, 12.0, 12.0),
            Block.createCuboidShape(2.0, 12.0, 2.0, 14.0, 14.0, 14.0),
            Block.createCuboidShape(5.0, 14.0, 5.0, 11.0, 16.0, 11.0)
    );

    private static final VoxelShape HANGING_SHAPE = VoxelShapes.union(
            Block.createCuboidShape(4.0, 2.0, 4.0, 12.0, 8.0, 12.0),
            Block.createCuboidShape(2.0, 8.0, 2.0, 14.0, 10.0, 14.0),
            Block.createCuboidShape(5.0, 10.0, 5.0, 11.0, 12.0, 11.0),
            Block.createCuboidShape(7.0, 12.0, 7.0, 9.0, 16.0, 9.0)
    );

    public SectStoneLanternBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState().with(HANGING, false));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(HANGING);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(HANGING) ? HANGING_SHAPE : STANDING_SHAPE;
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        boolean hanging = ctx.getSide() == Direction.DOWN;
        return this.getDefaultState().with(HANGING, hanging);
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (random.nextInt(3) == 0) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.45;
            double y = pos.getY() + (state.get(HANGING) ? 0.45 : 0.65) + random.nextDouble() * 0.2;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.45;
            world.addParticleClient(new SpiritAuraParticleEffect(0x6EEAD6), x, y, z, 0.0, 0.015, 0.0);
        }
    }
}
