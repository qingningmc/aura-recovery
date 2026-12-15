package com.qingning.aura_recovery.artifact.client;

import com.qingning.aura_recovery.artifact.SwordFlightManager;
import com.qingning.aura_recovery.cultivation.client.CultivationKeybinds;
import com.qingning.aura_recovery.cultivation.client.ShenShiFreecam;
import com.qingning.aura_recovery.network.SwordFlightSyncPayload;
import com.qingning.aura_recovery.network.ToggleSwordFlightPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/**
 * 御剑飞行客户端入口：注册独立快捷键（默认 X）、脚下 3D 飞剑渲染层与服务端同步接收器。
 */
@Environment(EnvType.CLIENT)
public final class SwordFlightClient {

    private static KeyBinding flightKey;

    private SwordFlightClient() {
    }

    public static void register() {
        flightKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aura_recovery.sword_flight",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_X,
                CultivationKeybinds.CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.currentScreen != null || ShenShiFreecam.isActive()) {
                return;
            }
            while (flightKey.wasPressed()) {
                if (ClientPlayNetworking.canSend(ToggleSwordFlightPayload.ID)) {
                    ClientPlayNetworking.send(new ToggleSwordFlightPayload());
                }
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(SwordFlightSyncPayload.ID, (payload, context) ->
                SwordFlightManager.setClientFlying(payload.entityId(), payload.flying()));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                SwordFlightManager.clearClientState());

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) -> {
            if (entityRenderer instanceof PlayerEntityRenderer playerRenderer) {
                registrationHelper.register(new SwordFlightFeatureRenderer(playerRenderer));
            }
        });
    }
}
