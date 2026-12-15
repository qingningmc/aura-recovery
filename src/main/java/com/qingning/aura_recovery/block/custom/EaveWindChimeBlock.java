package com.qingning.aura_recovery.block.custom;

import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;

import java.util.List;

/**
 * 通用古建「屋檐风铃」：
 * 悬挂于飞檐/门廊下方；微风拂过时发出清越铃韵，
 * 一旦 14 格内有敌对妖邪靠近，铃身泛起警示微光（alert = true）并发出急促警铃！
 */
public class EaveWindChimeBlock extends Block {

    public static final BooleanProperty ALERT = BooleanProperty.of("alert");
    private static final VoxelShape SHAPE = createCuboidShape(5.0, 2.0, 5.0, 11.0, 16.0, 11.0);

    public EaveWindChimeBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.getDefaultState().with(ALERT, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(ALERT);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        BlockPos above = pos.up();
        return !world.getBlockState(above).isAir();
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView,
                                                   BlockPos pos, Direction direction, BlockPos neighborPos,
                                                   BlockState neighborState, Random random) {
        if (direction == Direction.UP && !state.canPlaceAt(world, pos)) {
            return Blocks.AIR.getDefaultState();
        }
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!world.isClient() && !oldState.isOf(this)) {
            world.scheduleBlockTick(pos, this, 40);
        }
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient()) {
            float pitch = state.get(ALERT) ? 1.75F : 1.25F;
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.BLOCKS, 0.7F, pitch);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        List<HostileEntity> hostiles = world.getEntitiesByClass(HostileEntity.class,
                new Box(pos).expand(14.0), HostileEntity::isAlive);
        boolean danger = !hostiles.isEmpty();
        if (danger != state.get(ALERT)) {
            world.setBlockState(pos, state.with(ALERT, danger), Block.NOTIFY_ALL);
        }
        if (danger) {
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.BLOCKS, 0.55F, 1.75F);
            world.scheduleBlockTick(pos, this, 35);
        } else {
            if (random.nextInt(6) == 0) {
                world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.BLOCKS, 0.22F,
                        1.15F + random.nextFloat() * 0.35F);
            }
            world.scheduleBlockTick(pos, this, 60);
        }
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (state.get(ALERT) && random.nextInt(5) == 0) {
            world.addParticleClient(new SpiritAuraParticleEffect(0xFF8C42),
                    pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.4,
                    pos.getY() + 0.45,
                    pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.4,
                    0.0, 0.015, 0.0);
        }
    }
}
