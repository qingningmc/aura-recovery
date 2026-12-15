package com.qingning.aura_recovery.cultivation;

import com.qingning.aura_recovery.network.SpawnVfxPayload;
import com.qingning.aura_recovery.particle.ModParticles;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 五行灵印与相生相克战斗连携反应管理器：
 * <ul>
 *   <li>任意带五行灵韵的灵兵、剑气、符箓、音杀或罡风命中目标时挂上 6 秒【五行灵印】；</li>
 *   <li>异属性灵力交汇引爆五行反应：
 *     <ul>
 *       <li><b>木 + 火 →【燎原爆燃】</b>：引燃藤木灵气，触发 3.6 格范围火环爆散与群灼；</li>
 *       <li><b>水 + 金 →【寒锋破甲】</b>：寒霜凝刃冻彻筋骨，附加破甲易伤，使下一次兵刃/物理斩击伤害提升 +45%（碎冰重创）；</li>
 *       <li><b>火 + 金 →【熔金碎甲】</b>：烈火淬锋洞穿护甲，直接造成高额破甲真实灵伤并重度虚弱；</li>
 *       <li><b>水 + 木 →【生机蔓缚】</b>：水泽催发青藤缠足定身，并为施术者汲取恢复气血与灵气；</li>
 *       <li><b>土（或重锤震击）命中受控目标（定身/冰冻/浮空）→【崩岩碎击】</b>：重钧碎控，引发震波造成高额岩崩爆发！</li>
 *     </ul>
 *   </li>
 * </ul>
 */
public final class ElementalReactionManager {

    private record ElementalSeal(SpiritElement element, long expiresTick, int worldHash) {
    }

    private static final int SEAL_DURATION_TICKS = 120; // 6 秒印记窗口
    private static final Map<UUID, ElementalSeal> ACTIVE_SEALS = new ConcurrentHashMap<>();
    /** 寒锋破甲附加的「碎冰易伤」到期 tick（受下一次兵刃/物理攻击消耗并增伤 +45%）。 */
    private static final Map<UUID, Long> FROST_SHATTER_VULNERABLE = new ConcurrentHashMap<>();

    private ElementalReactionManager() {
    }

    public static void clear() {
        ACTIVE_SEALS.clear();
        FROST_SHATTER_VULNERABLE.clear();
    }

    public static void tick(MinecraftServer server) {
        long now = server.getTicks();
        if (now % 10 != 0) {
            return;
        }
        Iterator<Map.Entry<UUID, ElementalSeal>> it = ACTIVE_SEALS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, ElementalSeal> entry = it.next();
            if (now > entry.getValue().expiresTick()) {
                it.remove();
            }
        }
        FROST_SHATTER_VULNERABLE.entrySet().removeIf(e -> now > e.getValue());
    }

    /** 判断目标是否处于定身、冰冻或浮空受控态（可触发土系/重锤【崩岩碎击】）。 */
    public static boolean isTargetControlled(LivingEntity target) {
        StatusEffectInstance slow = target.getStatusEffect(StatusEffects.SLOWNESS);
        if (slow != null && slow.getAmplifier() >= 3) {
            return true; // 定身符 / 生机蔓缚 / 寒冰重迟缓
        }
        if (target.getFrozenTicks() >= 30) {
            return true;
        }
        return !target.isOnGround() && target.getVelocity().y > -0.6 && !target.isTouchingWater();
    }

    /** 若目标带有【寒锋破甲】碎冰易伤，消耗并返回 1.45F 伤害倍率；否则返回 1.0F。 */
    public static float consumeFrostShatterMultiplier(ServerWorld sw, LivingEntity target) {
        Long exp = FROST_SHATTER_VULNERABLE.remove(target.getUuid());
        if (exp != null && sw.getServer().getTicks() <= exp) {
            sw.spawnParticles(ParticleTypes.SNOWFLAKE,
                    target.getX(), target.getY() + 1.0, target.getZ(), 18, 0.35, 0.45, 0.35, 0.08);
            sw.spawnParticles(ParticleTypes.CRIT,
                    target.getX(), target.getY() + 1.0, target.getZ(), 10, 0.3, 0.3, 0.3, 0.12);
            sw.playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 0.9F, 1.35F);
            return 1.45F;
        }
        return 1.0F;
    }

    /**
     * 对目标施加基础五行效果，并检测/引爆【五行灵印连携反应】！
     *
     * @param potencyMultiplier 法宝或符箓品阶倍率（1.0 ~ 4.2）
     * @param baseHitDamage     本次命中的基准伤害（用于缩放连携爆发伤害）
     */
    public static void applyElementAndReact(ServerWorld sw, LivingEntity target, @Nullable LivingEntity attacker,
                                            @Nullable SpiritElement incoming, float potencyMultiplier, float baseHitDamage) {
        if (!target.isAlive()) {
            return;
        }
        float mult = Math.max(0.8F, potencyMultiplier);
        long now = sw.getServer().getTicks();

        // 1. 先施加单属性基础触感
        if (incoming != null) {
            applyBaseElementEffect(target, attacker, incoming, mult);
        }

        // 2. 土行灵力命中受控目标 -> 冰冻状态引爆【极寒碎冰】，其余受控引爆【崩岩碎击】！
        if (incoming == SpiritElement.DIRT && isTargetControlled(target)) {
            if (target.getFrozenTicks() >= 30) {
                triggerCryoShatter(sw, target, attacker, mult, baseHitDamage);
            } else {
                triggerEarthShatter(sw, target, attacker, mult, baseHitDamage);
            }
            ACTIVE_SEALS.remove(target.getUuid());
            return;
        }

        if (incoming == null) {
            return;
        }

        ElementalSeal existing = ACTIVE_SEALS.get(target.getUuid());
        if (existing == null || now > existing.expiresTick() || existing.element() == incoming) {
            // 挂上或刷新同属性灵印，头顶浮现淡淡灵辉提示
            ACTIVE_SEALS.put(target.getUuid(), new ElementalSeal(incoming, now + SEAL_DURATION_TICKS, sw.hashCode()));
            sw.spawnParticles(new SpiritAuraParticleEffect(incoming.color()),
                    target.getX(), target.getY() + target.getHeight() + 0.25, target.getZ(),
                    4, 0.18, 0.12, 0.18, 0.01);
            return;
        }

        // 3. 异种灵根交汇 —— 判定五行 + 风雷冰 9 组连携反应！
        SpiritElement first = existing.element();
        if (isWindSwirlPair(first, incoming)) {
            SpiritElement swirled = (first == SpiritElement.WIND) ? incoming : first;
            ACTIVE_SEALS.remove(target.getUuid());
            triggerWindSwirl(sw, target, attacker, swirled, mult, baseHitDamage);
        } else if (isPair(first, incoming, SpiritElement.LIGHTNING, SpiritElement.WATER)) {
            ACTIVE_SEALS.remove(target.getUuid());
            triggerElectroChargedChain(sw, target, attacker, mult, baseHitDamage);
        } else if (isPair(first, incoming, SpiritElement.LIGHTNING, SpiritElement.FIRE)) {
            ACTIVE_SEALS.remove(target.getUuid());
            triggerThunderFireOverload(sw, target, attacker, mult, baseHitDamage);
        } else if (isPair(first, incoming, SpiritElement.ICE, SpiritElement.GOLD)
                || isPair(first, incoming, SpiritElement.ICE, SpiritElement.DIRT)) {
            ACTIVE_SEALS.remove(target.getUuid());
            triggerCryoShatter(sw, target, attacker, mult, baseHitDamage);
        } else if (isPair(first, incoming, SpiritElement.WOOD, SpiritElement.FIRE)) {
            ACTIVE_SEALS.remove(target.getUuid());
            triggerWildfireBurst(sw, target, attacker, mult, baseHitDamage);
        } else if (isPair(first, incoming, SpiritElement.WATER, SpiritElement.GOLD)) {
            ACTIVE_SEALS.remove(target.getUuid());
            triggerFrostbladeShatterSetup(sw, target, attacker, mult, baseHitDamage);
        } else if (isPair(first, incoming, SpiritElement.FIRE, SpiritElement.GOLD)) {
            ACTIVE_SEALS.remove(target.getUuid());
            triggerMoltenArmorBreak(sw, target, attacker, mult, baseHitDamage);
        } else if (isPair(first, incoming, SpiritElement.WATER, SpiritElement.WOOD)) {
            ACTIVE_SEALS.remove(target.getUuid());
            triggerVitalVineBind(sw, target, attacker, mult);
        } else {
            // 其余组合更新为最新灵印
            ACTIVE_SEALS.put(target.getUuid(), new ElementalSeal(incoming, now + SEAL_DURATION_TICKS, sw.hashCode()));
        }
    }

    /** 重锤第三式或崩山击砸向受控目标时：冰冻目标引爆【极寒碎冰】，其余受控目标引爆【崩岩碎击】。 */
    public static boolean tryHeavySlamShatter(ServerWorld sw, LivingEntity target, @Nullable LivingEntity attacker,
                                              float potencyMultiplier, float baseHitDamage) {
        if (!target.isAlive() || !isTargetControlled(target)) {
            return false;
        }
        if (target.getFrozenTicks() >= 30) {
            triggerCryoShatter(sw, target, attacker, potencyMultiplier, baseHitDamage);
        } else {
            triggerEarthShatter(sw, target, attacker, potencyMultiplier, baseHitDamage);
        }
        ACTIVE_SEALS.remove(target.getUuid());
        return true;
    }

    private static boolean isWindSwirlPair(SpiritElement a, SpiritElement b) {
        if (a == SpiritElement.WIND) {
            return b == SpiritElement.FIRE || b == SpiritElement.WATER || b == SpiritElement.ICE || b == SpiritElement.WOOD;
        }
        if (b == SpiritElement.WIND) {
            return a == SpiritElement.FIRE || a == SpiritElement.WATER || a == SpiritElement.ICE || a == SpiritElement.WOOD;
        }
        return false;
    }

    private static boolean isPair(SpiritElement a, SpiritElement b, SpiritElement x, SpiritElement y) {
        return (a == x && b == y) || (a == y && b == x);
    }

    private static void applyBaseElementEffect(LivingEntity target, @Nullable LivingEntity attacker,
                                               SpiritElement el, float mult) {
        switch (el) {
            case FIRE -> target.setOnFireFor(Math.max(2, Math.round(3 * mult)));
            case WATER -> target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, Math.round(70 * mult), 1));
            case WOOD -> {
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, Math.round(65 * mult), 0));
                if (attacker != null) {
                    attacker.heal(0.6F);
                }
            }
            case GOLD -> target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, Math.round(75 * mult), 0));
            case DIRT -> {
                if (attacker != null) {
                    target.takeKnockback(0.55, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
                }
            }
            case WIND -> {
                if (attacker != null) {
                    target.takeKnockback(0.45, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
                }
                target.addVelocity(0.0, 0.22, 0.0);
            }
            case LIGHTNING -> {
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, Math.round(60 * mult), 0));
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, Math.round(80 * mult), 0));
            }
            case ICE -> {
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, Math.round(90 * mult), 2));
                target.setFrozenTicks(Math.min(200, target.getFrozenTicks() + Math.round(60 * mult)));
            }
        }
    }

    /** 木 + 火 ->【燎原爆燃】：3.6 格范围火环爆散与群灼。 */
    private static void triggerWildfireBurst(ServerWorld sw, LivingEntity center, @Nullable LivingEntity attacker,
                                             float mult, float baseDmg) {
        double radius = 3.6;
        float burstDmg = Math.max(4.5F, baseDmg * 0.65F) * (0.85F + mult * 0.25F);
        sw.spawnParticles(ModParticles.SHOCKWAVE_RING, center.getX(), center.getY() + 0.3, center.getZ(), 1, 0, 0, 0, 0);
        sw.spawnParticles(ModParticles.emberSpark(0xFF6B2B, 1.3F),
                center.getX(), center.getY() + 0.9, center.getZ(), 28, 0.9, 0.5, 0.9, 0.09);
        sw.spawnParticles(ParticleTypes.FLAME, center.getX(), center.getY() + 0.9, center.getZ(), 14, 0.7, 0.4, 0.7, 0.06);
        sw.playSound(null, center.getX(), center.getY(), center.getZ(),
                SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 0.95F, 1.05F);

        Box box = center.getBoundingBox().expand(radius, 2.2, radius);
        for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, box,
                ent -> ent != attacker && ent.isAlive() && !(ent instanceof PlayerEntity && attacker instanceof PlayerEntity))) {
            if (e.squaredDistanceTo(center) <= radius * radius) {
                e.damage(sw, sw.getDamageSources().onFire(), burstDmg);
                e.setOnFireFor(Math.max(4, Math.round(5 * mult)));
            }
        }
        notifyReaction(attacker, "combat.aura_recovery.reaction.wildfire", 0xFFFF7A3D);
    }

    /** 水 + 金 ->【寒锋破甲】：冰封迟缓 + 下一次兵刃攻击 +45% 碎冰重创。 */
    private static void triggerFrostbladeShatterSetup(ServerWorld sw, LivingEntity target, @Nullable LivingEntity attacker,
                                                      float mult, float baseDmg) {
        float chillDmg = Math.max(3.0F, baseDmg * 0.40F);
        target.damage(sw, sw.getDamageSources().freeze(), chillDmg);
        target.setFrozenTicks(Math.min(260, target.getMinFreezeDamageTicks() + Math.round(80 * mult)));
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, Math.round(85 * mult), 3));
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, Math.round(100 * mult), 1));
        FROST_SHATTER_VULNERABLE.put(target.getUuid(), sw.getServer().getTicks() + 120L);

        sw.spawnParticles(ModParticles.frostFlake(0x7CE8FF, 1.25F),
                target.getX(), target.getY() + 1.0, target.getZ(), 24, 0.45, 0.55, 0.45, 0.05);
        VfxBroadcast.spellConstruct(sw, SpawnVfxPayload.CONSTRUCT_ICE_SHARD,
                target.getEntityPos().add(0.0, 2.4, 0.0),
                target.getEntityPos().add(0.0, 0.8, 0.0),
                0x7CE8FF, 1.1F, 11);
        sw.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, SoundCategory.PLAYERS, 1.0F, 1.45F);
        notifyReaction(attacker, "combat.aura_recovery.reaction.frostblade", 0xFF84ECFF);
    }

    /** 火 + 金 ->【熔金碎甲】：无视常规护甲的高额破甲灵伤。 */
    private static void triggerMoltenArmorBreak(ServerWorld sw, LivingEntity target, @Nullable LivingEntity attacker,
                                                float mult, float baseDmg) {
        float pierceDmg = Math.max(5.5F, baseDmg * 0.80F) * (0.85F + mult * 0.25F);
        target.damage(sw, sw.getDamageSources().magic(), pierceDmg);
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, Math.round(120 * mult), 2));
        sw.spawnParticles(ParticleTypes.LAVA, target.getX(), target.getY() + 1.0, target.getZ(), 10, 0.3, 0.35, 0.3, 0.04);
        sw.spawnParticles(new SpiritAuraParticleEffect(0xFFD25A),
                target.getX(), target.getY() + 1.0, target.getZ(), 20, 0.4, 0.45, 0.4, 0.05);
        sw.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.BLOCK_ANVIL_PLACE, SoundCategory.PLAYERS, 0.75F, 1.55F);
        notifyReaction(attacker, "combat.aura_recovery.reaction.molten_break", 0xFFFFCA58);
    }

    /** 水 + 木 ->【生机蔓缚】：青藤缠足定身 + 反哺施术者气血与灵气。 */
    private static void triggerVitalVineBind(ServerWorld sw, LivingEntity target, @Nullable LivingEntity attacker, float mult) {
        int rootTicks = Math.round(75 * mult);
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, rootTicks, 5));
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, rootTicks, 0));
        sw.spawnParticles(ModParticles.petalLeaf(0x52E896, 1.2F),
                target.getX(), target.getY() + 0.7, target.getZ(), 20, 0.45, 0.45, 0.45, 0.03);
        sw.spawnParticles(ModParticles.inkWisp(0x52E896, 1.1F),
                target.getX(), target.getY() + 0.4, target.getZ(), 8, 0.35, 0.25, 0.35, 0.02);
        sw.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.BLOCK_AZALEA_LEAVES_PLACE, SoundCategory.PLAYERS, 1.0F, 0.85F);

        if (attacker != null) {
            attacker.heal(2.5F + mult * 0.8F);
            if (attacker instanceof ServerPlayerEntity sp
                    && CultivationData.stage(sp).ordinal() >= CultivationStage.QI_REFINING.ordinal()) {
                com.qingning.aura_recovery.artifact.ArtisanManager.restorePlayerQi(sp, 6.0);
            }
        }
        notifyReaction(attacker, "combat.aura_recovery.reaction.vine_bind", 0xFF66F0A4);
    }

    /** 土 / 重锤砸中受控目标 ->【崩岩碎击】：重钧碎控震波爆发！ */
    private static void triggerEarthShatter(ServerWorld sw, LivingEntity target, @Nullable LivingEntity attacker,
                                            float mult, float baseDmg) {
        float shatterDmg = Math.max(6.0F, baseDmg * 0.85F) * (0.9F + mult * 0.25F);
        target.damage(sw, attacker instanceof PlayerEntity p
                ? sw.getDamageSources().playerAttack(p)
                : sw.getDamageSources().magic(), shatterDmg);
        target.setFrozenTicks(0);

        sw.spawnParticles(ModParticles.SHOCKWAVE_RING, target.getX(), target.getY() + 0.15, target.getZ(), 1, 0, 0, 0, 0);
        VfxBroadcast.spellConstruct(sw, SpawnVfxPayload.CONSTRUCT_EARTH_SPIKE,
                target.getEntityPos().add(0.0, -0.6, 0.0),
                target.getEntityPos().add(0.0, 0.9, 0.0),
                0xE0A858, 1.15F, 14);
        sw.spawnParticles(ModParticles.inkWisp(0xD8A252, 1.2F),
                target.getX(), target.getY() + 0.6, target.getZ(), 14, 0.55, 0.35, 0.55, 0.05);
        sw.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.ENTITY_IRON_GOLEM_DAMAGE, SoundCategory.PLAYERS, 1.0F, 0.75F);
        notifyReaction(attacker, "combat.aura_recovery.reaction.earth_shatter", 0xFFE8B464);
    }

    /** 风 + 火/水/冰/木 ->【借风扩散】：风旋卷起原有元素印记，扩散传染周围 4.5 格敌人并微聚拢！ */
    private static void triggerWindSwirl(ServerWorld sw, LivingEntity center, @Nullable LivingEntity attacker,
                                         SpiritElement swirled, float mult, float baseDmg) {
        double radius = 4.5;
        long now = sw.getServer().getTicks();
        float swirlDmg = Math.max(3.5F, baseDmg * 0.50F) * (0.85F + mult * 0.20F);
        int fxColor = swirled.color();

        // 3D 螺旋风带 + 水墨云烟
        VfxBroadcast.ribbonHelix(sw, center.getX(), center.getY() + 0.15, center.getZ(),
                2.2F, 2.5F, fxColor, 18, 3);
        sw.spawnParticles(ModParticles.inkWisp(SpiritElement.WIND.color(), 1.35F),
                center.getX(), center.getY() + 0.9, center.getZ(), 18, 0.9, 0.5, 0.9, 0.06);
        sw.playSound(null, center.getX(), center.getY(), center.getZ(),
                SoundEvents.ENTITY_BREEZE_WIND_BURST.value(), SoundCategory.PLAYERS, 0.95F, 1.25F);

        Box box = center.getBoundingBox().expand(radius, 2.5, radius);
        for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, box,
                ent -> ent != attacker && ent.isAlive() && !(ent instanceof PlayerEntity && attacker instanceof PlayerEntity))) {
            if (e.squaredDistanceTo(center) > radius * radius) continue;
            e.damage(sw, sw.getDamageSources().magic(), swirlDmg);
            applyBaseElementEffect(e, attacker, swirled, mult * 0.75F);
            ACTIVE_SEALS.put(e.getUuid(), new ElementalSeal(swirled, now + SEAL_DURATION_TICKS, sw.hashCode()));
            if (e != center) {
                Vec3d pull = center.getEntityPos().subtract(e.getEntityPos());
                if (pull.lengthSquared() > 0.04) {
                    Vec3d n = pull.normalize().multiply(0.45);
                    e.addVelocity(n.x, 0.16, n.z);
                }
            }
        }
        notifyReaction(attacker, "combat.aura_recovery.reaction.wind_swirl", 0xFF66F0C2);
    }

    /** 雷 + 水 ->【感电雷狱】：5.0 格内至多 4 名敌人间生成真实连接的分叉闪电链！ */
    private static void triggerElectroChargedChain(ServerWorld sw, LivingEntity center, @Nullable LivingEntity attacker,
                                                   float mult, float baseDmg) {
        double radius = 5.0;
        float chainDmg = Math.max(4.5F, baseDmg * 0.58F) * (0.85F + mult * 0.22F);

        Box box = center.getBoundingBox().expand(radius, 2.8, radius);
        List<LivingEntity> candidates = sw.getEntitiesByClass(LivingEntity.class, box,
                ent -> ent != attacker && ent.isAlive() && !(ent instanceof PlayerEntity && attacker instanceof PlayerEntity)
                        && ent.squaredDistanceTo(center) <= radius * radius);
        candidates.sort(Comparator.comparingDouble(e -> e.squaredDistanceTo(center)));

        int limit = Math.min(4, candidates.size());
        Vec3d prevPos = center.getEntityPos().add(0.0, center.getHeight() * 0.55, 0.0);
        // 首发目标上方引动一束短雷
        VfxBroadcast.lightningArc(sw, prevPos.add(0.0, 2.2, 0.0), prevPos, 0xB870FF, 0.09F, 10, 2);

        for (int i = 0; i < limit; i++) {
            LivingEntity e = candidates.get(i);
            e.damage(sw, sw.getDamageSources().lightningBolt(), chainDmg);
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, Math.round(65 * mult), 2));
            e.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, Math.round(65 * mult), 0));
            Vec3d curPos = e.getEntityPos().add(0.0, e.getHeight() * 0.55, 0.0);
            if (i > 0) {
                VfxBroadcast.lightningArc(sw, prevPos, curPos, 0xB870FF, 0.08F, 10, 2);
            }
            sw.spawnParticles(ModParticles.swordGlint(0xC890FF, 0.9F), curPos.x, curPos.y, curPos.z, 2, 0.15, 0.15, 0.15, 0.02);
            prevPos = curPos;
        }
        sw.playSound(null, center.getX(), center.getY(), center.getZ(),
                SoundEvents.ENTITY_LIGHTNING_BOLT_IMPACT, SoundCategory.PLAYERS, 0.75F, 1.55F);
        notifyReaction(attacker, "combat.aura_recovery.reaction.electro_chain", 0xFFB870FF);
    }

    /** 雷 + 火 ->【雷火超载】：分叉雷弧引爆 ember_spark 火环冲击波，无视护甲爆炸灵伤与击飞！ */
    private static void triggerThunderFireOverload(ServerWorld sw, LivingEntity center, @Nullable LivingEntity attacker,
                                                   float mult, float baseDmg) {
        double radius = 4.2;
        float boomDmg = Math.max(6.5F, baseDmg * 0.90F) * (0.90F + mult * 0.25F);
        Vec3d pos = center.getEntityPos().add(0.0, center.getHeight() * 0.55, 0.0);

        VfxBroadcast.lightningArc(sw, pos.add(0.0, 4.5, 0.0), pos, 0xFF7040, 0.11F, 10, 3);
        sw.spawnParticles(ModParticles.SHOCKWAVE_RING, center.getX(), center.getY() + 0.35, center.getZ(), 2, 0.2, 0.1, 0.2, 0.0);
        sw.spawnParticles(ModParticles.emberSpark(0xFF5A2A, 1.45F), pos.x, pos.y, pos.z, 34, 0.85, 0.55, 0.85, 0.14);
        sw.playSound(null, center.getX(), center.getY(), center.getZ(),
                SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 0.85F, 1.2F);

        Box box = center.getBoundingBox().expand(radius, 2.5, radius);
        for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, box,
                ent -> ent != attacker && ent.isAlive() && !(ent instanceof PlayerEntity && attacker instanceof PlayerEntity))) {
            if (e.squaredDistanceTo(center) > radius * radius) continue;
            e.damage(sw, sw.getDamageSources().magic(), boomDmg);
            e.setOnFireFor(Math.max(3, Math.round(4 * mult)));
            Vec3d away = e.getEntityPos().subtract(center.getEntityPos());
            Vec3d push = away.lengthSquared() < 1e-4 ? new Vec3d(0.0, 0.45, 0.0) : away.normalize().multiply(0.85);
            e.addVelocity(push.x, 0.42, push.z);
        }
        notifyReaction(attacker, "combat.aura_recovery.reaction.overload", 0xFFFF6848);
    }

    /** 冰 + 金/土（或重锤命中冰冻目标）->【极寒碎冰】：+60% 碎冰处决爆发 + 大量六角霜花！ */
    private static void triggerCryoShatter(ServerWorld sw, LivingEntity target, @Nullable LivingEntity attacker,
                                           float mult, float baseDmg) {
        float shatterDmg = Math.max(7.0F, baseDmg * 1.60F) * (0.90F + mult * 0.22F);
        target.damage(sw, sw.getDamageSources().freeze(), shatterDmg);
        target.setFrozenTicks(0);

        Vec3d pos = target.getEntityPos().add(0.0, target.getHeight() * 0.55, 0.0);
        sw.spawnParticles(ModParticles.frostFlake(0x88EEFF, 1.45F), pos.x, pos.y, pos.z, 36, 0.65, 0.55, 0.65, 0.12);
        sw.spawnParticles(ModParticles.swordGlint(0xB8F8FF, 1.35F), pos.x, pos.y, pos.z, 3, 0.25, 0.25, 0.25, 0.02);
        VfxBroadcast.spellConstruct(sw, SpawnVfxPayload.CONSTRUCT_ICE_SHARD,
                pos.add(0.0, 2.2, 0.0), pos, 0x7CE8FF, 1.25F, 10);
        sw.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.PLAYERS, 1.15F, 1.35F);
        sw.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, SoundCategory.PLAYERS, 1.0F, 1.55F);
        notifyReaction(attacker, "combat.aura_recovery.reaction.cryo_shatter", 0xFF7CE8FF);
    }

    private static void notifyReaction(@Nullable Entity attacker, String key, int color) {
        if (attacker instanceof ServerPlayerEntity sp) {
            sp.sendMessage(Text.translatable(key).withColor(color), true);
        }
    }
}
