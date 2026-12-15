package com.qingning.aura_recovery.block.custom;

import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.LilyPadBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * 云梦夜光莲：
 * 漂浮于水面的可踩踏大莲台，入夜后花心绽放淡青金辉（blooming = true，亮度 11）；
 * 绽放时手持玻璃瓶（或空手）右键可采收「夜荷露」。
 */
public class NightGlowLotusBlock extends LilyPadBlock {

    public static final BooleanProperty BLOOMING = BooleanProperty.of("blooming");
    private static final VoxelShape SHAPE = createCuboidShape(0.5, 0.0, 0.5, 15.5, 4.0, 15.5);

    public NightGlowLotusBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.getDefaultState().with(BLOOMING, true));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(BLOOMING);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return !state.get(BLOOMING);
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        // 入夜或雨雾中重新凝露绽放
        if (!state.get(BLOOMING) && (!world.isDay() || world.isRaining())) {
            world.setBlockState(pos, state.with(BLOOMING, true), Block.NOTIFY_LISTENERS);
        }
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                         PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!state.get(BLOOMING)) {
            return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        }
        if (stack.isOf(Items.GLASS_BOTTLE)) {
            if (!world.isClient()) {
                world.setBlockState(pos, state.with(BLOOMING, false), Block.NOTIFY_ALL);
                world.playSound(null, pos, SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, 1.0F, 1.25F);
                if (!player.getAbilities().creativeMode) {
                    stack.decrement(1);
                }
                ItemStack dew = new ItemStack(ModItems.NIGHT_LOTUS_DEW, 1);
                if (!player.getInventory().insertStack(dew)) {
                    player.dropItem(dew, false);
                }
            }
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!state.get(BLOOMING)) {
            return ActionResult.PASS;
        }
        if (!world.isClient()) {
            world.setBlockState(pos, state.with(BLOOMING, false), Block.NOTIFY_ALL);
            world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.85F, 1.35F);
            Block.dropStack(world, pos.up(), new ItemStack(ModItems.NIGHT_LOTUS_DEW, 1));
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void onSteppedOn(World world, BlockPos pos, BlockState state, Entity entity) {
        if (world.isClient() && world.getRandom().nextInt(8) == 0) {
            world.addParticleClient(ParticleTypes.SPLASH,
                    entity.getX() + (world.getRandom().nextDouble() - 0.5) * 0.4,
                    pos.getY() + 0.15,
                    entity.getZ() + (world.getRandom().nextDouble() - 0.5) * 0.4,
                    0.0, 0.04, 0.0);
        }
        super.onSteppedOn(world, pos, state, entity);
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (state.get(BLOOMING) && random.nextInt(7) == 0) {
            double x = pos.getX() + 0.25 + random.nextDouble() * 0.5;
            double y = pos.getY() + 0.30 + random.nextDouble() * 0.2;
            double z = pos.getZ() + 0.25 + random.nextDouble() * 0.5;
            world.addParticleClient(new SpiritAuraParticleEffect(0x78F2D0), x, y, z, 0.0, 0.02, 0.0);
        }
    }
}
