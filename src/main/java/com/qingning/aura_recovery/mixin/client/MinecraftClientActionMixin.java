package com.qingning.aura_recovery.mixin.client;

import com.qingning.aura_recovery.artifact.client.WeaponCombatClient;
import com.qingning.aura_recovery.cultivation.client.ShenShiFreecam;
import com.qingning.aura_recovery.cultivation.client.SkillBarHudRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 客户端交互入口钩子：
 * <ul>
 *   <li>神识外放期间屏蔽左右键与一切交互操作；</li>
 *   <li>Alt + 1~8 拦截原版快捷栏切换并当场秒放左下角招式栏对应招式；</li>
 *   <li>握持四类灵兵或体修空手左键挥砍时零延迟触发动作连招与弧光发包，架招期间拦截普攻。</li>
 * </ul>
 */
@Mixin(MinecraftClient.class)
public class MinecraftClientActionMixin {

    @Inject(method = "handleInputEvents", at = @At("HEAD"), cancellable = true)
    private void aura_recovery$blockInputEvents(CallbackInfo ci) {
        if (ShenShiFreecam.isActive()) {
            ci.cancel();
            return;
        }
        MinecraftClient client = (MinecraftClient) (Object) this;
        if (client.player != null && client.currentScreen == null && client.getWindow() != null) {
            boolean altDown = InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_LEFT_ALT)
                    || InputUtil.isKeyPressed(client.getWindow(), GLFW.GLFW_KEY_RIGHT_ALT);
            if (altDown && !com.qingning.aura_recovery.cultivation.CultivationTechniques
                    .buildVisibleSkillBar(client.player).isEmpty()) {
                for (int i = 0; i < 8 && i < client.options.hotbarKeys.length; i++) {
                    if (client.options.hotbarKeys[i].wasPressed()) {
                        while (client.options.hotbarKeys[i].wasPressed()) {
                            // 清空同帧多余按压，阻止原版切换 selectedSlot
                        }
                        SkillBarHudRenderer.triggerAltSlot(client, i);
                    }
                }
            }
        }
    }

    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void aura_recovery$blockBreaking(boolean breaking, CallbackInfo ci) {
        if (ShenShiFreecam.isActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void aura_recovery$onDoAttack(CallbackInfoReturnable<Boolean> cir) {
        if (ShenShiFreecam.isActive()) {
            cir.setReturnValue(false);
            return;
        }
        if (WeaponCombatClient.onClientDoAttack((MinecraftClient) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "doItemUse", at = @At("HEAD"), cancellable = true)
    private void aura_recovery$blockItemUse(CallbackInfo ci) {
        if (ShenShiFreecam.isActive()) {
            ci.cancel();
        }
    }
}
