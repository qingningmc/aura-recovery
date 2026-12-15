package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

/**
 * 3 格宽 × 2 格高古风红木山水大座屏（多方块结构）：
 * <ul>
 *   <li>{@code col=0,1,2} 分别代表左、中、右三列；{@code row=0,1} 代表下、上两层；</li>
 *   <li>中心底层（{@code col=1, row=0}）渲染完整 48×32 精雕座屏模型，其余 5 格提供精准薄片碰撞箱；</li>
 *   <li>破坏任意一格都会联动拆除整座 3×2 屏风且严格只掉落 1 份物品。</li>
 * </ul>
 */
public class AntiqueScreenBlock extends HorizontalFacingBlock {

    public static final MapCodec<AntiqueScreenBlock> CODEC = createCodec(AntiqueScreenBlock::new);
    public static final IntProperty COL = IntProperty.of("col", 0, 2);
    public static final IntProperty ROW = IntProperty.of("row", 0, 1);

    private static final VoxelShape SHAPE_NS = Block.createCuboidShape(0.0, 0.0, 5.5, 16.0, 16.0, 10.5);
    private static final VoxelShape SHAPE_EW = Block.createCuboidShape(5.5, 0.0, 0.0, 10.5, 16.0, 16.0);

    public AntiqueScreenBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(COL, 1)
                .with(ROW, 0));
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, COL, ROW);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        Direction facing = state.get(FACING);
        return (facing == Direction.NORTH || facing == Direction.SOUTH) ? SHAPE_NS : SHAPE_EW;
    }

    /** 根据朝向计算向右一格的水平方向（与模型 X+ 方向一致）。 */
    private static Direction rightDir(Direction facing) {
        return switch (facing) {
            case NORTH -> Direction.EAST;
            case SOUTH -> Direction.WEST;
            case EAST -> Direction.SOUTH;
            case WEST -> Direction.NORTH;
            default -> Direction.EAST;
        };
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        Direction facing = ctx.getHorizontalPlayerFacing().getOpposite();
        Direction right = rightDir(facing);
        BlockPos origin = ctx.getBlockPos();
        World world = ctx.getWorld();

        // 检查 3 宽 × 2 高共 6 格空间是否全部可放置
        for (int col = 0; col <= 2; col++) {
            for (int row = 0; row <= 1; row++) {
                BlockPos target = origin.offset(right, col - 1).up(row);
                if (!world.isInBuildLimit(target) || !world.getBlockState(target).canReplace(ctx)) {
                    return null;
                }
            }
        }
        return this.getDefaultState().with(FACING, facing).with(COL, 1).with(ROW, 0);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);
        if (world.isClient()) {
            return;
        }
        Direction facing = state.get(FACING);
        Direction right = rightDir(facing);
        for (int col = 0; col <= 2; col++) {
            for (int row = 0; row <= 1; row++) {
                if (col == 1 && row == 0) {
                    continue;
                }
                BlockPos target = pos.offset(right, col - 1).up(row);
                world.setBlockState(target, state.with(COL, col).with(ROW, row), Block.NOTIFY_ALL);
            }
        }
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient()) {
            Direction facing = state.get(FACING);
            Direction right = rightDir(facing);
            int curCol = state.get(COL);
            int curRow = state.get(ROW);
            BlockPos origin = pos.offset(right, 1 - curCol).down(curRow);

            // 若玩家破坏的不是中心底层格，则手动在非创造模式下补掉 1 个物品
            boolean brokenOrigin = (curCol == 1 && curRow == 0);
            for (int col = 0; col <= 2; col++) {
                for (int row = 0; row <= 1; row++) {
                    BlockPos target = origin.offset(right, col - 1).up(row);
                    if (target.equals(pos)) {
                        continue;
                    }
                    if (world.getBlockState(target).isOf(this)) {
                        world.setBlockState(target, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
                    }
                }
            }
            if (!brokenOrigin && !player.isCreative()) {
                dropStack(world, pos, new ItemStack(this));
            }
        }
        return super.onBreak(world, pos, state, player);
    }
}
