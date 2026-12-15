package com.qingning.aura_recovery.mixin.client;

import com.qingning.aura_recovery.cultivation.client.ShenShiRenderer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 描边颜色：原版 {@code EntityRenderer} 用 {@code entity.getTeamColorValue()} 取发光颜色，
 * 这里对"被本次神识扫到的实体"返回按类别区分的颜色（红=敌对 / 蓝=友善 / 白=中立）。
 * 同样只在本客户端生效。
 */
@Mixin(Entity.class)
public class EntityGlowColorMixin {

    @Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true)
    private void aura_recovery$senseColor(CallbackInfoReturnable<Integer> cir) {
        Entity self = (Entity) (Object) this;
        if (ShenShiRenderer.isSensed(self)) {
            cir.setReturnValue(ShenShiRenderer.glowColor(self));
        }
    }
}
