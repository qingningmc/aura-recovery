package com.qingning.aura_recovery.cultivation.client;

import com.qingning.aura_recovery.network.MeditationOpenPayload;
import com.qingning.aura_recovery.network.UnleashUltimatePayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/**
 * 打坐运功（默认 Z）、施放焦点招式（默认 G）与道韵奥义解放（剑意/气血，默认 C）快捷键。
 */
@Environment(EnvType.CLIENT)
public final class MeditationKeybinds {

    private static KeyBinding meditateKey;
    private static KeyBinding castSkillKey;
    private static KeyBinding unleashUltimateKey;

    private MeditationKeybinds() {
    }

    public static void register() {
        meditateKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aura_recovery.meditate",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_Z,
                CultivationKeybinds.CATEGORY));

        castSkillKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aura_recovery.cast_skill",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                CultivationKeybinds.CATEGORY));

        unleashUltimateKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aura_recovery.unleash_ultimate",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_C,
                CultivationKeybinds.CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.currentScreen != null) {
                return;
            }
            while (meditateKey.wasPressed()) {
                if (ClientPlayNetworking.canSend(MeditationOpenPayload.ID)) {
                    ClientPlayNetworking.send(new MeditationOpenPayload());
                }
            }
            while (castSkillKey.wasPressed()) {
                SkillBarHudRenderer.castFocusedSkill(client);
            }
            while (unleashUltimateKey.wasPressed()) {
                if (ClientPlayNetworking.canSend(UnleashUltimatePayload.ID)) {
                    ClientPlayNetworking.send(new UnleashUltimatePayload());
                }
            }
        });
    }
}
