package com.qingning.aura_recovery.cultivation;

import com.qingning.aura_recovery.registry.AuraRecoveryAttributes;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * 破境与天道雷劫管理：
 * <ul>
 *   <li><b>炼体 → 炼气</b>、<b>炼气 → 筑基</b>：仅校验修为/层数与灵气消耗，达标即可直接破境；</li>
 *   <li><b>筑基 → 金丹及更高境界</b>：需于露天之地引动天道雷劫（金丹 3 道、元婴 6 道、分神及以上 9 道），
 *       扛过全部天雷即破境回满状态，中途陨落则渡劫失败。</li>
 * </ul>
 */
public final class TribulationManager {

    private static final int INITIAL_DELAY_TICKS = 40;
    private static final int STRIKE_INTERVAL_TICKS = 50;

    private static final SpiritAuraParticleEffect VIOLET_LIGHTNING = new SpiritAuraParticleEffect(0xB666FF);
    private static final SpiritAuraParticleEffect GOLD_LIGHTNING = new SpiritAuraParticleEffect(0xFFE066);
    private static final SpiritAuraParticleEffect DEMONIC_LIGHTNING = new SpiritAuraParticleEffect(0xFF2A55);

    private static final class ActiveTribulation {
        final CultivationStage targetStage;
        final RegistryKey<World> dimension;
        final int totalWaves;
        final boolean demonic;
        final boolean righteous;
        int currentWave = 0;
        int ticksUntilNextStrike = INITIAL_DELAY_TICKS;

        ActiveTribulation(CultivationStage targetStage, RegistryKey<World> dimension, int totalWaves, boolean demonic, boolean righteous) {
            this.targetStage = targetStage;
            this.dimension = dimension;
            this.totalWaves = totalWaves;
            this.demonic = demonic;
            this.righteous = righteous;
        }
    }

    private static final Map<UUID, ActiveTribulation> ACTIVE = new HashMap<>();

    private TribulationManager() {
    }

    public static void clear() {
        ACTIVE.clear();
    }

    public static boolean isUndergoing(UUID playerId) {
        return ACTIVE.containsKey(playerId);
    }

    /** 该目标境界是否需要渡天劫（金丹及以上需要，炼气/筑基不需要）。 */
    public static boolean requiresTribulation(CultivationStage targetStage) {
        return targetStage.ordinal() >= CultivationStage.GOLDEN_CORE.ordinal();
    }

    /** 该目标境界的天劫雷数（金丹 3 道、元婴 6 道、分神及以上 9 道）。 */
    public static int waveCountFor(CultivationStage targetStage) {
        if (!requiresTribulation(targetStage)) {
            return 0;
        }
        if (targetStage == CultivationStage.GOLDEN_CORE) {
            return 3;
        }
        if (targetStage == CultivationStage.NASCENT_SOUL) {
            return 6;
        }
        return 9;
    }

    /**
     * 统一破境入口（修炼卷轴按钮与 {@code /cultivation breakthrough} 共用）。
     *
     * @return 成功直接破境或成功引动天劫时返回 true
     */
    public static boolean attemptBreakthrough(ServerPlayerEntity player) {
        if (ACTIVE.containsKey(player.getUuid())) {
            player.sendMessage(Text.translatable("cultivation.tribulation.already"), true);
            return false;
        }

        CultivationStage stage = CultivationData.stage(player);
        SubRealm subRealm = CultivationData.subRealm(player);
        double realm = CultivationStats.realmOf(player);

        if (stage == CultivationStage.MORTAL) {
            player.sendMessage(Text.translatable("cultivation.mortal.need_awakening"), false);
            return false;
        }

        // 1. 小境界瓶颈突破：前期 → 中期 → 后期 → 圆满（须修为抵顶 + 游历感悟 + 少量灵气；心性不再作为硬门槛）
        if (!subRealm.isPeak()) {
            double cap = CultivationProgression.subRealmCap(stage, subRealm);
            if (realm < cap - 0.5) {
                player.sendMessage(Text.translatable("cultivation.breakthrough.not_ready", fmt(cap)), false);
                return false;
            }
            int reqInsight = CultivationProgression.requiredInsightForNext(stage, subRealm);
            int curInsight = CultivationData.insight(player);
            int insightCheck = checkInsightOrDemonicSacrifice(player, curInsight, reqInsight);
            if (insightCheck < 0) {
                return false;
            }
            double minorQi = CultivationProgression.minorBreakthroughQiCost(stage, subRealm);
            double curQi = CultivationData.qi(player);
            if (minorQi > 0.0 && curQi < minorQi - 1e-6) {
                player.sendMessage(Text.translatable("cultivation.breakthrough.not_enough_qi",
                        fmt(minorQi), fmt(curQi)), false);
                return false;
            }
            if (insightCheck == 1) {
                applyDemonicBreakthroughSacrifice(player);
            }
            if (minorQi > 0.0) {
                CultivationData.setQi(player, Math.max(0.0, curQi - minorQi));
            }
            SubRealm nextSub = subRealm.next();
            CultivationData.setSubRealm(player, nextSub);
            CultivationStats.apply(player);
            CultivationEvents.announceMinorBreakthrough(player, stage, nextSub);
            return true;
        }

        // 2. 大境界瓶颈突破（当前已臻「圆满」→ 冲击下一大境前期）
        if (stage.isLast()) {
            player.sendMessage(Text.translatable("cultivation.breakthrough.max"), false);
            return false;
        }
        CultivationStage next = stage.next();
        if (realm < next.entryValue() - 0.5) {
            player.sendMessage(Text.translatable("cultivation.breakthrough.not_ready", fmt(next.entryValue())), false);
            return false;
        }
        int reqInsight = CultivationProgression.requiredInsightForNext(stage, subRealm);
        int curInsight = CultivationData.insight(player);
        int insightCheck = checkInsightOrDemonicSacrifice(player, curInsight, reqInsight);
        if (insightCheck < 0) {
            return false;
        }

        int roots = CultivationData.ensureSpiritRoots(player);
        double qiCost = SpiritElement.breakthroughQiCost(stage, roots);

        // 末法时代温和引导：首条上古灵脉未解封前，在非灵脉/福地处尝试筑基会遭遇“末法天道压制”，
        // 所需灵气提高至 1.8 倍，并引导修士寻觅青崖剑冢的封脉古洞破封。
        boolean depletedSuppression = false;
        if (stage == CultivationStage.QI_REFINING
                && next == CultivationStage.FOUNDATION_ESTABLISHMENT
                && WorldAuraManager.currentEpoch(player.getEntityWorld().getServer()) == WorldAuraEpoch.DEPLETED) {
            WorldAuraManager.AuraReading reading = WorldAuraManager.sample(player.getEntityWorld(), player.getBlockPos());
            if (reading.totalDensity() < WorldAuraManager.RICH_THRESHOLD) {
                depletedSuppression = true;
                qiCost *= 1.8;
            }
        }

        double currentQi = CultivationData.qi(player);
        if (qiCost > 0.0 && currentQi < qiCost - 1e-6) {
            if (depletedSuppression) {
                player.sendMessage(Text.translatable("cultivation.breakthrough.depleted_suppression",
                        fmt(qiCost), fmt(currentQi)).withColor(0xFFFFC978), false);
            } else {
                player.sendMessage(Text.translatable("cultivation.breakthrough.not_enough_qi",
                        fmt(qiCost), fmt(currentQi)), false);
            }
            return false;
        }

        // 金丹及以上：必须露天引动天道雷劫
        if (requiresTribulation(next)) {
            ServerWorld world = player.getEntityWorld();
            if (!world.isSkyVisible(player.getBlockPos())) {
                player.sendMessage(Text.translatable("cultivation.tribulation.need_sky"), false);
                return false;
            }
            if (insightCheck == 1) {
                applyDemonicBreakthroughSacrifice(player);
            }
            if (qiCost > 0.0) {
                CultivationData.setQi(player, Math.max(0.0, currentQi - qiCost));
            }
            startTribulation(player, next);
            return true;
        }

        // 炼体 → 炼气、炼气 → 筑基：无天劫，直接破境
        if (insightCheck == 1) {
            applyDemonicBreakthroughSacrifice(player);
        }
        if (qiCost > 0.0) {
            CultivationData.setQi(player, Math.max(0.0, currentQi - qiCost));
        }
        completeBreakthrough(player, next, false, false);
        return true;
    }

    /**
     * 校验游历感悟是否满足；魔煞侵心（心性 <= -40）且感悟仅差 20% 以内时，允许以半数最大气血强行破境。
     *
     * @return {@code 0}=正常满足，{@code 1}=魔道燃血强破，{@code -1}=不满足
     */
    private static int checkInsightOrDemonicSacrifice(ServerPlayerEntity player, int curInsight, int reqInsight) {
        if (curInsight >= reqInsight) {
            return 0;
        }
        int mind = CultivationData.mindState(player);
        int demonicMin = (int) Math.ceil(reqInsight * 0.8);
        if (CultivationData.isDemonicMind(mind) && curInsight >= demonicMin) {
            float hpCost = player.getMaxHealth() * 0.5F;
            if (player.getHealth() <= hpCost + 1.0F) {
                player.sendMessage(Text.translatable("cultivation.breakthrough.demonic_need_hp").withColor(0xFFFF4A66), false);
                return -1;
            }
            return 1;
        }
        player.sendMessage(Text.translatable("cultivation.breakthrough.need_insight", reqInsight, curInsight)
                .withColor(0xFFFFC978), false);
        return -1;
    }

    private static void applyDemonicBreakthroughSacrifice(ServerPlayerEntity player) {
        float hpCost = player.getMaxHealth() * 0.5F;
        player.setHealth(Math.max(1.0F, player.getHealth() - hpCost));
        ServerWorld world = player.getEntityWorld();
        world.spawnParticles(DEMONIC_LIGHTNING, player.getX(), player.getY() + 1.0, player.getZ(),
                24, 0.55, 0.7, 0.55, 0.06);
        player.sendMessage(Text.translatable("cultivation.breakthrough.demonic_sacrifice").withColor(0xFFFF3A5C), false);
    }

    private static void startTribulation(ServerPlayerEntity player, CultivationStage target) {
        ServerWorld world = player.getEntityWorld();
        int waves = waveCountFor(target);
        int mind = CultivationData.mindState(player);
        boolean demonic = CultivationData.isDemonicMind(mind);
        boolean righteous = CultivationData.isRighteousMind(mind);
        ACTIVE.put(player.getUuid(), new ActiveTribulation(target, world.getRegistryKey(), waves, demonic, righteous));

        int totalTicks = INITIAL_DELAY_TICKS + waves * STRIKE_INTERVAL_TICKS + 100;
        world.setWeather(0, totalTicks, true, true);

        Text stageName = Text.translatable(target.translationKey());
        if (demonic) {
            com.qingning.aura_recovery.network.XianxiaBannerPayload.send(
                    player,
                    Text.translatable("cultivation.tribulation.demonic_title"),
                    Text.translatable("cultivation.tribulation.demonic_subtitle", stageName, waves),
                    0xFFFF2A55,
                    90
            );
            player.sendMessage(Text.translatable("cultivation.tribulation.demonic_warn").withColor(0xFFFF3A5C), false);
        } else {
            com.qingning.aura_recovery.network.XianxiaBannerPayload.send(
                    player,
                    Text.translatable("cultivation.tribulation.title"),
                    Text.translatable("cultivation.tribulation.subtitle", stageName, waves),
                    0xFFC47BFF,
                    80
            );
        }
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.WEATHER, 2.0F, demonic ? 0.55F : 0.75F);
    }

    public static boolean isInTribulation(ServerPlayerEntity player) {
        return player != null && ACTIVE.containsKey(player.getUuid());
    }

    /** 每服务端 tick 驱动所有正在渡劫的玩家。 */
    public static void tick(MinecraftServer server) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, ActiveTribulation>> it = ACTIVE.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, ActiveTribulation> entry = it.next();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            ActiveTribulation trib = entry.getValue();

            if (player == null || !player.isAlive() || !player.getEntityWorld().getRegistryKey().equals(trib.dimension)) {
                if (player != null) {
                    player.sendMessage(Text.translatable("cultivation.tribulation.failed"), false);
                }
                it.remove();
                continue;
            }

            ServerWorld world = player.getEntityWorld();

            // 每 4 tick 在头顶汇聚紫金/魔煞雷劫粒子，营造劫云压顶氛围
            if (trib.ticksUntilNextStrike % 4 == 0) {
                spawnBuildupParticles(world, player, trib.ticksUntilNextStrike, trib.demonic);
            }

            trib.ticksUntilNextStrike--;
            if (trib.ticksUntilNextStrike > 0) {
                continue;
            }

            trib.currentWave++;
            strikePlayer(world, player, trib);

            if (!player.isAlive()) {
                player.sendMessage(Text.translatable("cultivation.tribulation.failed"), false);
                it.remove();
                continue;
            }

            if (trib.currentWave >= trib.totalWaves) {
                it.remove();
                completeBreakthrough(player, trib.targetStage, true, trib.righteous);
            } else {
                trib.ticksUntilNextStrike = STRIKE_INTERVAL_TICKS;
            }
        }
    }

    private static void strikePlayer(ServerWorld world, ServerPlayerEntity player, ActiveTribulation trib) {
        // 仅视觉雷电（cosmetic = true），避免引燃建筑或炸毁玩家掉落物
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world, SpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.refreshPositionAfterTeleport(player.getX(), player.getY(), player.getZ());
            bolt.setCosmetic(true);
            world.spawnEntity(bolt);
        }

        // 真仙侠分叉天劫电弧（九幽灭魔雷：赤紫 0xFF2A55；常规天劫：紫金 0xFFE066 + 0xB870FF）
        Vec3d strikeFoot = player.getEntityPos().add(0.0, 0.3, 0.0);
        Vec3d skyOrigin = strikeFoot.add((world.random.nextDouble() - 0.5) * 4.0, 26.0, (world.random.nextDouble() - 0.5) * 4.0);
        int mainBoltColor = trib.demonic ? 0xFF2A55 : 0xFFE066;
        int sideBoltColor = trib.demonic ? 0xB82068 : 0xB870FF;
        VfxBroadcast.lightningArc(world, skyOrigin, strikeFoot, mainBoltColor, 0.22F, 14, 3);
        VfxBroadcast.lightningArc(world, skyOrigin.add(1.8, -2.0, -1.5), strikeFoot.add(0.0, 1.0, 0.0), sideBoltColor, 0.12F, 12, 2);
        VfxBroadcast.groundBaguaRing(world, player.getX(), player.getY(), player.getZ(), mainBoltColor, 2.8F, 24, -1);

        // 按最大生命值百分比造成无视护甲的天道雷劫真伤（仍受护体吸收/回血/不死图腾影响，逼出真正的渡劫准备）
        // 金丹 3 道：25% / 35% / 45%（合计 105%）；元婴 6 道：20% 起每道 +4%；分神及以上 9 道：18% 起每道 +3.5%
        float pct;
        if (trib.targetStage == CultivationStage.GOLDEN_CORE) {
            pct = 0.25F + (trib.currentWave - 1) * 0.10F;
        } else if (trib.targetStage == CultivationStage.NASCENT_SOUL) {
            pct = 0.20F + (trib.currentWave - 1) * 0.04F;
        } else {
            pct = 0.18F + (trib.currentWave - 1) * 0.035F;
        }
        float damage = Math.max(6.0F, player.getMaxHealth() * pct);
        if (trib.demonic) {
            damage *= 1.35F;
        } else if (trib.righteous) {
            damage *= 0.88F;
        }
        player.damage(world, world.getDamageSources().magic(), damage);

        // 紫金/九幽灭魔雷劫爆发粒子（古篆道纹 + 寒芒爆闪 + 火星）
        Vec3d center = player.getEntityPos().add(0.0, 1.0, 0.0);
        int sparkColor = trib.demonic ? 0xFF2A55 : 0xFFE066;
        world.spawnParticles(com.qingning.aura_recovery.particle.ModParticles.swordGlint(sparkColor, 1.6F),
                center.x, center.y + 0.2, center.z, 3, 0.3, 0.3, 0.3, 0.02);
        world.spawnParticles(com.qingning.aura_recovery.particle.ModParticles.emberSpark(sparkColor, 1.3F),
                center.x, center.y, center.z, 22, 0.75, 0.6, 0.75, 0.12);
        world.spawnParticles(com.qingning.aura_recovery.particle.ModParticles.runeGlyph(sideBoltColor, 1.25F),
                center.x, center.y + 0.5, center.z, 8, 0.9, 0.6, 0.9, 0.03);

        player.sendMessage(Text.translatable(
                trib.demonic ? "cultivation.tribulation.demonic_strike" : "cultivation.tribulation.strike",
                trib.currentWave, trib.totalWaves), true);
    }

    private static void spawnBuildupParticles(ServerWorld world, ServerPlayerEntity player, int remaining, boolean demonic) {
        int arcColor = demonic ? 0xFF2A55 : 0xB870FF;
        double angle = (remaining * 0.45) % MathHelper.TAU;
        double radius = 1.4 + (remaining / (double) STRIKE_INTERVAL_TICKS) * 1.6;
        Vec3d cloudPt = new Vec3d(
                player.getX() + Math.cos(angle) * radius,
                player.getY() + 3.2 + world.random.nextDouble() * 1.8,
                player.getZ() + Math.sin(angle) * radius);
        world.spawnParticles(com.qingning.aura_recovery.particle.ModParticles.inkWisp(arcColor, 1.2F),
                cloudPt.x, cloudPt.y, cloudPt.z, 2, 0.25, 0.15, 0.25, 0.02);
        // 劫云蓄力游走分叉小电弧
        if (remaining % 8 == 0) {
            Vec3d cloudPt2 = new Vec3d(
                    player.getX() + Math.cos(angle + 1.8) * (radius * 0.85),
                    player.getY() + 3.6 + world.random.nextDouble() * 1.4,
                    player.getZ() + Math.sin(angle + 1.8) * (radius * 0.85));
            VfxBroadcast.lightningArc(world, cloudPt, cloudPt2, demonic ? 0xFF2A55 : 0xFFE066, 0.06F, 6, 1);
        }
        if (remaining <= 16) {
            world.spawnParticles(com.qingning.aura_recovery.particle.ModParticles.runeGlyph(demonic ? 0xFF2A55 : 0xFFE066, 1.1F),
                    player.getX(), player.getY() + 2.6, player.getZ(), 2, 0.5, 0.3, 0.5, 0.02);
        }
    }

    private static void completeBreakthrough(ServerPlayerEntity player, CultivationStage next, boolean survivedTribulation, boolean righteous) {
        double realm = CultivationStats.realmOf(player);
        CultivationData.setStage(player, next);
        CultivationData.setSubRealm(player, SubRealm.EARLY);
        EntityAttributeInstance realmAttr = player.getAttributeInstance(AuraRecoveryAttributes.REALM);
        if (realmAttr != null) {
            double clamped = CultivationProgression.clampRealmValue(next, SubRealm.EARLY, Math.max(realm, next.entryValue()));
            realmAttr.setBaseValue(clamped);
        }
        CultivationStats.apply(player);

        // 金丹期破境成功：依据灵根与根基评定金丹成色（提供永久被动回气加成）
        if (next == CultivationStage.GOLDEN_CORE) {
            GoldenCoreGrade coreGrade = GoldenCoreGrade.evaluate(player);
            CultivationData.setGoldenCoreGrade(player, coreGrade);
            player.sendMessage(Text.translatable("cultivation.golden_core.evaluated",
                    Text.translatable(coreGrade.translationKey()).withColor(coreGrade.color()),
                    String.format("%.0f%%", (coreGrade.qiRegenMultiplier() - 1.0) * 100.0))
                    .withColor(0xFFFFE082), false);
        }

        if (survivedTribulation) {
            // 渡劫成功：天道赐福，回满气血并绽放金光粒子
            player.setHealth(player.getMaxHealth());
            ServerWorld world = player.getEntityWorld();
            for (int i = 0; i < 32; i++) {
                double angle = (MathHelper.TAU / 32.0) * i;
                world.spawnParticles(GOLD_LIGHTNING,
                        player.getX() + Math.cos(angle) * 1.3,
                        player.getY() + 0.5 + (i % 4) * 0.45,
                        player.getZ() + Math.sin(angle) * 1.3,
                        1, 0.05, 0.12, 0.05, 0.03);
            }
            if (righteous) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 160, 1, false, true, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 240, 0, false, true, true));
                player.sendMessage(Text.translatable("cultivation.tribulation.righteous_blessing").withColor(0xFF7BE8D0), false);
            }
        }

        CultivationEvents.announceBreakthrough(player, next);

        // 修士破境静默回馈天地，稳步推动世界灵气复苏
        double auraBoost = switch (next) {
            case QI_REFINING -> 0.05;
            case FOUNDATION_ESTABLISHMENT -> 0.15;
            case GOLDEN_CORE -> 0.30;
            default -> 0.50;
        };
        WorldAuraManager.addWorldDensity(player.getEntityWorld().getServer(), auraBoost);
    }

    private static String fmt(double value) {
        return String.format("%.1f", value);
    }
}
