package com.qingning.aura_recovery.dialogue.client;

import com.qingning.aura_recovery.cultivation.client.CultivationKeybinds;
import com.qingning.aura_recovery.dialogue.RemnantSoulDialogue;
import com.qingning.aura_recovery.network.DialogueRequestPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/**
 * 唤出随身残魂进行神念传音对话的快捷键（默认 H，可在按键设置中修改）。
 */
@Environment(EnvType.CLIENT)
public final class DialogueKeybind {

    private static KeyBinding key;

    private DialogueKeybind() {
    }

    public static void register() {
        key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aura_recovery.remnant_soul",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_H,
                CultivationKeybinds.CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                return;
            }
            while (key.wasPressed()) {
                if (client.currentScreen == null && ClientPlayNetworking.canSend(DialogueRequestPayload.ID)) {
                    ClientPlayNetworking.send(new DialogueRequestPayload(RemnantSoulDialogue.SPEAKER_ID));
                }
            }
        });
    }

    public static boolean matches(KeyInput input) {
        return key != null && key.matchesKey(input);
    }
}
