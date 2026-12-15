package com.qingning.aura_recovery.incense;

import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.network.CraftSealIncensePayload;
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
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 「打香篆」服务端网络校验与发奖：扣除 1 份香粉，发放对应纹样/香型/品相的成品篆香。
 */
public final class IncenseNetwork {

    private static final long CRAFT_COOLDOWN_MS = 500L;
    private static final Map<UUID, Long> LAST_CRAFT_MS = new ConcurrentHashMap<>();

    private IncenseNetwork() {
    }

    public static void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(CraftSealIncensePayload.ID, (payload, context) ->
                context.server().execute(() -> handleCraft(context.player(), payload)));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                LAST_CRAFT_MS.remove(handler.player.getUuid()));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> LAST_CRAFT_MS.clear());
    }

    private static void handleCraft(ServerPlayerEntity player, CraftSealIncensePayload payload) {
        if (player == null || !player.isAlive() || player.isSpectator()) {
            return;
        }
        long nowMs = Util.getMeasuringTimeMs();
        Long lastMs = LAST_CRAFT_MS.get(player.getUuid());
        if (lastMs != null && nowMs - lastMs < CRAFT_COOLDOWN_MS) {
            return;
        }
        LAST_CRAFT_MS.put(player.getUuid(), nowMs);

        // 需手持香篆压印模，或在篆炉/香案旁备有香篆压印模（创造模式放行）
        if (!player.isCreative()) {
            boolean holdingMold = player.getMainHandStack().isOf(ModItems.INCENSE_SEAL_MOLD)
                    || player.getOffHandStack().isOf(ModItems.INCENSE_SEAL_MOLD);
            boolean hasMoldAtStation = hasItem(player, ModItems.INCENSE_SEAL_MOLD) && isNearIncenseStation(player);
            if (!holdingMold && !hasMoldAtStation) {
                player.sendMessage(Text.literal("需手持【香篆压印模】或在篆炉/香案旁备有压印模方可打香篆")
                        .withColor(0xFFE07A68), true);
                return;
            }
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

    private static boolean isNearIncenseStation(ServerPlayerEntity player) {
        ServerWorld world = player.getEntityWorld();
        BlockPos center = player.getBlockPos();
        for (int dx = -8; dx <= 8; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -8; dz <= 8; dz++) {
                    if (dx * dx + dy * dy + dz * dz > 64) {
                        continue;
                    }
                    BlockState st = world.getBlockState(center.add(dx, dy, dz));
                    if (st.isOf(ModBlocks.XUANDE_SEAL_BURNER)
                            || st.isOf(ModBlocks.BRONZE_INCENSE_BURNER)
                            || st.isOf(ModBlocks.WOODEN_TABLE)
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

    private static boolean consumeOne(ServerPlayerEntity player, Item item) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isEmpty() && s.isOf(item)) {
                s.decrement(1);
                return true;
            }
        }
        ItemStack off = player.getOffHandStack();
        if (!off.isEmpty() && off.isOf(item)) {
            off.decrement(1);
            return true;
        }
        return false;
    }
}
