package com.qingning.aura_recovery.mixin;

import com.qingning.aura_recovery.cultivation.RealmInstinctManager;
import net.minecraft.component.type.ConsumableComponent;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 筑基期起「炼五谷精气化灵」：当饱食度溢出 20 时，将溢出营养转化为温和灵气恢复与微量体魄滋养。
 */
@Mixin(FoodComponent.class)
public abstract class FoodComponentMixin {

    @Shadow
    public abstract int nutrition();

    @Inject(method = "onConsume", at = @At("HEAD"))
    private void aura_recovery$refineExcessNutrition(World world, LivingEntity user, ItemStack stack,
                                                     ConsumableComponent consumable, CallbackInfo ci) {
        if (!world.isClient() && user instanceof ServerPlayerEntity sp) {
            RealmInstinctManager.onExcessFoodConsumed(sp, this.nutrition());
        }
    }
}
