package com.qingning.aura_recovery.cultivation;

import com.qingning.aura_recovery.compendium.CompendiumData;
import com.qingning.aura_recovery.registry.AuraRecoveryAttributes;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import com.qingning.aura_recovery.particle.ModParticles;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import com.qingning.aura_recovery.screen.MeditationScreenHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 打坐运功、周天小游戏结算与战斗功法主动神通的服务端核心。
 */
public final class MeditationManager {

    private static final int CYCLES_PER_STONE = 5;
    private static final long MIN_PULSE_INTERVAL_TICKS = 18L;

    private static final Map<UUID, Long> LAST_PULSE_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> SKILL_COOLDOWN_UNTIL = new ConcurrentHashMap<>();

    private MeditationManager() {
    }

    public static void clear() {
        LAST_PULSE_TICK.clear();
        SKILL_COOLDOWN_UNTIL.clear();
    }

    public static void onPlayerDisconnect(UUID playerId) {
        LAST_PULSE_TICK.remove(playerId);
    }

    /** 打开打坐运功界面。 */
    public static void openMeditation(ServerPlayerEntity player) {
        if (player.isSpectator()) {
            return;
        }
        if (CultivationData.stage(player) == CultivationStage.MORTAL) {
            player.sendMessage(Text.translatable("cultivation.mortal.cannot_meditate"), true);
            return;
        }
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, inv, p) -> new MeditationScreenHandler(syncId, inv),
                Text.translatable("screen.aura_recovery.meditation")
        ));
        com.qingning.aura_recovery.artifact.PlayerArtifactPoseManager.broadcastPose(
                player.getEntityWorld(), player,
                com.qingning.aura_recovery.artifact.ArtifactPoseType.MEDITATING, 32);
    }

    /** 每服务端 tick 驱动所有正在打坐的玩家（专属功法粒子 + 每秒自动吐纳运功）。 */
    public static void tick(MinecraftServer server) {
        int ticks = server.getTicks();
        if (ticks % 200 == 0 && !SKILL_COOLDOWN_UNTIL.isEmpty()) {
            long nowTick = ticks;
            SKILL_COOLDOWN_UNTIL.entrySet().removeIf(e -> nowTick >= e.getValue());
        }
        boolean spawnParticles = (ticks % 6 == 0);
        boolean runCycle = (ticks % 20 == 0);
        if (!spawnParticles && !runCycle) {
            return;
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (!(player.currentScreenHandler instanceof MeditationScreenHandler handler)) {
                continue;
            }
            if (spawnParticles) {
                spawnMeditationParticles(player, handler, ticks);
            }
            if (runCycle) {
                performCycle(player, handler, 1.0, false);
            }
        }
    }

    /** 处理客户端周天运转小游戏命中：quality 1 = 气海命中(150%), 2 = 丹田完美周天(250%)。 */
    public static void handlePulse(ServerPlayerEntity player, int quality) {
        if (!player.isAlive() || player.isSpectator()
                || CultivationData.stage(player) == CultivationStage.MORTAL) {
            return;
        }
        if (quality < 1 || quality > 2) {
            return;
        }
        if (!(player.currentScreenHandler instanceof MeditationScreenHandler handler)
                || !handler.canUse(player)) {
            return;
        }
        long now = player.getEntityWorld().getServer().getTicks();
        Long last = LAST_PULSE_TICK.get(player.getUuid());
        if (last != null && now - last < MIN_PULSE_INTERVAL_TICKS) {
            return;
        }
        LAST_PULSE_TICK.put(player.getUuid(), now);

        boolean perfect = quality == 2;
        double mult = perfect ? 2.5 : 1.5;
        performCycle(player, handler, mult, true);
        if (perfect) {
            CultivationData.nourishMindState(player, 1, 60);
        }
        com.qingning.aura_recovery.compendium.CompendiumData.completeQuest(player, "seek_meditation");

        ServerWorld world = player.getEntityWorld();
        world.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS,
                perfect ? 0.8F : 0.45F, perfect ? 1.75F : 1.35F);

        int color = activeColor(player);
        // 刷新打坐姿态脉冲时间戳，驱动客户端盘膝双手结印微震
        com.qingning.aura_recovery.artifact.PlayerArtifactPoseManager.broadcastPose(
                world, player, com.qingning.aura_recovery.artifact.ArtifactPoseType.MEDITATING, 32);
        SpiritAuraParticleEffect fx = new SpiritAuraParticleEffect(color);
        int burst = perfect ? 14 : 7;
        if (perfect) {
            world.spawnParticles(ModParticles.SHOCKWAVE_RING, player.getX(), player.getY() + 0.78, player.getZ(), 1, 0, 0, 0, 0);
            VfxBroadcast.waterRipple(world, player.getX(), player.getY() + 0.72, player.getZ(), color, 1.35F, 14);
        }
        for (int i = 0; i < burst; i++) {
            double angle = (MathHelper.TAU / burst) * i;
            world.spawnParticles(fx,
                    player.getX() + Math.cos(angle) * 0.9,
                    player.getY() + 1.0,
                    player.getZ() + Math.sin(angle) * 0.9,
                    1, 0.04, 0.06, 0.04, 0.02);
        }
    }

    private static void performCycle(ServerPlayerEntity player, MeditationScreenHandler handler, double pulseMult, boolean fromMinigame) {
        CultivationStage stage = CultivationData.stage(player);
        int roots = CultivationData.ensureSpiritRoots(player);
        SpiritRootGrade grade = CultivationData.spiritRootGrade(player);
        WorldAuraManager.AuraReading aura = WorldAuraManager.sample(player.getEntityWorld(), player.getBlockPos());

        String activeId = CultivationData.activeTechnique(player);
        Optional<CultivationTechniques.Technique> techOpt = CultivationTechniques.findByString(activeId);

        double baseRealm;
        double basePhysique;
        double baseQi;
        double masteryMult = 1.0;

        if (techOpt.isPresent()) {
            CultivationTechniques.Technique tech = techOpt.get();
            TechniqueMastery mastery = CultivationData.techniqueMastery(player, activeId);
            masteryMult = mastery.powerMultiplier();
            baseRealm = tech.realmPerPractice() * 0.45;
            basePhysique = tech.physiquePerPractice() * 0.45;
            baseQi = tech.qiPerPractice() * 0.45;
        } else {
            // 尚未习得任何功法时，仍可粗浅打坐吐纳
            baseRealm = 0.35;
            basePhysique = 0.25;
            baseQi = stage == CultivationStage.MORTAL ? 0.0 : 0.8;
        }

        // 辅佐灵石槽加成：兼容通用灵石（规格×品阶×五行灵根共鸣）与旧版单一灵石，安全防空！
        double stoneMult = 1.0;
        int stoneSlot = handler.findActiveStoneSlot();
        if (stoneSlot >= 0) {
            ItemStack stoneStack = handler.stoneInventory().getStack(stoneSlot);
            if (stoneStack.getItem() instanceof SpiritStoneItem stone) {
                if (stone.element() != null) {
                    boolean matched = SpiritElement.hasRoot(roots, stone.element());
                    stoneMult = matched ? 2.5 : 2.0;
                } else {
                    SpiritStoneData sData = SpiritStoneItem.getData(stoneStack);
                    stoneMult = 1.5 + sData.totalAbsorptionMultiplier(roots, grade) * 1.0;
                }
                if (handler.incrementStoneCharge() >= CYCLES_PER_STONE) {
                    handler.resetStoneCharge();
                    stoneStack.decrement(1);
                    handler.stoneInventory().markDirty();
                    WorldAuraManager.addWorldDensity(player.getEntityWorld().getServer(), 0.005);
                }
            }
        }

        double auraFactor;
        if (aura.totalDensity() <= 0.02) {
            // 末法无灵之地：空手打坐几乎吸不到天地灵气；放入灵石则可借灵石维持正常修行
            auraFactor = (stoneSlot >= 0) ? 0.45 : 0.05;
        } else {
            auraFactor = Math.max(0.35, Math.min(3.5, aura.totalDensity()));
        }
        double cushionBonus = (player.getVehicle() instanceof com.qingning.aura_recovery.entity.custom.MeditationSeatEntity) ? 1.2 : 1.0;

        // 打坐周天主动炼化体内淤积药力，并将其转化为额外修为精进！
        double pillRefineBonus = 1.0;
        int curSat = CultivationData.pillSaturation(player);
        if (curSat > 0) {
            int digest = fromMinigame ? (pulseMult >= 2.0 ? 10 : 6) : 4;
            CultivationData.addPillSaturation(player, -digest);
            pillRefineBonus = 1.18;
        }

        double totalMult = masteryMult * grade.efficiencyMultiplier() * auraFactor * stoneMult * pulseMult * cushionBonus;
        // 《上清混元功》：多灵根杂灵根打坐效率补偿（额外灵根数越多，补偿越显著）
        double shangqingRes = CultivationData.mindTechniqueResonance(player, CultivationTechniques.SHANGQING_PRIMORDIAL);
        int rootCount = SpiritElement.count(roots);
        if (shangqingRes > 0.0 && rootCount >= 3) {
            totalMult *= (1.0 + 0.08 * (rootCount - 2) * shangqingRes);
        }

        // 1. 写入修为（严格受当前小境界瓶颈上限约束！）
        SubRealm subRealm = CultivationData.subRealm(player);
        double beforeRealm = CultivationStats.realmOf(player);
        double cap = CultivationProgression.subRealmCap(stage, subRealm);
        double afterRealm = CultivationProgression.clampRealmValue(stage, subRealm, beforeRealm + baseRealm * totalMult * pillRefineBonus);
        EntityAttributeInstance realmAttr = player.getAttributeInstance(AuraRecoveryAttributes.REALM);
        if (realmAttr != null && afterRealm > beforeRealm) {
            realmAttr.setBaseValue(afterRealm);
        } else if (stage != CultivationStage.MORTAL && beforeRealm >= cap - 0.5 && fromMinigame) {
            player.sendMessage(Text.translatable("cultivation.bottleneck.reached_hint").withColor(0xFFFFD878), true);
        }

        // 2. 写入体魄
        if (basePhysique > 0.0) {
            CultivationData.setPhysique(player, CultivationData.physique(player) + basePhysique * totalMult);
        }

        // 3. 写入灵气（炼气及以上）
        if (stage != CultivationStage.MORTAL && baseQi > 0.0) {
            double maxQi = CultivationProgression.maxQi(stage, subRealm, roots);
            if (shangqingRes > 0.0) {
                maxQi *= (1.0 + 0.20 * shangqingRes);
            }
            double nextQi = Math.min(maxQi, CultivationData.qi(player) + baseQi * totalMult);
            CultivationData.setQi(player, nextQi);
        }

        // 4. 提升当前主修功法熟练度（入门→小成→大成→圆满）
        if (techOpt.isPresent()) {
            int profGain = fromMinigame ? (pulseMult >= 2.0 ? 6 : 3) : 2;
            TechniqueMastery promoted = CultivationData.addTechniqueProficiency(player, activeId, profGain);
            if (promoted != null) {
                player.sendMessage(Text.translatable("cultivation.technique.mastery_up",
                        Text.translatable(techOpt.get().translationKey()),
                        Text.translatable(promoted.translationKey())), false);
                player.getEntityWorld().playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                        SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.7F, 1.4F);
            }
        }

        CultivationStats.apply(player);
    }

    /** 按主修功法类型生成独特的打坐 3D 流光绸带 + 座下八卦莲台阵环 + 东方意境粒子特效。 */
    private static void spawnMeditationParticles(ServerPlayerEntity player, MeditationScreenHandler handler, int ticks) {
        ServerWorld world = player.getEntityWorld();
        String activeId = CultivationData.activeTechnique(player);
        int color = activeColor(player);

        // 若灵石槽内有灵石，交替混入该灵石的五行色（支持通用灵石动态混色）
        int stoneSlot = handler.findActiveStoneSlot();
        int altColor = color;
        if (stoneSlot >= 0) {
            ItemStack stoneStack = handler.stoneInventory().getStack(stoneSlot);
            if (stoneStack.getItem() instanceof SpiritStoneItem stone) {
                altColor = stone.element() != null
                        ? stone.particleColor()
                        : (SpiritStoneItem.getData(stoneStack).blendColor() & 0xFFFFFF);
            }
        }

        // 每 12 tick 续期座下太极八卦莲台道纹环与周身两缕空灵游走气丝（客户端按 entityId 单例续期，绝不重叠闪烁）
        if (ticks % 12 == 0) {
            com.qingning.aura_recovery.artifact.PlayerArtifactPoseManager.broadcastPose(
                    world, player, com.qingning.aura_recovery.artifact.ArtifactPoseType.MEDITATING, 32);
            VfxBroadcast.groundBaguaRing(world, player.getX(), player.getY(), player.getZ(),
                    color, 1.55F, 26, player.getId());
            VfxBroadcast.ribbonHelixFollow(world, player,
                    1.05F, 1.95F, altColor, 26, 2);
        }

        // 辅以少量东方意境粒子（按主运心法切换专属粒子：剑芒/莲瓣/火星/水墨）
        if (ticks % 6 == 0) {
            double phase = ticks * 0.22;
            if (activeId.equals(CultivationTechniques.EVERGREEN_WOOD.id().toString())
                    || activeId.equals(CultivationTechniques.AZURE_SWORD_ART.id().toString())) {
                world.spawnParticles(ModParticles.petalLeaf(color, 1.05F),
                        player.getX() + Math.cos(phase) * 1.15,
                        player.getY() + 1.05 + Math.sin(phase) * 0.25,
                        player.getZ() + Math.sin(phase) * 1.15,
                        2, 0.12, 0.10, 0.12, 0.01);
            } else if (activeId.equals(CultivationTechniques.TAIBAI_GOLD_SWORD.id().toString())) {
                world.spawnParticles(ModParticles.swordGlint(color, 1.05F),
                        player.getX() + Math.cos(phase) * 1.05,
                        player.getY() + 0.9 + Math.sin(phase) * 0.35,
                        player.getZ() + Math.sin(phase) * 1.05,
                        1, 0.10, 0.08, 0.10, 0.01);
            } else if (activeId.equals(CultivationTechniques.LIHUO_NINE_SUNS.id().toString())) {
                world.spawnParticles(ModParticles.emberSpark(color, 1.05F),
                        player.getX() + Math.cos(phase) * 1.0,
                        player.getY() + 0.45 + world.random.nextDouble() * 0.8,
                        player.getZ() + Math.sin(phase) * 1.0,
                        2, 0.10, 0.12, 0.10, 0.02);
            } else {
                world.spawnParticles(ModParticles.inkWisp(altColor, 0.95F),
                        player.getX() + Math.cos(phase) * 0.95,
                        player.getY() + 0.35 + world.random.nextDouble() * 0.75,
                        player.getZ() + Math.sin(phase) * 0.95,
                        1, 0.08, 0.05, 0.08, 0.01);
            }
            if (ticks % 18 == 0) {
                world.spawnParticles(ModParticles.runeGlyph(color, 0.9F),
                        player.getX(), player.getY() + 1.45, player.getZ(),
                        1, 0.55, 0.25, 0.55, 0.01);
            }
        }
    }

    private static int activeColor(ServerPlayerEntity player) {
        String activeId = CultivationData.activeTechnique(player);
        return CultivationTechniques.findByString(activeId)
                .map(CultivationTechniques.Technique::particleColor)
                .orElse(0x38D8FF);
    }

    // -------------------------------------------------------------- 战斗功法主动神通（兼容旧包，转发至独立招式引擎）
    public static void castActiveSkill(ServerPlayerEntity player) {
        if (player.isSpectator()) {
            return;
        }
        List<CultivationTechniques.SkillDefinition> visible = CultivationTechniques.buildVisibleSkillBar(player);
        if (visible.isEmpty()) {
            player.sendMessage(Text.translatable("cultivation.skill.none"), true);
            return;
        }
        CultivationSkillManager.castSkill(player, visible.get(0).id());
    }

    /** 青莲剑诀 · 青莲剑气：入门 1 道、小成远距 1 道、大成 3 道扇形、圆满 5 道剑气齐发！ */
    private static void castAzureSwordArt(ServerWorld world, ServerPlayerEntity player, TechniqueMastery mastery) {
        int beams = switch (mastery) {
            case NOVICE, MINOR -> 1;
            case MAJOR -> 3;
            case PERFECTION -> 5;
        };
        double range = 14.0 + mastery.ordinal() * 3.5;
        float damage = 6.0F + mastery.ordinal() * 3.5F;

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

            // 升级为半透明立体飞剑虚影 + 青莲瓣 + 流光尾迹
            VfxBroadcast.spellConstruct(world, com.qingning.aura_recovery.network.SpawnVfxPayload.CONSTRUCT_PHANTOM_SWORD,
                    startPt, endPt, azureColor, 1.05F + mastery.ordinal() * 0.12F, 12);
            world.spawnParticles(ModParticles.swordGlint(azureColor, 1.15F),
                    startPt.x, startPt.y, startPt.z, 1, 0.06, 0.06, 0.06, 0.01);

            for (double d = 1.2; d <= range; d += 0.95) {
                Vec3d pt = eye.add(dir.multiply(d));
                world.spawnParticles(ModParticles.petalLeaf(azureColor, 1.05F),
                        pt.x, pt.y, pt.z, 1, 0.10, 0.08, 0.10, 0.02);
                if (((int) (d * 2)) % 4 == 0) {
                    world.spawnParticles(ModParticles.SWORD_SLASH, pt.x, pt.y, pt.z, 1, 0.04, 0.04, 0.04, 0.02);
                }
                Box probe = Box.of(pt, 1.3, 1.3, 1.3);
                List<LivingEntity> targets = world.getEntitiesByClass(LivingEntity.class, probe,
                        e -> e != player && e.isAlive());
                for (LivingEntity target : targets) {
                    if (hitEntities.add(target.getUuid())) {
                        target.damage(world, world.getDamageSources().playerAttack(player), damage);
                        target.addVelocity(dir.x * 0.4, 0.15, dir.z * 0.4);
                        world.spawnParticles(ModParticles.swordGlint(azureColor, 1.25F),
                                target.getX(), target.getY() + 1.0, target.getZ(), 1, 0.12, 0.12, 0.12, 0.01);
                    }
                }
            }
        }

        world.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.0F, 1.45F);
        player.sendMessage(Text.translatable("cultivation.skill.azure_sword",
                Text.translatable(mastery.translationKey())), true);
    }

    /** 九转玄功 · 玄功震地：震飞周围敌怪造成重创，并赋予自身护体抗性与吸收真气！ */
    private static void castNineTurnsBody(ServerWorld world, ServerPlayerEntity player, TechniqueMastery mastery) {
        double radius = 5.0 + mastery.ordinal() * 1.3;
        float damage = 7.0F + mastery.ordinal() * 3.5F;

        Box area = player.getBoundingBox().expand(radius, 3.5, radius);
        List<HostileEntity> mobs = world.getEntitiesByClass(HostileEntity.class, area, HostileEntity::isAlive);
        for (HostileEntity mob : mobs) {
            mob.damage(world, world.getDamageSources().playerAttack(player), damage);
            Vec3d away = mob.getEntityPos().subtract(player.getEntityPos());
            Vec3d push = away.lengthSquared() < 1e-4 ? new Vec3d(0, 0.4, 0) : away.normalize().multiply(0.9 + mastery.ordinal() * 0.25);
            mob.addVelocity(push.x, 0.42, push.z);
        }

        int resAmp = mastery.ordinal() >= TechniqueMastery.MAJOR.ordinal() ? 1 : 0;
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 80 + mastery.ordinal() * 20, resAmp, true, false));
        player.setAbsorptionAmount(Math.max(player.getAbsorptionAmount(), 4.0F + mastery.ordinal() * 2.0F));

        SpiritAuraParticleEffect fx = new SpiritAuraParticleEffect(CultivationTechniques.NINE_TURNS_BODY.particleColor());
        world.spawnParticles(ModParticles.SHOCKWAVE_RING, player.getX(), player.getY() + 0.5, player.getZ(), 3, 0.35, 0.15, 0.35, 0.02);
        int ringCount = 24 + mastery.ordinal() * 8;
        for (int i = 0; i < ringCount; i++) {
            double angle = (MathHelper.TAU / ringCount) * i;
            double r = radius * 0.65;
            world.spawnParticles(fx,
                    player.getX() + Math.cos(angle) * r,
                    player.getY() + 0.35,
                    player.getZ() + Math.sin(angle) * r,
                    1, 0.08, 0.12, 0.08, 0.03);
        }

        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.7F, 0.85F);
        player.sendMessage(Text.translatable("cultivation.skill.nine_turns",
                Text.translatable(mastery.translationKey())), true);
    }
}
