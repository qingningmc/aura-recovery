package com.qingning.aura_recovery.cultivation;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.artifact.SwordFlightManager;
import com.qingning.aura_recovery.network.CultivationInstinctPayload;
import com.qingning.aura_recovery.network.XianxiaBannerPayload;
import com.qingning.aura_recovery.particle.ModParticles;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 修仙四大境界生命质变本能管理器：
 * <ol>
 *   <li><b>炼气期起</b>：受击涟漪护体灵罩（消耗灵气减伤 20%~35% + {@code RippleShieldVfx}）& 踏气二段提纵；</li>
 *   <li><b>筑基期起</b>：半辟谷 / 满饱食度超额进食炼精（Mixin 配合）& 踏水无痕疾行（{@code water_ripple_ring}）；</li>
 *   <li><b>金丹期起</b>：彻底辟谷、金丹成色评定 & 凭虚御风缓降；</li>
 *   <li><b>元婴期起</b>：元婴出窍保命（15 分钟冷却，8 秒缩小飞行遁逃态 + 肉身重塑恢复 40% 气血）。</li>
 * </ol>
 */
public final class RealmInstinctManager {

    private static final Identifier NASCENT_SCALE_MOD_ID = Identifier.of(Aura_Recovery.MOD_ID, "nascent_escape_scale");
    private static final int NASCENT_COOLDOWN_SECONDS = 900; // 15 分钟
    private static final int NASCENT_ESCAPE_DURATION = 160;  // 8 秒

    /** 本次腾空已消耗过二段提纵的玩家集合（落地/入水自动重置）。 */
    private static final Set<UUID> USED_AIR_JUMP = ConcurrentHashMap.newKeySet();
    /** 正在按住跳跃触发「凭虚御风缓降」的玩家集合。 */
    private static final Set<UUID> GLIDING_PLAYERS = ConcurrentHashMap.newKeySet();
    /** 踏水无痕步态水波节拍记录。 */
    private static final Map<UUID, Integer> WATER_WALK_TICKS = new ConcurrentHashMap<>();

    private RealmInstinctManager() {
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(CultivationInstinctPayload.ID, (payload, context) ->
                context.server().execute(() -> handleClientAction(context.player(), payload.action())));

        // 元婴出窍保命：拦截致死伤害
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, damageSource, damageAmount) -> {
            if (entity instanceof ServerPlayerEntity player) {
                return allowPlayerDeath(player, damageSource);
            }
            return true;
        });

        // 元婴出窍遁逃期间不可主动攻击敌人
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (CultivationData.isNascentEscaping(player)) {
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.player;
            if (!player.isCreative() && !player.isSpectator()
                    && !SwordFlightManager.isFlying(player.getUuid())
                    && CultivationData.nascentEscapeTicks(player) <= 0) {
                if (player.getAbilities().allowFlying
                        || player.getAbilities().flying
                        || Math.abs(player.getAbilities().getFlySpeed() - 0.05F) > 1e-4F) {
                    player.getAbilities().allowFlying = false;
                    player.getAbilities().flying = false;
                    player.getAbilities().setFlySpeed(0.05F);
                    player.sendAbilitiesUpdate();
                }
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayerEntity player = handler.player;
            UUID id = player.getUuid();
            USED_AIR_JUMP.remove(id);
            GLIDING_PLAYERS.remove(id);
            WATER_WALK_TICKS.remove(id);
            if (CultivationData.nascentEscapeTicks(player) > 0) {
                finishNascentEscape(player, false);
            }
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (CultivationData.nascentEscapeTicks(player) > 0) {
                    finishNascentEscape(player, false);
                }
            }
            USED_AIR_JUMP.clear();
            GLIDING_PLAYERS.clear();
            WATER_WALK_TICKS.clear();
        });
    }

    private static void handleClientAction(ServerPlayerEntity player, byte action) {
        switch (action) {
            case CultivationInstinctPayload.ACTION_AIR_JUMP -> tryAirJump(player);
            case CultivationInstinctPayload.ACTION_GLIDE_START -> GLIDING_PLAYERS.add(player.getUuid());
            case CultivationInstinctPayload.ACTION_GLIDE_STOP -> GLIDING_PLAYERS.remove(player.getUuid());
            default -> {
            }
        }
    }

    /** 炼气期起：空中二次跳跃「踏气二段提纵」。 */
    private static void tryAirJump(ServerPlayerEntity player) {
        if (!player.isAlive() || player.isSpectator() || player.isOnGround()
                || player.isTouchingWater() || player.hasVehicle()
                || player.getAbilities().flying || SwordFlightManager.isFlying(player.getUuid())) {
            return;
        }
        CultivationStage stage = CultivationData.stage(player);
        if (stage.ordinal() < CultivationStage.QI_REFINING.ordinal()) {
            return;
        }
        if (USED_AIR_JUMP.contains(player.getUuid())) {
            return;
        }
        boolean creative = player.isCreative();
        double qi = CultivationData.qi(player);
        if (!creative && qi < 3.0) {
            return;
        }
        if (!creative) {
            CultivationData.setQi(player, qi - 3.0);
        }
        USED_AIR_JUMP.add(player.getUuid());

        Vec3d vel = player.getVelocity();
        Vec3d look = player.getRotationVec(1.0F);
        double horizBoost = 0.14;
        player.setVelocity(vel.x + look.x * horizBoost, 0.56, vel.z + look.z * horizBoost);
        player.velocityDirty = true;
        player.fallDistance = 0.0F;

        ServerWorld sw = player.getEntityWorld();
        int col = primaryRootColor(player);
        sw.spawnParticles(ModParticles.inkWisp(col, 1.25F),
                player.getX(), player.getY() + 0.08, player.getZ(), 10, 0.35, 0.06, 0.35, 0.04);
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_BREEZE_JUMP, SoundCategory.PLAYERS, 0.55F, 1.35F);
    }

    /**
     * 炼气期起：受击涟漪护体灵罩减伤。
     * 由 {@link com.qingning.aura_recovery.mixin.LivingEntityShieldMixin} 在 {@code modifyAppliedDamage} 阶段调用。
     */
    public static float applyQiShieldReduction(ServerPlayerEntity player, DamageSource source, float amount) {
        if (amount <= 0.1F || !player.isAlive()) {
            return amount;
        }
        // 元婴出窍遁逃态：高额减伤 70%
        if (CultivationData.isNascentEscaping(player)) {
            if (!source.isOf(DamageTypes.OUT_OF_WORLD)) {
                return amount * 0.30F;
            }
            return amount;
        }

        CultivationStage stage = CultivationData.stage(player);
        if (stage.ordinal() < CultivationStage.QI_REFINING.ordinal()) {
            return amount;
        }
        // 虚空、饥饿、溺水、窒息、天劫雷伤不触发常规护体灵罩
        if (source.isOf(DamageTypes.OUT_OF_WORLD)
                || source.isOf(DamageTypes.STARVE)
                || source.isOf(DamageTypes.DROWN)
                || source.isOf(DamageTypes.IN_WALL)
                || TribulationManager.isInTribulation(player)) {
            return amount;
        }

        double curQi = CultivationData.qi(player);
        if (curQi < 6.0) {
            return amount;
        }

        float reductionFrac = switch (stage) {
            case QI_REFINING -> 0.20F;
            case FOUNDATION_ESTABLISHMENT -> 0.25F;
            case GOLDEN_CORE -> 0.30F;
            default -> 0.35F;
        };
        float reduced = amount * reductionFrac;
        double qiCost = Math.min(curQi, 2.2 + reduced * 0.45);
        double xuanmingRes = CultivationData.mindTechniqueResonance(player, CultivationTechniques.XUANMING_WAVE);
        if (xuanmingRes > 0.0) {
            qiCost *= (1.0 - 0.25 * xuanmingRes);
        }
        double nextQi = Math.max(0.0, curQi - qiCost);
        CultivationData.setQi(player, nextQi);

        // 计算来袭方向，仅在该方向半径 0.95 格处呈现球面涟漪护盾光斑
        Vec3d playerCenter = player.getEntityPos().add(0.0, player.getHeight() * 0.55, 0.0);
        Vec3d incomingDir;
        if (source.getPosition() != null) {
            incomingDir = source.getPosition().subtract(playerCenter);
        } else if (source.getAttacker() != null) {
            incomingDir = source.getAttacker().getEntityPos().add(0.0, 0.9, 0.0).subtract(playerCenter);
        } else {
            incomingDir = player.getRotationVec(1.0F);
        }

        ServerWorld sw = player.getEntityWorld();
        int rootColor = primaryRootColor(player);
        VfxBroadcast.rippleShield(sw, player, incomingDir, rootColor, 0.95F, 9);

        if (nextQi < 6.0) {
            // 护体灵盾击碎：迸发寒芒与碎裂清响
            Vec3d burstPos = playerCenter.add(incomingDir.lengthSquared() > 1e-4 ? incomingDir.normalize().multiply(0.85) : Vec3d.ZERO);
            sw.spawnParticles(ModParticles.swordGlint(rootColor, 1.45F), burstPos.x, burstPos.y, burstPos.z, 4, 0.25, 0.25, 0.25, 0.03);
            sw.spawnParticles(ModParticles.frostFlake(rootColor, 1.0F), burstPos.x, burstPos.y, burstPos.z, 12, 0.35, 0.35, 0.35, 0.08);
            sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 0.75F, 1.45F);
        } else {
            sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.45F, 1.35F);
        }

        return Math.max(0.0F, amount - reduced);
    }

    /** 筑基期起：满饱食度超额进食炼精（兼容所有原版与第三方美食模组）。 */
    public static void onExcessFoodConsumed(ServerPlayerEntity player, int nutrition) {
        if (nutrition <= 0) return;
        CultivationStage stage = CultivationData.stage(player);
        if (stage.ordinal() < CultivationStage.FOUNDATION_ESTABLISHMENT.ordinal()) {
            return;
        }
        int curFood = player.getHungerManager().getFoodLevel();
        int overflow = (curFood + nutrition) - 20;
        if (overflow <= 0) {
            return;
        }
        int effectiveOverflow = Math.min(nutrition, overflow);
        double qiGain = effectiveOverflow * 1.5;
        double physiqueGain = effectiveOverflow * 0.25;

        int roots = CultivationData.ensureSpiritRoots(player);
        double maxQi = CultivationProgression.maxQi(stage, CultivationData.subRealm(player), roots);
        double curQi = CultivationData.qi(player);
        if (curQi < maxQi) {
            CultivationData.setQi(player, Math.min(maxQi, curQi + qiGain));
        }
        CultivationData.setPhysique(player, CultivationData.physique(player) + physiqueGain);

        ServerWorld sw = player.getEntityWorld();
        sw.spawnParticles(ModParticles.inkWisp(0x8CF4DC, 0.9F),
                player.getX(), player.getY() + 1.0, player.getZ(), 5, 0.28, 0.25, 0.28, 0.02);
        player.sendMessage(Text.translatable("cultivation.instinct.food_refine",
                String.format("%.1f", qiGain)).withColor(0xFF98F2D8), true);
    }

    /** 每服务端 tick 驱动踏水无痕、凭虚御风缓降、二段跳重置与元婴出窍状态机。 */
    public static void tick(MinecraftServer server) {
        boolean isSecondTick = (server.getTicks() % 20 == 0);
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (!player.isAlive() || player.isSpectator()) {
                continue;
            }
            if (player.isOnGround() || player.isTouchingWater()) {
                USED_AIR_JUMP.remove(player.getUuid());
            }

            CultivationStage stage = CultivationData.stage(player);

            // 1. 筑基及以上：踏水无痕
            if (stage.ordinal() >= CultivationStage.FOUNDATION_ESTABLISHMENT.ordinal()) {
                tickWaterWalking(player);
            }

            // 2. 金丹及以上：凭虚御风缓降
            if (stage.ordinal() >= CultivationStage.GOLDEN_CORE.ordinal()) {
                tickAirGliding(player);
            } else {
                GLIDING_PLAYERS.remove(player.getUuid());
            }

            // 3. 元婴期起：元婴出窍遁逃态倒计时 & 冷却递减
            if (isSecondTick) {
                int cd = CultivationData.nascentEscapeCooldown(player);
                if (cd > 0) {
                    CultivationData.setNascentEscapeCooldown(player, cd - 1);
                }
            }
            int escapeTicks = CultivationData.nascentEscapeTicks(player);
            if (escapeTicks > 0) {
                tickNascentEscape(player, escapeTicks);
            }
        }
    }

    private static void tickWaterWalking(ServerPlayerEntity player) {
        if (!player.isSprinting() || player.isSneaking() || player.getAbilities().flying || player.hasVehicle()) {
            WATER_WALK_TICKS.remove(player.getUuid());
            return;
        }
        boolean creative = player.isCreative();
        double qi = CultivationData.qi(player);
        if (!creative && qi <= 2.0) {
            return;
        }

        ServerWorld sw = player.getEntityWorld();
        BlockPos feetPos = player.getBlockPos();
        BlockPos belowPos = BlockPos.ofFloored(player.getX(), player.getY() - 0.15, player.getZ());
        FluidState atFeet = sw.getFluidState(feetPos);
        FluidState below = sw.getFluidState(belowPos);
        boolean onWaterSurface = (below.isIn(FluidTags.WATER) || atFeet.isIn(FluidTags.WATER))
                && !player.isSubmergedIn(FluidTags.WATER);

        if (!onWaterSurface) {
            return;
        }

        Vec3d vel = player.getVelocity();
        if (vel.y < 0.02) {
            player.setVelocity(vel.x, 0.02, vel.z);
            player.velocityDirty = true;
        }
        player.fallDistance = 0.0F;

        int t = WATER_WALK_TICKS.getOrDefault(player.getUuid(), 0) + 1;
        WATER_WALK_TICKS.put(player.getUuid(), t);
        if (!creative && t % 10 == 0) {
            CultivationData.setQi(player, Math.max(0.0, qi - 0.3)); // 每秒 0.6 Qi
        }
        if (t % 6 == 0) {
            double waterY = Math.floor(player.getY()) + (atFeet.isIn(FluidTags.WATER) ? 0.88 : 0.02);
            VfxBroadcast.waterRipple(sw, player.getX(), Math.min(player.getY() + 0.02, waterY), player.getZ(),
                    0x9CEEFF, 1.15F, 16);
        }
    }

    private static void tickAirGliding(ServerPlayerEntity player) {
        if (!GLIDING_PLAYERS.contains(player.getUuid())) {
            return;
        }
        if (player.isOnGround() || player.isTouchingWater() || player.getAbilities().flying || player.hasVehicle()) {
            return;
        }
        Vec3d vel = player.getVelocity();
        if (vel.y >= -0.18) {
            return;
        }
        boolean creative = player.isCreative();
        double qi = CultivationData.qi(player);
        if (!creative && qi < 0.2) {
            return;
        }
        player.setVelocity(vel.x, -0.18, vel.z);
        player.velocityDirty = true;
        player.fallDistance = 0.0F;

        ServerWorld sw = player.getEntityWorld();
        if (!creative && sw.getServer().getTicks() % 10 == 0) {
            CultivationData.setQi(player, Math.max(0.0, qi - 0.2));
        }
        if (sw.getServer().getTicks() % 5 == 0) {
            sw.spawnParticles(ModParticles.inkWisp(primaryRootColor(player), 1.05F),
                    player.getX(), player.getY() + 0.15, player.getZ(), 2, 0.35, 0.08, 0.35, 0.01);
        }
    }

    /** 元婴期起：致死伤害瞬间触发元婴出窍保命。 */
    private static boolean allowPlayerDeath(ServerPlayerEntity player, DamageSource source) {
        if (source.isOf(DamageTypes.OUT_OF_WORLD)) {
            return true;
        }
        CultivationStage stage = CultivationData.stage(player);
        if (stage.ordinal() < CultivationStage.NASCENT_SOUL.ordinal()) {
            return true;
        }
        if (CultivationData.isNascentEscaping(player) || CultivationData.nascentEscapeCooldown(player) > 0) {
            return true;
        }

        // 拦截死亡，触发 8 秒元婴出窍遁逃态！
        player.setHealth(1.0F);
        CultivationData.setNascentEscapeCooldown(player, NASCENT_COOLDOWN_SECONDS);
        CultivationData.setNascentEscapeTicks(player, NASCENT_ESCAPE_DURATION);

        // 缩小体型 + 高速飞行 + 发光半透明意境
        EntityAttributeInstance scaleAttr = player.getAttributeInstance(EntityAttributes.SCALE);
        if (scaleAttr != null) {
            scaleAttr.removeModifier(NASCENT_SCALE_MOD_ID);
            scaleAttr.addTemporaryModifier(new EntityAttributeModifier(
                    NASCENT_SCALE_MOD_ID, -0.55, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        player.getAbilities().allowFlying = true;
        player.getAbilities().flying = true;
        player.getAbilities().setFlySpeed(0.11F);
        player.sendAbilitiesUpdate();

        player.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, NASCENT_ESCAPE_DURATION + 10, 0, false, false, true));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, NASCENT_ESCAPE_DURATION + 10, 0, false, false, true));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, NASCENT_ESCAPE_DURATION + 10, 2, false, false, true));

        ServerWorld sw = player.getEntityWorld();
        int col = primaryRootColor(player);
        VfxBroadcast.groundBaguaRing(sw, player.getX(), player.getY(), player.getZ(), col, 2.6F, 36, -1);
        sw.spawnParticles(ModParticles.runeGlyph(col, 1.4F), player.getX(), player.getY() + 1.0, player.getZ(), 14, 0.7, 0.7, 0.7, 0.04);
        sw.spawnParticles(ModParticles.swordGlint(0xFFF0A8, 1.8F), player.getX(), player.getY() + 1.0, player.getZ(), 4, 0.3, 0.3, 0.3, 0.02);
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_TOTEM_USE, SoundCategory.PLAYERS, 1.0F, 1.25F);

        XianxiaBannerPayload.send(
                player,
                Text.translatable("cultivation.nascent_escape.title"),
                Text.translatable("cultivation.nascent_escape.subtitle"),
                0xFF9DF0FF,
                85
        );
        return false;
    }

    private static void tickNascentEscape(ServerPlayerEntity player, int ticksLeft) {
        int next = ticksLeft - 1;
        CultivationData.setNascentEscapeTicks(player, next);

        ServerWorld sw = player.getEntityWorld();
        if (next % 4 == 0) {
            int col = primaryRootColor(player);
            sw.spawnParticles(ModParticles.inkWisp(col, 0.9F),
                    player.getX(), player.getY() + 0.4, player.getZ(), 2, 0.2, 0.2, 0.2, 0.01);
        }

        if (next > 0) {
            return;
        }

        finishNascentEscape(player, true);
    }

    private static void finishNascentEscape(ServerPlayerEntity player, boolean playEffects) {
        CultivationData.setNascentEscapeTicks(player, 0);

        // 8 秒生还结束（或断线/停服兜底清理）：消耗大量灵气重塑肉身，恢复 40% 气血并进入 60 秒元气虚弱期
        EntityAttributeInstance scaleAttr = player.getAttributeInstance(EntityAttributes.SCALE);
        if (scaleAttr != null) {
            scaleAttr.removeModifier(NASCENT_SCALE_MOD_ID);
        }
        boolean keepFly = player.isCreative() || player.isSpectator();
        player.getAbilities().allowFlying = keepFly;
        if (!keepFly) {
            player.getAbilities().flying = false;
        }
        player.getAbilities().setFlySpeed(0.05F);
        player.sendAbilitiesUpdate();

        double curQi = CultivationData.qi(player);
        CultivationData.setQi(player, Math.max(0.0, curQi * 0.55));
        player.setHealth(Math.min(player.getMaxHealth(), Math.max(player.getHealth(), player.getMaxHealth() * 0.40F)));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 1200, 0, false, true, true));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 1200, 0, false, true, true));

        if (!playEffects) {
            return;
        }

        ServerWorld sw = player.getEntityWorld();
        VfxBroadcast.groundBaguaRing(sw, player.getX(), player.getY(), player.getZ(), 0x8AF4DC, 2.2F, 28, -1);
        sw.spawnParticles(ModParticles.runeGlyph(0x8AF4DC, 1.3F), player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.5, 0.6, 0.5, 0.03);
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.85F, 1.15F);

        XianxiaBannerPayload.send(
                player,
                Text.translatable("cultivation.nascent_escape.reform_title"),
                Text.translatable("cultivation.nascent_escape.reform_subtitle"),
                0xFF7BE8D0,
                75
        );
    }

    public static int primaryRootColor(ServerPlayerEntity player) {
        int roots = CultivationData.ensureSpiritRoots(player);
        for (SpiritElement el : SpiritElement.values()) {
            if (SpiritElement.hasRoot(roots, el)) {
                return el.color();
            }
        }
        return 0x62F0DF;
    }
}
