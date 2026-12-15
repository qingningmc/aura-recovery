package com.qingning.aura_recovery.cultivation.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/**
 * 打开/关闭修炼卷轴界面的按键（默认 K，可在按键设置中修改）。
 */
@Environment(EnvType.CLIENT)
public final class CultivationScrollKeybind {

    private static KeyBinding key;

    private CultivationScrollKeybind() {
    }

    public static void register() {
        key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aura_recovery.cultivation_scroll",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                CultivationKeybinds.CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                return;
            }
            while (key.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new CultivationScrollScreen());
                }
            }
        });
    }

    /** 供卷轴界面在 keyPressed 时判定“再按一次快捷键关闭”。 */
    public static boolean matches(KeyInput input) {
        return key != null && key.matchesKey(input);
    }
}
