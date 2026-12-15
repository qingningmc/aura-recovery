package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import org.jspecify.annotations.Nullable;

/**
 * 竖向智能连接古建柱子（如朱红漆木柱、汉白玉雕花柱）：
 * 柱身向内收细为 12×16×12；多根竖叠时仅最底层带 16×3×16 柱础底座、最顶层带 16×3×16 柱头，中段为连续纯净柱身。
 */
public class ConnectedPillarBlock extends Block {

    public static final MapCodec<ConnectedPillarBlock> CODEC = createCodec(ConnectedPillarBlock::new);
    public static final EnumProperty<VerticalPart> PART = EnumProperty.of("part", VerticalPart.class);

    private static final VoxelShape SHAFT = Block.createCuboidShape(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);
    private static final VoxelShape BASE = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 3.0, 16.0);
    private static final VoxelShape CAPITAL = Block.createCuboidShape(0.0, 13.0, 0.0, 16.0, 16.0, 16.0);

    private static final VoxelShape SHAPE_SINGLE = VoxelShapes.union(SHAFT, BASE, CAPITAL);
    private static final VoxelShape SHAPE_BOTTOM = VoxelShapes.union(SHAFT, BASE);
    private static final VoxelShape SHAPE_TOP = VoxelShapes.union(SHAFT, CAPITAL);

    public ConnectedPillarBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState().with(PART, VerticalPart.SINGLE));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return switch (state.get(PART)) {
            case SINGLE -> SHAPE_SINGLE;
            case BOTTOM -> SHAPE_BOTTOM;
            case TOP -> SHAPE_TOP;
            case MIDDLE -> SHAFT;
        };
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        WorldView world = ctx.getWorld();
        BlockPos pos = ctx.getBlockPos();
        boolean above = world.getBlockState(pos.up()).isOf(this);
        boolean below = world.getBlockState(pos.down()).isOf(this);
        return this.getDefaultState().with(PART, VerticalPart.compute(above, below));
    }

    @Override
    protected BlockState getStateForNeighborUpdate(
            BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos,
            Direction direction, BlockPos neighborPos, BlockState neighborState, Random random) {
        if (direction == Direction.UP || direction == Direction.DOWN) {
            boolean above = world.getBlockState(pos.up()).isOf(this);
            boolean below = world.getBlockState(pos.down()).isOf(this);
            return state.with(PART, VerticalPart.compute(above, below));
        }
        return state;
    }
}
