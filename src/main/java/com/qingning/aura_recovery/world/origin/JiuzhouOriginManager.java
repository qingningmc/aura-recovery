package com.qingning.aura_recovery.world.origin;

import com.qingning.aura_recovery.network.ChooseOriginRegionPayload;
import com.qingning.aura_recovery.network.OpenOriginScreenPayload;
import com.qingning.aura_recovery.network.XianxiaBannerPayload;
import com.qingning.aura_recovery.world.biome.JiuzhouBiomeSource;
import com.qingning.aura_recovery.world.biome.JiuzhouRegion;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.DefaultPermissions;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.network.packet.s2c.play.PositionFlag;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.biome.source.BiomeCoords;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.chunk.WorldChunk;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 九州「入世择州」服务端核心管理器：
 * <ul>
 *   <li>玩家首次进入九州主世界时自动下发 {@link OpenOriginScreenPayload}，弹出古卷《九州舆图》择州界面；</li>
 *   <li>收到 {@link ChooseOriginRegionPayload} 后，在目标大州核心区域螺旋搜索真实安全陆地并传送玩家；</li>
 *   <li>提供 {@code /jiuzhou_origin} 指令随时重新展开九州舆图择州体验。</li>
 * </ul>
 */
public final class JiuzhouOriginManager {

    private static final long ORIGIN_CHOICE_COOLDOWN_MS = 3000L;
    /** 管理员通过 /jiuzhou_origin 颁发的一次性重选许可。 */
    private static final Set<UUID> ADMIN_RESELECT_PERMITS = ConcurrentHashMap.newKeySet();
    /** 玩家级择州发包冷却，防止高频触发区块加载。 */
    private static final Map<UUID, Long> LAST_CHOICE_MS = new ConcurrentHashMap<>();

    private JiuzhouOriginManager() {
    }

    public static void register() {
        // 1. 首次进入九州世界时自动弹出开局择州古卷
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.player;
            server.execute(() -> {
                if (!JiuzhouOriginData.hasChosenOrigin(player) && isJiuzhouWorld(server.getOverworld())) {
                    if (ServerPlayNetworking.canSend(player, OpenOriginScreenPayload.ID)) {
                        ServerPlayNetworking.send(player, new OpenOriginScreenPayload(true));
                    }
                }
            });
        });

        // 2. 接收玩家选定的开局大州并执行安全陆地传送
        ServerPlayNetworking.registerGlobalReceiver(ChooseOriginRegionPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> applyOriginChoice(player, JiuzhouRegion.byId(payload.regionId())));
        });

        // 3. 管理员重新打开《九州舆图》择州界面的指令
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(CommandManager.literal("jiuzhou_origin")
                        .requires(source -> source.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS))
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            ADMIN_RESELECT_PERMITS.add(player.getUuid());
                            if (ServerPlayNetworking.canSend(player, OpenOriginScreenPayload.ID)) {
                                ServerPlayNetworking.send(player, new OpenOriginScreenPayload(false));
                            }
                            return 1;
                        })));

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID id = handler.player.getUuid();
            ADMIN_RESELECT_PERMITS.remove(id);
            LAST_CHOICE_MS.remove(id);
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            ADMIN_RESELECT_PERMITS.clear();
            LAST_CHOICE_MS.clear();
        });
    }

    public static boolean isJiuzhouWorld(ServerWorld overworld) {
        if (overworld == null) {
            return false;
        }
        return overworld.getChunkManager().getChunkGenerator().getBiomeSource() instanceof JiuzhouBiomeSource;
    }

    public static void applyOriginChoice(ServerPlayerEntity player, JiuzhouRegion region) {
        ServerWorld overworld = player.getEntityWorld().getServer().getWorld(World.OVERWORLD);
        if (overworld == null || !isJiuzhouWorld(overworld)) {
            return;
        }

        UUID playerId = player.getUuid();
        long nowMs = Util.getMeasuringTimeMs();
        Long lastMs = LAST_CHOICE_MS.get(playerId);
        if (lastMs != null && nowMs - lastMs < ORIGIN_CHOICE_COOLDOWN_MS) {
            return;
        }

        if (JiuzhouOriginData.hasChosenOrigin(player) && !ADMIN_RESELECT_PERMITS.remove(playerId)) {
            return;
        }
        ADMIN_RESELECT_PERMITS.remove(playerId);
        LAST_CHOICE_MS.put(playerId, nowMs);

        JiuzhouOriginData.setOrigin(player, region);
        BlockPos landingPos = findSafeLandingSpot(overworld, region);

        player.teleport(
                overworld,
                landingPos.getX() + 0.5,
                landingPos.getY() + 0.2,
                landingPos.getZ() + 0.5,
                Set.<PositionFlag>of(),
                player.getYaw(),
                0.0F,
                false
        );
        // 落地短暂缓降与抗性保护，避免极端地形摔伤
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 80, 0, false, false, false));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 80, 2, false, false, false));

        overworld.playSound(null, landingPos.getX(), landingPos.getY(), landingPos.getZ(),
                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.0F, 1.25F);

        XianxiaBannerPayload.send(
                player,
                Text.translatable("jiuzhou.origin.arrived_title", Text.translatable(region.nameKey())),
                Text.translatable(region.titleKey()),
                region.accentColor(),
                90
        );
    }

    /**
     * 先利用低开销的 BiomeSource 在目标大州参考点附近螺旋扫描出第一块真实陆地区块（避开海洋/深海/河流），
     * 再加载该区块并取安全无流体地表高度，秒级返回且绝不把玩家丢进海里。
     */
    private static BlockPos findSafeLandingSpot(ServerWorld world, JiuzhouRegion region) {
        int baseX = region.spawnX();
        int baseZ = region.spawnZ();
        BiomeSource biomeSource = world.getChunkManager().getChunkGenerator().getBiomeSource();
        var sampler = world.getChunkManager().getNoiseConfig().getMultiNoiseSampler();

        int chosenX = baseX;
        int chosenZ = baseZ;
        boolean foundLand = false;

        // 螺旋扫描：步长 64 格，最多扫 24 圈（1500+ 格半径内必然找到开阔陆地）
        outer:
        for (int ring = 0; ring <= 24; ring++) {
            int step = 64;
            int samples = ring == 0 ? 1 : ring * 8;
            for (int i = 0; i < samples; i++) {
                double ang = (Math.PI * 2.0 * i) / samples;
                int x = baseX + (int) Math.round(Math.cos(ang) * ring * step);
                int z = baseZ + (int) Math.round(Math.sin(ang) * ring * step);
                RegistryEntry<Biome> biome = biomeSource.getBiome(
                        BiomeCoords.fromBlock(x), BiomeCoords.fromBlock(80), BiomeCoords.fromBlock(z), sampler);
                if (!biome.isIn(BiomeTags.IS_OCEAN)
                        && !biome.isIn(BiomeTags.IS_DEEP_OCEAN)
                        && !biome.isIn(BiomeTags.IS_RIVER)
                        && !biome.matchesKey(BiomeKeys.BEACH)
                        && !biome.matchesKey(BiomeKeys.SNOWY_BEACH)) {
                    chosenX = x;
                    chosenZ = z;
                    foundLand = true;
                    break outer;
                }
            }
        }

        if (!foundLand) {
            chosenX = baseX;
            chosenZ = baseZ;
        }

        WorldChunk chunk = world.getChunk(chosenX >> 4, chosenZ >> 4);
        int topY = chunk.sampleHeightmap(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, chosenX & 15, chosenZ & 15);
        int safeY = Math.max(world.getSeaLevel() + 1, topY + 1);
        return new BlockPos(chosenX, safeY, chosenZ);
    }
}
