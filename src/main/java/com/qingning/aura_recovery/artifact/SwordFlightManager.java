package com.qingning.aura_recovery.artifact;

import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.item.custom.FlyingSwordItem;
import com.qingning.aura_recovery.network.SwordFlightSyncPayload;
import com.qingning.aura_recovery.network.ToggleSwordFlightPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 御剑飞行核心管理器（服务端状态机 + 境界速度梯度 + 灵气消耗 + 五行剑气尾迹 + 客户端渲染状态同步）。
 */
public final class SwordFlightManager {

    private static final float DEFAULT_VANILLA_FLY_SPEED = 0.05F;
    private static final Set<UUID> FLYING_PLAYERS = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Integer> QI_TICK_COUNTERS = new ConcurrentHashMap<>();
    private static final Set<Integer> CLIENT_FLYING_IDS = ConcurrentHashMap.newKeySet();

    private SwordFlightManager() {
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(ToggleSwordFlightPayload.ID, (payload, context) ->
                context.server().execute(() -> toggleFlight(context.player())));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (FLYING_PLAYERS.isEmpty()) return;
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (FLYING_PLAYERS.contains(player.getUuid())) {
                    tickFlyingPlayer(player);
                }
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            stopFlight(handler.player, false, null);
            QI_TICK_COUNTERS.remove(handler.player.getUuid());
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (FLYING_PLAYERS.contains(player.getUuid())) {
                    stopFlight(player, false, null);
                }
            }
            FLYING_PLAYERS.clear();
            QI_TICK_COUNTERS.clear();
        });
    }

    public static boolean isFlying(UUID playerId) {
        return FLYING_PLAYERS.contains(playerId);
    }

    public static void setClientFlying(int entityId, boolean flying) {
        if (flying) {
            CLIENT_FLYING_IDS.add(entityId);
        } else {
            CLIENT_FLYING_IDS.remove(entityId);
        }
    }

    public static boolean isClientFlying(int entityId) {
        return CLIENT_FLYING_IDS.contains(entityId);
    }

    public static void clearClientState() {
        CLIENT_FLYING_IDS.clear();
    }

    /** 查找玩家主手或副手持有的「本命飞剑」物品栈。 */
    public static ItemStack findHeldFlyingSword(PlayerEntity player) {
        ItemStack main = player.getMainHandStack();
        if (isFlyingSword(main)) return main;
        ItemStack off = player.getOffHandStack();
        if (isFlyingSword(off)) return off;
        return ItemStack.EMPTY;
    }

    public static boolean isFlyingSword(ItemStack stack) {
        return stack.getItem() instanceof FlyingSwordItem sword
                && sword.getWeaponType() == ForgingWeaponType.FLYING_SWORD;
    }

    public static void toggleFlight(ServerPlayerEntity player) {
        if (FLYING_PLAYERS.contains(player.getUuid())) {
            stopFlight(player, true, "cultivation.sword_flight.stopped");
            return;
        }

        ItemStack swordStack = findHeldFlyingSword(player);
        if (swordStack.isEmpty()) {
            player.sendMessage(Text.translatable("cultivation.sword_flight.need_sword"), true);
            return;
        }

        boolean creative = player.isCreative() || player.isSpectator();
        CultivationStage stage = CultivationData.stage(player);
        if (!creative && stage.ordinal() < CultivationStage.QI_REFINING.ordinal()) {
            player.sendMessage(Text.translatable("cultivation.sword_flight.need_realm"), true);
            return;
        }
        if (!creative && CultivationData.qi(player) < 2.0) {
            player.sendMessage(Text.translatable("cultivation.sword_flight.no_qi"), true);
            return;
        }

        FLYING_PLAYERS.add(player.getUuid());
        QI_TICK_COUNTERS.put(player.getUuid(), 0);

        ArtifactData artifact = FlyingSwordItem.getData(swordStack);
        float flySpeed = computeFlySpeed(stage, artifact, creative);

        player.getAbilities().allowFlying = true;
        player.getAbilities().flying = true;
        player.getAbilities().setFlySpeed(flySpeed);
        player.sendAbilitiesUpdate();

        // 若正站在地面上，轻盈拔地而起
        if (player.isOnGround()) {
            Vec3d vel = player.getVelocity();
            player.setVelocity(vel.x, 0.36, vel.z);
            player.velocityDirty = true;
        }

        ServerWorld world = (ServerWorld) player.getEntityWorld();
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.9F, 1.35F);
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.8F, 1.25F);
        spawnLaunchBurst(world, player, artifact);
        broadcastSync(world, player, true);

        player.sendMessage(Text.translatable("cultivation.sword_flight.started"), true);
    }

    private static void tickFlyingPlayer(ServerPlayerEntity player) {
        if (!player.isAlive() || player.isSpectator()) {
            stopFlight(player, false, null);
            return;
        }

        ItemStack swordStack = findHeldFlyingSword(player);
        if (swordStack.isEmpty()) {
            stopFlight(player, true, "cultivation.sword_flight.stopped");
            return;
        }

        boolean creative = player.isCreative();
        CultivationStage stage = CultivationData.stage(player);
        ArtifactData artifact = FlyingSwordItem.getData(swordStack);

        // 落地自动平稳收剑（给刚起飞留出宽限）
        int ticks = QI_TICK_COUNTERS.getOrDefault(player.getUuid(), 0) + 1;
        QI_TICK_COUNTERS.put(player.getUuid(), ticks);
        if (ticks > 12 && player.isOnGround() && !player.getAbilities().flying) {
            stopFlight(player, false, "cultivation.sword_flight.landed");
            return;
        }

        // 保持飞行能力与实时境界速度
        float desiredSpeed = computeFlySpeed(stage, artifact, creative);
        if (!player.getAbilities().allowFlying || Math.abs(player.getAbilities().getFlySpeed() - desiredSpeed) > 0.002F) {
            player.getAbilities().allowFlying = true;
            player.getAbilities().setFlySpeed(desiredSpeed);
            player.sendAbilitiesUpdate();
        }
        player.fallDistance = 0.0F;

        // 生存模式每秒扣除少量灵气（太白庚金剑典减耗 30%）
        if (!creative && ticks % 20 == 0) {
            double cost = Math.max(0.8, 2.4 - artifact.grade().ordinal() * 0.4);
            double taibaiRes = CultivationData.mindTechniqueResonance(player,
                    com.qingning.aura_recovery.cultivation.CultivationTechniques.TAIBAI_GOLD_SWORD);
            if (taibaiRes > 0.0) {
                cost *= (1.0 - 0.30 * taibaiRes);
            }
            double curQi = CultivationData.qi(player);
            if (curQi < cost) {
                stopFlight(player, true, "cultivation.sword_flight.out_of_qi");
                return;
            }
            CultivationData.setQi(player, curQi - cost);
        }

        // 脚下 3D 流光剑气绸带与云烟拖尾
        if (ticks % 4 == 0) {
            ServerWorld world = (ServerWorld) player.getEntityWorld();
            spawnFlightTrail(world, player, artifact);
        }
    }

    public static void stopFlight(ServerPlayerEntity player, boolean grantSlowFall, String messageKey) {
        if (!FLYING_PLAYERS.remove(player.getUuid())) {
            return;
        }
        QI_TICK_COUNTERS.remove(player.getUuid());

        boolean keepFlight = player.isCreative() || player.isSpectator();
        player.getAbilities().allowFlying = keepFlight;
        if (!keepFlight) {
            player.getAbilities().flying = false;
        }
        player.getAbilities().setFlySpeed(DEFAULT_VANILLA_FLY_SPEED);
        player.sendAbilitiesUpdate();

        if (grantSlowFall && !keepFlight && !player.isOnGround()) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 65, 0, false, false, true));
        }

        ServerWorld world = (ServerWorld) player.getEntityWorld();
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.5F, 0.85F);
        broadcastSync(world, player, false);

        if (messageKey != null) {
            player.sendMessage(Text.translatable(messageKey), true);
        }
    }

    private static float computeFlySpeed(CultivationStage stage, ArtifactData artifact, boolean creative) {
        float base = switch (stage) {
            case MORTAL -> creative ? 0.085F : 0.055F;
            case QI_REFINING -> 0.068F;
            case FOUNDATION_ESTABLISHMENT -> 0.092F;
            case GOLDEN_CORE -> 0.120F;
            default -> 0.148F;
        };
        float gradeMult = 1.0F + artifact.grade().ordinal() * 0.09F;
        return Math.min(0.22F, base * gradeMult);
    }

    private static int trailColor(ArtifactData artifact) {
        SpiritElement el = artifact.element();
        if (el != null) {
            return el.color();
        }
        return switch (artifact.grade()) {
            case MORTAL -> 0xA8DCE8;
            case SPIRIT -> 0x62F0DF;
            case EARTH -> 0xC68CFF;
            case HEAVEN -> 0xFFD060;
            case INNATE -> 0x9AF5FF;
        };
    }

    private static void spawnLaunchBurst(ServerWorld world, ServerPlayerEntity player, ArtifactData artifact) {
        int col = trailColor(artifact);
        com.qingning.aura_recovery.cultivation.VfxBroadcast.entityRibbon(world, player, col, 0.20F, 30, 120);
        com.qingning.aura_recovery.cultivation.VfxBroadcast.groundBaguaRing(world, player.getX(), player.getY(), player.getZ(), col, 1.8F, 18, -1);
        world.spawnParticles(com.qingning.aura_recovery.particle.ModParticles.inkWisp(col, 1.2F),
                player.getX(), player.getY() + 0.15, player.getZ(), 12, 0.55, 0.12, 0.55, 0.04);
        world.spawnParticles(com.qingning.aura_recovery.particle.ModParticles.swordGlint(col, 1.35F),
                player.getX(), player.getY() + 0.25, player.getZ(), 2, 0.2, 0.1, 0.2, 0.02);
    }

    private static void spawnFlightTrail(ServerWorld world, ServerPlayerEntity player, ArtifactData artifact) {
        int col = trailColor(artifact);
        com.qingning.aura_recovery.cultivation.VfxBroadcast.entityRibbon(world, player, col, 0.18F, 22, 100);
        if (player.getVelocity().horizontalLengthSquared() > 0.02) {
            Vec3d back = player.getRotationVector().multiply(-0.65);
            world.spawnParticles(com.qingning.aura_recovery.particle.ModParticles.inkWisp(col, 0.85F),
                    player.getX() + back.x, player.getY() + 0.08, player.getZ() + back.z,
                    1, 0.12, 0.04, 0.12, 0.01);
        }
    }

    private static void broadcastSync(ServerWorld world, ServerPlayerEntity subject, boolean flying) {
        SwordFlightSyncPayload pkt = new SwordFlightSyncPayload(subject.getId(), flying);
        for (ServerPlayerEntity other : world.getPlayers()) {
            if (other.squaredDistanceTo(subject) <= 160.0 * 160.0) {
                ServerPlayNetworking.send(other, pkt);
            }
        }
    }
}
