package com.qingning.aura_recovery.fauna.item;

import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

import java.util.function.Consumer;

/**
 * 鹿茸养元膏（由梅花鹿角与山蜜调和而成）：
 * 右键涂服即刻回血，并赋予 8 秒生命恢复 II 与 45 秒伤害吸收 I，适合野外探险救急。
 */
public class DeerAntlerSalveItem extends Item {

    public DeerAntlerSalveItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient() && world instanceof ServerWorld sw) {
            user.heal(4.0F);
            user.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 160, 1));
            user.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 900, 0));
            sw.playSound(null, user.getBlockPos(), SoundEvents.ITEM_HONEY_BOTTLE_DRINK.value(),
                    SoundCategory.PLAYERS, 0.85F, 1.1F);
            sw.spawnParticles(ParticleTypes.HEART, user.getX(), user.getY() + 1.2, user.getZ(), 5, 0.35, 0.3, 0.35, 0.02);
            if (!user.getAbilities().creativeMode) {
                stack.decrement(1);
                ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
                if (!user.getInventory().insertStack(bottle)) {
                    user.dropItem(bottle, false);
                }
            }
            user.getItemCooldownManager().set(stack, 40);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.deer_antler_salve.line1").withColor(0xFFEBD6A8));
    }
}
