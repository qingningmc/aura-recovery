package com.qingning.aura_recovery.incense;

import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.network.CraftSealIncensePayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

/**
 * 「打香篆」服务端网络校验与发奖：扣除 1 份香粉，发放对应纹样/香型/品相的成品篆香。
 */
public final class IncenseNetwork {

    private IncenseNetwork() {
    }

    public static void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(CraftSealIncensePayload.ID, (payload, context) ->
                context.server().execute(() -> handleCraft(context.player(), payload)));
    }

    private static void handleCraft(ServerPlayerEntity player, CraftSealIncensePayload payload) {
        if (player == null) {
            return;
        }
        // 需手持或背包内带有香篆压印模（创造模式放行）
        if (!player.isCreative() && !hasItem(player, ModItems.INCENSE_SEAL_MOLD)) {
            player.sendMessage(Text.literal("需备有【香篆压印模】方可打香篆").withColor(0xFFE07A68), true);
            return;
        }
        IncensePattern pattern = IncensePattern.byId(payload.patternId());
        IncenseScent scent = IncenseScent.byId(payload.scentId());
        int quality = Math.clamp(payload.quality(), 1, 3);

        if (!player.isCreative()) {
            if (!consumeOne(player, scent.powderItem())) {
                player.sendMessage(Text.literal("行囊中缺少【" + scent.displayName() + "粉】").withColor(0xFFE07A68), true);
                return;
            }
        }

        ItemStack result = SealIncenseItem.createStack(pattern, scent, quality);
        if (!player.getInventory().insertStack(result)) {
            player.dropItem(result, false);
        }

        player.getEntityWorld().playSound(null, player.getBlockPos(),
                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.7F, 1.35F);
        player.sendMessage(Text.literal("起篆成香：获得 ").withColor(0xFFE8D8B0)
                .append(result.getName().copy().withColor(0xFF000000 | scent.powderColor())), true);
    }

    private static boolean hasItem(ServerPlayerEntity player, Item item) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isEmpty() && s.isOf(item)) {
                return true;
            }
        }
        return false;
    }

    private static boolean consumeOne(ServerPlayerEntity player, Item item) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isEmpty() && s.isOf(item)) {
                s.decrement(1);
                return true;
            }
        }
        return false;
    }
}
