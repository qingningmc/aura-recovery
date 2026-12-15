package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.entity.custom.SpiritSmelterBlockEntity;
import com.qingning.aura_recovery.item.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import org.jspecify.annotations.Nullable;

/**
 * 玄石炉砖：用于搭建 3×3×3 多方块炼器熔炉的耐火玄石砌块。
 * 成阵后（{@code FORMED = true}）自动按底/中/顶三层融合为带青铜包边底座、地火八卦炉腹与挑檐炉冠的一体化巨炉！
 */
public class SpiritFurnaceBricksBlock extends Block {

    public static final MapCodec<SpiritFurnaceBricksBlock> CODEC = createCodec(SpiritFurnaceBricksBlock::new);
    public static final BooleanProperty FORMED = BooleanProperty.of("formed");
    public static final EnumProperty<VerticalPart> PART = EnumProperty.of("part", VerticalPart.class);

    public SpiritFurnaceBricksBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FORMED, false)
                .with(PART, VerticalPart.SINGLE));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FORMED, PART);
    }

    private static boolean isMultiblockMember(BlockState st) {
        return st.isOf(ModBlocks.SPIRIT_FURNACE_BRICKS)
                || st.isOf(ModBlocks.SPIRIT_SMELTER)
                || st.isOf(ModBlocks.QUENCHING_POOL);
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        WorldView world = ctx.getWorld();
        BlockPos pos = ctx.getBlockPos();
        boolean above = isMultiblockMember(world.getBlockState(pos.up()));
        boolean below = isMultiblockMember(world.getBlockState(pos.down()));
        return getDefaultState().with(PART, VerticalPart.compute(above, below));
    }

    @Override
    protected BlockState getStateForNeighborUpdate(
            BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos,
            Direction direction, BlockPos neighborPos, BlockState neighborState, Random random) {
        if (direction == Direction.UP || direction == Direction.DOWN) {
            boolean above = isMultiblockMember(world.getBlockState(pos.up()));
            boolean below = isMultiblockMember(world.getBlockState(pos.down()));
            return state.with(PART, VerticalPart.compute(above, below));
        }
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                         PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (stack.isOf(ModItems.REFINING_HAMMER)) {
            if (!world.isClient()) {
                SpiritSmelterBlock.tryFormNearbyMultiblock(world, pos, player);
            }
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (state.get(FORMED)) {
            if (!world.isClient()) {
                for (int dy = -2; dy <= 0; dy++) {
                    for (int dx = -2; dx <= 2; dx++) {
                        for (int dz = -2; dz <= 2; dz++) {
                            if (world.getBlockEntity(pos.add(dx, dy, dz)) instanceof SpiritSmelterBlockEntity smelter && smelter.isFormed()) {
                                player.openHandledScreen(smelter);
                                return ActionResult.SUCCESS;
                            }
                        }
                    }
                }
            }
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }
}
