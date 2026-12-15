package com.qingning.aura_recovery.block.custom;

import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * 幽雾「驱雾幽灯」：
 * 以幽灯孢子与古柏玄石制成的暗系古风石灯（满亮度 15），
 * 在幽雾古柏林浓雾中作为明亮路标，右键轻触可获短暂「明目破雾」（夜视 45 秒）。
 */
public class MistDispellingLanternBlock extends Block {

    private static final VoxelShape SHAPE = createCuboidShape(4.0, 0.0, 4.0, 12.0, 14.0, 12.0);

    public MistDispellingLanternBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient()) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 20 * 45, 0, true, false));
            world.playSound(null, pos, SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.BLOCKS, 0.55F, 1.55F);
            player.sendMessage(Text.translatable("message.aura_recovery.mist_dispelling_lantern.clear"), true);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (random.nextInt(5) == 0) {
            double x = pos.getX() + 0.35 + random.nextDouble() * 0.3;
            double y = pos.getY() + 0.72 + random.nextDouble() * 0.2;
            double z = pos.getZ() + 0.35 + random.nextDouble() * 0.3;
            world.addParticleClient(new SpiritAuraParticleEffect(0x64F2E8), x, y, z, 0.0, 0.018, 0.0);
        }
    }
}
