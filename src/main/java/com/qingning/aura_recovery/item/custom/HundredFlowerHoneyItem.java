package com.qingning.aura_recovery.item.custom;

import net.minecraft.block.BlockState;
import net.minecraft.block.Fertilizable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * 青鳞百花谷「百花蜜」：
 * 既可饮用恢复饱食度，也可对作物/树苗/草地右键使用，如上等花肥般强效催生两次！
 */
public class HundredFlowerHoneyItem extends Item {

    public HundredFlowerHoneyItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof Fertilizable fertilizable && fertilizable.isFertilizable(world, pos, state)) {
            if (!world.isClient()) {
                ServerWorld sw = (ServerWorld) world;
                // 双倍强效花肥催熟
                for (int i = 0; i < 2; i++) {
                    BlockState cur = sw.getBlockState(pos);
                    if (cur.getBlock() instanceof Fertilizable f && f.isFertilizable(sw, pos, cur)) {
                        f.grow(sw, sw.getRandom(), pos, cur);
                    }
                }
                sw.playSound(null, pos, SoundEvents.ITEM_BONE_MEAL_USE, SoundCategory.BLOCKS, 0.9F, 1.2F);
                sw.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                        pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5,
                        12, 0.4, 0.35, 0.4, 0.04);
                if (context.getPlayer() == null || !context.getPlayer().getAbilities().creativeMode) {
                    context.getStack().decrement(1);
                }
            }
            return ActionResult.SUCCESS;
        }
        return super.useOnBlock(context);
    }
}
