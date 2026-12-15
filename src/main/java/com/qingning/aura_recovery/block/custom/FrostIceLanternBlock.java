package com.qingning.aura_recovery.block.custom;

import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/**
 * 玄霜「霜纹冰灯」：
 * 永不融化的冰雕寒灯，泛着清冽幽蓝辉光（亮度 14）；右键轻触可闻冰磬清音、凝神静气。
 */
public class FrostIceLanternBlock extends Block {

    public FrostIceLanternBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient()) {
            world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.9F, 1.45F);
            player.sendMessage(Text.translatable("message.aura_recovery.frost_ice_lantern.calm"), true);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (random.nextInt(9) == 0) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 1.1;
            double y = pos.getY() + 0.5 + (random.nextDouble() - 0.5) * 1.1;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 1.1;
            world.addParticleClient(new SpiritAuraParticleEffect(0x88E8FF), x, y, z, 0.0, 0.014, 0.0);
        } else if (random.nextInt(16) == 0) {
            world.addParticleClient(ParticleTypes.SNOWFLAKE,
                    pos.getX() + random.nextDouble(), pos.getY() + 1.05, pos.getZ() + random.nextDouble(),
                    0.0, -0.01, 0.0);
        }
    }
}
