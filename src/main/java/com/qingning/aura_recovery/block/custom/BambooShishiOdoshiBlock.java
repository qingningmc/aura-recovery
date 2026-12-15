package com.qingning.aura_recovery.block.custom;

import com.qingning.aura_recovery.cultivation.CultivationData;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.List;

/**
 * 幽篁「竹泉惊鹿」（添水竹筒）：
 * 东方园林雅趣水景。靠水摆放或右键触发后会定时倾倒发出清脆“咔嗒”竹击声，
 * 令周身 8 格内修士静心安神、微增丹田灵气回复。
 */
public class BambooShishiOdoshiBlock extends Block {

    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty TIPPED = BooleanProperty.of("tipped");
    private static final VoxelShape SHAPE = createCuboidShape(2.0, 0.0, 2.0, 14.0, 12.0, 14.0);

    public BambooShishiOdoshiBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(TIPPED, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, TIPPED);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return this.getDefaultState()
                .with(FACING, ctx.getHorizontalPlayerFacing().getOpposite())
                .with(TIPPED, false);
    }

    @Override
    protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!world.isClient() && !oldState.isOf(this)) {
            world.scheduleBlockTick(pos, this, 100);
        }
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient()) {
            triggerTip((ServerWorld) world, pos, state);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (state.get(TIPPED)) {
            // 回弹复位并敲石发出清脆竹击声
            world.setBlockState(pos, state.with(TIPPED, false), Block.NOTIFY_ALL);
            world.playSound(null, pos, SoundEvents.BLOCK_BAMBOO_WOOD_PLACE, SoundCategory.BLOCKS, 0.85F, 1.35F);
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), SoundCategory.BLOCKS, 0.5F, 0.9F);
            List<ServerPlayerEntity> nearby = world.getEntitiesByClass(ServerPlayerEntity.class,
                    new Box(pos).expand(8.0), p -> true);
            for (ServerPlayerEntity sp : nearby) {
                CultivationData.setQi(sp, CultivationData.qi(sp) + 1.0);
            }
            world.scheduleBlockTick(pos, this, 120 + random.nextInt(40));
        } else {
            // 附近 3 格内有水时自动倾倒，无水则静静等待下次检测
            if (hasNearbyWater(world, pos)) {
                triggerTip(world, pos, state);
            } else {
                world.scheduleBlockTick(pos, this, 120);
            }
        }
    }

    private void triggerTip(ServerWorld world, BlockPos pos, BlockState state) {
        world.setBlockState(pos, state.with(TIPPED, true), Block.NOTIFY_ALL);
        world.playSound(null, pos, SoundEvents.ENTITY_GENERIC_SPLASH, SoundCategory.BLOCKS, 0.35F, 1.4F);
        world.spawnParticles(ParticleTypes.SPLASH,
                pos.getX() + 0.5, pos.getY() + 0.45, pos.getZ() + 0.5,
                6, 0.2, 0.1, 0.2, 0.05);
        world.scheduleBlockTick(pos, this, 14);
    }

    private static boolean hasNearbyWater(World world, BlockPos pos) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (world.getBlockState(pos.add(dx, dy, dz)).isOf(Blocks.WATER)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
