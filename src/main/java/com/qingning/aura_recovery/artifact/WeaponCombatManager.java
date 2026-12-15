package com.qingning.aura_recovery.artifact;

import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.cultivation.ElementalReactionManager;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.entity.custom.SlashArcEntity;
import com.qingning.aura_recovery.item.custom.FlyingSwordItem;
import com.qingning.aura_recovery.network.WeaponCombatPayload;
import com.qingning.aura_recovery.particle.ModParticles;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import com.qingning.aura_recovery.sword.SwordData;
import com.qingning.aura_recovery.talisman.TalismanKind;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 四类锻造灵兵动作化战斗核心管理器：
 * <ul>
 *   <li><b>左键三段基础连招（1→2→3式）</b>：微垫步、扇形/直线真剑弧判定、灵枪枪尖甜区暴击、灵刀蓄积「刀势」、灵锤三段重钧碎控；</li>
 *   <li><b>独立按键招架弹反（默认 B）</b>：前 6 tick（0.30s）为「精准弹反 · 见招拆招」（无伤震退近战并挂上 +50% 破绽易伤、原路弹反投射物、回气涨剑势），后续按住维持横兵格挡减伤；</li>
 *   <li><b>右键实体行进战技与符箓弹道</b>：剑气新月逐刻破空、灵刀踏步地裂刀浪、灵枪肉身冲锋穿阵、灵锤三段延迟扩圈震地波、符箓旋转飞弹。</li>
 * </ul>
 */
public final class WeaponCombatManager {

    private static final int COMBO_WINDOW_TICKS = 30;        // 1.5 秒连段衔接窗口
    private static final int PERFECT_PARRY_TICKS = 6;        // 0.30 秒精准弹反帧
    private static final int MAX_GUARD_TICKS = 36;           // 最长 1.8 秒架招维持
    private static final int PARRY_RELEASE_COOLDOWN = 16;    // 收招后 0.8 秒防连点冷却

    private static final ThreadLocal<Boolean> IN_COMBO_DAMAGE = ThreadLocal.withInitial(() -> false);

    private static final class PlayerCombatState {
        int comboStage = 0; // 1, 2, 3
        ForgingWeaponType lastWeapon = ForgingWeaponType.FLYING_SWORD;
        long lastSwingTick = -100L;
        long comboExpiresTick = 0L;
        int saberMomentum = 0; // 0..3 层刀势
        final Set<Integer> hitEntitiesThisSwing = new HashSet<>();

        boolean guarding = false;
        long guardStartTick = -100L;
        long guardEndTick = 0L;
        long parryCooldownUntilTick = 0L;
        boolean swordArcFlip = false;
    }

    /** 逐刻飞行的月牙剑气 / 贴地刀浪。 */
    private static final class TravelingSlashWave {
        final ServerWorld world;
        final UUID ownerId;
        final boolean saberGroundWave;
        final SpiritElement element;
        final float potencyMult;
        final int color;
        Vec3d pos;
        final Vec3d vel;
        final double halfWidth;
        float baseDamage;
        int ticksLeft;
        int maxPierces;
        final Set<Integer> hitEntityIds = new HashSet<>();

        TravelingSlashWave(ServerWorld world, UUID ownerId, boolean saberGroundWave,
                           @Nullable SpiritElement element, float potencyMult, int color,
                           Vec3d pos, Vec3d vel, double halfWidth, float baseDamage,
                           int ticksLeft, int maxPierces) {
            this.world = world;
            this.ownerId = ownerId;
            this.saberGroundWave = saberGroundWave;
            this.element = element;
            this.potencyMult = potencyMult;
            this.color = color;
            this.pos = pos;
            this.vel = vel;
            this.halfWidth = halfWidth;
            this.baseDamage = baseDamage;
            this.ticksLeft = ticksLeft;
            this.maxPierces = maxPierces;
        }
    }

    /** 灵枪肉身持枪破阵冲锋状态。 */
    private static final class ActiveSpearDash {
        final ServerWorld world;
        final UUID playerId;
        final Vec3d dashVel;
        final float damage;
        final SpiritElement element;
        final float potencyMult;
        final int color;
        int ticksLeft;
        final Set<Integer> hitEntityIds = new HashSet<>();

        ActiveSpearDash(ServerWorld world, UUID playerId, Vec3d dashVel, float damage,
                        @Nullable SpiritElement element, float potencyMult, int color, int ticksLeft) {
            this.world = world;
            this.playerId = playerId;
            this.dashVel = dashVel;
            this.damage = damage;
            this.element = element;
            this.potencyMult = potencyMult;
            this.color = color;
            this.ticksLeft = ticksLeft;
        }
    }

    /** 灵锤延迟逐圈扩散震地波。 */
    private static final class DelayedShockwaveRing {
        final ServerWorld world;
        final UUID ownerId;
        final Vec3d center;
        final double innerRadius;
        final double outerRadius;
        final float damage;
        final SpiritElement element;
        final float potencyMult;
        final int color;
        long triggerTick;

        DelayedShockwaveRing(ServerWorld world, UUID ownerId, Vec3d center,
                             double innerRadius, double outerRadius, float damage,
                             @Nullable SpiritElement element, float potencyMult, int color, long triggerTick) {
            this.world = world;
            this.ownerId = ownerId;
            this.center = center;
            this.innerRadius = innerRadius;
            this.outerRadius = outerRadius;
            this.damage = damage;
            this.element = element;
            this.potencyMult = potencyMult;
            this.color = color;
            this.triggerTick = triggerTick;
        }
    }

    /** 逐刻飞行的实体感符箓飞弹（破邪神雷/五行伐符、定身符）。 */
    private static final class TravelingTalismanProjectile {
        final ServerWorld world;
        final UUID ownerId;
        final TalismanKind kind;
        final SpiritElement element;
        final float potencyMult;
        final int color;
        Vec3d pos;
        final Vec3d vel;
        int ticksLeft;

        TravelingTalismanProjectile(ServerWorld world, UUID ownerId, TalismanKind kind,
                                    SpiritElement element, float potencyMult, int color,
                                    Vec3d pos, Vec3d vel, int ticksLeft) {
            this.world = world;
            this.ownerId = ownerId;
            this.kind = kind;
            this.element = element;
            this.potencyMult = potencyMult;
            this.color = color;
            this.pos = pos;
            this.vel = vel;
            this.ticksLeft = ticksLeft;
        }
    }

    private static final Map<UUID, PlayerCombatState> STATES = new ConcurrentHashMap<>();
    /** 精准弹反命中的目标「破绽」到期 tick（受下一次灵兵攻击消耗并增伤 +50%）。 */
    private static final Map<UUID, Long> PARRY_EXPOSED_TARGETS = new ConcurrentHashMap<>();

    private static final List<TravelingSlashWave> SLASH_WAVES = new ArrayList<>();
    private static final List<ActiveSpearDash> SPEAR_DASHES = new ArrayList<>();
    private static final List<DelayedShockwaveRing> SHOCKWAVE_RINGS = new ArrayList<>();
    private static final List<TravelingTalismanProjectile> TALISMAN_PROJECTILES = new ArrayList<>();

    private WeaponCombatManager() {
    }

    public static void clear() {
        STATES.clear();
        PARRY_EXPOSED_TARGETS.clear();
        SLASH_WAVES.clear();
        SPEAR_DASHES.clear();
        SHOCKWAVE_RINGS.clear();
        TALISMAN_PROJECTILES.clear();
    }

    private static PlayerCombatState stateOf(ServerPlayerEntity player) {
        return STATES.computeIfAbsent(player.getUuid(), k -> new PlayerCombatState());
    }

    public static void handlePayload(ServerPlayerEntity player, WeaponCombatPayload payload) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        switch (payload.action()) {
            case WeaponCombatPayload.ACTION_COMBO_SWING -> onComboSwingPacket(player);
            case WeaponCombatPayload.ACTION_PARRY_START -> startParry(player);
            case WeaponCombatPayload.ACTION_PARRY_RELEASE -> releaseParry(player);
            default -> {
            }
        }
    }

    // ==================== 1. 左键三段动作连招 ====================

    public static void onComboSwingPacket(ServerPlayerEntity player) {
        ItemStack stack = player.getMainHandStack();
        PlayerCombatState st = stateOf(player);
        long now = player.getEntityWorld().getServer().getTicks();
        if (stack.isEmpty()) {
            onBareFistComboSwing(player, st, now);
            return;
        }
        if (!(stack.getItem() instanceof FlyingSwordItem weapon)) {
            return;
        }
        if (st.guarding) {
            return;
        }
        if (now == st.lastSwingTick) {
            return; // 同一刻已由 postHit 推进过
        }
        boolean isThunderSword = weapon.getWeaponType() == ForgingWeaponType.FLYING_SWORD
                && isWeaponArtActive(player, ForgingWeaponType.FLYING_SWORD,
                com.qingning.aura_recovery.cultivation.CultivationTechniques.THUNDER_SWIFT_SWORD);
        // 最小挥砍间隔保护（惊雷疾剑诀缩短 20% 至 5 tick）
        int minInterval = switch (weapon.getWeaponType()) {
            case FLYING_SWORD -> isThunderSword ? 5 : 6;
            case SPIRIT_SPEAR -> 7;
            case SPIRIT_SABER -> 8;
            case SPIRIT_HAMMER -> 11;
        };
        if (now - st.lastSwingTick < minInterval) {
            return;
        }
        executeComboStep(player, stack, weapon, null);
    }

    private static boolean isWeaponArtActive(ServerPlayerEntity player, ForgingWeaponType wType,
                                             com.qingning.aura_recovery.cultivation.CultivationTechniques.Technique tech) {
        var artType = com.qingning.aura_recovery.cultivation.CultivationTechniques.WeaponArtType.fromForgingType(wType);
        return artType != null && tech.id().toString().equals(CultivationData.activeWeaponArt(player, artType));
    }

    /** 体修空手三段武学连招：一式寸劲冲拳 / 二式铁山横摆 / 三式八荒踏地 + 金刚伏魔拳隔空拳风！ */
    private static void onBareFistComboSwing(ServerPlayerEntity player, PlayerCombatState st, long now) {
        boolean hasFistArt = !CultivationData.activeWeaponArt(player,
                com.qingning.aura_recovery.cultivation.CultivationTechniques.WeaponArtType.BARE_FIST).isEmpty();
        boolean copperBody = com.qingning.aura_recovery.body.BodyData.realm(player).ordinal()
                >= com.qingning.aura_recovery.body.BodyRealm.IRON_SKIN.ordinal();
        if (!hasFistArt && !copperBody) {
            return;
        }
        if (now - st.lastSwingTick < 5) {
            return;
        }
        if (now > st.comboExpiresTick) {
            st.comboStage = 1;
        } else {
            st.comboStage = (st.comboStage % 3) + 1;
        }
        st.lastSwingTick = now;
        st.comboExpiresTick = now + COMBO_WINDOW_TICKS;

        ServerWorld sw = player.getEntityWorld();
        Vec3d dir = player.getRotationVec(1.0F).normalize();
        Vec3d eye = player.getEyePos();
        int col = 0xFFFF622E;
        float baseAtk = (float) player.getAttributeValue(EntityAttributes.ATTACK_DAMAGE)
                + (float) com.qingning.aura_recovery.body.BodyData.realm(player).bareHandBonus();

        if (st.comboStage == 1) {
            // 第一式「寸劲冲拳」
            if (!player.isSneaking() && player.isOnGround()) {
                applyForwardStep(player, 0.22);
            }
            SlashArcEntity.spawn(sw, player, eye.subtract(0, 0.2, 0).add(dir.multiply(0.95)), dir, 0.35,
                    SlashArcEntity.STYLE_SPEAR_THRUST, col, 2.2F, 0.0F, 6, null, 1.0F, 0.0F, 0, true);
            sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, SoundCategory.PLAYERS, 0.85F, 1.25F);
            for (LivingEntity t : sw.getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(3.4, 2.0, 3.4),
                    e -> e != player && e.isAlive() && !(e instanceof PlayerEntity))) {
                Vec3d to = t.getBoundingBox().getCenter().subtract(eye);
                if (to.lengthSquared() > 1e-4 && to.normalize().dotProduct(dir) > 0.55) {
                    t.damage(sw, sw.getDamageSources().playerAttack(player), baseAtk * 1.05F);
                }
            }
        } else if (st.comboStage == 2) {
            // 第二式「铁山横摆」
            com.qingning.aura_recovery.cultivation.VfxBroadcast.bladeSweep(
                    sw, player, SlashArcEntity.STYLE_SABER_CLEAVE,
                    player.getYaw(), player.getPitch(), 8.0F,
                    2.2F, 2, 1.0F, col, 1.05F, 7);
            sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.95F, 0.9F);
            for (LivingEntity t : sw.getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(3.6, 2.0, 3.6),
                    e -> e != player && e.isAlive() && !(e instanceof PlayerEntity))) {
                Vec3d to = t.getBoundingBox().getCenter().subtract(eye);
                if (to.lengthSquared() > 1e-4 && to.normalize().dotProduct(dir) > 0.25) {
                    t.damage(sw, sw.getDamageSources().playerAttack(player), baseAtk * 1.2F);
                    t.takeKnockback(0.65, player.getX() - t.getX(), player.getZ() - t.getZ());
                }
            }
        } else {
            // 第三式「八荒踏地」
            Vec3d ground = player.getEntityPos();
            sw.spawnParticles(ModParticles.SHOCKWAVE_RING, ground.x, ground.y + 0.15, ground.z, 1, 0, 0, 0, 0);
            spawnGroundDebrisBurst(sw, ground, 2.5, 18);
            sw.playSound(null, ground.x, ground.y, ground.z,
                    SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.65F, 0.9F);
            boolean hitAny = false;
            for (LivingEntity t : sw.getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(4.0, 2.2, 4.0),
                    e -> e != player && e.isAlive() && !(e instanceof PlayerEntity))) {
                t.damage(sw, sw.getDamageSources().playerAttack(player), baseAtk * 1.45F);
                t.addVelocity(0.0, 0.36, 0.0);
                t.velocityDirty = true;
                hitAny = true;
            }
            if (hitAny) {
                com.qingning.aura_recovery.body.BodyData.setBloodQi(player,
                        com.qingning.aura_recovery.body.BodyData.bloodQi(player) + 12);
            }
        }

        // 金刚伏魔拳激活期间，每次空手平 A 额外轰出一道 7 格赤金隔空拳风冲击弹！
        if (com.qingning.aura_recovery.cultivation.CultivationSkillManager.isVajraFistActive(player, now)) {
            com.qingning.aura_recovery.cultivation.CultivationSkillManager.spawnVajraFistWave(sw, player, baseAtk * 1.15F);
        }
    }

    /** 由 {@link FlyingSwordItem#postHit} 调用，与左键弧光连段无缝合流且绝不重复结算主目标基础伤害。 */
    public static void onPrimaryMeleeHit(ServerPlayerEntity player, LivingEntity primaryTarget,
                                         ItemStack stack, FlyingSwordItem weapon) {
        if (IN_COMBO_DAMAGE.get()) {
            return;
        }
        PlayerCombatState st = stateOf(player);
        long now = player.getEntityWorld().getServer().getTicks();
        if (now == st.lastSwingTick) {
            // 同一刻 onComboSwingPacket 已经跑过：若主目标尚未吃连段特效则补上额外灵伤与五行印记
            if (st.hitEntitiesThisSwing.add(primaryTarget.getId())) {
                applyComboHitEffects(player.getEntityWorld(), player, primaryTarget,
                        weapon.getWeaponType(), FlyingSwordItem.getData(stack), st.comboStage, st, true);
            }
            return;
        }
        executeComboStep(player, stack, weapon, primaryTarget);
    }

    private static void executeComboStep(ServerPlayerEntity player, ItemStack stack,
                                         FlyingSwordItem weapon, @Nullable LivingEntity directHitTarget) {
        ServerWorld sw = player.getEntityWorld();
        long now = sw.getServer().getTicks();
        PlayerCombatState st = stateOf(player);
        ForgingWeaponType wType = weapon.getWeaponType();
        ArtifactData data = FlyingSwordItem.getData(stack);

        boolean isAzureSword = wType == ForgingWeaponType.FLYING_SWORD
                && isWeaponArtActive(player, wType, com.qingning.aura_recovery.cultivation.CultivationTechniques.AZURE_SWORD_ART);
        boolean isMountainHammer = wType == ForgingWeaponType.SPIRIT_HAMMER
                && isWeaponArtActive(player, wType, com.qingning.aura_recovery.cultivation.CultivationTechniques.MOUNTAIN_SHAKER_HAMMER);
        int maxCombo = isAzureSword ? 4 : 3;

        if (wType != st.lastWeapon || now > st.comboExpiresTick) {
            st.comboStage = 1;
        } else {
            st.comboStage = (st.comboStage % maxCombo) + 1;
        }
        st.lastWeapon = wType;
        st.lastSwingTick = now;
        st.comboExpiresTick = now + COMBO_WINDOW_TICKS;
        st.hitEntitiesThisSwing.clear();

        ArtifactPoseType clip = ArtifactPoseType.comboClipFor(wType, Math.min(3, st.comboStage));
        int clipTicks = Math.max(7, Math.round(clip.durationSeconds() * 20.0F));
        PlayerArtifactPoseManager.broadcastPose(sw, player, clip, clipTicks);

        // 微垫步身法（潜行时不垫步，方便悬崖边稳定输出）
        if (!player.isSneaking() && player.isOnGround()) {
            double stepStrength = switch (wType) {
                case FLYING_SWORD -> st.comboStage >= 4 ? 0.30 : (st.comboStage >= 2 ? 0.17 : 0.08);
                case SPIRIT_SABER -> st.comboStage == 3 ? 0.25 : 0.10;
                case SPIRIT_SPEAR -> st.comboStage == 3 ? 0.30 : 0.12;
                case SPIRIT_HAMMER -> st.comboStage == 3 ? 0.20 : 0.06;
            };
            applyForwardStep(player, stepStrength);
        }
        // 灵锤第三式短暂沉钧抗退（撼山震天诀挥击全程微霸体）
        if (wType == ForgingWeaponType.SPIRIT_HAMMER && (st.comboStage == 3 || isMountainHammer)) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 14, 0, false, false, false));
        }

        playComboSwingFxAndSound(sw, player, wType, st.comboStage, data, st);

        // 结算直击主目标的连段附伤与词条（不重复扣基础普攻伤害）
        if (directHitTarget != null && directHitTarget.isAlive()) {
            st.hitEntitiesThisSwing.add(directHitTarget.getId());
            applyComboHitEffects(sw, player, directHitTarget, wType, data, st.comboStage, st, true);
        }

        // 结算剑弧/枪线/锤震内的其余目标（或准星未指中实体时的真实挥砍命中！）
        sweepComboArcTargets(sw, player, wType, data, st.comboStage, st);
    }

    private static void sweepComboArcTargets(ServerWorld sw, ServerPlayerEntity player,
                                             ForgingWeaponType wType, ArtifactData data,
                                             int stage, PlayerCombatState st) {
        Vec3d eye = player.getEyePos();
        Vec3d look = player.getRotationVec(1.0F).normalize();
        Vec3d flatLook = new Vec3d(look.x, 0.0, look.z);
        if (flatLook.lengthSquared() < 1.0E-4) {
            flatLook = new Vec3d(0, 0, 1);
        } else {
            flatLook = flatLook.normalize();
        }

        double reach = switch (wType) {
            case FLYING_SWORD -> stage == 3 ? 4.1 : 3.65;
            case SPIRIT_SABER -> stage == 3 ? 4.2 : 3.85;
            case SPIRIT_SPEAR -> stage == 2 ? 3.85 : (stage == 3 ? 5.2 : 4.9);
            case SPIRIT_HAMMER -> stage == 3 ? 3.9 : 3.45;
        };
        double minDot = switch (wType) {
            case FLYING_SWORD -> stage == 3 ? 0.15 : 0.52;  // 三式宽新月横扫
            case SPIRIT_SABER -> 0.32;                      // 大开大合宽幅横斩
            case SPIRIT_SPEAR -> stage == 2 ? 0.30 : 0.86;  // 一、三式精准枪线，二式横扫千军
            case SPIRIT_HAMMER -> stage == 3 ? 0.10 : 0.48; // 三式震地大范围
        };

        float baseAttackDamage = (float) player.getAttributeValue(EntityAttributes.ATTACK_DAMAGE);
        float stageMult = switch (stage) {
            case 1 -> 0.95F;
            case 2 -> 1.08F;
            default -> 1.32F;
        };

        Box search = player.getBoundingBox().expand(reach + 0.5, 2.2, reach + 0.5);
        IN_COMBO_DAMAGE.set(true);
        try {
            for (LivingEntity target : sw.getEntitiesByClass(LivingEntity.class, search,
                    e -> e != player && e.isAlive() && !(e instanceof PlayerEntity))) {
                if (st.hitEntitiesThisSwing.contains(target.getId())) {
                    continue;
                }
                Vec3d center = target.getBoundingBox().getCenter();
                double dist = eye.distanceTo(center);
                if (dist > reach + target.getWidth() * 0.5) {
                    continue;
                }
                Vec3d toTarget = center.subtract(eye);
                Vec3d flatTo = new Vec3d(target.getX() - player.getX(), 0.0, target.getZ() - player.getZ());
                double dot = toTarget.lengthSquared() > 1.0E-4 ? toTarget.normalize().dotProduct(look) : 1.0;
                double flatDot = flatTo.lengthSquared() > 1.0E-4 ? flatTo.normalize().dotProduct(flatLook) : 1.0;
                if (Math.max(dot, flatDot) < minDot) {
                    continue;
                }
                if (!player.canSee(target)) {
                    continue;
                }

                st.hitEntitiesThisSwing.add(target.getId());
                float dealt = baseAttackDamage * stageMult;
                DamageSource src = sw.getDamageSources().playerAttack(player);
                if (target.damage(sw, src, dealt)) {
                    applyComboHitEffects(sw, player, target, wType, data, stage, st, false);
                }
            }
        } finally {
            IN_COMBO_DAMAGE.set(false);
        }
    }

    private static void applyComboHitEffects(ServerWorld sw, ServerPlayerEntity player, LivingEntity target,
                                             ForgingWeaponType wType, ArtifactData data,
                                             int stage, PlayerCombatState st, boolean wasDirectVanillaHit) {
        float stageBonusScale = stage >= 4 ? 0.52F : (stage == 3 ? 0.42F : (stage == 2 ? 0.30F : 0.22F));
        float bonusDmg = data.swordQiDamage() * stageBonusScale;

        // 心法近战加成：太白庚金剑典（剑 +15%）、离火九阳录（爆发段 +18%）
        if (wType == ForgingWeaponType.FLYING_SWORD) {
            double taibai = CultivationData.mindTechniqueResonance(player,
                    com.qingning.aura_recovery.cultivation.CultivationTechniques.TAIBAI_GOLD_SWORD);
            if (taibai > 0.0) {
                bonusDmg *= (float) (1.0 + 0.15 * taibai);
            }
        }
        if (stage >= 3) {
            double lihuo = CultivationData.mindTechniqueResonance(player,
                    com.qingning.aura_recovery.cultivation.CultivationTechniques.LIHUO_NINE_SUNS);
            if (lihuo > 0.0) {
                bonusDmg *= (float) (1.0 + 0.18 * lihuo);
            }
        }

        boolean isRoamingSpear = wType == ForgingWeaponType.SPIRIT_SPEAR
                && isWeaponArtActive(player, wType, com.qingning.aura_recovery.cultivation.CultivationTechniques.ROAMING_DRAGON_SPEAR);
        boolean isMountainHammer = wType == ForgingWeaponType.SPIRIT_HAMMER
                && isWeaponArtActive(player, wType, com.qingning.aura_recovery.cultivation.CultivationTechniques.MOUNTAIN_SHAKER_HAMMER);
        boolean isAzureSword = wType == ForgingWeaponType.FLYING_SWORD
                && isWeaponArtActive(player, wType, com.qingning.aura_recovery.cultivation.CultivationTechniques.AZURE_SWORD_ART);
        boolean isThunderSword = wType == ForgingWeaponType.FLYING_SWORD
                && isWeaponArtActive(player, wType, com.qingning.aura_recovery.cultivation.CultivationTechniques.THUNDER_SWIFT_SWORD);

        // 灵枪第一式/第三式「枪尖甜区（游龙破阵枪放宽至 2.6m，普通 3.0m）」触发锋芒贯甲暴击！
        double dist = player.distanceTo(target);
        double sweetSpot = isRoamingSpear ? 2.6 : 3.0;
        if (wType == ForgingWeaponType.SPIRIT_SPEAR && stage != 2 && dist >= sweetSpot) {
            bonusDmg = bonusDmg * 1.45F + 2.5F;
            sw.spawnParticles(ParticleTypes.CRIT,
                    target.getX(), target.getY() + 1.0, target.getZ(), 8, 0.25, 0.25, 0.25, 0.1);
            sw.playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.ITEM_TRIDENT_HIT, SoundCategory.PLAYERS, 0.75F, 1.35F);
        }

        // 撼山震天诀：第 3 段重锤对冰冻/迟缓目标额外 +60% 碎岩重创！
        if (isMountainHammer && stage == 3
                && (target.getFrozenTicks() > 0 || target.hasStatusEffect(StatusEffects.SLOWNESS))) {
            bonusDmg *= 1.60F;
        }

        // 若目标带有弹反「破绽」标记 -> +50% 破招重创！
        float parryMult = consumeParryExposedMultiplier(sw, player, target);
        // 若目标带有水+金「寒锋破甲」碎冰易伤 -> +45% 碎冰重创！
        float frostMult = ElementalReactionManager.consumeFrostShatterMultiplier(sw, target);

        float extraTotal = bonusDmg * parryMult * frostMult;
        if (wasDirectVanillaHit && (parryMult > 1.01F || frostMult > 1.01F)) {
            float baseAtk = (float) player.getAttributeValue(EntityAttributes.ATTACK_DAMAGE);
            extraTotal += baseAtk * (parryMult * frostMult - 1.0F);
        }
        if (stage >= 3 && wasDirectVanillaHit) {
            extraTotal += (float) player.getAttributeValue(EntityAttributes.ATTACK_DAMAGE) * 0.25F;
        }

        IN_COMBO_DAMAGE.set(true);
        try {
            if (extraTotal > 0.1F && target.isAlive()) {
                target.timeUntilRegen = 0;
                target.damage(sw, sw.getDamageSources().magic(), extraTotal);
            }
        } finally {
            IN_COMBO_DAMAGE.set(false);
        }

        // 器型连段特色机制 + 兵诀进化
        switch (wType) {
            case FLYING_SWORD -> {
                if (isAzureSword && stage == 4) {
                    // 青莲剑歌第 4 段「青莲绽」：额外回复 4 灵气 + 10 剑势
                    SwordData.setMomentum(player, SwordData.momentum(player) + 10);
                    if (CultivationData.stage(player).ordinal() >= CultivationStage.QI_REFINING.ordinal()) {
                        ArtisanManager.restorePlayerQi(player, 4.0);
                    }
                    sw.spawnParticles(ModParticles.petalLeaf(0x4CE09B, 1.3F),
                            target.getX(), target.getY() + 1.0, target.getZ(), 10, 0.4, 0.3, 0.4, 0.05);
                } else if (stage == 3) {
                    SwordData.setMomentum(player, SwordData.momentum(player) + 6);
                    if (CultivationData.stage(player).ordinal() >= CultivationStage.QI_REFINING.ordinal()) {
                        ArtisanManager.restorePlayerQi(player, 2.0);
                    }
                    if (isThunderSword && target.isAlive()) {
                        // 惊雷疾剑诀第 3 段：目标头顶 4 格劈落微缩剑雷 + 雷元素反应！
                        Vec3d top = target.getEntityPos().add(0, 4.2, 0);
                        com.qingning.aura_recovery.cultivation.VfxBroadcast.lightningArc(
                                sw, top, target.getEyePos(), 0xB86BFF, 0.22F, 8, 2);
                        ElementalReactionManager.applyElementAndReact(sw, target, player,
                                SpiritElement.LIGHTNING, data.grade().potencyMultiplier(), data.swordQiDamage());
                        sw.playSound(null, target.getX(), target.getY() + 1.0, target.getZ(),
                                SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, SoundCategory.PLAYERS, 0.55F, 1.7F);
                    }
                }
            }
            case SPIRIT_SABER -> {
                st.saberMomentum = Math.min(3, st.saberMomentum + 1);
                if (stage == 2) {
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 50, 0));
                } else if (stage == 3) {
                    target.takeKnockback(0.65, player.getX() - target.getX(), player.getZ() - target.getZ());
                }
            }
            case SPIRIT_SPEAR -> {
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 45, 0));
                if (stage == 2) {
                    target.takeKnockback(0.60, player.getX() - target.getX(), player.getZ() - target.getZ());
                } else if (stage == 3) {
                    if (isRoamingSpear) {
                        // 游龙破阵枪第 3 段「升龙挑」：强力挑飞 vy+0.62 + 1.5s 滞空缓落破绽！
                        target.addVelocity(0.0, 0.62, 0.0);
                        target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 30, 0));
                    } else {
                        target.addVelocity(0.0, 0.32, 0.0);
                    }
                    target.velocityDirty = true;
                }
            }
            case SPIRIT_HAMMER -> {
                target.takeKnockback(stage == 3 ? 0.85 : 0.45, player.getX() - target.getX(), player.getZ() - target.getZ());
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, stage == 3 ? 70 : 40, stage == 3 ? 2 : 1));
                if (stage == 3) {
                    ElementalReactionManager.tryHeavySlamShatter(sw, target, player,
                            data.grade().potencyMultiplier(), data.swordQiDamage());
                }
            }
        }

        sw.spawnParticles(new SpiritAuraParticleEffect(data.accentColor()),
                target.getX(), target.getY() + 1.0, target.getZ(), 8 + stage * 3, 0.28, 0.32, 0.28, 0.04);
        ElementalReactionManager.applyElementAndReact(sw, target, player,
                data.element(), data.grade().potencyMultiplier(), data.swordQiDamage());
    }

    private static void playComboSwingFxAndSound(ServerWorld sw, ServerPlayerEntity player,
                                                 ForgingWeaponType wType, int stage, ArtifactData data,
                                                 PlayerCombatState st) {
        Vec3d dir = player.getRotationVec(1.0F).normalize();
        Vec3d chestFront = player.getEyePos().subtract(0, 0.24, 0).add(dir.multiply(1.32));
        int color = data.accentColor();

        switch (wType) {
            case FLYING_SWORD -> {
                boolean isAzure = isWeaponArtActive(player, wType, com.qingning.aura_recovery.cultivation.CultivationTechniques.AZURE_SWORD_ART);
                boolean isThunder = isWeaponArtActive(player, wType, com.qingning.aura_recovery.cultivation.CultivationTechniques.THUNDER_SWIFT_SWORD);
                int fxCol = isThunder ? 0xB86BFF : (isAzure ? 0x4CE09B : color);
                float pitch = stage == 1 ? 1.28F : (stage == 2 ? 1.42F : 1.12F);
                sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.85F, pitch);
                if (isAzure) {
                    sw.spawnParticles(ModParticles.petalLeaf(0x4CE09B, 1.0F),
                            chestFront.x, chestFront.y, chestFront.z, 5, 0.35, 0.25, 0.35, 0.03);
                }
                if (isAzure && stage == 4) {
                    // 第 4 段「青莲绽」：交错绽开 3 道小型青碧剑弧！
                    for (float r : new float[]{-36.0F, 0.0F, 36.0F}) {
                        com.qingning.aura_recovery.cultivation.VfxBroadcast.bladeSweep(
                                sw, player, SlashArcEntity.STYLE_SWORD_QI,
                                player.getYaw(), player.getPitch(), r,
                                2.35F, 3, r < 0 ? -1.0F : 1.0F, 0x4CE09B, 1.10F, 9);
                    }
                } else {
                    float roll = stage == 1 ? -28.0F : (stage == 2 ? 30.0F : -8.0F);
                    float sweepSign = stage == 2 ? -1.0F : 1.0F;
                    float radius = stage == 1 ? 2.05F : (stage == 2 ? 2.15F : 2.55F);
                    float chordScale = stage == 3 ? 1.15F : (stage == 2 ? 0.96F : 0.92F);
                    int dur = stage == 3 ? 9 : 7;
                    com.qingning.aura_recovery.cultivation.VfxBroadcast.bladeSweep(
                            sw, player, SlashArcEntity.STYLE_SWORD_QI,
                            player.getYaw(), player.getPitch(), roll,
                            radius, Math.min(3, stage), sweepSign, fxCol, chordScale, dur);
                }
            }
            case SPIRIT_SABER -> {
                boolean isRaging = isWeaponArtActive(player, wType, com.qingning.aura_recovery.cultivation.CultivationTechniques.RAGING_WAVE_SABER);
                float pitch = stage == 3 ? 0.72F : (stage == 2 ? 0.92F : 0.82F);
                sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.0F, pitch);
                float roll = stage == 1 ? -14.0F : (stage == 2 ? 34.0F : 86.0F);
                float sweepSign = stage == 2 ? -1.0F : 1.0F;
                float radius = (stage == 1 ? 2.25F : (stage == 2 ? 2.35F : 2.75F)) * (isRaging ? 1.20F : 1.0F);
                float chordScale = stage == 3 ? 1.25F : (stage == 2 ? 1.05F : 1.00F);
                int dur = stage == 3 ? 10 : 8;
                com.qingning.aura_recovery.cultivation.VfxBroadcast.bladeSweep(
                        sw, player, SlashArcEntity.STYLE_SABER_CLEAVE,
                        player.getYaw(), player.getPitch(), roll,
                        radius, stage, sweepSign, isRaging ? 0xFF7828 : color, chordScale, dur);
                if (stage == 3) {
                    sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, SoundCategory.PLAYERS, 0.95F, 0.82F);
                    Vec3d flatDir = new Vec3d(dir.x, 0.0, dir.z);
                    flatDir = flatDir.lengthSquared() > 1.0E-4 ? flatDir.normalize() : new Vec3d(0, 0, 1);
                    Vec3d groundHit = new Vec3d(player.getX() + flatDir.x * 2.1, player.getY() + 0.10, player.getZ() + flatDir.z * 2.1);
                    sw.spawnParticles(ModParticles.SHOCKWAVE_RING, groundHit.x, groundHit.y + 0.06, groundHit.z, 1, 0, 0, 0, 0);
                    spawnGroundDebrisBurst(sw, groundHit, 1.85, 18);

                    // 狂澜断岳刀：满 3 层刀势进化为「断岳开山斩」（6.5 格爆燃地裂冲击带）
                    if (isRaging && st.saberMomentum >= 3) {
                        st.saberMomentum = 0;
                        float fissureDmg = data.swordQiDamage() * 1.45F;
                        for (double d = 1.5; d <= 6.5; d += 1.2) {
                            Vec3d pt = player.getEntityPos().add(flatDir.multiply(d));
                            sw.spawnParticles(ModParticles.emberSpark(0xFF7828, 1.35F), pt.x, pt.y + 0.3, pt.z, 6, 0.4, 0.2, 0.4, 0.06);
                            spawnGroundDebrisBurst(sw, pt, 0.9, 6);
                            for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, Box.of(pt.add(0, 0.8, 0), 2.4, 2.4, 2.4),
                                    ent -> ent != player && ent.isAlive() && !(ent instanceof PlayerEntity))) {
                                e.damage(sw, sw.getDamageSources().magic(), fissureDmg);
                                e.addVelocity(flatDir.x * 0.35, 0.55, flatDir.z * 0.35);
                                e.velocityDirty = true;
                            }
                        }
                        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.85F, 0.78F);
                    }
                }
            }
            case SPIRIT_SPEAR -> {
                if (stage == 2) {
                    sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.95F, 1.05F);
                    SlashArcEntity.spawn(sw, player, chestFront.add(dir.multiply(0.3)), dir, 0.22,
                            SlashArcEntity.STYLE_SWORD_QI, color, 3.25F, 6.0F, 7,
                            null, 1.0F, 0.0F, 0, true);
                    spawnArcParticles(sw, player, 2.6, 62, false, color);
                } else {
                    sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.ITEM_TRIDENT_THROW.value(), SoundCategory.PLAYERS, 0.85F, stage == 3 ? 1.12F : 1.42F);
                    float coneLen = stage == 3 ? 3.7F : 2.65F;
                    SlashArcEntity.spawn(sw, player, chestFront.add(dir.multiply(0.55)), dir, stage == 3 ? 0.42 : 0.30,
                            SlashArcEntity.STYLE_SPEAR_THRUST, color, coneLen, 0.0F, stage == 3 ? 9 : 7,
                            null, 1.0F, 0.0F, 0, true);
                    for (int i = 2; i <= 7; i++) {
                        Vec3d p = player.getEyePos().subtract(0, 0.18, 0).add(dir.multiply(i * 0.62));
                        sw.spawnParticles(new SpiritAuraParticleEffect(color), p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.01);
                    }
                }
            }
            case SPIRIT_HAMMER -> {
                boolean isMountain = isWeaponArtActive(player, wType, com.qingning.aura_recovery.cultivation.CultivationTechniques.MOUNTAIN_SHAKER_HAMMER);
                sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, SoundCategory.PLAYERS, 0.95F, stage == 3 ? 0.60F : 0.76F);
                if (stage == 3) {
                    Vec3d flatDir = new Vec3d(dir.x, 0.0, dir.z);
                    flatDir = flatDir.lengthSquared() > 1.0E-4 ? flatDir.normalize() : new Vec3d(0, 0, 1);
                    Vec3d impact = new Vec3d(player.getX() + flatDir.x * 1.85, player.getY() + 0.08, player.getZ() + flatDir.z * 1.85);
                    SlashArcEntity.spawn(sw, player, impact, flatDir, 0.0,
                            SlashArcEntity.STYLE_HAMMER_SHOCKWAVE, color, 3.85F, 0.0F, 11,
                            null, 1.0F, 0.0F, 0, true);
                    SlashArcEntity.spawn(sw, player, impact, flatDir, 0.0,
                            SlashArcEntity.STYLE_HAMMER_SHOCKWAVE, 0xFFFFE6A8, 2.35F, 0.0F, 9,
                            null, 1.0F, 0.0F, 0, true);
                    sw.spawnParticles(ModParticles.SHOCKWAVE_RING, impact.x, impact.y + 0.12, impact.z, 1, 0, 0, 0, 0);
                    sw.spawnParticles(ParticleTypes.EXPLOSION, impact.x, impact.y + 0.35, impact.z, 2, 0.4, 0.15, 0.4, 0.0);
                    spawnGroundDebrisBurst(sw, impact, 2.6, 26);
                    if (isMountain) {
                        // 撼山震天诀第 3 段：四周环形刺出 5 根 3D 岩石地刺！
                        for (int i = 0; i < 5; i++) {
                            double ang = (Math.PI * 2.0 * i) / 5.0;
                            Vec3d sp = impact.add(Math.cos(ang) * 2.3, -0.15, Math.sin(ang) * 2.3);
                            com.qingning.aura_recovery.cultivation.VfxBroadcast.spellConstruct(
                                    sw, com.qingning.aura_recovery.network.SpawnVfxPayload.CONSTRUCT_EARTH_SPIKE,
                                    sp, sp.add(0, 1.9, 0), 0xD89638, 1.05F, 15);
                        }
                    }
                    sw.playSound(null, impact.x, impact.y, impact.z,
                            SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.85F, 0.68F);
                    sw.playSound(null, impact.x, impact.y, impact.z,
                            SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.45F, 0.85F);
                } else {
                    float roll = stage == 1 ? -18.0F : 18.0F;
                    SlashArcEntity.spawn(sw, player, chestFront, dir, 0.18,
                            SlashArcEntity.STYLE_SABER_CLEAVE, color, stage == 1 ? 2.35F : 2.55F, roll, 6,
                            null, 1.0F, 0.0F, 0, true);
                    spawnArcParticles(sw, player, 2.1, 48, stage == 2, color);
                }
            }
        }
    }

    /** 以落点下方真实方块材质生成环形飞溅碎石粒子，强化重锤砸地与重刀裂地打击感。 */
    private static void spawnGroundDebrisBurst(ServerWorld sw, Vec3d center, double radius, int count) {
        BlockPos under = BlockPos.ofFloored(center.x, center.y - 0.35, center.z);
        BlockState ground = sw.getBlockState(under);
        if (ground.isAir()) {
            ground = Blocks.STONE.getDefaultState();
        }
        BlockStateParticleEffect debris = new BlockStateParticleEffect(ParticleTypes.BLOCK, ground);
        for (int i = 0; i < count; i++) {
            double ang = (Math.PI * 2.0 * i) / count + sw.random.nextDouble() * 0.25;
            double r = radius * (0.35 + sw.random.nextDouble() * 0.65);
            double px = center.x + Math.cos(ang) * r;
            double pz = center.z + Math.sin(ang) * r;
            sw.spawnParticles(debris, px, center.y + 0.18, pz, 2, 0.15, 0.22, 0.15, 0.14);
        }
    }

    private static void spawnArcParticles(ServerWorld sw, ServerPlayerEntity player,
                                          double radius, double halfDeg, boolean reverse, int color) {
        Vec3d origin = player.getEyePos().subtract(0, 0.22, 0);
        Vec3d look = player.getRotationVec(1.0F);
        double baseYaw = Math.atan2(look.z, look.x);
        int pts = 9;
        for (int i = 0; i < pts; i++) {
            double t = (i / (double) (pts - 1)) * 2.0 - 1.0;
            if (reverse) {
                t = -t;
            }
            double ang = baseYaw + Math.toRadians(t * halfDeg);
            double px = origin.x + Math.cos(ang) * radius;
            double py = origin.y - t * 0.16;
            double pz = origin.z + Math.sin(ang) * radius;
            sw.spawnParticles(new SpiritAuraParticleEffect(color), px, py, pz, 1, 0.03, 0.03, 0.03, 0.005);
        }
    }

    // ==================== 2. 独立按键招架与精准弹反 ====================

    public static void startParry(ServerPlayerEntity player) {
        ItemStack stack = player.getMainHandStack();
        if (!(stack.getItem() instanceof FlyingSwordItem)) {
            return;
        }
        ServerWorld sw = player.getEntityWorld();
        long now = sw.getServer().getTicks();
        PlayerCombatState st = stateOf(player);
        if (st.guarding || now < st.parryCooldownUntilTick) {
            return;
        }
        st.guarding = true;
        st.guardStartTick = now;
        st.guardEndTick = now + MAX_GUARD_TICKS;

        PlayerArtifactPoseManager.broadcastPose(sw, player, ArtifactPoseType.WEAPON_PARRY_GUARD, MAX_GUARD_TICKS);
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_ARMOR_EQUIP_IRON.value(), SoundCategory.PLAYERS, 0.85F, 1.25F);
    }

    public static void releaseParry(ServerPlayerEntity player) {
        PlayerCombatState st = stateOf(player);
        if (!st.guarding) {
            return;
        }
        long now = player.getEntityWorld().getServer().getTicks();
        st.guarding = false;
        st.parryCooldownUntilTick = Math.max(st.parryCooldownUntilTick, now + PARRY_RELEASE_COOLDOWN);
        PlayerArtifactPoseManager.broadcastPose(player.getEntityWorld(), player, ArtifactPoseType.NONE, 0);
    }

    /**
     * 在 {@code ServerLivingEntityEvents.ALLOW_DAMAGE} 中拦截伤害：
     * 返回 {@code false} 表示触发了「精准弹反 · 见招拆招」，本次伤害被完美化解！
     */
    public static boolean allowIncomingDamage(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity instanceof ServerPlayerEntity player) || amount <= 0.0F) {
            return true;
        }
        long tickNow = player.getEntityWorld().getServer().getTicks();
        // 《步步生莲》0.3s 无敌帧
        if (com.qingning.aura_recovery.cultivation.CultivationSkillManager.hasLotusIFrame(player, tickNow)
                && !source.isOf(DamageTypes.OUT_OF_WORLD)) {
            return false;
        }
        // 《离火九阳录》免疫冰冻细雪寒冷伤害
        if (source.isOf(DamageTypes.FREEZE)
                && CultivationData.mindTechniqueResonance(player,
                com.qingning.aura_recovery.cultivation.CultivationTechniques.LIHUO_NINE_SUNS) > 0.0) {
            return false;
        }
        PlayerCombatState st = STATES.get(player.getUuid());
        if (st == null || !st.guarding) {
            return true;
        }
        ItemStack mainStack = player.getMainHandStack();
        if (!(mainStack.getItem() instanceof FlyingSwordItem)) {
            st.guarding = false;
            return true;
        }
        // 环境溺水、饥饿、虚空、摔落不可用兵刃招架
        if (source.isOf(DamageTypes.STARVE)
                || source.isOf(DamageTypes.DROWN)
                || source.isOf(DamageTypes.OUT_OF_WORLD)
                || source.isOf(DamageTypes.FALL)
                || source.isOf(DamageTypes.IN_WALL)) {
            return true;
        }

        ServerWorld sw = player.getEntityWorld();
        long now = sw.getServer().getTicks();
        if (now > st.guardEndTick) {
            st.guarding = false;
            return true;
        }

        // 检查攻击方位是否在正面 160° 架招扇区内
        Vec3d srcPos = source.getPosition();
        if (srcPos == null && source.getAttacker() != null) {
            srcPos = source.getAttacker().getEntityPos();
        }
        if (srcPos != null) {
            Vec3d toSrc = new Vec3d(srcPos.x - player.getX(), 0.0, srcPos.z - player.getZ());
            Vec3d look = player.getRotationVec(1.0F);
            Vec3d flatLook = new Vec3d(look.x, 0.0, look.z);
            if (toSrc.lengthSquared() > 0.04 && flatLook.lengthSquared() > 1.0E-4) {
                double dot = toSrc.normalize().dotProduct(flatLook.normalize());
                if (dot < -0.20) {
                    return true; // 背后受击破防
                }
            }
        }

        long elapsed = now - st.guardStartTick;
        if (elapsed <= PERFECT_PARRY_TICKS) {
            // === 精准弹反 · 见招拆招！ ===
            st.guarding = false;
            st.parryCooldownUntilTick = now + 4; // 精准弹反成功后几乎无硬直，可连续拆招多段攻击！

            PlayerArtifactPoseManager.broadcastPose(sw, player, ArtifactPoseType.WEAPON_PARRY_COUNTER, 9);
            Vec3d clashPos = player.getEyePos().add(player.getRotationVec(1.0F).multiply(1.2)).subtract(0, 0.15, 0);
            sw.spawnParticles(ModParticles.SWORD_SLASH, clashPos.x, clashPos.y, clashPos.z, 1, 0, 0, 0, 0);
            sw.spawnParticles(ModParticles.swordGlint(0xFFF0A0, 1.85F), clashPos.x, clashPos.y, clashPos.z, 3, 0.14, 0.14, 0.14, 0.02);
            sw.spawnParticles(ModParticles.emberSpark(0xFFE680, 1.15F), clashPos.x, clashPos.y, clashPos.z, 14, 0.25, 0.25, 0.25, 0.14);
            sw.spawnParticles(ParticleTypes.CRIT, clashPos.x, clashPos.y, clashPos.z, 8, 0.22, 0.22, 0.22, 0.15);

            sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_ANVIL_PLACE, SoundCategory.PLAYERS, 0.75F, 1.85F);
            sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_AMETHYST_CLUSTER_HIT, SoundCategory.PLAYERS, 1.0F, 1.35F);

            // 1) 若是投射物：沿准星方向凌厉弹回！
            if (source.getSource() instanceof ProjectileEntity proj && proj.isAlive()) {
                Vec3d reflectDir = player.getRotationVec(1.0F).normalize();
                double speed = Math.max(1.6, proj.getVelocity().length() * 1.35);
                proj.setVelocity(reflectDir.multiply(speed));
                proj.setOwner(player);
                proj.velocityDirty = true;
            }
            // 2) 若是近战攻击者：震退失衡并挂上 4 秒「破绽」（下次兵刃斩击 +50% 伤害）！
            if (source.getAttacker() instanceof LivingEntity attacker && attacker != player && attacker.isAlive()) {
                attacker.takeKnockback(0.95, player.getX() - attacker.getX(), player.getZ() - attacker.getZ());
                attacker.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 2));
                attacker.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 80, 0));
                PARRY_EXPOSED_TARGETS.put(attacker.getUuid(), now + 80L);
                if (attacker instanceof com.qingning.aura_recovery.entity.custom.SwordVeinGuardianEntity guardian) {
                    guardian.onParriedByPlayer(player);
                }
            }

            // 3) 奖励剑势与灵气
            SwordData.setMomentum(player, SwordData.momentum(player) + 15);
            if (CultivationData.stage(player).ordinal() >= CultivationStage.QI_REFINING.ordinal()) {
                ArtisanManager.restorePlayerQi(player, 8.0);
            }
            player.sendMessage(Text.translatable("combat.aura_recovery.parry_perfect").withColor(0xFFFFE682), true);
            return false;
        }

        // 普通横兵格挡阶段：播放金属格挡火花与声效（减伤由架招期间的护体抗性承担）
        Vec3d sparkPos = player.getEyePos().add(player.getRotationVec(1.0F).multiply(0.9)).subtract(0, 0.2, 0);
        sw.spawnParticles(ParticleTypes.CRIT, sparkPos.x, sparkPos.y, sparkPos.z, 8, 0.18, 0.18, 0.18, 0.1);
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_SHIELD_BLOCK.value(), SoundCategory.PLAYERS, 0.85F, 1.2F);
        return true;
    }

    private static float consumeParryExposedMultiplier(ServerWorld sw, ServerPlayerEntity player, LivingEntity target) {
        Long exp = PARRY_EXPOSED_TARGETS.remove(target.getUuid());
        if (exp != null && sw.getServer().getTicks() <= exp) {
            sw.spawnParticles(ParticleTypes.ENCHANTED_HIT,
                    target.getX(), target.getY() + 1.0, target.getZ(), 16, 0.3, 0.35, 0.3, 0.15);
            sw.playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.PLAYERS, 1.0F, 1.15F);
            player.sendMessage(Text.translatable("combat.aura_recovery.parry_counter_hit").withColor(0xFFFFC864), true);
            return 1.50F;
        }
        return 1.0F;
    }

    /** 供 {@link com.qingning.aura_recovery.entity.custom.SlashArcEntity} 命中时消耗弹反「破绽」增伤标记。 */
    public static float consumeParryExposedForArc(ServerWorld sw, ServerPlayerEntity player, LivingEntity target) {
        return consumeParryExposedMultiplier(sw, player, target);
    }

    // ==================== 3. 四兵主动战技（3D 月牙剑气 / 霸道刀芒 / 冲锋 / 三连震波） ====================

    /** 本命飞剑右键：「斩空剑气」—— 从胸口挥剑斩出一道 3D 发光半透明月牙剑气实体！ */
    public static void castSwordQiWave(ServerWorld sw, ServerPlayerEntity player, ArtifactData data) {
        PlayerArtifactPoseManager.broadcastPose(sw, player, ArtifactPoseType.SWORD_SKILL_SLASH, 10);
        PlayerCombatState st = stateOf(player);
        st.swordArcFlip = !st.swordArcFlip;

        Vec3d dir = player.getRotationVec(1.0F).normalize();
        Vec3d start = player.getEyePos().subtract(0, 0.22, 0).add(dir.multiply(1.15));
        int color = data.accentColor();
        float arcWidth = 2.9F + data.grade().ordinal() * 0.28F;
        float tiltRoll = st.swordArcFlip ? -24.0F : 24.0F;

        com.qingning.aura_recovery.entity.custom.SlashArcEntity.spawn(
                sw, player, start, dir, 1.42,
                com.qingning.aura_recovery.entity.custom.SlashArcEntity.STYLE_SWORD_QI,
                color, arcWidth, tiltRoll, 15,
                data.element(), data.grade().potencyMultiplier(),
                data.swordQiDamage(), 4, false
        );

        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.9F, 1.32F);
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.65F, 1.55F);
    }

    /** 灵刀右键：「烈风踏斩」—— 踏步前劈并倾泻「刀势」，从胸口挥刀高度沿准星劈出宽幅 3D 霸道刀芒！ */
    public static void castSaberGroundCleave(ServerWorld sw, ServerPlayerEntity player, ArtifactData data) {
        PlayerArtifactPoseManager.broadcastPose(sw, player, ArtifactPoseType.SABER_SKILL_CLEAVE, 12);
        PlayerCombatState st = stateOf(player);
        int stacks = st.saberMomentum;
        st.saberMomentum = 0;

        applyForwardStep(player, 0.46 + stacks * 0.06);

        Vec3d dir = player.getRotationVec(1.0F).normalize();
        Vec3d start = player.getEyePos().subtract(0, 0.26, 0).add(dir.multiply(1.25));
        float dmg = data.swordQiDamage() * (1.05F + stacks * 0.16F);
        float arcWidth = 3.8F + stacks * 0.55F + data.grade().ordinal() * 0.22F;
        int color = data.accentColor();

        com.qingning.aura_recovery.entity.custom.SlashArcEntity.spawn(
                sw, player, start, dir, 1.22,
                com.qingning.aura_recovery.entity.custom.SlashArcEntity.STYLE_SABER_CLEAVE,
                color, arcWidth, -10.0F, 11,
                data.element(), data.grade().potencyMultiplier(),
                dmg, 6, false
        );

        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.05F, 0.78F);
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, SoundCategory.PLAYERS, 0.85F, 0.75F);
    }

    /** 灵枪右键：「游龙破阵突」—— 真实 7 tick 持枪化龙高速突进穿阵！ */
    public static void castSpearDragonDash(ServerWorld sw, ServerPlayerEntity player, ArtifactData data) {
        PlayerArtifactPoseManager.broadcastPose(sw, player, ArtifactPoseType.SPEAR_SKILL_CHARGE, 11);
        Vec3d dir = player.getRotationVec(1.0F).normalize();
        Vec3d dashVel = new Vec3d(dir.x * 1.08, Math.clamp(dir.y * 0.45 + 0.08, -0.25, 0.42), dir.z * 1.08);

        player.setVelocity(dashVel);
        player.velocityDirty = true;
        player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 10, 1, false, false, false));

        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_TRIDENT_RIPTIDE_2.value(), SoundCategory.PLAYERS, 0.9F, 1.25F);
        // 冲锋起手伴随巨型 3D 穿空龙枪音爆气流锥！
        SlashArcEntity.spawn(sw, player, player.getEyePos().subtract(0, 0.25, 0).add(dir.multiply(0.95)), dir, 0.95,
                SlashArcEntity.STYLE_SPEAR_THRUST, data.accentColor(), 4.2F, 0.0F, 9,
                null, 1.0F, 0.0F, 0, true);

        SPEAR_DASHES.removeIf(d -> d.playerId.equals(player.getUuid()));
        SPEAR_DASHES.add(new ActiveSpearDash(
                sw, player.getUuid(), dashVel,
                data.swordQiDamage() * 1.08F,
                data.element(), data.grade().potencyMultiplier(), data.accentColor(),
                7
        ));
    }

    /** 灵锤右键：「撼岳崩山击」—— 沉身重砸（空中施放享下坠加成），激发 3 道由近及远逐圈炸裂的大地冲击波！ */
    public static void castHammerShockwaveSlam(ServerWorld sw, ServerPlayerEntity player, ArtifactData data) {
        PlayerArtifactPoseManager.broadcastPose(sw, player, ArtifactPoseType.HAMMER_SKILL_SLAM, 14);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 18, 1, false, false, false));

        float fallBonus = Math.min(1.6F, 1.0F + (float) player.fallDistance * 0.08F);
        player.onLanding();
        if (!player.isOnGround()) {
            player.setVelocity(player.getVelocity().x * 0.4, -0.85, player.getVelocity().z * 0.4);
            player.velocityDirty = true;
            player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
        } else {
            applyForwardStep(player, 0.24);
        }

        Vec3d look = player.getRotationVec(1.0F);
        Vec3d flat = new Vec3d(look.x, 0.0, look.z);
        flat = flat.lengthSquared() < 1.0E-4 ? Vec3d.ZERO : flat.normalize().multiply(1.1);
        Vec3d center = new Vec3d(player.getX() + flat.x, player.getY() + 0.15, player.getZ() + flat.z);

        float baseDmg = data.swordQiDamage() * 1.12F * fallBonus;
        int color = data.accentColor();
        long now = sw.getServer().getTicks();

        // 三重递进扩散震波环（第 0 / 4 / 8 tick）
        SHOCKWAVE_RINGS.add(new DelayedShockwaveRing(sw, player.getUuid(), center,
                0.0, 2.5, baseDmg, data.element(), data.grade().potencyMultiplier(), color, now));
        SHOCKWAVE_RINGS.add(new DelayedShockwaveRing(sw, player.getUuid(), center,
                2.1, 4.1, baseDmg * 0.85F, data.element(), data.grade().potencyMultiplier(), color, now + 4));
        SHOCKWAVE_RINGS.add(new DelayedShockwaveRing(sw, player.getUuid(), center,
                3.7, 5.6, baseDmg * 0.72F, data.element(), data.grade().potencyMultiplier(), color, now + 8));

        sw.playSound(null, center.x, center.y, center.z,
                SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.85F, 0.65F);
    }

    /** 符箓投射物生成（供 {@link com.qingning.aura_recovery.item.custom.TalismanItem} 调用）。 */
    public static void spawnTalismanProjectile(ServerWorld sw, ServerPlayerEntity caster,
                                               TalismanKind kind, SpiritElement element,
                                               float potencyMult, int color) {
        Vec3d dir = caster.getRotationVec(1.0F).normalize();
        Vec3d start = caster.getEyePos().subtract(0, 0.12, 0).add(dir.multiply(0.8));
        TALISMAN_PROJECTILES.add(new TravelingTalismanProjectile(
                sw, caster.getUuid(), kind, element, potencyMult, color,
                start, dir.multiply(1.45), 16
        ));
    }

    // ==================== 4. 服务端每刻推进循环 ====================

    public static void tick(MinecraftServer server) {
        long now = server.getTicks();

        // 1) 维护玩家架招状态（超时自动收招，维持期间赋予正面格挡抗性）
        Iterator<Map.Entry<UUID, PlayerCombatState>> stateIt = STATES.entrySet().iterator();
        while (stateIt.hasNext()) {
            Map.Entry<UUID, PlayerCombatState> entry = stateIt.next();
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(entry.getKey());
            PlayerCombatState st = entry.getValue();
            if (p == null || !p.isAlive()) {
                st.guarding = false;
                continue;
            }
            if (st.guarding) {
                if (now > st.guardEndTick || !(p.getMainHandStack().getItem() instanceof FlyingSwordItem)) {
                    st.guarding = false;
                    st.parryCooldownUntilTick = now + PARRY_RELEASE_COOLDOWN;
                    PlayerArtifactPoseManager.broadcastPose(p.getEntityWorld(), p, ArtifactPoseType.NONE, 0);
                } else if (now - st.guardStartTick > PERFECT_PARRY_TICKS) {
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 4, 1, false, false, false));
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 4, 0, false, false, false));
                }
            }
        }

        if (now % 20 == 0) {
            PARRY_EXPOSED_TARGETS.entrySet().removeIf(e -> now > e.getValue());
        }

        // 2) 推进逐刻剑气与裂地刀浪
        tickSlashWaves(server);

        // 3) 推进灵枪冲锋穿阵
        tickSpearDashes(server);

        // 4) 推进灵锤延迟震地波环
        tickShockwaveRings(server, now);

        // 5) 推进符箓飞行弹道
        tickTalismanProjectiles(server);
    }

    private static void tickSlashWaves(MinecraftServer server) {
        Iterator<TravelingSlashWave> it = SLASH_WAVES.iterator();
        while (it.hasNext()) {
            TravelingSlashWave wave = it.next();
            if (wave.ticksLeft-- <= 0 || wave.maxPierces <= 0) {
                it.remove();
                continue;
            }
            ServerWorld sw = wave.world;
            Entity ownerEntity = sw.getEntity(wave.ownerId);
            LivingEntity owner = ownerEntity instanceof LivingEntity le ? le : null;

            Vec3d nextPos = wave.pos.add(wave.vel);
            if (wave.saberGroundWave) {
                // 贴地刀浪自动顺应小台阶起伏
                BlockPos feet = BlockPos.ofFloored(nextPos);
                if (!sw.getBlockState(feet).isSideSolidFullSquare(sw, feet, net.minecraft.util.math.Direction.UP)
                        && sw.getBlockState(feet.down()).isSideSolidFullSquare(sw, feet.down(), net.minecraft.util.math.Direction.UP)) {
                    nextPos = new Vec3d(nextPos.x, feet.getY() + 0.55, nextPos.z);
                }
            }

            // 实心方块阻挡检测（顺手斩断蜘蛛网与杂草！）
            BlockPos bp = BlockPos.ofFloored(nextPos);
            BlockState bs = sw.getBlockState(bp);
            if (bs.isOf(Blocks.COBWEB) || bs.isIn(BlockTags.REPLACEABLE_BY_TREES)) {
                if (!bs.isAir() && bs.getHardness(sw, bp) == 0.0F) {
                    sw.breakBlock(bp, true, owner);
                }
            } else {
                BlockHitResult blockHit = sw.raycast(new RaycastContext(
                        wave.pos, nextPos, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE,
                        owner != null ? owner : sw.getPlayers().stream().findFirst().orElse(null)
                ));
                if (blockHit.getType() == HitResult.Type.BLOCK && !wave.saberGroundWave) {
                    sw.spawnParticles(new SpiritAuraParticleEffect(wave.color),
                            blockHit.getPos().x, blockHit.getPos().y, blockHit.getPos().z, 10, 0.2, 0.2, 0.2, 0.04);
                    it.remove();
                    continue;
                }
            }

            wave.pos = nextPos;
            renderWaveArc(sw, wave);

            // 斩落迎面飞来的箭矢弹幕
            Box hitBox = Box.of(wave.pos, wave.halfWidth * 2.0, wave.saberGroundWave ? 1.8 : 1.5, wave.halfWidth * 2.0);
            for (ProjectileEntity proj : sw.getEntitiesByClass(ProjectileEntity.class, hitBox, ProjectileEntity::isAlive)) {
                if (owner != null && proj.getOwner() == owner) {
                    continue;
                }
                proj.setVelocity(wave.vel.normalize().multiply(1.4));
                if (owner != null) {
                    proj.setOwner(owner);
                }
                proj.velocityDirty = true;
                sw.spawnParticles(ParticleTypes.CRIT, proj.getX(), proj.getY(), proj.getZ(), 5, 0.1, 0.1, 0.1, 0.06);
            }

            // 命中敌人（穿透递减）
            for (LivingEntity target : sw.getEntitiesByClass(LivingEntity.class, hitBox,
                    e -> e.isAlive() && (owner == null || e != owner) && !(e instanceof PlayerEntity))) {
                if (!wave.hitEntityIds.add(target.getId())) {
                    continue;
                }
                float frostMult = ElementalReactionManager.consumeFrostShatterMultiplier(sw, target);
                float parryMult = owner instanceof ServerPlayerEntity sp ? consumeParryExposedMultiplier(sw, sp, target) : 1.0F;
                float dealt = wave.baseDamage * frostMult * parryMult;

                DamageSource src = owner instanceof PlayerEntity p
                        ? sw.getDamageSources().playerAttack(p)
                        : sw.getDamageSources().magic();
                target.damage(sw, src, dealt);
                if (wave.saberGroundWave && owner != null) {
                    target.takeKnockback(0.7, owner.getX() - target.getX(), owner.getZ() - target.getZ());
                }
                ElementalReactionManager.applyElementAndReact(sw, target, owner,
                        wave.element, wave.potencyMult, wave.baseDamage);
                sw.spawnParticles(new SpiritAuraParticleEffect(wave.color),
                        target.getX(), target.getY() + 1.0, target.getZ(), 14, 0.35, 0.4, 0.35, 0.05);

                wave.baseDamage *= 0.82F;
                if (--wave.maxPierces <= 0) {
                    break;
                }
            }
        }
    }

    private static void renderWaveArc(ServerWorld sw, TravelingSlashWave wave) {
        Vec3d dir = wave.vel.normalize();
        Vec3d side = new Vec3d(-dir.z, 0.0, dir.x);
        if (side.lengthSquared() < 1.0E-4) {
            side = new Vec3d(1, 0, 0);
        } else {
            side = side.normalize();
        }
        int pts = wave.saberGroundWave ? 9 : 7;
        for (int i = 0; i < pts; i++) {
            double t = (i / (double) (pts - 1)) * 2.0 - 1.0;
            double curveBack = -t * t * 0.38;
            double tiltY = wave.saberGroundWave ? 0.0 : (t * 0.28);
            Vec3d p = wave.pos
                    .add(side.multiply(t * wave.halfWidth))
                    .add(dir.multiply(curveBack))
                    .add(0, tiltY, 0);
            sw.spawnParticles(new SpiritAuraParticleEffect(wave.color), p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0.005);
        }
        if (wave.ticksLeft % 3 == 0) {
            sw.spawnParticles(ModParticles.SWORD_SLASH, wave.pos.x, wave.pos.y, wave.pos.z, 1, 0, 0, 0, 0);
        }
    }

    private static void tickSpearDashes(MinecraftServer server) {
        Iterator<ActiveSpearDash> it = SPEAR_DASHES.iterator();
        while (it.hasNext()) {
            ActiveSpearDash dash = it.next();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(dash.playerId);
            if (player == null || !player.isAlive() || dash.ticksLeft-- <= 0) {
                it.remove();
                continue;
            }
            ServerWorld sw = dash.world;
            if (dash.ticksLeft >= 2) {
                player.setVelocity(dash.dashVel.multiply(0.88));
                player.velocityDirty = true;
                player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
            }
            sw.spawnParticles(new SpiritAuraParticleEffect(dash.color),
                    player.getX(), player.getY() + 0.9, player.getZ(), 5, 0.25, 0.25, 0.25, 0.03);

            Box spearBox = player.getBoundingBox().expand(1.35, 0.8, 1.35).offset(dash.dashVel.normalize().multiply(0.9));
            for (LivingEntity target : sw.getEntitiesByClass(LivingEntity.class, spearBox,
                    e -> e != player && e.isAlive() && !(e instanceof PlayerEntity))) {
                if (!dash.hitEntityIds.add(target.getId())) {
                    continue;
                }
                float frostMult = ElementalReactionManager.consumeFrostShatterMultiplier(sw, target);
                float parryMult = consumeParryExposedMultiplier(sw, player, target);
                target.damage(sw, sw.getDamageSources().playerAttack(player), dash.damage * frostMult * parryMult);
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 90, 0));
                target.takeKnockback(0.65, -dash.dashVel.x, -dash.dashVel.z);
                target.addVelocity(0, 0.25, 0);
                ElementalReactionManager.applyElementAndReact(sw, target, player,
                        dash.element, dash.potencyMult, dash.damage);
                sw.spawnParticles(ParticleTypes.CRIT,
                        target.getX(), target.getY() + 1.0, target.getZ(), 12, 0.3, 0.3, 0.3, 0.1);
                sw.playSound(null, target.getX(), target.getY(), target.getZ(),
                        SoundEvents.ITEM_TRIDENT_HIT, SoundCategory.PLAYERS, 0.9F, 1.2F);
            }
        }
    }

    private static void tickShockwaveRings(MinecraftServer server, long now) {
        Iterator<DelayedShockwaveRing> it = SHOCKWAVE_RINGS.iterator();
        while (it.hasNext()) {
            DelayedShockwaveRing ring = it.next();
            if (now < ring.triggerTick) {
                continue;
            }
            it.remove();
            ServerWorld sw = ring.world;
            Entity ownerEnt = sw.getEntity(ring.ownerId);
            LivingEntity owner = ownerEnt instanceof LivingEntity le ? le : null;

            // 每道震地波环均生成 3D 立体扩散冲击波光壁 + 真实地面碎石飞溅！
            SlashArcEntity.spawn(sw, owner, ring.center, new Vec3d(0, 0, 1), 0.0,
                    SlashArcEntity.STYLE_HAMMER_SHOCKWAVE, ring.color, (float) (ring.outerRadius * 1.12), 0.0F, 10,
                    null, 1.0F, 0.0F, 0, true);
            spawnGroundDebrisBurst(sw, ring.center, ring.outerRadius * 0.95, 22);
            if (ring.innerRadius <= 0.1) {
                sw.spawnParticles(ModParticles.SHOCKWAVE_RING, ring.center.x, ring.center.y + 0.1, ring.center.z, 1, 0, 0, 0, 0);
                sw.spawnParticles(ParticleTypes.EXPLOSION, ring.center.x, ring.center.y + 0.4, ring.center.z, 3, 0.6, 0.2, 0.6, 0.0);
            }
            int pts = 24;
            for (int i = 0; i < pts; i++) {
                double ang = (Math.PI * 2.0 * i) / pts;
                double rx = ring.center.x + Math.cos(ang) * ring.outerRadius * 0.92;
                double rz = ring.center.z + Math.sin(ang) * ring.outerRadius * 0.92;
                sw.spawnParticles(new SpiritAuraParticleEffect(ring.color), rx, ring.center.y + 0.2, rz, 2, 0.1, 0.15, 0.1, 0.02);
            }
            sw.playSound(null, ring.center.x, ring.center.y, ring.center.z,
                    SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.38F, 1.35F - (float) (ring.outerRadius * 0.06));

            Box box = Box.of(ring.center, ring.outerRadius * 2.1, 3.2, ring.outerRadius * 2.1);
            double innerSq = ring.innerRadius * ring.innerRadius;
            double outerSq = ring.outerRadius * ring.outerRadius;
            for (LivingEntity target : sw.getEntitiesByClass(LivingEntity.class, box,
                    e -> e.isAlive() && (owner == null || e != owner) && !(e instanceof PlayerEntity))) {
                double dx = target.getX() - ring.center.x;
                double dz = target.getZ() - ring.center.z;
                double dSq = dx * dx + dz * dz;
                if (dSq < innerSq || dSq > outerSq) {
                    continue;
                }
                DamageSource src = owner instanceof PlayerEntity p
                        ? sw.getDamageSources().playerAttack(p)
                        : sw.getDamageSources().magic();
                target.damage(sw, src, ring.damage);
                target.takeKnockback(0.75, -dx, -dz);
                target.addVelocity(0.0, 0.34, 0.0);
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 70, 1));
                ElementalReactionManager.tryHeavySlamShatter(sw, target, owner, ring.potencyMult, ring.damage);
                ElementalReactionManager.applyElementAndReact(sw, target, owner,
                        ring.element, ring.potencyMult, ring.damage);
            }
        }
    }

    private static void tickTalismanProjectiles(MinecraftServer server) {
        Iterator<TravelingTalismanProjectile> it = TALISMAN_PROJECTILES.iterator();
        while (it.hasNext()) {
            TravelingTalismanProjectile proj = it.next();
            if (proj.ticksLeft-- <= 0) {
                it.remove();
                continue;
            }
            ServerWorld sw = proj.world;
            Entity ownerEnt = sw.getEntity(proj.ownerId);
            LivingEntity owner = ownerEnt instanceof LivingEntity le ? le : null;

            Vec3d nextPos = proj.pos.add(proj.vel);
            // 绘制双螺旋灵符飞行轨迹
            double phase = proj.ticksLeft * 0.9;
            sw.spawnParticles(new SpiritAuraParticleEffect(proj.color),
                    nextPos.x, nextPos.y, nextPos.z, 3, 0.08, 0.08, 0.08, 0.015);
            sw.spawnParticles(ParticleTypes.ENCHANT,
                    nextPos.x + Math.cos(phase) * 0.15, nextPos.y + Math.sin(phase) * 0.15, nextPos.z,
                    2, 0.02, 0.02, 0.02, 0.02);

            // 检查是否撞墙
            if (owner != null) {
                BlockHitResult bHit = sw.raycast(new RaycastContext(
                        proj.pos, nextPos, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, owner));
                if (bHit.getType() == HitResult.Type.BLOCK) {
                    detonateTalismanAt(sw, owner, proj, bHit.getPos(), null);
                    it.remove();
                    continue;
                }
            }

            // 检查是否命中实体
            Box sweep = new Box(proj.pos, nextPos).expand(0.65);
            LivingEntity hitTarget = null;
            double best = Double.MAX_VALUE;
            for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, sweep,
                    ent -> ent.isAlive() && (owner == null || ent != owner) && !(ent instanceof PlayerEntity))) {
                double d = proj.pos.squaredDistanceTo(e.getBoundingBox().getCenter());
                if (d < best) {
                    best = d;
                    hitTarget = e;
                }
            }
            proj.pos = nextPos;

            if (hitTarget != null) {
                detonateTalismanAt(sw, owner, proj, hitTarget.getBoundingBox().getCenter(), hitTarget);
                it.remove();
            }
        }
    }

    private static void detonateTalismanAt(ServerWorld sw, @Nullable LivingEntity owner,
                                           TravelingTalismanProjectile proj, Vec3d impactPos,
                                           @Nullable LivingEntity directTarget) {
        sw.spawnParticles(new SpiritAuraParticleEffect(proj.color),
                impactPos.x, impactPos.y, impactPos.z, 22, 0.4, 0.45, 0.4, 0.05);
        sw.playSound(null, impactPos.x, impactPos.y, impactPos.z,
                SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, SoundCategory.PLAYERS, 0.9F, 1.2F);

        if (proj.kind == TalismanKind.BINDING_FU) {
            Box bindBox = Box.of(impactPos, 2.8, 2.4, 2.8);
            int dur = Math.round(110 * proj.potencyMult);
            for (LivingEntity t : sw.getEntitiesByClass(LivingEntity.class, bindBox,
                    ent -> ent.isAlive() && (owner == null || ent != owner) && !(ent instanceof PlayerEntity))) {
                t.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, dur, 6));
                t.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, dur, 2));
                t.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, dur, 0));
            }
            return;
        }

        // ELEMENTAL_STRIKE：主目标高额灵伤 + 小范围溅射与五行灵印反应！
        float baseDmg = 6.8F * proj.potencyMult;
        if (directTarget != null && directTarget.isAlive()) {
            directTarget.damage(sw, sw.getDamageSources().magic(), baseDmg);
            ElementalReactionManager.applyElementAndReact(sw, directTarget, owner,
                    proj.element, proj.potencyMult, baseDmg);
        }
        Box splash = Box.of(impactPos, 2.6, 2.2, 2.6);
        for (LivingEntity other : sw.getEntitiesByClass(LivingEntity.class, splash,
                ent -> ent != directTarget && ent.isAlive() && (owner == null || ent != owner) && !(ent instanceof PlayerEntity))) {
            other.damage(sw, sw.getDamageSources().magic(), baseDmg * 0.55F);
            ElementalReactionManager.applyElementAndReact(sw, other, owner,
                    proj.element, proj.potencyMult * 0.85F, baseDmg * 0.55F);
        }
    }

    private static void applyForwardStep(ServerPlayerEntity player, double strength) {
        Vec3d look = player.getRotationVec(1.0F);
        Vec3d flat = new Vec3d(look.x, 0.0, look.z);
        if (flat.lengthSquared() < 1.0E-4) {
            return;
        }
        Vec3d step = flat.normalize().multiply(strength);
        Vec3d cur = player.getVelocity();
        player.setVelocity(cur.x * 0.55 + step.x, cur.y, cur.z * 0.55 + step.z);
        player.velocityDirty = true;
        player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
    }
}
