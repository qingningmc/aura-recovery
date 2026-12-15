package com.qingning.aura_recovery.mixin;

import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 筑基期起辟谷与满饱食度超额进食 Mixin：
 * <ul>
 *   <li>筑基及以上无论饱食度是否已满 20/20，{@code canConsume} 一律返回 {@code true}（兼容所有原版与第三方美食模组）；</li>
 *   <li>筑基期日常饥饿度消耗降低 75%；金丹及以上彻底辟谷（自然掉饥饿归零）。</li>
 * </ul>
 */
@Mixin(PlayerEntity.class)
public abstract class PlayerInstinctMixin {

    @Inject(method = "canConsume", at = @At("HEAD"), cancellable = true)
    private void aura_recovery$allowExcessEating(boolean ignoreHunger, CallbackInfoReturnable<Boolean> cir) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (!self.getAbilities().invulnerable
                && CultivationData.stage(self).ordinal() >= CultivationStage.FOUNDATION_ESTABLISHMENT.ordinal()) {
            cir.setReturnValue(true);
        }
    }

    @ModifyVariable(method = "addExhaustion", at = @At("HEAD"), argsOnly = true)
    private float aura_recovery$scaleExhaustionForBigu(float exhaustion) {
        if (exhaustion <= 0.0F) {
            return exhaustion;
        }
        PlayerEntity self = (PlayerEntity) (Object) this;
        CultivationStage stage = CultivationData.stage(self);
        if (stage.ordinal() >= CultivationStage.GOLDEN_CORE.ordinal()) {
            return 0.0F; // 金丹及以上彻底辟谷
        }
        if (stage.ordinal() >= CultivationStage.FOUNDATION_ESTABLISHMENT.ordinal()) {
            return exhaustion * 0.25F; // 筑基半辟谷：饥饿度消耗降低 75%
        }
        return exhaustion;
    }
}
