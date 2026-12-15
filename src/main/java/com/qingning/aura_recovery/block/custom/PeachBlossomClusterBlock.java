package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.block.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Fertilizable;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;

/**
 * 桃花花簇：照着原版粉红色花簇（1.21.11 里是 {@link net.minecraft.block.FlowerbedBlock}）做的，
 * 同样是"一片花瓣 + flower_amount(1..4) + facing 四朝向"，可以用骨粉扩散。
 *
 * 与粉红色花簇唯一的区别：<b>它可以长在桃花树叶上</b>。
 * 原版花簇只认 dirt/farmland 之类的支撑（PlantBlock#canPlantOnTop），
 * 所以"跟随桃花树叶生成"必须自定义一个 canPlantOnTop。
 */
public class PeachBlossomClusterBlock extends PlantBlock implements Fertilizable {

    public static final MapCodec<PeachBlossomClusterBlock> CODEC = createCodec(PeachBlossomClusterBlock::new);

    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final IntProperty FLOWER_AMOUNT = Properties.FLOWER_AMOUNT;

    /** 花瓣很薄，碰撞与轮廓都按贴地薄片处理即可。 */
    private static final VoxelShape SHAPE = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 2.0, 16.0);

    public PeachBlossomClusterBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH).with(FLOWER_AMOUNT, 1));
    }

    @Override
    public MapCodec<? extends PeachBlossomClusterBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, FLOWER_AMOUNT);
    }

    /** 支撑方块：原版规则（泥土类）之外，额外允许桃花树叶与普通桃叶。 */
    @Override
    protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return super.canPlantOnTop(floor, world, pos)
                || floor.isOf(ModBlocks.PEACH_BLOSSOM_LEAVES)
                || floor.isOf(ModBlocks.PEACH_LEAVES);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    /** 和原版一样：对着已有花簇右键可以继续叠，1..4。 */
    @Override
    protected boolean canReplace(BlockState state, ItemPlacementContext ctx) {
        return !ctx.shouldCancelInteraction() && ctx.getStack().isOf(this.asItem())
                ? state.get(FLOWER_AMOUNT) < 4
                : super.canReplace(state, ctx);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockState existing = ctx.getWorld().getBlockState(ctx.getBlockPos());
        if (existing.isOf(this)) {
            return existing.with(FLOWER_AMOUNT, Math.min(4, existing.get(FLOWER_AMOUNT) + 1));
        }
        return getDefaultState()
                .with(FACING, ctx.getHorizontalPlayerFacing().getOpposite())
                .with(FLOWER_AMOUNT, 1);
    }

    @Override
    public boolean isFertilizable(WorldView world, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public boolean canGrow(World world, Random random, BlockPos pos, BlockState state) {
        return true;
    }

    /** 骨粉：在附近找个能站住的位置再长一簇（不改变原簇的数量）。 */
    @Override
    public void grow(ServerWorld world, Random random, BlockPos pos, BlockState state) {
        for (int i = 0; i < 12; i++) {
            BlockPos target = pos.add(random.nextInt(5) - 2, random.nextInt(3) - 1, random.nextInt(5) - 2);
            BlockState targetState = world.getBlockState(target);
            if (targetState.isAir() && getDefaultState().canPlaceAt(world, target)) {
                world.setBlockState(target, getDefaultState()
                        .with(FACING, Direction.Type.HORIZONTAL.random(random))
                        .with(FLOWER_AMOUNT, 1 + random.nextInt(4)), Block.NOTIFY_ALL);
                return;
            }
        }
        // 没找到空地就尝试把本簇加满
        if (state.get(FLOWER_AMOUNT) < 4) {
            world.setBlockState(pos, state.with(FLOWER_AMOUNT, state.get(FLOWER_AMOUNT) + 1), Block.NOTIFY_ALL);
        }
    }
}
