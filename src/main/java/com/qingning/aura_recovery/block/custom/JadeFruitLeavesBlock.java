package com.qingning.aura_recovery.block.custom;

import com.qingning.aura_recovery.item.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.TintedParticleLeavesBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/**
 * 百花谷「翠鳞果叶」：
 * 与桃源桃花叶同源机制：约 1/3 叶片可挂果（fruitful = true），
 * 随时间由绿叶（0）→ 结青果（1）→ 熟果（2），成熟后右键直接采摘「翠鳞鲜果」而无需砍树！
 */
public class JadeFruitLeavesBlock extends TintedParticleLeavesBlock {

    public static final BooleanProperty FRUITFUL = BooleanProperty.of("fruitful");
    public static final IntProperty FRUIT_AGE = IntProperty.of("fruit_age", 0, 2);

    public JadeFruitLeavesBlock(Settings settings) {
        super(0.01F, settings);
        this.setDefaultState(this.getDefaultState()
                .with(FRUITFUL, false)
                .with(FRUIT_AGE, 0));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(FRUITFUL, FRUIT_AGE);
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return super.hasRandomTicks(state) || (state.get(FRUITFUL) && state.get(FRUIT_AGE) < 2);
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        super.randomTick(state, world, pos, random);
        if (state.get(FRUITFUL) && state.get(FRUIT_AGE) < 2 && random.nextInt(6) == 0) {
            world.setBlockState(pos, state.with(FRUIT_AGE, state.get(FRUIT_AGE) + 1), Block.NOTIFY_LISTENERS);
        }
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (state.get(FRUIT_AGE) < 2) {
            return ActionResult.PASS;
        }
        if (!world.isClient()) {
            world.setBlockState(pos, state.with(FRUIT_AGE, 0), Block.NOTIFY_ALL);
            world.playSound(null, pos, SoundEvents.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES, SoundCategory.BLOCKS, 1.0F, 1.15F);
            Block.dropStack(world, pos, hit.getSide(), new ItemStack(ModItems.JADE_SCALE_FRUIT, 1));
        }
        return ActionResult.SUCCESS;
    }
}
