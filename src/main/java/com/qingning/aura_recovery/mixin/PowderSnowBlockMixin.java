package com.qingning.aura_recovery.mixin;

import com.qingning.aura_recovery.alchemy.ModDataComponents;
import net.minecraft.block.PowderSnowBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 穿戴任意经「山狐软绒」锻造加衬的盔甲时，允许角色在细雪上如履平地而不下陷。
 */
@Mixin(PowderSnowBlock.class)
public abstract class PowderSnowBlockMixin {

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };

    @Inject(method = "canWalkOnPowderSnow", at = @At("HEAD"), cancellable = true)
    private static void aura_recovery$allowFoxFurLinedArmor(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof LivingEntity living) {
            for (EquipmentSlot slot : ARMOR_SLOTS) {
                if (living.getEquippedStack(slot).getOrDefault(ModDataComponents.FOX_FUR_LINED, false)) {
                    cir.setReturnValue(true);
                    return;
                }
            }
        }
    }
}
