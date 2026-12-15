package com.qingning.aura_recovery.compendium;

import com.qingning.aura_recovery.network.ToggleCompendiumBookmarkPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * 典籍服务端网络接收器：持久化同步玩家丝带书签收藏。
 */
public final class CompendiumNetwork {

    private CompendiumNetwork() {
    }

    public static void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(ToggleCompendiumBookmarkPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> CompendiumData.toggleBookmark(player, payload.nodeId()));
        });
    }
}
