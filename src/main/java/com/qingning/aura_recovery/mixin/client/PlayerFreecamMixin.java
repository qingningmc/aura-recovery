package com.qingning.aura_recovery.mixin.client;

import com.qingning.aura_recovery.cultivation.client.ShenShiFreecam;
import net.minecraft.client.input.Input;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 神识外放期间，本体按<b>原有轨迹</b>继续移动（而不是急停）。
 *
 * <p>做法：外放开始时记下当时的移动输入（移动向量 + 按键状态），之后每刻在
 * {@code ClientPlayerEntity#tickMovement} 内部 {@code input.tick()}（第 773 行，会用当前按键重算输入）
 * <b>之后</b>把输入覆盖回记下的那份 —— 于是：
 * <ul>
 *   <li>本体继续沿原来的方向走动/下落（重力照常，不会悬停）；</li>
 *   <li>外放时按 WASD 只驱动元神，不会再带着本体乱走。</li>
 * </ul>
 */
@Mixin(ClientPlayerEntity.class)
public class PlayerFreecamMixin {

    @Shadow
    public Input input;

    @Inject(method = "tickMovement",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/input/Input;tick()V", shift = At.Shift.AFTER))
    private void aura_recovery$keepTrajectory(CallbackInfo ci) {
        if (!ShenShiFreecam.isActive()) {
            return;
        }
        InputAccessor accessor = (InputAccessor) (Object) this.input;
        accessor.aura_recovery$setMovementVector(ShenShiFreecam.getFrozenMovement());
        accessor.aura_recovery$setPlayerInput(ShenShiFreecam.getFrozenInput());
    }
}
