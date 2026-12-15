package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.block.entity.custom.SpiritMineralBlockEntity;
import com.qingning.aura_recovery.cultivation.SpiritStoneData;
import com.qingning.aura_recovery.cultivation.SpiritStoneSize;
import com.qingning.aura_recovery.item.custom.SpiritMineralBlockItem;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.Waterloggable;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootWorldContext;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * 3 阶段 3D 灵石晶体簇（支持六向贴面生长、含水与方块实体定色）：
 * <ul>
 *   <li>{@code stage=0}：幼晶芽（挖掘掉落 1 颗灵石碎晶）；</li>
 *   <li>{@code stage=1}：中晶簇（挖掘掉落 1~2 颗灵石碎晶）；</li>
 *   <li>{@code stage=2}：成熟灵晶簇（精准采集掉落保留元素色泽的晶簇本体，普通挖掘掉落对应灵石/棱灵石！）。</li>
 * </ul>
 */
public class SpiritCrystalClusterBlock extends Block implements Waterloggable, BlockEntityProvider {

    public static final MapCodec<SpiritCrystalClusterBlock> CODEC = createCodec(SpiritCrystalClusterBlock::new);
    public static final EnumProperty<Direction> FACING = Properties.FACING;
    public static final IntProperty STAGE = IntProperty.of("stage", 0, 2);
    public static final BooleanProperty WATERLOGGED = Properties.WATERLOGGED;

    private static final VoxelShape UP_0 = Block.createCuboidShape(4, 0, 4, 12, 6, 12);
    private static final VoxelShape UP_1 = Block.createCuboidShape(3, 0, 3, 13, 10, 13);
    private static final VoxelShape UP_2 = Block.createCuboidShape(2, 0, 2, 14, 14, 14);
    private static final VoxelShape DOWN_SHAPE = Block.createCuboidShape(2, 2, 2, 14, 16, 14);
    private static final VoxelShape NORTH_SHAPE = Block.createCuboidShape(2, 2, 2, 14, 14, 16);
    private static final VoxelShape SOUTH_SHAPE = Block.createCuboidShape(2, 2, 0, 14, 14, 14);
    private static final VoxelShape EAST_SHAPE = Block.createCuboidShape(0, 2, 2, 14, 14, 14);
    private static final VoxelShape WEST_SHAPE = Block.createCuboidShape(2, 2, 2, 16, 14, 14);

    public SpiritCrystalClusterBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FACING, Direction.UP)
                .with(STAGE, 2)
                .with(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritMineralBlockEntity(pos, state);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, STAGE, WATERLOGGED);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.get(WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(state);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        Direction dir = state.get(FACING);
        int stage = state.get(STAGE);
        return switch (dir) {
            case UP -> stage == 0 ? UP_0 : (stage == 1 ? UP_1 : UP_2);
            case DOWN -> DOWN_SHAPE;
            case NORTH -> NORTH_SHAPE;
            case SOUTH -> SOUTH_SHAPE;
            case EAST -> EAST_SHAPE;
            case WEST -> WEST_SHAPE;
        };
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        boolean water = ctx.getWorld().getFluidState(ctx.getBlockPos()).getFluid() == Fluids.WATER;
        return this.getDefaultState()
                .with(FACING, ctx.getSide())
                .with(STAGE, 2)
                .with(WATERLOGGED, water);
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        Direction dir = state.get(FACING);
        BlockPos supportPos = pos.offset(dir.getOpposite());
        return world.getBlockState(supportPos).isSideSolidFullSquare(world, supportPos, dir);
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView,
                                                   BlockPos pos, Direction direction, BlockPos neighborPos,
                                                   BlockState neighborState, Random random) {
        if (direction == state.get(FACING).getOpposite() && !state.canPlaceAt(world, pos)) {
            return net.minecraft.block.Blocks.AIR.getDefaultState();
        }
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return state.get(STAGE) < 2;
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        int stage = state.get(STAGE);
        if (stage < 2 && random.nextInt(6) == 0) {
            world.setBlockState(pos, state.with(STAGE, stage + 1), Block.NOTIFY_ALL);
        }
    }

    @Override
    protected ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state, boolean includeData) {
        if (world.getBlockEntity(pos) instanceof SpiritMineralBlockEntity be) {
            return SpiritMineralBlockItem.createStack(this, be.getEffectiveData(), 1);
        }
        return SpiritMineralBlockItem.createStack(this, SpiritStoneData.PURE_DEFAULT, 1);
    }

    private static boolean hasSilkTouch(ServerWorld world, @Nullable ItemStack tool) {
        if (tool == null || tool.isEmpty()) {
            return false;
        }
        var enchLookup = world.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT);
        return EnchantmentHelper.getLevel(enchLookup.getOrThrow(Enchantments.SILK_TOUCH), tool) > 0;
    }

    private static SpiritStoneData resolveDropStoneData(ServerWorld world, BlockPos pos, Random random,
                                                        @Nullable SpiritMineralBlockEntity mineral, SpiritStoneSize size) {
        if (mineral != null && mineral.isInitialized()) {
            SpiritStoneData stored = mineral.getStoneData();
            return new SpiritStoneData(size, stored.grade(),
                    stored.gold(), stored.wood(), stored.water(), stored.fire(), stored.dirt());
        }
        return SpiritStoneData.rollRandom(world, pos, random, size);
    }

    @Override
    protected List<ItemStack> getDroppedStacks(BlockState state, LootWorldContext.Builder builder) {
        ServerWorld world = builder.getWorld();
        Vec3d origin = builder.getOptional(LootContextParameters.ORIGIN);
        BlockPos pos = origin != null ? BlockPos.ofFloored(origin) : BlockPos.ORIGIN;
        ItemStack tool = builder.getOptional(LootContextParameters.TOOL);
        BlockEntity be = builder.getOptional(LootContextParameters.BLOCK_ENTITY);
        SpiritMineralBlockEntity mineral = be instanceof SpiritMineralBlockEntity m ? m : null;

        int stage = state.get(STAGE);
        if (stage == 2 && hasSilkTouch(world, tool)) {
            SpiritStoneData clusterData = mineral != null
                    ? mineral.getEffectiveData()
                    : SpiritStoneData.PURE_DEFAULT;
            return List.of(SpiritMineralBlockItem.createStack(this, clusterData, 1));
        }

        Random random = world.getRandom();
        if (stage == 0) {
            return List.of(SpiritStoneItem.createStack(resolveDropStoneData(world, pos, random, mineral, SpiritStoneSize.SHARD), 1));
        }
        if (stage == 1) {
            int count = 1 + random.nextInt(2);
            return List.of(SpiritStoneItem.createStack(resolveDropStoneData(world, pos, random, mineral, SpiritStoneSize.SHARD), count));
        }
        SpiritStoneSize size = random.nextInt(100) < 35 ? SpiritStoneSize.PRISM : SpiritStoneSize.STANDARD;
        int count = size == SpiritStoneSize.PRISM ? 1 : (1 + random.nextInt(2));
        return List.of(SpiritStoneItem.createStack(resolveDropStoneData(world, pos, random, mineral, size), count));
    }

    @Override
    protected void onStacksDropped(BlockState state, ServerWorld world, BlockPos pos, ItemStack tool, boolean dropExperience) {
        super.onStacksDropped(state, world, pos, tool, dropExperience);
        if (dropExperience && state.get(STAGE) == 2 && !hasSilkTouch(world, tool)) {
            dropExperience(world, pos, 3 + world.getRandom().nextInt(4));
        }
    }
}
