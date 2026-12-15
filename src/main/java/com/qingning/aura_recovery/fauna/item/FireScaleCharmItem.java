package com.qingning.aura_recovery.fauna.item;

import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * 蜥鳞耐火护符（以岩蜥蜕鳞与铜片串制而成的隔热护身小件）：
 * <ul>
 *   <li>右键激发 20 秒防火抗热（冷却 30 秒）；</li>
 *   <li>随身携带在快捷栏/副手时，若意外沾火可自动瞬间扑灭明火（冷却 25 秒，消耗 1 点耐久），烧窑与探丹霞极顺手！</li>
 * </ul>
 */
public class FireScaleCharmItem extends Item {

    public FireScaleCharmItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient() && world instanceof ServerWorld sw) {
            user.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 400, 0, false, true, true));
            if (user.isOnFire()) {
                user.extinguish();
            }
            sw.playSound(null, user.getBlockPos(), SoundEvents.BLOCK_FIRE_EXTINGUISH,
                    SoundCategory.PLAYERS, 0.55F, 1.35F);
            sw.spawnParticles(ParticleTypes.SMOKE, user.getX(), user.getY() + 1.0, user.getZ(), 10, 0.35, 0.4, 0.35, 0.03);
            user.getItemCooldownManager().set(stack, 600);
            stack.damage(1, user, hand == Hand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerWorld world, Entity entity, @Nullable EquipmentSlot slot) {
        if (entity instanceof PlayerEntity player && player.isOnFire() && !player.hasStatusEffect(StatusEffects.FIRE_RESISTANCE)) {
            if (!player.getItemCooldownManager().isCoolingDown(stack) && (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND || player.age % 20 == 0)) {
                player.extinguish();
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 120, 0, false, false, true));
                world.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_FIRE_EXTINGUISH,
                        SoundCategory.PLAYERS, 0.5F, 1.45F);
                player.getItemCooldownManager().set(stack, 500);
                if (slot != null) {
                    stack.damage(1, player, slot);
                } else {
                    stack.damage(1, player, EquipmentSlot.MAINHAND);
                }
            }
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.fire_scale_charm.line1").withColor(0xFFF0B486));
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.fire_scale_charm.line2").withColor(0xFFBCA898));
    }
}
