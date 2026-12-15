package com.qingning.aura_recovery.mixin;

import com.qingning.aura_recovery.cultivation.RealmInstinctManager;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 炼气期起「受击涟漪护体灵罩」与元婴出窍遁逃减伤 Mixin。
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityShieldMixin {

    @Inject(method = "modifyAppliedDamage", at = @At("RETURN"), cancellable = true)
    private void aura_recovery$applyQiRippleShield(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        if ((Object) this instanceof ServerPlayerEntity sp) {
            float current = cir.getReturnValue();
            if (current > 0.0F) {
                float reduced = RealmInstinctManager.applyQiShieldReduction(sp, source, current);
                if (reduced != current) {
                    cir.setReturnValue(reduced);
                }
            }
        }
    }
}
