package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.artifact.ArtifactData;
import com.qingning.aura_recovery.artifact.InstrumentClientBridge;
import com.qingning.aura_recovery.block.entity.custom.GuqinBlockEntity;
import com.qingning.aura_recovery.item.custom.GuqinItem;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootWorldContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * 1×2 可放置立体【古琴】方块：
 * <ul>
 *   <li>遵循现实古琴形制：岳山琴首在抚琴者右手侧（HEAD），焦尾冠角向左延展一格（TAIL）；</li>
 *   <li>摆在 1×2【木案】或亭台石桌前，盘坐于蒲团上面对古琴右键即可开启无遮挡底栏抚琴；</li>
 *   <li>潜行空手右键或敲碎任意一端均可无损收回整张古琴（完整保留品阶、灵韵、铭纹与题铭赐名！）。</li>
 * </ul>
 */
public class GuqinBlock extends BlockWithEntity {

    public static final MapCodec<GuqinBlock> CODEC = createCodec(GuqinBlock::new);
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty TAIL = BooleanProperty.of("tail");

    private static final VoxelShape SHAPE_NS = Block.createCuboidShape(0.0, 0.0, 3.2, 16.0, 4.2, 12.8);
    private static final VoxelShape SHAPE_EW = Block.createCuboidShape(3.2, 0.0, 0.0, 12.8, 4.2, 16.0);

    public GuqinBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(TAIL, false));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, TAIL);
    }

    /** 面向抚琴者（FACING 指向抚琴者）时，琴尾向抚琴者左手方向（FACING.rotateYClockwise()）延伸一格。 */
    public static Direction tailDirection(Direction facing) {
        return facing.rotateYClockwise();
    }

    public static BlockPos getHeadPos(BlockPos pos, BlockState state) {
        return state.get(TAIL) ? pos.offset(tailDirection(state.get(FACING)).getOpposite()) : pos;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return state.get(TAIL) ? null : new GuqinBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        Direction f = state.get(FACING);
        return (f == Direction.NORTH || f == Direction.SOUTH) ? SHAPE_NS : SHAPE_EW;
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        Direction facing = ctx.getHorizontalPlayerFacing().getOpposite();
        BlockPos headPos = ctx.getBlockPos();
        BlockPos tailPos = headPos.offset(tailDirection(facing));
        World world = ctx.getWorld();
        if (!world.getBlockState(tailPos).canReplace(ctx) || !world.getWorldBorder().contains(tailPos)) {
            return null;
        }
        if (!hasSupportBelow(world, headPos) || !hasSupportBelow(world, tailPos)) {
            return null;
        }
        return getDefaultState().with(FACING, facing).with(TAIL, false);
    }

    private static boolean hasSupportBelow(WorldView world, BlockPos pos) {
        BlockPos below = pos.down();
        return world.getBlockState(below).isSideSolidFullSquare(world, below, Direction.UP);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);
        if (!world.isClient()) {
            BlockPos tailPos = pos.offset(tailDirection(state.get(FACING)));
            world.setBlockState(tailPos, state.with(TAIL, true), Block.NOTIFY_ALL);
            if (world.getBlockEntity(pos) instanceof GuqinBlockEntity be) {
                String custom = itemStack.contains(net.minecraft.component.DataComponentTypes.CUSTOM_NAME)
                        ? itemStack.getName().getString()
                        : "";
                be.setFromItem(GuqinItem.getData(itemStack), custom);
            }
        }
    }

    @Override
    protected BlockState getStateForNeighborUpdate(
            BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos,
            Direction direction, BlockPos neighborPos, BlockState neighborState, Random random) {
        if (direction == Direction.DOWN && !hasSupportBelow(world, pos)) {
            return Blocks.AIR.getDefaultState();
        }
        Direction partnerDir = state.get(TAIL)
                ? tailDirection(state.get(FACING)).getOpposite()
                : tailDirection(state.get(FACING));
        if (direction == partnerDir) {
            if (!neighborState.isOf(this) || neighborState.get(TAIL) == state.get(TAIL)) {
                return Blocks.AIR.getDefaultState();
            }
        }
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient()) {
            BlockPos headPos = getHeadPos(pos, state);
            if (state.get(TAIL)) {
                BlockState headState = world.getBlockState(headPos);
                if (headState.isOf(this) && !headState.get(TAIL)) {
                    if (!player.isCreative() && world.getBlockEntity(headPos) instanceof GuqinBlockEntity be) {
                        ItemStack drop = GuqinItem.createStackWithCustomName(be.getArtifactData(), be.getCustomName());
                        ItemScatterer.spawn(world, headPos.getX() + 0.5, headPos.getY() + 0.25, headPos.getZ() + 0.5, drop);
                    }
                    world.setBlockState(headPos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
                }
            }
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                         PlayerEntity player, net.minecraft.util.Hand hand, BlockHitResult hit) {
        if (stack.isOf(com.qingning.aura_recovery.item.ModItems.SPIRIT_BRUSH)
                || stack.isOf(com.qingning.aura_recovery.item.ModItems.BRUSH_INKSTONE)) {
            BlockPos headPos = getHeadPos(pos, state);
            if (!world.isClient() && player instanceof net.minecraft.server.network.ServerPlayerEntity sp
                    && world.getBlockEntity(headPos) instanceof GuqinBlockEntity be) {
                com.qingning.aura_recovery.artifact.ArtisanManager.promptRenamePlacedGuqin(sp, headPos, be);
            }
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        BlockPos headPos = getHeadPos(pos, state);

        // 潜行空手右键：优雅收琴入怀
        if (player.isSneaking() && player.getMainHandStack().isEmpty()) {
            if (!world.isClient()) {
                ArtifactData data = ArtifactData.DEFAULT;
                String name = "";
                if (world.getBlockEntity(headPos) instanceof GuqinBlockEntity be) {
                    data = be.getArtifactData();
                    name = be.getCustomName();
                }
                if (!player.isCreative()) {
                    ItemStack stack = GuqinItem.createStackWithCustomName(data, name);
                    if (!player.getInventory().insertStack(stack)) {
                        ItemScatterer.spawn(world, headPos.getX() + 0.5, headPos.getY() + 0.25, headPos.getZ() + 0.5, stack);
                    }
                }
                BlockPos tailPos = headPos.offset(tailDirection(state.get(FACING)));
                world.setBlockState(tailPos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
                world.setBlockState(headPos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
                world.playSound(null, headPos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.BLOCKS, 0.8F, 1.1F);
            }
            return ActionResult.SUCCESS;
        }

        // 普通右键：展开无遮挡底栏抚琴！
        if (world.isClient()) {
            ArtifactData data = ArtifactData.DEFAULT;
            if (world.getBlockEntity(headPos) instanceof GuqinBlockEntity be) {
                data = be.getArtifactData();
            }
            InstrumentClientBridge.openPlacedGuqinScreen(headPos, data);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    protected ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state, boolean includeData) {
        BlockPos headPos = getHeadPos(pos, state);
        if (world.getBlockEntity(headPos) instanceof GuqinBlockEntity be) {
            return GuqinItem.createStackWithCustomName(be.getArtifactData(), be.getCustomName());
        }
        return GuqinItem.createStackWithCustomName(ArtifactData.DEFAULT, "");
    }

    @Override
    protected List<ItemStack> getDroppedStacks(BlockState state, LootWorldContext.Builder builder) {
        if (state.get(TAIL)) {
            return List.of();
        }
        BlockEntity be = builder.getOptional(LootContextParameters.BLOCK_ENTITY);
        if (be instanceof GuqinBlockEntity gbe) {
            return List.of(GuqinItem.createStackWithCustomName(gbe.getArtifactData(), gbe.getCustomName()));
        }
        return List.of(GuqinItem.createStackWithCustomName(ArtifactData.DEFAULT, ""));
    }
}
