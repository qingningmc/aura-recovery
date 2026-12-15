package com.qingning.aura_recovery.cultivation.client;

import com.qingning.aura_recovery.network.SeaTogglePayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class SeaKeybind {

    private static KeyBinding key;

    public static void register() {
        key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aura_recovery.sea",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                CultivationKeybinds.CATEGORY));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.currentScreen != null) {
                return;
            }
            while (key.wasPressed()) {
                if (ClientPlayNetworking.canSend(SeaTogglePayload.ID)) {
                    ClientPlayNetworking.send(new SeaTogglePayload());
                }
            }
        });
    }
}
