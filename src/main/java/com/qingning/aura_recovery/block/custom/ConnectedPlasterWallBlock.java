package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import org.jspecify.annotations.Nullable;

/**
 * 竖向智能连接古风粉墙：
 * 多层叠放时仅最底层带墙脚防潮暗影、最顶层带檐下阴影，中间层为无缝素白灰泥墙面。
 */
public class ConnectedPlasterWallBlock extends Block {

    public static final MapCodec<ConnectedPlasterWallBlock> CODEC = createCodec(ConnectedPlasterWallBlock::new);
    public static final EnumProperty<VerticalPart> PART = EnumProperty.of("part", VerticalPart.class);

    public ConnectedPlasterWallBlock(Settings settings) {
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
