package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.enums.StairShape;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import org.jspecify.annotations.Nullable;

/**
 * 中式古建斜瓦方块（支持类似原版楼梯的 5 态自动内外转角连接）：
 * <ul>
 *   <li>{@code FACING} 指向低端滴水檐口方向（高端屋脊位于 {@code FACING.getOpposite()}）；</li>
 *   <li>{@code SHAPE} 根据相邻斜瓦自动切换 {@code straight / outer_left / outer_right / inner_left / inner_right}，
 *       轻松铺出庑殿顶、歇山顶、攒尖亭与 L 形院落天沟。</li>
 * </ul>
 */
public class SlopedRoofTileBlock extends HorizontalFacingBlock {

    public static final MapCodec<SlopedRoofTileBlock> CODEC = createCodec(SlopedRoofTileBlock::new);
    public static final EnumProperty<StairShape> SHAPE = Properties.STAIR_SHAPE;

    private static final VoxelShape BASE_SHAPE = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 14.0, 16.0);

    public SlopedRoofTileBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(SHAPE, StairShape.STRAIGHT));
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, SHAPE);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return BASE_SHAPE;
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        Direction facing = ctx.getHorizontalPlayerFacing().getOpposite();
        BlockState state = this.getDefaultState().with(FACING, facing);
        return state.with(SHAPE, getSlopedShape(state, ctx.getWorld(), ctx.getBlockPos()));
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView,
                                                   BlockPos pos, Direction direction, BlockPos neighborPos,
                                                   BlockState neighborState, Random random) {
        if (direction.getAxis().isHorizontal()) {
            return state.with(SHAPE, getSlopedShape(state, world, pos));
        }
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    private static StairShape getSlopedShape(BlockState state, BlockView world, BlockPos pos) {
        Direction facing = state.get(FACING);

        // 1. 外转角检测：检查高端（屋脊侧 = facing.getOpposite()）相邻的斜瓦
        //    注意：本方块的 FACING 指向低端檐口，所以 backFacing 指向空旷外侧，
        //    检查 pos.offset(backFacing) 是否不同向，这样沿屋檐继续延长铺设时转角永远不会丢失！
        BlockState backState = world.getBlockState(pos.offset(facing.getOpposite()));
        if (isSlopedTile(backState)) {
            Direction backFacing = backState.get(FACING);
            if (backFacing.getAxis() != facing.getAxis() && isDifferentOrientation(state, world, pos, backFacing)) {
                if (backFacing == facing.rotateYCounterclockwise()) {
                    return StairShape.OUTER_LEFT;
                }
                return StairShape.OUTER_RIGHT;
            }
        }

        // 2. 内转角检测：检查低端（檐口侧 = facing）相邻的斜瓦
        //    同理检查 pos.offset(frontFacing.getOpposite())，沿内拐角继续续铺时稳定保持内转角！
        BlockState frontState = world.getBlockState(pos.offset(facing));
        if (isSlopedTile(frontState)) {
            Direction frontFacing = frontState.get(FACING);
            if (frontFacing.getAxis() != facing.getAxis() && isDifferentOrientation(state, world, pos, frontFacing.getOpposite())) {
                if (frontFacing == facing.rotateYCounterclockwise()) {
                    return StairShape.INNER_LEFT;
                }
                return StairShape.INNER_RIGHT;
            }
        }

        return StairShape.STRAIGHT;
    }

    private static boolean isDifferentOrientation(BlockState state, BlockView world, BlockPos pos, Direction dir) {
        BlockState neighbor = world.getBlockState(pos.offset(dir));
        return !isSlopedTile(neighbor) || neighbor.get(FACING) != state.get(FACING);
    }

    public static boolean isSlopedTile(BlockState state) {
        return state.getBlock() instanceof SlopedRoofTileBlock;
    }

    @Override
    protected BlockState mirror(BlockState state, BlockMirror mirror) {
        Direction facing = state.get(FACING);
        StairShape shape = state.get(SHAPE);
        switch (mirror) {
            case LEFT_RIGHT -> {
                if (facing.getAxis() == Direction.Axis.Z) {
                    return switch (shape) {
                        case INNER_LEFT -> state.rotate(net.minecraft.util.BlockRotation.CLOCKWISE_180).with(SHAPE, StairShape.INNER_RIGHT);
                        case INNER_RIGHT -> state.rotate(net.minecraft.util.BlockRotation.CLOCKWISE_180).with(SHAPE, StairShape.INNER_LEFT);
                        case OUTER_LEFT -> state.rotate(net.minecraft.util.BlockRotation.CLOCKWISE_180).with(SHAPE, StairShape.OUTER_RIGHT);
                        case OUTER_RIGHT -> state.rotate(net.minecraft.util.BlockRotation.CLOCKWISE_180).with(SHAPE, StairShape.OUTER_LEFT);
                        default -> state.rotate(net.minecraft.util.BlockRotation.CLOCKWISE_180);
                    };
                }
            }
            case FRONT_BACK -> {
                if (facing.getAxis() == Direction.Axis.X) {
                    return switch (shape) {
                        case INNER_LEFT -> state.rotate(net.minecraft.util.BlockRotation.CLOCKWISE_180).with(SHAPE, StairShape.INNER_LEFT);
                        case INNER_RIGHT -> state.rotate(net.minecraft.util.BlockRotation.CLOCKWISE_180).with(SHAPE, StairShape.INNER_RIGHT);
                        case OUTER_LEFT -> state.rotate(net.minecraft.util.BlockRotation.CLOCKWISE_180).with(SHAPE, StairShape.OUTER_RIGHT);
                        case OUTER_RIGHT -> state.rotate(net.minecraft.util.BlockRotation.CLOCKWISE_180).with(SHAPE, StairShape.OUTER_LEFT);
                        default -> state.rotate(net.minecraft.util.BlockRotation.CLOCKWISE_180);
                    };
                }
            }
            default -> {}
        }
        return super.mirror(state, mirror);
    }
}
