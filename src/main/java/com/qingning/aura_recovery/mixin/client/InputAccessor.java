package com.qingning.aura_recovery.mixin.client;

import net.minecraft.client.input.Input;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.Vec2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 写入 {@code Input} 的输入状态：{@code movementVector} 是 protected、{@code playerInput} 是 public，
 * 用 {@code @Accessor} 统一处理，供"本体沿用原有轨迹"使用。
 */
@Mixin(Input.class)
public interface InputAccessor {

    @Accessor("movementVector")
    void aura_recovery$setMovementVector(Vec2f vector);

    @Accessor("playerInput")
    void aura_recovery$setPlayerInput(PlayerInput input);
}
