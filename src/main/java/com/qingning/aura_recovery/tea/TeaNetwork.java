package com.qingning.aura_recovery.tea;

import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.network.CraftWhiskedTeaPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * 点茶服务端发包处理：校验并扣除 1 只对应建盏与 1 份茶末，发放携自由手绘茶画的成品点茶盏。
 */
public final class TeaNetwork {

    private TeaNetwork() {
    }

    public static void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(CraftWhiskedTeaPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> handleCraft(player, payload));
        });
    }

    private static void handleCraft(ServerPlayerEntity player, CraftWhiskedTeaPayload payload) {
        TeaBowlStyle bowl = TeaBowlStyle.byId(payload.bowlId());
        TeaVariety tea = TeaVariety.byId(payload.teaId());
        int quality = Math.clamp(payload.quality(), 1, 3);
        String art = WhiskedTeaData.sanitizeArt(payload.artPixels());

        if (!player.isCreative()) {
            if (!hasItem(player, bowl.emptyBowlItem()) || !hasItem(player, tea.powderItem())) {
                player.sendMessage(Text.literal("行囊中缺少所需建盏或茶末，难以点茶成盏。")
                        .formatted(Formatting.RED), true);
                return;
            }
            consumeOne(player, bowl.emptyBowlItem());
            consumeOne(player, tea.powderItem());
        }

        WhiskedTeaData data = new WhiskedTeaData(bowl.id(), tea.id(), quality, art);
        ItemStack result = new ItemStack(ModItems.WHISKED_TEA_BOWL);
        result.set(ModDataComponents.WHISKED_TEA_DATA, data);
        if (!player.getInventory().insertStack(result)) {
            player.dropItem(result, false);
        }

        player.getEntityWorld().playSound(null, player.getBlockPos(),
                SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.55F, 1.32F);
        String artTag = data.hasCustomArt() ? " · 附手绘茶百戏" : "";
        player.sendMessage(Text.literal("点茶既成：「" + data.qualityName() + " · " + tea.displayName() + "」" + artTag)
                .formatted(Formatting.GOLD), true);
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

    private static void consumeOne(ServerPlayerEntity player, Item item) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isEmpty() && s.isOf(item)) {
                s.decrement(1);
                return;
            }
        }
    }
}
