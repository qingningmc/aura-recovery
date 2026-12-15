package com.qingning.aura_recovery.mixin.client;

import com.qingning.aura_recovery.cultivation.client.ShenShiRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让"被本次神识扫到的实体"走原版发光描边通道 —— 只在本客户端生效。
 *
 * <p>原版 {@code EntityRenderer} 里描边的开关就是 {@code MinecraftClient#hasOutline(entity)}，
 * 所以这里把它拦下来，对神识扫到的实体返回 true，观感与真正的发光完全一致
 * （包括能透过方块看到轮廓）。
 */
@Mixin(MinecraftClient.class)
public class MinecraftClientGlowMixin {

    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    private void aura_recovery$senseOutline(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (ShenShiRenderer.isSensed(entity)) {
            cir.setReturnValue(true);
        }
    }
}
