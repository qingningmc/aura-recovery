package com.qingning.aura_recovery.block.custom;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import org.jetbrains.annotations.Nullable;

/**
 * 云梦垂柳丝：
 * <ul>
 *   <li>无碰撞箱（{@code noCollision}）且不加入 {@code CLIMBABLE} 标签，玩家可自由穿过且绝不触发攀爬；</li>
 *   <li>自带 {@link #TIP} 属性：下方没有继续垂挂同类柳丝时自动切换为轻盈收尖的垂梢形态；</li>
 *   <li>可悬挂在任意树叶、完整方块底部或上一节垂柳丝之下，上方支撑消失时自动随之脱落。</li>
 * </ul>
 */
public class SpiritWillowVinesBlock extends Block {

    public static final BooleanProperty TIP = BooleanProperty.of("tip");
    private static final VoxelShape SHAPE = Block.createCuboidShape(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);

    public SpiritWillowVinesBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState().with(TIP, true));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(TIP);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        BlockPos abovePos = pos.up();
        BlockState aboveState = world.getBlockState(abovePos);
        return aboveState.isOf(this)
                || aboveState.isIn(BlockTags.LEAVES)
                || aboveState.isSideSolidFullSquare(world, abovePos, Direction.DOWN);
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState below = ctx.getWorld().getBlockState(ctx.getBlockPos().down());
        return this.getDefaultState().with(TIP, !below.isOf(this));
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView,
                                                     BlockPos pos, Direction direction, BlockPos neighborPos,
                                                     BlockState neighborState, Random random) {
        if (direction == Direction.UP && !state.canPlaceAt(world, pos)) {
            return Blocks.AIR.getDefaultState();
        }
        if (direction == Direction.DOWN) {
            return state.with(TIP, !neighborState.isOf(this));
        }
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }
}
