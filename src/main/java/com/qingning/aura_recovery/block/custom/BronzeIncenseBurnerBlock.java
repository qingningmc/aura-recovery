package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

/**
 * 青铜三足香炉（回归纯粹的三炷长线香用途）：
 * 默认点燃三炷清香，飘散袅袅青烟与微弱灵光；右键可切换焚香/熄香状态。
 */
public class BronzeIncenseBurnerBlock extends HorizontalFacingBlock {

    public static final MapCodec<BronzeIncenseBurnerBlock> CODEC = createCodec(BronzeIncenseBurnerBlock::new);
    public static final BooleanProperty LIT = Properties.LIT;
    private static final VoxelShape SHAPE = Block.createCuboidShape(2.0, 0.0, 2.5, 14.0, 14.0, 13.5);

    public BronzeIncenseBurnerBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.stateManager.getDefaultState()
                .with(FACING, Direction.NORTH)
                .with(LIT, true));
    }

    @Override
    protected MapCodec<? extends HorizontalFacingBlock> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        return this.getDefaultState()
                .with(FACING, ctx.getHorizontalPlayerFacing().getOpposite())
                .with(LIT, true);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        boolean nextLit = !state.get(LIT);
        if (!world.isClient()) {
            world.setBlockState(pos, state.with(LIT, nextLit), Block.NOTIFY_ALL);
            world.playSound(null, pos,
                    nextLit ? SoundEvents.ITEM_FLINTANDSTEEL_USE : SoundEvents.BLOCK_FIRE_EXTINGUISH,
                    SoundCategory.BLOCKS, 0.55F, nextLit ? 1.2F : 1.0F);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (!state.get(LIT)) {
            return;
        }
        double cx = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.16;
        double cy = pos.getY() + 1.02;
        double cz = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.16;
        world.addParticleClient(ParticleTypes.SMOKE, cx, cy, cz, 0.0, 0.025, 0.0);
        if (random.nextInt(4) == 0) {
            world.addParticleClient(new SpiritAuraParticleEffect(0x8FECE0), cx, cy + 0.05, cz, 0.0, 0.02, 0.0);
        }
    }
}
