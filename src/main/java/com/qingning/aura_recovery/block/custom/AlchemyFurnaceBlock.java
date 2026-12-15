package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.block.entity.custom.AlchemyFurnaceBlockEntity;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

/**
 * 3×3×3 紫金八卦炼丹炉（功能性多方块结构）：
 * <ul>
 *   <li>占地 3×3×3 共 27 格（{@code px/py/pz ∈ [0..2]}），几何中心 {@code (1, 1, 1)} 持有 {@link AlchemyFurnaceBlockEntity} 并渲染完整 48×48×48 丹炉；</li>
 *   <li>右键 27 格中任意一格都会打开中心炼丹炉 HUD，并在有人打开界面时自动掀开炉盖（{@code OPEN = true}）；</li>
 *   <li>正面 {@code FACING} 方向设有出丹口，炼丹完成时自动弹出成品丹药。</li>
 * </ul>
 */
public class AlchemyFurnaceBlock extends BlockWithEntity {

    public static final MapCodec<AlchemyFurnaceBlock> CODEC = createCodec(AlchemyFurnaceBlock::new);
    public static final EnumProperty<Direction> FACING = HorizontalFacingBlock.FACING;
    public static final IntProperty PART_X = IntProperty.of("px", 0, 2);
    public static final IntProperty PART_Y = IntProperty.of("py", 0, 2);
    public static final IntProperty PART_Z = IntProperty.of("pz", 0, 2);
    public static final BooleanProperty OPEN = BooleanProperty.of("open");
    public static final BooleanProperty LIT = Properties.LIT;

    public AlchemyFurnaceBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(PART_X, 1)
                .with(PART_Y, 0)
                .with(PART_Z, 1)
                .with(OPEN, false)
                .with(LIT, false));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART_X, PART_Y, PART_Z, OPEN, LIT);
    }

    public static boolean isCenter(BlockState state) {
        return state.get(PART_X) == 1 && state.get(PART_Y) == 1 && state.get(PART_Z) == 1;
    }

    public static BlockPos findCenter(BlockPos pos, BlockState state) {
        return pos.add(1 - state.get(PART_X), 1 - state.get(PART_Y), 1 - state.get(PART_Z));
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected int getOpacity(BlockState state) {
        return 0;
    }

    @Override
    protected boolean isTransparent(BlockState state) {
        return true;
    }

    @Override
    protected float getAmbientOcclusionLightLevel(BlockState state, BlockView world, BlockPos pos) {
        return 1.0F;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return isCenter(state) ? new AlchemyFurnaceBlockEntity(pos, state) : null;
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient() || !isCenter(state)) {
            return null;
        }
        return validateTicker(type, ModBlockEntities.ALCHEMY_FURNACE,
                (w, p, s, be) -> be.tick(w, p, s));
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        Direction facing = ctx.getHorizontalPlayerFacing().getOpposite();
        BlockPos baseCenter = ctx.getBlockPos();
        World world = ctx.getWorld();

        // 检查 3×3×3 共 27 格空间是否全部可放置
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy <= 2; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos target = baseCenter.add(dx, dy, dz);
                    if (!world.isInBuildLimit(target) || !world.getBlockState(target).canReplace(ctx)) {
                        return null;
                    }
                }
            }
        }
        return this.getDefaultState()
                .with(FACING, facing)
                .with(PART_X, 1)
                .with(PART_Y, 0)
                .with(PART_Z, 1)
                .with(OPEN, false)
                .with(LIT, false);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);
        if (world.isClient()) {
            return;
        }
        Direction facing = state.get(FACING);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy <= 2; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    BlockPos target = pos.add(dx, dy, dz);
                    world.setBlockState(target, this.getDefaultState()
                            .with(FACING, facing)
                            .with(PART_X, dx + 1)
                            .with(PART_Y, dy)
                            .with(PART_Z, dz + 1)
                            .with(OPEN, false)
                            .with(LIT, false), Block.NOTIFY_ALL);
                }
            }
        }
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient()) {
            BlockPos center = findCenter(pos, state);
            BlockEntity be = world.getBlockEntity(center);
            if (be instanceof NamedScreenHandlerFactory factory) {
                player.openHandledScreen(factory);
            }
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient()) {
            BlockPos center = findCenter(pos, state);
            boolean brokenCenter = isCenter(state);

            // 散落中心炼丹炉的 9 格物品
            BlockEntity be = world.getBlockEntity(center);
            if (be instanceof AlchemyFurnaceBlockEntity furnace) {
                ItemScatterer.spawn(world, center, furnace);
            }

            // 拆除其余 26 格
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos target = center.add(dx, dy, dz);
                        if (target.equals(pos)) {
                            continue;
                        }
                        if (world.getBlockState(target).isOf(this)) {
                            world.setBlockState(target, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
                        }
                    }
                }
            }
            if (!brokenCenter && !player.isCreative()) {
                dropStack(world, pos, new ItemStack(this));
            }
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (!isCenter(state)) {
            return;
        }
        if (state.get(LIT)) {
            // 底部火膛火焰与烟雾
            double fx = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.9;
            double fy = pos.getY() - 0.35;
            double fz = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.9;
            world.addParticleClient(ParticleTypes.FLAME, fx, fy, fz, 0.0, 0.02, 0.0);
            world.addParticleClient(ParticleTypes.SMOKE, fx, fy + 0.1, fz, 0.0, 0.03, 0.0);

            // 炉顶丹气灵雾
            if (random.nextInt(2) == 0) {
                world.addParticleClient(new SpiritAuraParticleEffect(0x6EEAD6),
                        pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.6,
                        pos.getY() + 1.55,
                        pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.6,
                        0.0, 0.04, 0.0);
            }
        } else if (state.get(OPEN) && random.nextInt(3) == 0) {
            world.addParticleClient(new SpiritAuraParticleEffect(0x8FECE0),
                    pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5,
                    pos.getY() + 0.7,
                    pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5,
                    0.0, 0.03, 0.0);
        }
    }
}
