package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.block.entity.custom.MedicinalBathTubBlockEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

/**
 * 2×2×2 灵药浴桶（体修核心锻体器物）：
 * <ul>
 *   <li>由 8 格（2×2×2）中空木桶组成，玩家可完整站入或坐入桶内浸泡药汤；</li>
 *   <li>下方 4 格任意位置生火（篝火/岩浆块/火焰/岩浆）即可加热熬汤；</li>
 *   <li>投入 3 桶水 + 药渣/灵草/淬体丹熬成 90 秒（1 分半）高浓药汤，泡澡期间需配合「药气冲关」主动导气炼骨！</li>
 * </ul>
 */
public class MedicinalBathTubBlock extends BlockWithEntity {

    public static final MapCodec<MedicinalBathTubBlock> CODEC = createCodec(MedicinalBathTubBlock::new);
    /** 0..7 编码 2×2×2 位置：dx = part & 1, dz = (part >> 1) & 1, dy = (part >> 2) & 1。0 为主控角。 */
    public static final IntProperty PART = IntProperty.of("part", 0, 7);

    private static final VoxelShape[] SHAPES = buildShapes();

    public MedicinalBathTubBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(PART, 0));
    }

    private static VoxelShape[] buildShapes() {
        VoxelShape[] arr = new VoxelShape[8];
        for (int p = 0; p < 8; p++) {
            int dx = p & 1;
            int dz = (p >> 1) & 1;
            int dy = (p >> 2) & 1;
            double topY = dy == 0 ? 16.0 : 14.0;
            VoxelShape shape = dy == 0 ? Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 3.0, 16.0) : VoxelShapes.empty();
            // 外侧 X 桶壁
            if (dx == 0) {
                shape = VoxelShapes.union(shape, Block.createCuboidShape(0.0, 0.0, 0.0, 2.5, topY, 16.0));
            } else {
                shape = VoxelShapes.union(shape, Block.createCuboidShape(13.5, 0.0, 0.0, 16.0, topY, 16.0));
            }
            // 外侧 Z 桶壁
            if (dz == 0) {
                shape = VoxelShapes.union(shape, Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, topY, 2.5));
            } else {
                shape = VoxelShapes.union(shape, Block.createCuboidShape(0.0, 0.0, 13.5, 16.0, topY, 16.0));
            }
            arr[p] = shape;
        }
        return arr;
    }

    public static BlockPos masterPos(BlockPos pos, BlockState state) {
        int p = state.get(PART);
        return pos.add(-(p & 1), -((p >> 2) & 1), -((p >> 1) & 1));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPES[state.get(PART)];
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPES[state.get(PART)];
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        BlockPos origin = ctx.getBlockPos();
        World world = ctx.getWorld();
        for (int p = 0; p < 8; p++) {
            BlockPos check = origin.add(p & 1, (p >> 2) & 1, (p >> 1) & 1);
            if (!world.getWorldBorder().contains(check) || !world.getBlockState(check).canReplace(ctx)) {
                return null;
            }
        }
        return getDefaultState().with(PART, 0);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);
        if (!world.isClient() && state.get(PART) == 0) {
            for (int p = 1; p < 8; p++) {
                BlockPos target = pos.add(p & 1, (p >> 2) & 1, (p >> 1) & 1);
                world.setBlockState(target, getDefaultState().with(PART, p), Block.NOTIFY_ALL);
            }
        }
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient()) {
            BlockPos master = masterPos(pos, state);
            boolean brokenMaster = state.get(PART) == 0;
            for (int p = 0; p < 8; p++) {
                BlockPos bp = master.add(p & 1, (p >> 2) & 1, (p >> 1) & 1);
                if (!bp.equals(pos) && world.getBlockState(bp).isOf(ModBlocks.MEDICINAL_BATH_TUB)) {
                    world.setBlockState(bp, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
                }
            }
            if (!brokenMaster && !player.isCreative()) {
                dropStack(world, pos, new ItemStack(this));
            }
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return state.get(PART) == 0 ? new MedicinalBathTubBlockEntity(pos, state) : null;
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient() || state.get(PART) != 0) {
            return null;
        }
        return validateTicker(type, ModBlockEntities.MEDICINAL_BATH_TUB, MedicinalBathTubBlockEntity::tick);
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                         PlayerEntity player, Hand hand, BlockHitResult hit) {
        BlockPos master = masterPos(pos, state);
        if (!(world.getBlockEntity(master) instanceof MedicinalBathTubBlockEntity tub)) {
            return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        }
        if (!world.isClient() && player instanceof ServerPlayerEntity sp) {
            if (tub.tryInteractWithItem(sp, stack, hand)) {
                return ActionResult.SUCCESS;
            }
        }
        return stack.isEmpty() ? ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION : ActionResult.SUCCESS;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        BlockPos master = masterPos(pos, state);
        if (!world.isClient() && player instanceof ServerPlayerEntity sp
                && world.getBlockEntity(master) instanceof MedicinalBathTubBlockEntity tub) {
            tub.handleEmptyHandInteract(sp);
        }
        return ActionResult.SUCCESS;
    }
}
