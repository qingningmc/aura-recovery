package com.qingning.aura_recovery.block.custom;

import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/**
 * 丹霞「地火气眼」：
 * <ul>
 *   <li>持续向正上方喷吐赤红火星与温热白汽，作为丹霞天然温泉热源；</li>
 *   <li>若上方为水（温泉池）：站在温泉水中可缓慢回血、回复丹田灵气；</li>
 *   <li>若上方为空气（干涸气眼）：踩踏其上会被热气轻推弹起，伴随蒸汽呼啸！</li>
 * </ul>
 */
public class GeothermalVentBlock extends Block {

    public GeothermalVentBlock(Settings settings) {
        super(settings);
    }

    @Override
    public void onSteppedOn(World world, BlockPos pos, BlockState state, Entity entity) {
        if (entity instanceof LivingEntity living) {
            boolean inHotSpring = world.getBlockState(pos.up()).isOf(Blocks.WATER);
            if (inHotSpring) {
                if (!world.isClient() && world.getTime() % 20L == 0L) {
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 45, 0, true, false));
                    if (living instanceof ServerPlayerEntity sp) {
                        CultivationData.setQi(sp, CultivationData.qi(sp) + 1.5);
                    }
                }
            } else if (!living.isSneaking() && living.getVelocity().y < 0.25) {
                // 客户端与服务端同步施加向上蒸汽推力，确保玩家脚踩瞬间顺滑弹起约 2.5~3 格高！
                Vec3d vel = living.getVelocity();
                living.setVelocity(vel.x, 0.74, vel.z);
                living.velocityDirty = true;
                if (world.isClient()) {
                    for (int i = 0; i < 6; i++) {
                        world.addParticleClient(ParticleTypes.CLOUD,
                                pos.getX() + 0.2 + world.getRandom().nextDouble() * 0.6,
                                pos.getY() + 1.05,
                                pos.getZ() + 0.2 + world.getRandom().nextDouble() * 0.6,
                                (world.getRandom().nextDouble() - 0.5) * 0.08,
                                0.14 + world.getRandom().nextDouble() * 0.08,
                                (world.getRandom().nextDouble() - 0.5) * 0.08);
                    }
                } else {
                    world.playSound(null, pos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.45F, 1.4F);
                }
            }
        }
        super.onSteppedOn(world, pos, state, entity);
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        boolean underwater = world.getBlockState(pos.up()).isOf(Blocks.WATER);
        double x = pos.getX() + 0.25 + random.nextDouble() * 0.5;
        double y = pos.getY() + 1.04;
        double z = pos.getZ() + 0.25 + random.nextDouble() * 0.5;
        if (underwater) {
            world.addParticleClient(ParticleTypes.BUBBLE_COLUMN_UP, x, y, z, 0.0, 0.08, 0.0);
            if (random.nextInt(3) == 0) {
                world.addParticleClient(ParticleTypes.CLOUD, x, y + 0.9, z, 0.0, 0.045, 0.0);
            }
        } else {
            if (random.nextInt(2) == 0) {
                world.addParticleClient(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y, z, 0.0, 0.05, 0.0);
            }
            if (random.nextInt(4) == 0) {
                world.addParticleClient(ParticleTypes.FLAME, x, y, z, 0.0, 0.03, 0.0);
            }
            if (random.nextInt(6) == 0) {
                world.addParticleClient(new SpiritAuraParticleEffect(0xFF7A32), x, y + 0.2, z, 0.0, 0.025, 0.0);
            }
        }
    }
}
