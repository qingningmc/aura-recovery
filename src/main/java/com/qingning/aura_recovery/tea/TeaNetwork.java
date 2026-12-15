package com.qingning.aura_recovery.tea;

import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.network.CraftWhiskedTeaPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 点茶服务端发包处理：校验并扣除 1 只对应建盏与 1 份茶末，发放携自由手绘茶画的成品点茶盏。
 */
public final class TeaNetwork {

    private static final long CRAFT_COOLDOWN_MS = 500L;
    private static final Map<UUID, Long> LAST_CRAFT_MS = new ConcurrentHashMap<>();

    private TeaNetwork() {
    }

    public static void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(CraftWhiskedTeaPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> handleCraft(player, payload));
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                LAST_CRAFT_MS.remove(handler.player.getUuid()));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> LAST_CRAFT_MS.clear());
    }

    private static void handleCraft(ServerPlayerEntity player, CraftWhiskedTeaPayload payload) {
        if (player == null || !player.isAlive() || player.isSpectator()) {
            return;
        }
        long nowMs = Util.getMeasuringTimeMs();
        Long lastMs = LAST_CRAFT_MS.get(player.getUuid());
        if (lastMs != null && nowMs - lastMs < CRAFT_COOLDOWN_MS) {
            return;
        }
        LAST_CRAFT_MS.put(player.getUuid(), nowMs);

        TeaBowlStyle bowl = TeaBowlStyle.byId(payload.bowlId());
        TeaVariety tea = TeaVariety.byId(payload.teaId());
        int quality = Math.clamp(payload.quality(), 1, 3);
        String art = WhiskedTeaData.sanitizeArt(payload.artPixels());

        if (!player.isCreative()) {
            boolean holdingWhisk = player.getMainHandStack().isOf(ModItems.BAMBOO_TEA_WHISK)
                    || player.getOffHandStack().isOf(ModItems.BAMBOO_TEA_WHISK);
            boolean hasWhiskAtTable = hasItem(player, ModItems.BAMBOO_TEA_WHISK) && isNearTeaStation(player);
            if (!holdingWhisk && !hasWhiskAtTable) {
                player.sendMessage(Text.literal("需手持【青竹茶筅】或在茶案旁备有茶筅方可点茶成盏。")
                        .formatted(Formatting.RED), true);
                return;
            }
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

    private static boolean isNearTeaStation(ServerPlayerEntity player) {
        ServerWorld world = player.getEntityWorld();
        BlockPos center = player.getBlockPos();
        for (int dx = -8; dx <= 8; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -8; dz <= 8; dz++) {
                    if (dx * dx + dy * dy + dz * dz > 64) {
                        continue;
                    }
                    BlockState st = world.getBlockState(center.add(dx, dy, dz));
                    if (st.isOf(ModBlocks.WOODEN_TABLE)
                            || st.isOf(ModBlocks.ANCIENT_DESK)
                            || st.isOf(ModBlocks.TABLETOP_ORNAMENTS)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean hasItem(ServerPlayerEntity player, Item item) {
        if (player.getOffHandStack().isOf(item)) {
            return true;
        }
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
        ItemStack off = player.getOffHandStack();
        if (!off.isEmpty() && off.isOf(item)) {
            off.decrement(1);
        }
    }
}
