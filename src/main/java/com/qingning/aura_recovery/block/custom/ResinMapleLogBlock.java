package com.qingning.aura_recovery.block.custom;

import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.PillarBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/**
 * 青崖泌脂红枫木：
 * 红枫低层树干概率生成的带洞树干，随时间慢慢渗出琥珀色树脂（resin_stage: 0..3）；
 * 满溢（stage = 3）时使用剪刀右键即可剪取「赤枫脂」，随后树洞复位重新渗脂。
 */
public class ResinMapleLogBlock extends PillarBlock {

    public static final IntProperty RESIN_STAGE = IntProperty.of("resin_stage", 0, 3);

    public ResinMapleLogBlock(Settings settings) {
        super(settings);
        this.setDefaultState(this.getDefaultState()
                .with(AXIS, Direction.Axis.Y)
                .with(RESIN_STAGE, 1));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(RESIN_STAGE);
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return state.get(RESIN_STAGE) < 3;
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        int stage = state.get(RESIN_STAGE);
        if (stage < 3 && random.nextInt(5) == 0) {
            world.setBlockState(pos, state.with(RESIN_STAGE, stage + 1), Block.NOTIFY_LISTENERS);
        }
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                         PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!stack.isOf(Items.SHEARS) || state.get(RESIN_STAGE) < 3) {
            return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        }
        if (!world.isClient()) {
            world.setBlockState(pos, state.with(RESIN_STAGE, 0), Block.NOTIFY_ALL);
            world.playSound(null, pos, SoundEvents.BLOCK_BEEHIVE_SHEAR, SoundCategory.BLOCKS, 1.0F, 1.0F);
            Block.dropStack(world, pos, hit.getSide(), new ItemStack(ModItems.CRIMSON_MAPLE_RESIN, 1));
            stack.damage(1, player, hand.getEquipmentSlot());
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (state.get(RESIN_STAGE) >= 3 && random.nextInt(6) == 0) {
            Direction side = Direction.Type.HORIZONTAL.random(random);
            double x = pos.getX() + 0.5 + side.getOffsetX() * 0.54 + (random.nextDouble() - 0.5) * 0.25;
            double y = pos.getY() + 0.3 + random.nextDouble() * 0.4;
            double z = pos.getZ() + 0.5 + side.getOffsetZ() * 0.54 + (random.nextDouble() - 0.5) * 0.25;
            world.addParticleClient(ParticleTypes.FALLING_HONEY, x, y, z, 0.0, -0.02, 0.0);
            if (random.nextInt(3) == 0) {
                world.addParticleClient(new SpiritAuraParticleEffect(0xE86A28), x, y + 0.1, z, 0.0, 0.01, 0.0);
            }
        }
    }
}
