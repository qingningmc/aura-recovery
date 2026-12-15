package com.qingning.aura_recovery.mixin;

import com.qingning.aura_recovery.registry.AuraRecoveryAttributes;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public class PlayerAttributesMixin {
    @Inject(method = "createPlayerAttributes", at = @At("RETURN"))
    private static void addMine(CallbackInfoReturnable<DefaultAttributeContainer.Builder> cir) {
        cir.getReturnValue().add(AuraRecoveryAttributes.REALM);
    }
}