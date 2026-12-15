package com.qingning.aura_recovery.cultivation;

import com.qingning.aura_recovery.artifact.ArtifactPoseType;
import com.qingning.aura_recovery.artifact.PlayerArtifactPoseManager;
import com.qingning.aura_recovery.body.BodyData;
import com.qingning.aura_recovery.body.BodyManager;
import com.qingning.aura_recovery.compendium.CompendiumData;
import com.qingning.aura_recovery.entity.custom.SlashArcEntity;
import com.qingning.aura_recovery.network.SkillCooldownSyncPayload;
import com.qingning.aura_recovery.network.SpawnVfxPayload;
import com.qingning.aura_recovery.particle.ModParticles;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import com.qingning.aura_recovery.sword.SwordManager;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 独立招式冷却管理与 15 门主动武技 / 八系正道术法的服务端执行引擎。
 */
public final class CultivationSkillManager {

    private static final Map<UUID, Map<Identifier, Long>> SKILL_COOLDOWNS = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> VAJRA_FIST_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LOTUS_IFRAME_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, WaterShieldState> WATER_SHIELDS = new ConcurrentHashMap<>();
    private static final Map<UUID, FrostHitTracker> FROST_HITS = new ConcurrentHashMap<>();

    private static final List<DelayedLotusExplosion> LOTUS_EXPLOSIONS = new ArrayList<>();
    private static final List<DelayedThunderBurst> THUNDER_BURSTS = new ArrayList<>();
    private static final List<HundredBirdsVolley> SPEAR_VOLLEYS = new ArrayList<>();
    private static final List<MeteorHammerLeap> METEOR_LEAPS = new ArrayList<>();
    private static final List<WoodVineZone> VINE_ZONES = new ArrayList<>();
    private static final List<FireLotusProjectile> FIRE_LOTUSES = new ArrayList<>();
    private static final List<FireLotusBurnZone> FIRE_ZONES = new ArrayList<>();
    private static final List<EarthRidgeWave> EARTH_RIDGES = new ArrayList<>();
    private static final List<WindTornado> WIND_TORNADOES = new ArrayList<>();
    private static final List<FistShockwaveProjectile> FIST_WAVES = new ArrayList<>();

    private record WaterShieldState(long expiresTick, float initialAbsorption) {
    }

    private record FrostHitTracker(int hits, long expiresTick) {
    }

    private static final class DelayedLotusExplosion {
        final ServerWorld world;
        final UUID ownerId;
        final Vec3d pos;
        final float damage;
        long triggerTick;

        DelayedLotusExplosion(ServerWorld world, UUID ownerId, Vec3d pos, float damage, long triggerTick) {
            this.world = world;
            this.ownerId = ownerId;
            this.pos = pos;
            this.damage = damage;
            this.triggerTick = triggerTick;
        }
    }

    private static final class DelayedThunderBurst {
        final ServerWorld world;
        final UUID ownerId;
        final List<UUID> targetIds;
        final float damage;
        long triggerTick;

        DelayedThunderBurst(ServerWorld world, UUID ownerId, List<UUID> targetIds, float damage, long triggerTick) {
            this.world = world;
            this.ownerId = ownerId;
            this.targetIds = targetIds;
            this.damage = damage;
            this.triggerTick = triggerTick;
        }
    }

    private static final class HundredBirdsVolley {
        final ServerWorld world;
        final UUID ownerId;
        final float damagePerThrust;
        int ticksRemaining;

        HundredBirdsVolley(ServerWorld world, UUID ownerId, float damagePerThrust, int ticksRemaining) {
            this.world = world;
            this.ownerId = ownerId;
            this.damagePerThrust = damagePerThrust;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private static final class MeteorHammerLeap {
        final ServerWorld world;
        final UUID ownerId;
        final float damage;
        final int masteryOrd;
        int ageTicks;

        MeteorHammerLeap(ServerWorld world, UUID ownerId, float damage, int masteryOrd) {
            this.world = world;
            this.ownerId = ownerId;
            this.damage = damage;
            this.masteryOrd = masteryOrd;
        }
    }

    private static final class WoodVineZone {
        final ServerWorld world;
        final UUID ownerId;
        final Vec3d center;
        final float damagePerPulse;
        final float resonanceMult;
        int ticksRemaining;

        WoodVineZone(ServerWorld world, UUID ownerId, Vec3d center, float damagePerPulse, float resonanceMult, int ticksRemaining) {
            this.world = world;
            this.ownerId = ownerId;
            this.center = center;
            this.damagePerPulse = damagePerPulse;
            this.resonanceMult = resonanceMult;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private static final class FireLotusProjectile {
        final ServerWorld world;
        final UUID ownerId;
        Vec3d pos;
        final Vec3d vel;
        final float damage;
        final float resonanceMult;
        int ticksRemaining;

        FireLotusProjectile(ServerWorld world, UUID ownerId, Vec3d pos, Vec3d vel, float damage, float resonanceMult, int ticksRemaining) {
            this.world = world;
            this.ownerId = ownerId;
            this.pos = pos;
            this.vel = vel;
            this.damage = damage;
            this.resonanceMult = resonanceMult;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private static final class FireLotusBurnZone {
        final ServerWorld world;
        final UUID ownerId;
        final Vec3d center;
        final float damagePerPulse;
        final float resonanceMult;
        int ticksRemaining;

        FireLotusBurnZone(ServerWorld world, UUID ownerId, Vec3d center, float damagePerPulse, float resonanceMult, int ticksRemaining) {
            this.world = world;
            this.ownerId = ownerId;
            this.center = center;
            this.damagePerPulse = damagePerPulse;
            this.resonanceMult = resonanceMult;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private static final class EarthRidgeWave {
        final ServerWorld world;
        final UUID ownerId;
        final Vec3d origin;
        final Vec3d flatDir;
        final float damage;
        final float resonanceMult;
        int step;
        final Set<UUID> hitTargets = new HashSet<>();

        EarthRidgeWave(ServerWorld world, UUID ownerId, Vec3d origin, Vec3d flatDir, float damage, float resonanceMult) {
            this.world = world;
            this.ownerId = ownerId;
            this.origin = origin;
            this.flatDir = flatDir;
            this.damage = damage;
            this.resonanceMult = resonanceMult;
        }
    }

    private static final class WindTornado {
        final ServerWorld world;
        final UUID ownerId;
        Vec3d pos;
        final Vec3d stepVel;
        final float damagePerPulse;
        final float resonanceMult;
        int ticksRemaining;

        WindTornado(ServerWorld world, UUID ownerId, Vec3d pos, Vec3d stepVel, float damagePerPulse, float resonanceMult, int ticksRemaining) {
            this.world = world;
            this.ownerId = ownerId;
            this.pos = pos;
            this.stepVel = stepVel;
            this.damagePerPulse = damagePerPulse;
            this.resonanceMult = resonanceMult;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private static final class FistShockwaveProjectile {
        final ServerWorld world;
        final UUID ownerId;
        Vec3d pos;
        final Vec3d vel;
        final float damage;
        int ticksRemaining;
        final Set<UUID> hitTargets = new HashSet<>();

        FistShockwaveProjectile(ServerWorld world, UUID ownerId, Vec3d pos, Vec3d vel, float damage, int ticksRemaining) {
            this.world = world;
            this.ownerId = ownerId;
            this.pos = pos;
            this.vel = vel;
            this.damage = damage;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private CultivationSkillManager() {
    }

    public static void clear() {
        SKILL_COOLDOWNS.clear();
        VAJRA_FIST_UNTIL.clear();
        LOTUS_IFRAME_UNTIL.clear();
        WATER_SHIELDS.clear();
        FROST_HITS.clear();
        LOTUS_EXPLOSIONS.clear();
        THUNDER_BURSTS.clear();
        SPEAR_VOLLEYS.clear();
        METEOR_LEAPS.clear();
        VINE_ZONES.clear();
        FIRE_LOTUSES.clear();
        FIRE_ZONES.clear();
        EARTH_RIDGES.clear();
        WIND_TORNADOES.clear();
        FIST_WAVES.clear();
    }

    public static boolean isVajraFistActive(PlayerEntity player, long nowTicks) {
        Long until = VAJRA_FIST_UNTIL.get(player.getUuid());
        return until != null && nowTicks <= until;
    }

    public static boolean hasLotusIFrame(PlayerEntity player, long nowTicks) {
        Long until = LOTUS_IFRAME_UNTIL.get(player.getUuid());
        return until != null && nowTicks <= until;
    }

    /** 供 WeaponCombatManager 空手连招在金刚伏魔拳激活期间发射 7 格赤金隔空拳风冲击弹。 */
    public static void spawnVajraFistWave(ServerWorld sw, ServerPlayerEntity player, float damage) {
        Vec3d dir = player.getRotationVec(1.0F).normalize();
        Vec3d start = player.getEyePos().subtract(0, 0.25, 0).add(dir.multiply(0.9));
        FIST_WAVES.add(new FistShockwaveProjectile(sw, player.getUuid(), start, dir.multiply(0.95), damage, 8));
        SlashArcEntity.spawn(sw, player, start, dir, 0.92,
                SlashArcEntity.STYLE_SPEAR_THRUST, 0xFFFF682E, 2.2F, 0.0F, 8,
                null, 1.0F, 0.0F, 0, true);
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_BREEZE_SHOOT, SoundCategory.PLAYERS, 0.7F, 0.95F);
    }

    /** 独立 [C] 键：道韵奥义解放（持剑 → 剑意解放；空手 → 气血爆发）。 */
    public static void unleashUltimate(ServerPlayerEntity player) {
        if (player.isSpectator() || !player.isAlive()) {
            return;
        }
        CultivationTechniques.WeaponArtType held =
                CultivationTechniques.WeaponArtType.fromMainHand(player.getMainHandStack());
        if (held == CultivationTechniques.WeaponArtType.SWORD) {
            if (SwordManager.tryUnleashSwordIntent(player)) {
                CompendiumData.completeQuest(player, "seek_active_skill");
                return;
            }
            player.sendMessage(Text.translatable("cultivation.ultimate.sword_not_ready").withColor(0xFFE0C080), true);
        } else if (held == CultivationTechniques.WeaponArtType.BARE_FIST) {
            if (BodyManager.tryUnleashBloodQi(player)) {
                CompendiumData.completeQuest(player, "seek_active_skill");
                return;
            }
            player.sendMessage(Text.translatable("cultivation.ultimate.body_not_ready").withColor(0xFFE88A60), true);
        } else {
            // 非剑非空手时也尝试顺序判定
            if (SwordManager.tryUnleashSwordIntent(player) || BodyManager.tryUnleashBloodQi(player)) {
                CompendiumData.completeQuest(player, "seek_active_skill");
            } else {
                player.sendMessage(Text.translatable("cultivation.ultimate.none_ready").withColor(0xFFCCB898), true);
            }
        }
    }

    /** 供受击回调调用：处理《玄水镜华盾》近战反潮与破碎自愈。 */
    public static void onPlayerDamaged(ServerPlayerEntity victim, DamageSource source) {
        ServerWorld sw = victim.getEntityWorld();
        long now = sw.getServer().getTicks();
        WaterShieldState state = WATER_SHIELDS.get(victim.getUuid());
        if (state == null) {
            return;
        }
        if (source.getAttacker() instanceof LivingEntity attacker && attacker != victim && attacker.isAlive()) {
            if (attacker.squaredDistanceTo(victim) <= 25.0) {
                ElementalReactionManager.applyElementAndReact(sw, attacker, victim, SpiritElement.WATER, 1.2F, 4.0F);
                VfxBroadcast.waterRipple(sw, victim.getX(), victim.getY() + 0.15, victim.getZ(),
                        SpiritElement.WATER.color(), 2.6F, 12);
            }
        }
        if (victim.getAbsorptionAmount() <= 0.1F || now >= state.expiresTick()) {
            WATER_SHIELDS.remove(victim.getUuid());
            triggerWaterShieldEnd(sw, victim);
        }
    }

    /** 统一招式施放入口（Alt+1~8 或 G 键发包触发）。 */
    public static void castSkill(ServerPlayerEntity player, Identifier skillId) {
        if (player.isSpectator() || !player.isAlive()) {
            return;
        }
        Optional<CultivationTechniques.SkillDefinition> skillOpt = CultivationTechniques.findSkill(skillId);
        if (skillOpt.isEmpty()) {
            player.sendMessage(Text.translatable("cultivation.skill.none"), true);
            return;
        }
        CultivationTechniques.SkillDefinition skill = skillOpt.get();
        Optional<CultivationTechniques.Technique> techOpt = CultivationTechniques.find(skill.techniqueId());
        if (techOpt.isEmpty()) {
            return;
        }
        CultivationTechniques.Technique tech = techOpt.get();
        String techIdStr = tech.id().toString();
        if (!CultivationData.knowsTechnique(player, techIdStr)) {
            player.sendMessage(Text.translatable("cultivation.skill.not_learned"), true);
            return;
        }

        // 兵诀校验当前主手是否握持对应兵器
        if (skill.isWeaponSkill() && skill.weaponArtType() != null) {
            if (!skill.weaponArtType().matchesMainHand(player.getMainHandStack())) {
                player.sendMessage(Text.translatable("cultivation.skill.wrong_weapon",
                        Text.translatable(skill.weaponArtType().translationKey())).withColor(0xFFFFB070), true);
                return;
            }
        }

        // 元素术法校验：先天灵根直放（+15%）或持握对应元素触媒
        if (skill.requiredElement() != null && !ElementCatalystHelper.canCastElement(player, skill.requiredElement())) {
            player.sendMessage(Text.translatable("cultivation.skill.need_catalyst",
                    Text.translatable(skill.requiredElement().translationKey())).withColor(0xFFFF8870), true);
            return;
        }

        ServerWorld sw = player.getEntityWorld();
        long now = sw.getServer().getTicks();

        // 独立招式冷却检查
        Map<Identifier, Long> playerCds = SKILL_COOLDOWNS.computeIfAbsent(player.getUuid(), k -> new HashMap<>());
        long readyAt = playerCds.getOrDefault(skillId, 0L);
        if (now < readyAt) {
            double sec = (readyAt - now) / 20.0;
            player.sendMessage(Text.translatable("cultivation.skill.cooldown", String.format("%.1f", sec)), true);
            return;
        }

        // 灵气消耗（受《玄冥沧浪诀》术法灵耗 -15% 加成；金刚伏魔拳允许凡人体修消耗血气或饱食度）
        double qiCost = skill.qiCost();
        if (skill.isSpellSkill()) {
            double xuanming = CultivationData.mindTechniqueResonance(player, CultivationTechniques.XUANMING_WAVE);
            if (xuanming > 0.0) {
                qiCost *= (1.0 - 0.15 * xuanming);
            }
        }
        if (!player.isCreative() && qiCost > 0.0) {
            double curQi = CultivationData.qi(player);
            if (curQi >= qiCost) {
                CultivationData.setQi(player, Math.max(0.0, curQi - qiCost));
            } else if (skillId.equals(CultivationTechniques.SKILL_VAJRA_DEMON_FIST.id())) {
                int blood = BodyData.bloodQi(player);
                if (blood >= 35) {
                    BodyData.setBloodQi(player, blood - 35);
                } else if (player.getHungerManager().getFoodLevel() >= 6) {
                    player.getHungerManager().setFoodLevel(player.getHungerManager().getFoodLevel() - 3);
                } else {
                    player.sendMessage(Text.translatable("cultivation.skill.no_qi", String.format("%.0f", qiCost)), true);
                    return;
                }
            } else {
                player.sendMessage(Text.translatable("cultivation.skill.no_qi", String.format("%.0f", qiCost)), true);
                return;
            }
        }

        // 写入独立冷却并同步给客户端渲染转圈
        int cdTicks = skill.cooldownTicks();
        playerCds.put(skillId, now + cdTicks);
        ServerPlayNetworking.send(player, new SkillCooldownSyncPayload(skillId, cdTicks, cdTicks));

        TechniqueMastery mastery = CultivationData.techniqueMastery(player, techIdStr);
        float resonance = ElementCatalystHelper.resonanceMultiplier(player, skill.requiredElement());
        float mindDmgBonus = computeMindDamageMultiplier(player, skill);

        dispatchSkill(sw, player, skill, mastery, resonance * mindDmgBonus);

        CompendiumData.completeQuest(player, "seek_active_skill");
        TechniqueMastery promoted = CultivationData.addTechniqueProficiency(player, techIdStr, 5);
        if (promoted != null) {
            player.sendMessage(Text.translatable("cultivation.technique.mastery_up",
                    Text.translatable(tech.translationKey()),
                    Text.translatable(promoted.translationKey())), false);
            sw.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                    SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.7F, 1.4F);
        }
    }

    /** 心法被动伤害倍率（太白庚金剑典：剑/金 +15%；离火九阳录：火/雷 +18%）。 */
    private static float computeMindDamageMultiplier(ServerPlayerEntity player, CultivationTechniques.SkillDefinition skill) {
        float mult = 1.0F;
        double taibai = CultivationData.mindTechniqueResonance(player, CultivationTechniques.TAIBAI_GOLD_SWORD);
        if (taibai > 0.0 && (skill.weaponArtType() == CultivationTechniques.WeaponArtType.SWORD
                || skill.requiredElement() == SpiritElement.GOLD)) {
            mult += (float) (0.15 * taibai);
        }
        double lihuo = CultivationData.mindTechniqueResonance(player, CultivationTechniques.LIHUO_NINE_SUNS);
        if (lihuo > 0.0 && (skill.requiredElement() == SpiritElement.FIRE
                || skill.requiredElement() == SpiritElement.LIGHTNING)) {
            mult += (float) (0.18 * lihuo);
        }
        return mult;
    }

    private static void dispatchSkill(ServerWorld sw, ServerPlayerEntity player,
                                      CultivationTechniques.SkillDefinition skill,
                                      TechniqueMastery mastery, float dmgMult) {
        String path = skill.id().getPath();
        switch (path) {
            // ---- 兵诀主动武技 ----
            case "azure_lotus_beam" -> castAzureLotusBeam(sw, player, mastery, dmgMult);
            case "lotus_step_back" -> castLotusStepBack(sw, player, mastery, dmgMult);
            case "thunder_flash_slash" -> castThunderFlashSlash(sw, player, mastery, dmgMult);
            case "wild_saber_cyclone" -> castWildSaberCyclone(sw, player, mastery, dmgMult);
            case "hundred_birds_spear" -> castHundredBirdsSpear(sw, player, mastery, dmgMult);
            case "meteor_hammer_fall" -> castMeteorHammerFall(sw, player, mastery, dmgMult);
            case "vajra_demon_fist" -> castVajraDemonFist(sw, player, mastery);
            case "nine_turns_quake" -> castNineTurnsQuake(sw, player, mastery, dmgMult);
            // ---- 八系正道术法 ----
            case "gold_myriad_blades" -> castGoldMyriadBlades(sw, player, mastery, dmgMult);
            case "wood_vine_bind" -> castWoodVineBind(sw, player, mastery, dmgMult);
            case "water_mirror_shield" -> castWaterMirrorShield(sw, player, mastery, dmgMult);
            case "fire_crimson_lotus" -> castFireCrimsonLotus(sw, player, mastery, dmgMult);
            case "dirt_earth_ridge" -> castDirtEarthRidge(sw, player, mastery, dmgMult);
            case "wind_soaring_gale" -> castWindSoaringGale(sw, player, mastery, dmgMult);
            case "lightning_nine_heavens" -> castLightningNineHeavens(sw, player, mastery, dmgMult);
            case "ice_frost_cones" -> castIceFrostCones(sw, player, mastery, dmgMult);
            default -> {
            }
        }
    }

    // ==================== 一、兵诀主动武技实现 ====================

    private static void castAzureLotusBeam(ServerWorld sw, ServerPlayerEntity player, TechniqueMastery mastery, float mult) {
        int beams = switch (mastery) {
            case NOVICE -> 1;
            case MINOR -> 2;
            case MAJOR -> 3;
            case PERFECTION -> 5;
        };
        double range = 14.0 + mastery.ordinal() * 3.5;
        float damage = (6.5F + mastery.ordinal() * 3.2F) * mult;

        Vec3d eye = player.getEyePos();
        Vec3d look = player.getRotationVec(1.0F).normalize();
        Vec3d upRef = Math.abs(look.y) > 0.95 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0);
        Vec3d right = look.crossProduct(upRef).normalize();

        int azureColor = CultivationTechniques.AZURE_SWORD_ART.particleColor();
        Set<UUID> hitEntities = new HashSet<>();

        for (int b = 0; b < beams; b++) {
            double spread = beams == 1 ? 0.0 : ((b - (beams - 1) / 2.0) * 0.14);
            Vec3d dir = look.add(right.multiply(spread)).normalize();
            Vec3d startPt = eye.add(dir.multiply(1.1));
            Vec3d endPt = eye.add(dir.multiply(range));

            VfxBroadcast.spellConstruct(sw, SpawnVfxPayload.CONSTRUCT_PHANTOM_SWORD,
                    startPt, endPt, azureColor, 1.05F + mastery.ordinal() * 0.12F, 12);
            sw.spawnParticles(ModParticles.swordGlint(azureColor, 1.15F),
                    startPt.x, startPt.y, startPt.z, 1, 0.06, 0.06, 0.06, 0.01);

            for (double d = 1.2; d <= range; d += 0.95) {
                Vec3d pt = eye.add(dir.multiply(d));
                sw.spawnParticles(ModParticles.petalLeaf(azureColor, 1.05F),
                        pt.x, pt.y, pt.z, 1, 0.10, 0.08, 0.10, 0.02);
                Box probe = Box.of(pt, 1.35, 1.35, 1.35);
                for (LivingEntity target : sw.getEntitiesByClass(LivingEntity.class, probe,
                        e -> e != player && e.isAlive())) {
                    if (hitEntities.add(target.getUuid())) {
                        target.damage(sw, sw.getDamageSources().playerAttack(player), damage);
                        target.addVelocity(dir.x * 0.4, 0.15, dir.z * 0.4);
                        sw.spawnParticles(ModParticles.swordGlint(azureColor, 1.25F),
                                target.getX(), target.getY() + 1.0, target.getZ(), 1, 0.12, 0.12, 0.12, 0.01);
                    }
                }
            }
        }
        PlayerArtifactPoseManager.broadcastPose(sw, player, ArtifactPoseType.SWORD_SKILL_SLASH, 10);
        sw.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.0F, 1.45F);
    }

    private static void castLotusStepBack(ServerWorld sw, ServerPlayerEntity player, TechniqueMastery mastery, float mult) {
        Vec3d origin = player.getEntityPos();
        int color = CultivationTechniques.AZURE_SWORD_ART.particleColor();
        VfxBroadcast.groundBaguaRing(sw, origin.x, origin.y, origin.z, color, 2.2F, 18, -1);
        sw.spawnParticles(ModParticles.petalLeaf(color, 1.25F),
                origin.x, origin.y + 0.5, origin.z, 14, 0.5, 0.3, 0.5, 0.04);

        // 向后灵巧翻身飘退约 5.5 格 + 0.3s (6 tick) 无敌帧
        Vec3d look = player.getRotationVec(1.0F);
        Vec3d back = new Vec3d(-look.x, 0.0, -look.z);
        back = back.lengthSquared() < 1e-4 ? new Vec3d(0, 0, -1) : back.normalize();
        player.setVelocity(back.x * 1.15, 0.34, back.z * 1.15);
        player.velocityDirty = true;
        player.fallDistance = 0.0F;
        LOTUS_IFRAME_UNTIL.put(player.getUuid(), sw.getServer().getTicks() + 6L);
        VfxBroadcast.entityRibbon(sw, player, color, 0.18F, 14, 750);

        float explodeDmg = (6.0F + mastery.ordinal() * 2.2F) * mult;
        LOTUS_EXPLOSIONS.add(new DelayedLotusExplosion(sw, player.getUuid(), origin, explodeDmg,
                sw.getServer().getTicks() + 12L));

        sw.playSound(null, origin.x, origin.y + 0.8, origin.z,
                SoundEvents.ENTITY_BREEZE_JUMP, SoundCategory.PLAYERS, 0.85F, 1.35F);
    }

    private static void castThunderFlashSlash(ServerWorld sw, ServerPlayerEntity player, TechniqueMastery mastery, float mult) {
        Vec3d start = player.getEntityPos();
        Vec3d look = player.getRotationVec(1.0F).normalize();
        double maxDist = 8.5;
        Vec3d eye = player.getEyePos();
        BlockHitResult hit = sw.raycast(new RaycastContext(
                eye, eye.add(look.multiply(maxDist)),
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
        double travel = hit.getType() == HitResult.Type.BLOCK
                ? Math.max(0.5, eye.distanceTo(hit.getPos()) - 0.7)
                : maxDist;
        Vec3d dest = start.add(look.x * travel, Math.max(-0.5, look.y * travel * 0.65), look.z * travel);

        int thunderCol = CultivationTechniques.THUNDER_SWIFT_SWORD.particleColor();
        VfxBroadcast.lightningArc(sw, start.add(0, 1.0, 0), dest.add(0, 1.0, 0), thunderCol, 0.34F, 12, 3);
        VfxBroadcast.entityRibbon(sw, player, thunderCol, 0.24F, 14, 900);

        // 收集路径上所有敌怪并先给短暂麻痹僵直
        List<UUID> pierced = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        float initialDmg = (4.5F + mastery.ordinal() * 1.8F) * mult;
        for (double d = 0.8; d <= travel + 0.5; d += 0.85) {
            Vec3d pt = start.add(0, 0.9, 0).add(look.multiply(d));
            for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, Box.of(pt, 2.0, 2.2, 2.0),
                    ent -> ent != player && ent.isAlive() && !(ent instanceof PlayerEntity))) {
                if (seen.add(e.getUuid())) {
                    e.damage(sw, sw.getDamageSources().playerAttack(player), initialDmg);
                    e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 24, 3));
                    pierced.add(e.getUuid());
                }
            }
        }

        player.requestTeleport(dest.x, dest.y, dest.z);
        player.fallDistance = 0.0F;
        PlayerArtifactPoseManager.broadcastPose(sw, player, ArtifactPoseType.SWORD_SKILL_SLASH, 10);
        sw.playSound(null, dest.x, dest.y + 1.0, dest.z,
                SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, SoundCategory.PLAYERS, 0.75F, 1.65F);

        if (!pierced.isEmpty()) {
            float burstDmg = (7.5F + mastery.ordinal() * 2.8F) * mult;
            THUNDER_BURSTS.add(new DelayedThunderBurst(sw, player.getUuid(), pierced, burstDmg,
                    sw.getServer().getTicks() + 8L));
        }
    }

    private static void castWildSaberCyclone(ServerWorld sw, ServerPlayerEntity player, TechniqueMastery mastery, float mult) {
        int col = CultivationTechniques.RAGING_WAVE_SABER.particleColor();
        VfxBroadcast.bladeSweep(sw, player, SlashArcEntity.STYLE_SABER_CLEAVE,
                player.getYaw(), 0.0F, 6.0F, 4.4F, 3, 1.0F, col, 1.45F, 12);
        VfxBroadcast.bladeSweep(sw, player, SlashArcEntity.STYLE_SABER_CLEAVE,
                player.getYaw() + 180.0F, 0.0F, -8.0F, 4.6F, 3, -1.0F, 0xFFFFB24A, 1.45F, 13);
        PlayerArtifactPoseManager.broadcastPose(sw, player, ArtifactPoseType.SABER_COMBO_2, 12);

        float damage = (8.5F + mastery.ordinal() * 3.0F) * mult;
        int hitCount = 0;
        Box box = player.getBoundingBox().expand(4.8, 2.4, 4.8);
        for (LivingEntity target : sw.getEntitiesByClass(LivingEntity.class, box,
                e -> e != player && e.isAlive() && !(e instanceof PlayerEntity))) {
            if (target.squaredDistanceTo(player) <= 4.8 * 4.8) {
                target.damage(sw, sw.getDamageSources().playerAttack(player), damage);
                target.takeKnockback(0.95, player.getX() - target.getX(), player.getZ() - target.getZ());
                sw.spawnParticles(ModParticles.emberSpark(col, 1.15F),
                        target.getX(), target.getY() + 1.0, target.getZ(), 8, 0.25, 0.25, 0.25, 0.08);
                hitCount++;
            }
        }
        if (hitCount > 0) {
            float gain = Math.min(12.0F, hitCount * 2.5F);
            player.setAbsorptionAmount(Math.min(12.0F, Math.max(player.getAbsorptionAmount(), gain)));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 100, 0, true, false));
        }
        sw.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.15F, 0.72F);
    }

    private static void castHundredBirdsSpear(ServerWorld sw, ServerPlayerEntity player, TechniqueMastery mastery, float mult) {
        float perThrust = (2.6F + mastery.ordinal() * 0.85F) * mult;
        SPEAR_VOLLEYS.add(new HundredBirdsVolley(sw, player.getUuid(), perThrust, 12));
        PlayerArtifactPoseManager.broadcastPose(sw, player, ArtifactPoseType.SPEAR_COMBO_3, 14);
        sw.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.ITEM_TRIDENT_RIPTIDE_2.value(), SoundCategory.PLAYERS, 0.85F, 1.35F);
    }

    private static void castMeteorHammerFall(ServerWorld sw, ServerPlayerEntity player, TechniqueMastery mastery, float mult) {
        Vec3d look = player.getRotationVec(1.0F);
        Vec3d flat = new Vec3d(look.x, 0.0, look.z);
        flat = flat.lengthSquared() < 1e-4 ? new Vec3d(0, 0, 1) : flat.normalize();
        if (player.isOnGround()) {
            player.setVelocity(flat.x * 0.55, 0.78, flat.z * 0.55);
        } else {
            player.setVelocity(flat.x * 0.65, -0.95, flat.z * 0.65);
        }
        player.velocityDirty = true;
        player.fallDistance = 0.0F;
        VfxBroadcast.entityRibbon(sw, player, CultivationTechniques.MOUNTAIN_SHAKER_HAMMER.particleColor(), 0.24F, 24, 600);
        float dmg = (10.5F + mastery.ordinal() * 3.5F) * mult;
        METEOR_LEAPS.add(new MeteorHammerLeap(sw, player.getUuid(), dmg, mastery.ordinal()));
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, SoundCategory.PLAYERS, 1.0F, 0.65F);
    }

    private static void castVajraDemonFist(ServerWorld sw, ServerPlayerEntity player, TechniqueMastery mastery) {
        long now = sw.getServer().getTicks();
        int dur = 120 + mastery.ordinal() * 15;
        VAJRA_FIST_UNTIL.put(player.getUuid(), now + dur);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, dur, 1, true, false));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, dur, 0, true, false));
        int col = CultivationTechniques.EIGHT_WASTES_FIST.particleColor();
        VfxBroadcast.groundBaguaRing(sw, player.getX(), player.getY(), player.getZ(), col, 2.4F, 20, -1);
        VfxBroadcast.entityRibbon(sw, player, col, 0.20F, 24, 1000);
        sw.spawnParticles(ModParticles.SHOCKWAVE_RING, player.getX(), player.getY() + 0.9, player.getZ(), 2, 0.1, 0.1, 0.1, 0.0);
        sw.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.7F, 0.8F);
    }

    private static void castNineTurnsQuake(ServerWorld sw, ServerPlayerEntity player, TechniqueMastery mastery, float mult) {
        double radius = 5.0 + mastery.ordinal() * 1.3;
        float damage = (7.0F + mastery.ordinal() * 3.5F) * mult;

        Box area = player.getBoundingBox().expand(radius, 3.5, radius);
        for (HostileEntity mob : sw.getEntitiesByClass(HostileEntity.class, area, HostileEntity::isAlive)) {
            mob.damage(sw, sw.getDamageSources().playerAttack(player), damage);
            Vec3d away = mob.getEntityPos().subtract(player.getEntityPos());
            Vec3d push = away.lengthSquared() < 1e-4 ? new Vec3d(0, 0.4, 0) : away.normalize().multiply(0.9 + mastery.ordinal() * 0.25);
            mob.addVelocity(push.x, 0.42, push.z);
        }

        int resAmp = mastery.ordinal() >= TechniqueMastery.MAJOR.ordinal() ? 1 : 0;
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 80 + mastery.ordinal() * 20, resAmp, true, false));
        player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 4.0F + mastery.ordinal() * 2.0F));

        SpiritAuraParticleEffect fx = new SpiritAuraParticleEffect(CultivationTechniques.NINE_TURNS_BODY.particleColor());
        sw.spawnParticles(ModParticles.SHOCKWAVE_RING, player.getX(), player.getY() + 0.5, player.getZ(), 3, 0.35, 0.15, 0.35, 0.02);
        int ringCount = 24 + mastery.ordinal() * 8;
        for (int i = 0; i < ringCount; i++) {
            double angle = (MathHelper.TAU / ringCount) * i;
            double r = radius * 0.65;
            sw.spawnParticles(fx,
                    player.getX() + Math.cos(angle) * r,
                    player.getY() + 0.35,
                    player.getZ() + Math.sin(angle) * r,
                    1, 0.08, 0.12, 0.08, 0.03);
        }
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.7F, 0.85F);
    }

    // ==================== 二、八灵根正道代表术法实现 ====================

    /** 1. 《庚金万刃术》：4~7 柄白金色立体幻剑齐射，无视目标 35% 护甲！ */
    private static void castGoldMyriadBlades(ServerWorld sw, ServerPlayerEntity player, TechniqueMastery mastery, float mult) {
        int blades = 4 + mastery.ordinal(); // 4, 5, 6, 7
        double range = 17.0 + mastery.ordinal() * 2.0;
        float totalDmg = (7.2F + mastery.ordinal() * 2.4F) * mult;
        int col = SpiritElement.GOLD.color();

        Vec3d eye = player.getEyePos();
        Vec3d look = player.getRotationVec(1.0F).normalize();
        Vec3d upRef = Math.abs(look.y) > 0.95 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0);
        Vec3d right = look.crossProduct(upRef).normalize();
        Vec3d up = right.crossProduct(look).normalize();

        Vec3d targetPt = raycastTargetPoint(sw, player, range);
        Set<UUID> hitEntities = new HashSet<>();

        for (int i = 0; i < blades; i++) {
            double t = blades == 1 ? 0.0 : ((i / (double) (blades - 1)) * 2.0 - 1.0);
            double arcY = 0.65 + (1.0 - t * t) * 0.55;
            Vec3d start = eye.add(right.multiply(t * 1.35)).add(up.multiply(arcY)).subtract(look.multiply(0.45));
            Vec3d dir = targetPt.subtract(start).normalize();
            Vec3d end = start.add(dir.multiply(range));

            VfxBroadcast.spellConstruct(sw, SpawnVfxPayload.CONSTRUCT_PHANTOM_SWORD, start, end, col, 1.0F, 12);
            sw.spawnParticles(ModParticles.swordGlint(col, 1.25F), start.x, start.y, start.z, 1, 0.05, 0.05, 0.05, 0.01);

            for (double d = 1.0; d <= range; d += 1.0) {
                Vec3d pt = start.add(dir.multiply(d));
                for (LivingEntity target : sw.getEntitiesByClass(LivingEntity.class, Box.of(pt, 1.3, 1.3, 1.3),
                        e -> e != player && e.isAlive() && !(e instanceof PlayerEntity))) {
                    if (hitEntities.add(target.getUuid())) {
                        // 无视 35% 护甲（35% 走真实法伤，65% 走常规玩家攻击）
                        target.damage(sw, sw.getDamageSources().playerAttack(player), totalDmg * 0.65F);
                        if (target.isAlive()) {
                            target.timeUntilRegen = 0;
                            target.damage(sw, sw.getDamageSources().magic(), totalDmg * 0.35F);
                        }
                        ElementalReactionManager.applyElementAndReact(sw, target, player, SpiritElement.GOLD, mult, totalDmg);
                        sw.spawnParticles(ModParticles.swordGlint(col, 1.3F),
                                target.getX(), target.getY() + 1.0, target.getZ(), 2, 0.15, 0.15, 0.15, 0.02);
                    }
                }
            }
        }
        sw.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.0F, 1.65F);
    }

    /** 2. 《青藤缚灵阵》：最远 14 格地面展开半径 3.8 格禁锢木阵，持续 3.5s 缠绕 + 每命中 1 怪回血 1.5。 */
    private static void castWoodVineBind(ServerWorld sw, ServerPlayerEntity player, TechniqueMastery mastery, float mult) {
        Vec3d center = raycastGroundPoint(sw, player, 14.0);
        int col = SpiritElement.WOOD.color();
        VfxBroadcast.groundBaguaRing(sw, center.x, center.y, center.z, col, 3.8F, 70, -1);
        VfxBroadcast.ribbonHelix(sw, center.x, center.y, center.z, 2.4F, 3.2F, col, 36, 3);
        sw.spawnParticles(ModParticles.petalLeaf(col, 1.2F), center.x, center.y + 0.6, center.z, 18, 1.8, 0.5, 1.8, 0.03);

        float dmgPerPulse = (2.8F + mastery.ordinal() * 1.0F) * mult;
        VINE_ZONES.add(new WoodVineZone(sw, player.getUuid(), center, dmgPerPulse, mult, 70));
        sw.playSound(null, center.x, center.y + 0.5, center.z,
                SoundEvents.BLOCK_VINE_PLACE, SoundCategory.PLAYERS, 1.1F, 0.9F);
    }

    /** 3. 《玄水镜华盾》：持续 8s 吸收护盾 8~14、灭火、近战反潮、结束/破碎回血 4 点并推怪。 */
    private static void castWaterMirrorShield(ServerWorld sw, ServerPlayerEntity player, TechniqueMastery mastery, float mult) {
        float shieldAmt = (8.0F + mastery.ordinal() * 2.0F) * mult;
        player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), Math.min(18.0F, shieldAmt)));
        player.extinguish();
        WATER_SHIELDS.put(player.getUuid(), new WaterShieldState(sw.getServer().getTicks() + 160L, shieldAmt));

        int col = SpiritElement.WATER.color();
        VfxBroadcast.rippleShield(sw, player, player.getRotationVec(1.0F), col, 1.25F, 24);
        VfxBroadcast.waterRipple(sw, player.getX(), player.getY() + 0.12, player.getZ(), col, 2.5F, 16);
        sw.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundCategory.PLAYERS, 1.0F, 1.3F);
    }

    /** 4. 《红莲业火印》：推出飞行火莲，命中炸开 3.6 格火域并留存 3s 灼烧莲纹。 */
    private static void castFireCrimsonLotus(ServerWorld sw, ServerPlayerEntity player, TechniqueMastery mastery, float mult) {
        Vec3d dir = player.getRotationVec(1.0F).normalize();
        Vec3d start = player.getEyePos().subtract(0, 0.15, 0).add(dir.multiply(0.9));
        float dmg = (8.0F + mastery.ordinal() * 2.8F) * mult;
        FIRE_LOTUSES.add(new FireLotusProjectile(sw, player.getUuid(), start, dir.multiply(0.95), dmg, mult, 22));
        sw.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.PLAYERS, 0.95F, 1.1F);
    }

    /** 5. 《厚土岩脊破》：沿地面前冲 9 格，每 tick 依次刺出 7 根由小变大的 3D 巨岩地刺顶飞眩晕！ */
    private static void castDirtEarthRidge(ServerWorld sw, ServerPlayerEntity player, TechniqueMastery mastery, float mult) {
        Vec3d look = player.getRotationVec(1.0F);
        Vec3d flat = new Vec3d(look.x, 0.0, look.z);
        flat = flat.lengthSquared() < 1e-4 ? new Vec3d(0, 0, 1) : flat.normalize();
        float dmg = (7.5F + mastery.ordinal() * 2.6F) * mult;
        EARTH_RIDGES.add(new EarthRidgeWave(sw, player.getUuid(), player.getEntityPos(), flat, dmg, mult));
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLOCK_STONE_BREAK, SoundCategory.PLAYERS, 1.1F, 0.72F);
    }

    /** 6. 《扶摇风卷术》：前推 10 格螺旋龙卷柱，牵引切割 + 扩散元素 + 自身 4s 速度 II。 */
    private static void castWindSoaringGale(ServerWorld sw, ServerPlayerEntity player, TechniqueMastery mastery, float mult) {
        Vec3d look = player.getRotationVec(1.0F);
        Vec3d flat = new Vec3d(look.x, 0.0, look.z);
        flat = flat.lengthSquared() < 1e-4 ? new Vec3d(0, 0, 1) : flat.normalize();
        Vec3d start = player.getEntityPos().add(flat.multiply(1.4));
        float dmgPerPulse = (2.6F + mastery.ordinal() * 0.9F) * mult;
        WIND_TORNADOES.add(new WindTornado(sw, player.getUuid(), start, flat.multiply(0.42), dmgPerPulse, mult, 24));

        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 80, 1, true, false));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 80, 0, true, false));
        sw.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.ENTITY_BREEZE_WIND_BURST.value(), SoundCategory.PLAYERS, 0.9F, 1.15F);
    }

    /** 7. 《九霄引雷诀》：最远 18 格天雷垂直劈落，雨天或目标潮湿自动弹射最多 3 枚连锁电弧！ */
    private static void castLightningNineHeavens(ServerWorld sw, ServerPlayerEntity player, TechniqueMastery mastery, float mult) {
        Vec3d impact = raycastTargetPoint(sw, player, 18.0);
        int col = SpiritElement.LIGHTNING.color();
        sw.spawnParticles(ModParticles.runeGlyph(col, 1.4F), impact.x, impact.y + 0.3, impact.z, 6, 0.6, 0.15, 0.6, 0.01);
        VfxBroadcast.lightningArc(sw, impact.add(0, 12.0, 0), impact, col, 0.42F, 14, 4);
        sw.spawnParticles(ModParticles.SHOCKWAVE_RING, impact.x, impact.y + 0.2, impact.z, 1, 0, 0, 0, 0);

        float damage = (10.5F + mastery.ordinal() * 3.4F) * mult;
        boolean raining = sw.isRaining();
        List<LivingEntity> directHits = sw.getEntitiesByClass(LivingEntity.class, Box.of(impact, 3.6, 3.6, 3.6),
                e -> e != player && e.isAlive() && !(e instanceof PlayerEntity));

        Set<UUID> hitIds = new HashSet<>();
        boolean shouldChain = raining;
        LivingEntity chainSource = null;

        for (LivingEntity target : directHits) {
            hitIds.add(target.getUuid());
            if (target.isTouchingWaterOrRain()) {
                shouldChain = true;
            }
            if (chainSource == null) {
                chainSource = target;
            }
            target.damage(sw, sw.getDamageSources().lightningBolt(), damage);
            ElementalReactionManager.applyElementAndReact(sw, target, player, SpiritElement.LIGHTNING, mult, damage);
        }

        if (shouldChain && chainSource != null) {
            int chained = 0;
            for (LivingEntity nearby : sw.getEntitiesByClass(LivingEntity.class,
                    chainSource.getBoundingBox().expand(5.2, 3.0, 5.2),
                    e -> e != player && e.isAlive() && !(e instanceof PlayerEntity) && !hitIds.contains(e.getUuid()))) {
                if (chained >= 3) {
                    break;
                }
                hitIds.add(nearby.getUuid());
                VfxBroadcast.lightningArc(sw, chainSource.getEyePos(), nearby.getEyePos(), col, 0.22F, 10, 2);
                nearby.damage(sw, sw.getDamageSources().lightningBolt(), damage * 0.65F);
                ElementalReactionManager.applyElementAndReact(sw, nearby, player, SpiritElement.LIGHTNING, mult, damage * 0.65F);
                chained++;
            }
        }
        sw.playSound(null, impact.x, impact.y, impact.z,
                SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 0.85F, 1.2F);
    }

    /** 8. 《玄霜凝锥术》：4~6 枚 3D 寒冰棱锥齐射，每枚叠冻，满 3 枚直接冰封定身 2.0s！ */
    private static void castIceFrostCones(ServerWorld sw, ServerPlayerEntity player, TechniqueMastery mastery, float mult) {
        int shards = 4 + Math.min(2, mastery.ordinal()); // 4, 5, 6, 6
        double range = 16.0 + mastery.ordinal() * 1.5;
        float dmgPerShard = (3.4F + mastery.ordinal() * 1.1F) * mult;
        int col = SpiritElement.ICE.color();

        Vec3d eye = player.getEyePos();
        Vec3d look = player.getRotationVec(1.0F).normalize();
        Vec3d upRef = Math.abs(look.y) > 0.95 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0);
        Vec3d right = look.crossProduct(upRef).normalize();
        Vec3d up = right.crossProduct(look).normalize();
        Vec3d targetPt = raycastTargetPoint(sw, player, range);
        long now = sw.getServer().getTicks();

        for (int i = 0; i < shards; i++) {
            double t = shards == 1 ? 0.0 : ((i / (double) (shards - 1)) * 2.0 - 1.0);
            Vec3d start = eye.add(right.multiply(t * 1.1)).add(up.multiply(0.35 - Math.abs(t) * 0.25));
            Vec3d dir = targetPt.subtract(start).normalize();
            Vec3d end = start.add(dir.multiply(range));

            VfxBroadcast.spellConstruct(sw, SpawnVfxPayload.CONSTRUCT_ICE_SHARD, start, end, col, 0.95F, 11);
            sw.spawnParticles(ModParticles.frostFlake(col, 1.15F), start.x, start.y, start.z, 2, 0.1, 0.1, 0.1, 0.02);

            Set<UUID> hitThisShard = new HashSet<>();
            for (double d = 1.0; d <= range; d += 1.0) {
                Vec3d pt = start.add(dir.multiply(d));
                for (LivingEntity target : sw.getEntitiesByClass(LivingEntity.class, Box.of(pt, 1.35, 1.35, 1.35),
                        e -> e != player && e.isAlive() && !(e instanceof PlayerEntity))) {
                    if (hitThisShard.add(target.getUuid())) {
                        target.timeUntilRegen = 0;
                        target.damage(sw, sw.getDamageSources().freeze(), dmgPerShard);
                        target.setFrozenTicks(Math.min(300, target.getFrozenTicks() + 65));
                        FrostHitTracker prev = FROST_HITS.get(target.getUuid());
                        int count = (prev != null && now <= prev.expiresTick()) ? prev.hits() + 1 : 1;
                        if (count >= 3) {
                            // 满 3 枚：2.0s (40 tick) 冰封定身！
                            FROST_HITS.remove(target.getUuid());
                            target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 5));
                            target.setFrozenTicks(260);
                            sw.spawnParticles(ModParticles.frostFlake(col, 1.6F),
                                    target.getX(), target.getY() + 1.0, target.getZ(), 14, 0.35, 0.45, 0.35, 0.04);
                            sw.playSound(null, target.getX(), target.getY(), target.getZ(),
                                    SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 0.9F, 1.4F);
                        } else {
                            FROST_HITS.put(target.getUuid(), new FrostHitTracker(count, now + 80L));
                        }
                        ElementalReactionManager.applyElementAndReact(sw, target, player, SpiritElement.ICE, mult, dmgPerShard);
                    }
                }
            }
        }
        sw.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.95F, 1.55F);
    }

    // ==================== 三、服务端每 tick 驱动延迟/持续术法 ====================

    public static void onPlayerDisconnect(UUID playerId) {
        VAJRA_FIST_UNTIL.remove(playerId);
        LOTUS_IFRAME_UNTIL.remove(playerId);
        WATER_SHIELDS.remove(playerId);
    }

    public static void tick(MinecraftServer server) {
        long now = server.getTicks();

        if (now % 200L == 0L) {
            FROST_HITS.entrySet().removeIf(e -> now > e.getValue().expiresTick());
            VAJRA_FIST_UNTIL.entrySet().removeIf(e -> now > e.getValue());
            LOTUS_IFRAME_UNTIL.entrySet().removeIf(e -> now > e.getValue());
            WATER_SHIELDS.entrySet().removeIf(e -> now > e.getValue().expiresTick());
            SKILL_COOLDOWNS.entrySet().removeIf(e -> {
                e.getValue().entrySet().removeIf(cd -> now >= cd.getValue());
                return e.getValue().isEmpty();
            });
        }

        // 1. 步步生莲延迟爆炸
        if (!LOTUS_EXPLOSIONS.isEmpty()) {
            Iterator<DelayedLotusExplosion> it = LOTUS_EXPLOSIONS.iterator();
            while (it.hasNext()) {
                DelayedLotusExplosion ex = it.next();
                if (now >= ex.triggerTick) {
                    it.remove();
                    ServerPlayerEntity owner = server.getPlayerManager().getPlayer(ex.ownerId);
                    int col = CultivationTechniques.AZURE_SWORD_ART.particleColor();
                    ex.world.spawnParticles(ModParticles.petalLeaf(col, 1.4F), ex.pos.x, ex.pos.y + 0.6, ex.pos.z, 22, 1.2, 0.4, 1.2, 0.08);
                    ex.world.spawnParticles(ModParticles.SHOCKWAVE_RING, ex.pos.x, ex.pos.y + 0.3, ex.pos.z, 1, 0, 0, 0, 0);
                    for (LivingEntity e : ex.world.getEntitiesByClass(LivingEntity.class, Box.of(ex.pos, 6.2, 3.0, 6.2),
                            ent -> !ent.getUuid().equals(ex.ownerId) && ent.isAlive() && !(ent instanceof PlayerEntity))) {
                        DamageSource src = owner != null ? ex.world.getDamageSources().playerAttack(owner) : ex.world.getDamageSources().magic();
                        e.damage(ex.world, src, ex.damage);
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 2));
                    }
                    ex.world.playSound(null, ex.pos.x, ex.pos.y + 0.5, ex.pos.z,
                            SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.0F, 1.5F);
                }
            }
        }

        // 2. 雷光一闪收剑延迟剑爆
        if (!THUNDER_BURSTS.isEmpty()) {
            Iterator<DelayedThunderBurst> it = THUNDER_BURSTS.iterator();
            while (it.hasNext()) {
                DelayedThunderBurst burst = it.next();
                if (now >= burst.triggerTick) {
                    it.remove();
                    ServerPlayerEntity owner = server.getPlayerManager().getPlayer(burst.ownerId);
                    int col = CultivationTechniques.THUNDER_SWIFT_SWORD.particleColor();
                    for (UUID tid : burst.targetIds) {
                        var ent = burst.world.getEntity(tid);
                        if (ent instanceof LivingEntity target && target.isAlive()) {
                            target.timeUntilRegen = 0;
                            DamageSource src = owner != null ? burst.world.getDamageSources().playerAttack(owner) : burst.world.getDamageSources().lightningBolt();
                            target.damage(burst.world, src, burst.damage);
                            ElementalReactionManager.applyElementAndReact(burst.world, target, owner, SpiritElement.LIGHTNING, 1.2F, burst.damage);
                            burst.world.spawnParticles(ModParticles.swordGlint(col, 1.65F),
                                    target.getX(), target.getY() + 1.0, target.getZ(), 3, 0.2, 0.2, 0.2, 0.02);
                            burst.world.playSound(null, target.getX(), target.getY() + 1.0, target.getZ(),
                                    SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, SoundCategory.PLAYERS, 0.65F, 1.7F);
                        }
                    }
                }
            }
        }

        // 3. 百鸟朝凤 12 tick 高频连刺
        if (!SPEAR_VOLLEYS.isEmpty()) {
            Iterator<HundredBirdsVolley> it = SPEAR_VOLLEYS.iterator();
            while (it.hasNext()) {
                HundredBirdsVolley v = it.next();
                ServerPlayerEntity owner = server.getPlayerManager().getPlayer(v.ownerId);
                if (owner == null || !owner.isAlive() || v.ticksRemaining <= 0) {
                    it.remove();
                    continue;
                }
                if (v.ticksRemaining % 2 == 0) {
                    Vec3d eye = owner.getEyePos().subtract(0, 0.2, 0);
                    Vec3d look = owner.getRotationVec(1.0F).normalize();
                    Vec3d upRef = Math.abs(look.y) > 0.95 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0);
                    Vec3d right = look.crossProduct(upRef).normalize();
                    Vec3d up = right.crossProduct(look).normalize();
                    int col = CultivationTechniques.ROAMING_DRAGON_SPEAR.particleColor();

                    for (int k = 0; k < 2; k++) {
                        double rx = (v.world.random.nextDouble() - 0.5) * 0.42;
                        double ry = (v.world.random.nextDouble() - 0.5) * 0.26;
                        Vec3d dir = look.add(right.multiply(rx)).add(up.multiply(ry)).normalize();
                        float len = 3.2F + v.world.random.nextFloat() * 1.4F;
                        SlashArcEntity.spawn(v.world, owner, eye.add(dir.multiply(0.9)), dir, 0.45,
                                SlashArcEntity.STYLE_SPEAR_THRUST, col, len, 0.0F, 6,
                                null, 1.0F, 0.0F, 0, true);
                        for (double d = 1.2; d <= len + 1.2; d += 1.0) {
                            Vec3d pt = eye.add(dir.multiply(d));
                            for (LivingEntity target : v.world.getEntitiesByClass(LivingEntity.class, Box.of(pt, 1.4, 1.4, 1.4),
                                    e -> e != owner && e.isAlive() && !(e instanceof PlayerEntity))) {
                                target.timeUntilRegen = 0;
                                target.damage(v.world, v.world.getDamageSources().playerAttack(owner), v.damagePerThrust);
                                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 16, 2));
                            }
                        }
                    }
                    v.world.playSound(null, owner.getX(), owner.getY() + 1.0, owner.getZ(),
                            SoundEvents.ITEM_TRIDENT_THROW.value(), SoundCategory.PLAYERS, 0.55F, 1.45F + v.world.random.nextFloat() * 0.25F);
                }
                v.ticksRemaining--;
            }
        }

        // 4. 陨星坠落地引爆三圈震波 + 8 根巨型地刺
        if (!METEOR_LEAPS.isEmpty()) {
            Iterator<MeteorHammerLeap> it = METEOR_LEAPS.iterator();
            while (it.hasNext()) {
                MeteorHammerLeap leap = it.next();
                ServerPlayerEntity owner = server.getPlayerManager().getPlayer(leap.ownerId);
                if (owner == null || !owner.isAlive()) {
                    it.remove();
                    continue;
                }
                leap.ageTicks++;
                owner.fallDistance = 0.0F;
                if (leap.ageTicks >= 5 && (owner.isOnGround() || leap.ageTicks >= 28)) {
                    it.remove();
                    Vec3d center = owner.getEntityPos();
                    int col = CultivationTechniques.MOUNTAIN_SHAKER_HAMMER.particleColor();
                    for (int ring = 0; ring < 3; ring++) {
                        SlashArcEntity.spawn(leap.world, owner, center.add(0, 0.1, 0), new Vec3d(1, 0, 0), 0.0,
                                SlashArcEntity.STYLE_HAMMER_SHOCKWAVE, ring == 1 ? 0xFFFFE090 : col,
                                2.4F + ring * 1.4F, 0.0F, 10 + ring * 2, null, 1.0F, 0.0F, 0, true);
                    }
                    for (int i = 0; i < 8; i++) {
                        double ang = (MathHelper.TAU / 8.0) * i;
                        Vec3d base = center.add(Math.cos(ang) * 4.2, -0.2, Math.sin(ang) * 4.2);
                        VfxBroadcast.spellConstruct(leap.world, SpawnVfxPayload.CONSTRUCT_EARTH_SPIKE,
                                base, base.add(0, 2.6, 0), col, 1.35F, 18);
                    }
                    leap.world.spawnParticles(ModParticles.SHOCKWAVE_RING, center.x, center.y + 0.15, center.z, 2, 0.2, 0.1, 0.2, 0.0);
                    spawnDebris(leap.world, center, 3.8, 28);
                    for (LivingEntity target : leap.world.getEntitiesByClass(LivingEntity.class,
                            owner.getBoundingBox().expand(5.0, 3.0, 5.0),
                            e -> e != owner && e.isAlive() && !(e instanceof PlayerEntity))) {
                        target.damage(leap.world, leap.world.getDamageSources().playerAttack(owner), leap.damage);
                        target.addVelocity(0.0, 0.65, 0.0);
                        target.velocityDirty = true;
                        ElementalReactionManager.applyElementAndReact(leap.world, target, owner, SpiritElement.DIRT, 1.3F, leap.damage);
                    }
                    leap.world.playSound(null, center.x, center.y, center.z,
                            SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 1.0F, 0.72F);
                }
            }
        }

        // 5. 青藤缚灵阵持续禁锢与回血
        if (!VINE_ZONES.isEmpty()) {
            Iterator<WoodVineZone> it = VINE_ZONES.iterator();
            while (it.hasNext()) {
                WoodVineZone z = it.next();
                if (z.ticksRemaining <= 0) {
                    it.remove();
                    continue;
                }
                ServerPlayerEntity owner = server.getPlayerManager().getPlayer(z.ownerId);
                Box area = Box.of(z.center.add(0, 1.2, 0), 7.6, 3.2, 7.6);
                List<LivingEntity> victims = z.world.getEntitiesByClass(LivingEntity.class, area,
                        e -> !e.getUuid().equals(z.ownerId) && e.isAlive() && !(e instanceof PlayerEntity)
                                && e.squaredDistanceTo(z.center) <= 3.8 * 3.8);
                for (LivingEntity v : victims) {
                    v.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 16, 3, true, false));
                    if (v.getVelocity().y > 0.05) {
                        v.setVelocity(v.getVelocity().x * 0.4, 0.0, v.getVelocity().z * 0.4);
                        v.velocityDirty = true;
                    }
                }
                if (z.ticksRemaining % 20 == 0) {
                    int col = SpiritElement.WOOD.color();
                    z.world.spawnParticles(ModParticles.petalLeaf(col, 1.05F), z.center.x, z.center.y + 0.5, z.center.z, 10, 1.8, 0.4, 1.8, 0.02);
                    int hit = 0;
                    for (LivingEntity v : victims) {
                        DamageSource src = owner != null ? z.world.getDamageSources().playerAttack(owner) : z.world.getDamageSources().magic();
                        v.damage(z.world, src, z.damagePerPulse);
                        ElementalReactionManager.applyElementAndReact(z.world, v, owner, SpiritElement.WOOD, z.resonanceMult, z.damagePerPulse);
                        hit++;
                    }
                    if (hit > 0 && owner != null && owner.isAlive()) {
                        owner.heal(Math.min(6.0F, hit * 1.5F));
                    }
                }
                z.ticksRemaining--;
            }
        }

        // 6. 玄水镜华盾自然到期结算
        if (!WATER_SHIELDS.isEmpty()) {
            Iterator<Map.Entry<UUID, WaterShieldState>> it = WATER_SHIELDS.entrySet().iterator();
            while (it.hasNext()) {
                var entry = it.next();
                if (now >= entry.getValue().expiresTick()) {
                    it.remove();
                    ServerPlayerEntity p = server.getPlayerManager().getPlayer(entry.getKey());
                    if (p != null && p.isAlive()) {
                        triggerWaterShieldEnd(p.getEntityWorld(), p);
                    }
                }
            }
        }

        // 7. 红莲业火印飞行与爆炸
        if (!FIRE_LOTUSES.isEmpty()) {
            Iterator<FireLotusProjectile> it = FIRE_LOTUSES.iterator();
            while (it.hasNext()) {
                FireLotusProjectile proj = it.next();
                Vec3d nextPos = proj.pos.add(proj.vel);
                int col = SpiritElement.FIRE.color();
                proj.world.spawnParticles(ModParticles.emberSpark(col, 1.25F), proj.pos.x, proj.pos.y, proj.pos.z, 4, 0.16, 0.16, 0.16, 0.03);
                if (proj.ticksRemaining % 4 == 0) {
                    VfxBroadcast.ribbonHelix(proj.world, proj.pos.x, proj.pos.y - 0.3, proj.pos.z, 0.65F, 0.85F, col, 8, 2);
                }
                boolean hitBlock = !proj.world.getBlockState(BlockPos.ofFloored(nextPos)).isAir();
                List<LivingEntity> hitMobs = proj.world.getEntitiesByClass(LivingEntity.class, Box.of(nextPos, 1.5, 1.5, 1.5),
                        e -> !e.getUuid().equals(proj.ownerId) && e.isAlive() && !(e instanceof PlayerEntity));
                proj.pos = nextPos;
                proj.ticksRemaining--;
                if (hitBlock || !hitMobs.isEmpty() || proj.ticksRemaining <= 0) {
                    it.remove();
                    ServerPlayerEntity owner = server.getPlayerManager().getPlayer(proj.ownerId);
                    VfxBroadcast.groundBaguaRing(proj.world, proj.pos.x, proj.pos.y, proj.pos.z, col, 3.6F, 60, -1);
                    proj.world.spawnParticles(ModParticles.emberSpark(col, 1.55F), proj.pos.x, proj.pos.y + 0.4, proj.pos.z, 28, 1.4, 0.5, 1.4, 0.12);
                    proj.world.spawnParticles(ParticleTypes.FLAME, proj.pos.x, proj.pos.y + 0.3, proj.pos.z, 20, 1.2, 0.4, 1.2, 0.08);
                    for (LivingEntity e : proj.world.getEntitiesByClass(LivingEntity.class, Box.of(proj.pos, 7.2, 3.6, 7.2),
                            ent -> !ent.getUuid().equals(proj.ownerId) && ent.isAlive() && !(ent instanceof PlayerEntity)
                                    && ent.squaredDistanceTo(proj.pos) <= 3.6 * 3.6)) {
                        DamageSource src = owner != null ? proj.world.getDamageSources().playerAttack(owner) : proj.world.getDamageSources().onFire();
                        e.damage(proj.world, src, proj.damage);
                        e.setOnFireFor(4.0F);
                        ElementalReactionManager.applyElementAndReact(proj.world, e, owner, SpiritElement.FIRE, proj.resonanceMult, proj.damage);
                    }
                    proj.world.playSound(null, proj.pos.x, proj.pos.y, proj.pos.z,
                            SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.85F, 1.15F);
                    FIRE_ZONES.add(new FireLotusBurnZone(proj.world, proj.ownerId, proj.pos, proj.damage * 0.25F, proj.resonanceMult, 60));
                }
            }
        }

        // 8. 红莲灼烧莲纹持续 3s
        if (!FIRE_ZONES.isEmpty()) {
            Iterator<FireLotusBurnZone> it = FIRE_ZONES.iterator();
            while (it.hasNext()) {
                FireLotusBurnZone fz = it.next();
                if (fz.ticksRemaining <= 0) {
                    it.remove();
                    continue;
                }
                if (fz.ticksRemaining % 15 == 0) {
                    ServerPlayerEntity owner = server.getPlayerManager().getPlayer(fz.ownerId);
                    fz.world.spawnParticles(ModParticles.emberSpark(SpiritElement.FIRE.color(), 1.1F),
                            fz.center.x, fz.center.y + 0.25, fz.center.z, 10, 1.6, 0.2, 1.6, 0.04);
                    for (LivingEntity e : fz.world.getEntitiesByClass(LivingEntity.class, Box.of(fz.center, 7.2, 2.8, 7.2),
                            ent -> !ent.getUuid().equals(fz.ownerId) && ent.isAlive() && !(ent instanceof PlayerEntity)
                                    && ent.squaredDistanceTo(fz.center) <= 3.6 * 3.6)) {
                        e.damage(fz.world, fz.world.getDamageSources().onFire(), fz.damagePerPulse);
                        e.setOnFireFor(2.0F);
                        ElementalReactionManager.applyElementAndReact(fz.world, e, owner, SpiritElement.FIRE, fz.resonanceMult, fz.damagePerPulse);
                    }
                }
                fz.ticksRemaining--;
            }
        }

        // 9. 厚土岩脊破每 tick 刺出 7 根递增巨岩尖刺
        if (!EARTH_RIDGES.isEmpty()) {
            Iterator<EarthRidgeWave> it = EARTH_RIDGES.iterator();
            while (it.hasNext()) {
                EarthRidgeWave wave = it.next();
                if (wave.step >= 7) {
                    it.remove();
                    continue;
                }
                double dist = 1.5 + wave.step * 1.25;
                Vec3d pt = wave.origin.add(wave.flatDir.multiply(dist));
                float scale = 0.85F + wave.step * 0.14F;
                float height = 1.6F + wave.step * 0.25F;
                VfxBroadcast.spellConstruct(wave.world, SpawnVfxPayload.CONSTRUCT_EARTH_SPIKE,
                        pt.add(0, -0.2, 0), pt.add(0, height, 0), SpiritElement.DIRT.color(), scale, 16);
                spawnDebris(wave.world, pt, 1.1, 8);
                ServerPlayerEntity owner = server.getPlayerManager().getPlayer(wave.ownerId);
                for (LivingEntity e : wave.world.getEntitiesByClass(LivingEntity.class, Box.of(pt.add(0, 1.0, 0), 2.4, 2.8, 2.4),
                        ent -> !ent.getUuid().equals(wave.ownerId) && ent.isAlive() && !(ent instanceof PlayerEntity))) {
                    if (wave.hitTargets.add(e.getUuid())) {
                        DamageSource src = owner != null ? wave.world.getDamageSources().playerAttack(owner) : wave.world.getDamageSources().magic();
                        e.damage(wave.world, src, wave.damage);
                        e.addVelocity(wave.flatDir.x * 0.25, 0.68, wave.flatDir.z * 0.25);
                        e.velocityDirty = true;
                        e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 35, 3));
                        ElementalReactionManager.applyElementAndReact(wave.world, e, owner, SpiritElement.DIRT, wave.resonanceMult, wave.damage);
                    }
                }
                wave.world.playSound(null, pt.x, pt.y, pt.z,
                        SoundEvents.BLOCK_STONE_PLACE, SoundCategory.PLAYERS, 0.75F, 0.7F + wave.step * 0.05F);
                wave.step++;
            }
        }

        // 10. 扶摇风卷术推进龙卷柱
        if (!WIND_TORNADOES.isEmpty()) {
            Iterator<WindTornado> it = WIND_TORNADOES.iterator();
            while (it.hasNext()) {
                WindTornado t = it.next();
                if (t.ticksRemaining <= 0) {
                    it.remove();
                    continue;
                }
                t.pos = t.pos.add(t.stepVel);
                int col = SpiritElement.WIND.color();
                if (t.ticksRemaining % 4 == 0) {
                    VfxBroadcast.ribbonHelix(t.world, t.pos.x, t.pos.y, t.pos.z, 1.45F, 3.5F, col, 10, 3);
                }
                t.world.spawnParticles(ModParticles.inkWisp(col, 1.1F), t.pos.x, t.pos.y + 1.4, t.pos.z, 3, 0.7, 0.9, 0.7, 0.04);
                ServerPlayerEntity owner = server.getPlayerManager().getPlayer(t.ownerId);
                for (LivingEntity e : t.world.getEntitiesByClass(LivingEntity.class, Box.of(t.pos.add(0, 1.5, 0), 8.0, 4.2, 8.0),
                        ent -> !ent.getUuid().equals(t.ownerId) && ent.isAlive() && !(ent instanceof PlayerEntity)
                                && ent.squaredDistanceTo(t.pos) <= 4.0 * 4.0)) {
                    Vec3d pull = t.pos.subtract(e.getEntityPos());
                    if (pull.lengthSquared() > 0.05) {
                        Vec3d norm = pull.normalize();
                        e.addVelocity(norm.x * 0.16, 0.04, norm.z * 0.16);
                        e.velocityDirty = true;
                    }
                    if (t.ticksRemaining % 6 == 0) {
                        DamageSource src = owner != null ? t.world.getDamageSources().playerAttack(owner) : t.world.getDamageSources().magic();
                        e.damage(t.world, src, t.damagePerPulse);
                        ElementalReactionManager.applyElementAndReact(t.world, e, owner, SpiritElement.WIND, t.resonanceMult, t.damagePerPulse);
                    }
                }
                t.ticksRemaining--;
            }
        }

        // 11. 金刚伏魔拳隔空拳风冲击弹
        if (!FIST_WAVES.isEmpty()) {
            Iterator<FistShockwaveProjectile> it = FIST_WAVES.iterator();
            while (it.hasNext()) {
                FistShockwaveProjectile fw = it.next();
                fw.pos = fw.pos.add(fw.vel);
                fw.world.spawnParticles(ModParticles.emberSpark(0xFFFF682E, 1.05F), fw.pos.x, fw.pos.y, fw.pos.z, 2, 0.15, 0.15, 0.15, 0.02);
                ServerPlayerEntity owner = server.getPlayerManager().getPlayer(fw.ownerId);
                for (LivingEntity e : fw.world.getEntitiesByClass(LivingEntity.class, Box.of(fw.pos, 1.6, 1.6, 1.6),
                        ent -> !ent.getUuid().equals(fw.ownerId) && ent.isAlive() && !(ent instanceof PlayerEntity))) {
                    if (fw.hitTargets.add(e.getUuid())) {
                        DamageSource src = owner != null ? fw.world.getDamageSources().playerAttack(owner) : fw.world.getDamageSources().magic();
                        e.damage(fw.world, src, fw.damage);
                        e.takeKnockback(0.55, -fw.vel.x, -fw.vel.z);
                    }
                }
                fw.ticksRemaining--;
                if (fw.ticksRemaining <= 0 || !fw.world.getBlockState(BlockPos.ofFloored(fw.pos)).isAir()) {
                    it.remove();
                }
            }
        }
    }

    private static void triggerWaterShieldEnd(ServerWorld sw, ServerPlayerEntity player) {
        player.heal(4.0F);
        int col = SpiritElement.WATER.color();
        VfxBroadcast.waterRipple(sw, player.getX(), player.getY() + 0.15, player.getZ(), col, 3.6F, 16);
        for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(3.6, 2.0, 3.6),
                ent -> ent != player && ent.isAlive() && !(ent instanceof PlayerEntity))) {
            e.takeKnockback(0.75, player.getX() - e.getX(), player.getZ() - e.getZ());
            ElementalReactionManager.applyElementAndReact(sw, e, player, SpiritElement.WATER, 1.0F, 3.0F);
        }
        sw.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.ENTITY_PLAYER_SPLASH, SoundCategory.PLAYERS, 0.7F, 1.25F);
    }

    private static Vec3d raycastTargetPoint(ServerWorld sw, ServerPlayerEntity player, double maxDist) {
        Vec3d eye = player.getEyePos();
        Vec3d look = player.getRotationVec(1.0F).normalize();
        // 优先锁定准星沿线上的敌对实体
        for (double d = 1.5; d <= maxDist; d += 1.0) {
            Vec3d pt = eye.add(look.multiply(d));
            List<LivingEntity> found = sw.getEntitiesByClass(LivingEntity.class, Box.of(pt, 1.8, 1.8, 1.8),
                    e -> e != player && e.isAlive() && !(e instanceof PlayerEntity));
            if (!found.isEmpty()) {
                return found.get(0).getEntityPos().add(0, found.get(0).getHeight() * 0.5, 0);
            }
        }
        BlockHitResult hit = sw.raycast(new RaycastContext(
                eye, eye.add(look.multiply(maxDist)),
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getPos() : eye.add(look.multiply(maxDist));
    }

    private static Vec3d raycastGroundPoint(ServerWorld sw, ServerPlayerEntity player, double maxDist) {
        Vec3d pt = raycastTargetPoint(sw, player, maxDist);
        BlockPos.Mutable m = BlockPos.ofFloored(pt.x, pt.y, pt.z).mutableCopy();
        for (int i = 0; i < 6 && sw.getBlockState(m).isAir(); i++) {
            m.move(0, -1, 0);
        }
        return new Vec3d(pt.x, m.getY() + 1.02, pt.z);
    }

    private static void spawnDebris(ServerWorld sw, Vec3d center, double radius, int count) {
        BlockPos under = BlockPos.ofFloored(center.x, center.y - 0.35, center.z);
        BlockState ground = sw.getBlockState(under);
        if (ground.isAir()) {
            ground = Blocks.STONE.getDefaultState();
        }
        BlockStateParticleEffect debris = new BlockStateParticleEffect(ParticleTypes.BLOCK, ground);
        for (int i = 0; i < count; i++) {
            double ang = (Math.PI * 2.0 * i) / count + sw.random.nextDouble() * 0.25;
            double r = radius * (0.3 + sw.random.nextDouble() * 0.7);
            sw.spawnParticles(debris, center.x + Math.cos(ang) * r, center.y + 0.18, center.z + Math.sin(ang) * r,
                    1, 0.14, 0.22, 0.14, 0.14);
        }
    }
}
