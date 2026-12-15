package com.qingning.aura_recovery.cultivation;

import com.qingning.aura_recovery.registry.AuraRecoveryAttributes;
import com.qingning.aura_recovery.dialogue.DialogueData;
import com.qingning.aura_recovery.dialogue.RemnantSoulDialogue;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.network.AuraDensitySyncPayload;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.ElderGuardianEntity;
import net.minecraft.entity.mob.EvokerEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.passive.WanderingTraderEntity;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

/**
 * 修仙体系的每刻逻辑：
 * <ul>
 *   <li>炼气及以上自动吸纳灵气（炼体阶段不能吸纳）；</li>
 *   <li>按修为刷新体质属性；</li>
 *   <li>破境时播放标题祝贺。</li>
 * </ul>
 */
public final class CultivationEvents {

    private static final java.util.Map<java.util.UUID, Long> LAST_ORNAMENT_POP_MS = new java.util.concurrent.ConcurrentHashMap<>();
    /** 原版狐狸轻刷/喂桃得软绒冷却（实体 UUID → 冷却结束的服务器世界刻）。 */
    private static final java.util.Map<java.util.UUID, Long> FOX_BRUSH_COOLDOWNS = new java.util.concurrent.ConcurrentHashMap<>();
    /** 记录玩家是否已获得「村庄英雄」状态（防重复加心性）。 */
    private static final java.util.Set<java.util.UUID> HERO_OF_VILLAGE_TRACKED = java.util.concurrent.ConcurrentHashMap.newKeySet();
    /** 记录上次因古玉暗吸神魂过低触发反胃/虚弱的服务器时间（tick），控制间歇性节奏。 */
    private static final java.util.Map<java.util.UUID, Long> LAST_SOUL_NAUSEA_TICK = new java.util.concurrent.ConcurrentHashMap<>();
    private static final net.minecraft.entity.EquipmentSlot[] ARMOR_SLOTS = {
            net.minecraft.entity.EquipmentSlot.FEET,
            net.minecraft.entity.EquipmentSlot.LEGS,
            net.minecraft.entity.EquipmentSlot.CHEST,
            net.minecraft.entity.EquipmentSlot.HEAD
    };

    private CultivationEvents() {
    }

    public static void register() {
        AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (hand == Hand.MAIN_HAND && !player.isSpectator()) {
                net.minecraft.block.BlockState st = world.getBlockState(pos);
                if (st.isOf(com.qingning.aura_recovery.block.ModBlocks.TABLETOP_ORNAMENTS)) {
                    if (!world.isClient()) {
                        long now = net.minecraft.util.Util.getMeasuringTimeMs();
                        long prev = LAST_ORNAMENT_POP_MS.getOrDefault(player.getUuid(), 0L);
                        if (now - prev >= 180L) {
                            LAST_ORNAMENT_POP_MS.put(player.getUuid(), now);
                            net.minecraft.util.hit.HitResult ray = player.raycast(5.5, 0.0F, false);
                            net.minecraft.util.math.Vec3d hitVec = (ray instanceof net.minecraft.util.hit.BlockHitResult bhr
                                    && bhr.getBlockPos().equals(pos))
                                    ? bhr.getPos()
                                    : net.minecraft.util.math.Vec3d.ofCenter(pos);
                            com.qingning.aura_recovery.block.custom.TabletopOrnamentBlock.tryPopSingleQuadrant(
                                    world, pos, st, player, hitVec);
                        }
                    }
                    return ActionResult.SUCCESS;
                }
            }
            return ActionResult.PASS;
        });
        ServerTickEvents.END_SERVER_TICK.register(CultivationEvents::onServerTick);
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                com.qingning.aura_recovery.compendium.CompendiumUnlockTracker.ensureStarterBooks(handler.getPlayer()));
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            java.util.UUID id = handler.getPlayer().getUuid();
            LAST_ORNAMENT_POP_MS.remove(id);
            HERO_OF_VILLAGE_TRACKED.remove(id);
            LAST_SOUL_NAUSEA_TICK.remove(id);
            MeditationManager.onPlayerDisconnect(id);
            com.qingning.aura_recovery.body.BodyManager.onPlayerDisconnect(id);
            CultivationSkillManager.onPlayerDisconnect(id);
        });
        ServerPlayerEvents.COPY_FROM.register(CultivationEvents::onPlayerCopy);
        ServerLivingEntityEvents.AFTER_DEATH.register(CultivationEvents::onEntityKilled);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(com.qingning.aura_recovery.artifact.WeaponCombatManager::allowIncomingDamage);
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamageTaken, damageTaken, blocked) -> {
            if (!blocked && damageTaken > 0.0F && source.getAttacker() instanceof ServerPlayerEntity sp) {
                com.qingning.aura_recovery.sword.SwordManager.onSwordHit(sp, entity, sp.getMainHandStack());
                com.qingning.aura_recovery.body.BodyManager.onBareHandHit(sp, entity);
            }
            if (!blocked && damageTaken > 0.0F && entity instanceof ServerPlayerEntity victim) {
                com.qingning.aura_recovery.body.BodyManager.onPlayerDamaged(victim, source, damageTaken);
                CultivationSkillManager.onPlayerDamaged(victim, source);
            }
        });
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (!world.isClient() && hand == Hand.MAIN_HAND && player instanceof ServerPlayerEntity sp
                    && sp.getMainHandStack().isEmpty() && sp.isSneaking()) {
                if (com.qingning.aura_recovery.body.BodyManager.tryCastMountainShatterFist(sp)) {
                    return ActionResult.SUCCESS;
                }
            }
            return ActionResult.PASS;
        });
        // 原版狐狸互动：手持刷子无伤轻梳或喂食仙桃，皆可获得「山狐软绒」（可用于锻造台为任意盔甲加暖衬）
        net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (player.isSpectator() || !(entity instanceof net.minecraft.entity.passive.FoxEntity fox) || fox.isBaby()) {
                return ActionResult.PASS;
            }
            ItemStack held = player.getStackInHand(hand);
            boolean isBrush = held.isOf(net.minecraft.item.Items.BRUSH);
            boolean isPeach = held.isOf(ModItems.PEACH);
            if (!isBrush && !isPeach) {
                return ActionResult.PASS;
            }
            if (!world.isClient() && world instanceof ServerWorld sw) {
                long nowTick = sw.getTime();
                long readyTick = FOX_BRUSH_COOLDOWNS.getOrDefault(fox.getUuid(), 0L);
                if (isBrush) {
                    if (nowTick < readyTick) {
                        if (player instanceof ServerPlayerEntity sp) {
                            long remainSec = Math.max(1L, (readyTick - nowTick) / 20L);
                            sp.sendMessage(Text.translatable("action.aura_recovery.fox.brush_cooldown", remainSec)
                                    .withColor(0xFFD6C7A9), true);
                        }
                        return ActionResult.SUCCESS;
                    }
                    FOX_BRUSH_COOLDOWNS.put(fox.getUuid(), nowTick + 1800L); // 90 秒冷却
                    fox.dropItem(sw, ModItems.FOX_PELT_TUFT);
                    sw.playSound(null, fox.getBlockPos(), SoundEvents.ITEM_BRUSH_BRUSHING_GENERIC, SoundCategory.NEUTRAL, 0.9F, 1.15F);
                    sw.spawnParticles(net.minecraft.particle.ParticleTypes.SNOWFLAKE,
                            fox.getX(), fox.getY() + 0.45, fox.getZ(), 7, 0.25, 0.2, 0.25, 0.015);
                    held.damage(1, player, hand == Hand.MAIN_HAND
                            ? net.minecraft.entity.EquipmentSlot.MAINHAND
                            : net.minecraft.entity.EquipmentSlot.OFFHAND);
                    return ActionResult.SUCCESS;
                } else {
                    if (!player.isCreative()) {
                        held.decrement(1);
                    }
                    fox.heal(4.0F);
                    sw.playSound(null, fox.getBlockPos(), SoundEvents.ENTITY_FOX_EAT, SoundCategory.NEUTRAL, 0.9F, 1.05F);
                    sw.spawnParticles(net.minecraft.particle.ParticleTypes.HEART,
                            fox.getX(), fox.getY() + 0.55, fox.getZ(), 4, 0.25, 0.2, 0.25, 0.02);
                    if (nowTick >= readyTick) {
                        FOX_BRUSH_COOLDOWNS.put(fox.getUuid(), nowTick + 2400L); // 120 秒赠礼冷却
                        fox.dropItem(sw, ModItems.FOX_PELT_TUFT);
                    }
                    return ActionResult.SUCCESS;
                }
            }
            return ActionResult.SUCCESS;
        });
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!world.isClient() && hand == Hand.MAIN_HAND && player instanceof ServerPlayerEntity sp && !sp.isSpectator()) {
                // 唯一裂纹古玉佩：引气入体后开启第 2~4 个未开野生宝箱必现；若遗失则下次未开野生宝箱悄然重逢
                if (world.getBlockEntity(hitResult.getBlockPos()) instanceof LootableContainerBlockEntity lootChest
                        && lootChest.getLootTable() != null) {
                    tryInjectUniqueJadePendant(sp, lootChest);
                    return ActionResult.PASS;
                }
                if (sp.getMainHandStack().isEmpty() && sp.isSneaking()
                        && world.getBlockEntity(hitResult.getBlockPos()) == null) {
                    if (com.qingning.aura_recovery.body.BodyManager.tryCastMountainShatterFist(sp)) {
                        return ActionResult.SUCCESS;
                    }
                }
            }
            return ActionResult.PASS;
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!world.isClient() && player instanceof ServerPlayerEntity sp && !sp.isCreative()) {
                // 独立体修日常打熬：凡人亦可借挖矿、劳作缓慢锤炼体魄
                CultivationData.setPhysique(sp, CultivationData.physique(sp) + 0.08);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            WorldAuraManager.clearCache();
            TribulationManager.clear();
            MeditationManager.clear();
            com.qingning.aura_recovery.sword.SwordManager.clear();
            com.qingning.aura_recovery.body.BodyManager.clear();
            com.qingning.aura_recovery.artifact.ArtisanManager.clear();
            com.qingning.aura_recovery.artifact.WeaponCombatManager.clear();
            CultivationSkillManager.clear();
            ElementalReactionManager.clear();
            LAST_ORNAMENT_POP_MS.clear();
            FOX_BRUSH_COOLDOWNS.clear();
            HERO_OF_VILLAGE_TRACKED.clear();
            LAST_SOUL_NAUSEA_TICK.clear();
            com.qingning.aura_recovery.block.custom.AncientDaoSteleBlock.clearSessions();
            com.qingning.aura_recovery.block.custom.AncientSwordSteleBlock.clearSessions();
            com.qingning.aura_recovery.fauna.KoiFishEntity.clearSessionCache();
        });
    }

    /** 玩家斩杀生灵：锤炼体魄、积累实战感悟、按正魔心性轴结算善恶，斩杀世界级 Boss 同时推动世界灵气复苏。 */
    private static void onEntityKilled(LivingEntity entity, DamageSource source) {
        if (!(source.getAttacker() instanceof ServerPlayerEntity killer)) {
            return;
        }
        if (!killer.isCreative()) {
            double phys = entity instanceof HostileEntity ? 0.45 : 0.15;
            CultivationData.setPhysique(killer, CultivationData.physique(killer) + phys);
            if (CultivationData.stage(killer) != CultivationStage.MORTAL && entity instanceof HostileEntity) {
                int insGain = (entity instanceof EnderDragonEntity || entity instanceof WitherEntity || entity instanceof WardenEntity) ? 12 : 2;
                CultivationData.addInsight(killer, insGain);
            }

            // 正魔心性轴结算：仅残害灵智生灵会向魔道倾斜，绝不因猎杀普通动物/野兽惩罚玩家
            if (entity instanceof com.qingning.aura_recovery.npc.ArtisanNpcEntity
                    || entity instanceof com.qingning.aura_recovery.entity.custom.WanderingCultivatorEntity) {
                CultivationData.applyDemonicAct(killer, 15);
                killer.sendMessage(Text.translatable("cultivation.mind_state.demonic_kill").withColor(0xFFD0485C), true);
            } else if (entity instanceof VillagerEntity || entity instanceof WanderingTraderEntity) {
                CultivationData.applyDemonicAct(killer, 8);
                killer.sendMessage(Text.translatable("cultivation.mind_state.demonic_kill").withColor(0xFFD0485C), true);
            } else if (entity instanceof WitherEntity || entity instanceof WardenEntity || entity instanceof EnderDragonEntity) {
                CultivationData.addMindState(killer, 8);
            } else if (entity instanceof RaiderEntity raider) {
                if (raider instanceof EvokerEntity || raider.isPatrolLeader()) {
                    CultivationData.addMindState(killer, 3);
                } else if (killer.getRandom().nextFloat() < 0.6F) {
                    CultivationData.addMindState(killer, 1);
                }
            } else if (entity.getType().isIn(EntityTypeTags.UNDEAD) || entity instanceof HostileEntity) {
                if (killer.getRandom().nextFloat() < 0.25F) {
                    CultivationData.addMindState(killer, 1);
                }
            }
        }
        double delta;
        if (entity instanceof EnderDragonEntity) {
            delta = 0.40;
        } else if (entity instanceof WitherEntity) {
            delta = 0.30;
        } else if (entity instanceof WardenEntity) {
            delta = 0.25;
        } else if (entity instanceof ElderGuardianEntity) {
            delta = 0.10;
        } else {
            return;
        }
        MinecraftServer server = killer.getEntityWorld().getServer();
        WorldAuraManager.addWorldDensity(server, delta);
    }

    /** 玩家死亡重生/切维度克隆时保留修为属性并立刻重算体质加成。 */
    private static void onPlayerCopy(ServerPlayerEntity oldPlayer, ServerPlayerEntity newPlayer, boolean alive) {
        EntityAttributeInstance oldRealm = oldPlayer.getAttributeInstance(AuraRecoveryAttributes.REALM);
        EntityAttributeInstance newRealm = newPlayer.getAttributeInstance(AuraRecoveryAttributes.REALM);
        if (oldRealm != null && newRealm != null) {
            newRealm.setBaseValue(oldRealm.getBaseValue());
        }
        CultivationStats.apply(newPlayer);
        if (!alive) {
            newPlayer.setHealth(newPlayer.getMaxHealth());
        }
    }

    private static void onServerTick(MinecraftServer server) {
        TribulationManager.tick(server);
        MeditationManager.tick(server);
        RealmInstinctManager.tick(server);
        com.qingning.aura_recovery.sword.SwordManager.tick(server);
        com.qingning.aura_recovery.body.BodyManager.tick(server);
        com.qingning.aura_recovery.artifact.WeaponCombatManager.tick(server);
        CultivationSkillManager.tick(server);
        ElementalReactionManager.tick(server);
        com.qingning.aura_recovery.block.custom.AncientDaoSteleBlock.tickComprehensions(server);
        com.qingning.aura_recovery.block.custom.AncientSwordSteleBlock.tickComprehensions(server);
        int ticks = server.getTicks();
        if (ticks % 200 == 0 && !FOX_BRUSH_COOLDOWNS.isEmpty()) {
            long worldTime = server.getOverworld().getTime();
            FOX_BRUSH_COOLDOWNS.entrySet().removeIf(e -> worldTime >= e.getValue());
        }
        if (ticks % CultivationProgression.QI_ABSORB_INTERVAL_TICKS != 0) {
            return;
        }
        boolean doEcology = (ticks % 40 == 0);
        boolean doPillDigest = (ticks % 80 == 0);
        boolean doWoodHeal = (ticks % 60 == 0);
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            CultivationData.ensureSpiritRoots(player);
            com.qingning.aura_recovery.compendium.CompendiumUnlockTracker.checkMilestones(player);
            double evergreenRes = CultivationData.mindTechniqueResonance(player, CultivationTechniques.EVERGREEN_WOOD);
            if (doPillDigest && CultivationData.pillSaturation(player) > 0) {
                int digestAmt = evergreenRes >= 0.99 ? 2 : (evergreenRes > 0.0 && (ticks % 160 == 0) ? 2 : 1);
                CultivationData.addPillSaturation(player, -digestAmt);
            }
            if (doWoodHeal && evergreenRes > 0.0 && player.isAlive() && player.getHealth() < player.getMaxHealth()) {
                player.heal((float) (0.5 * evergreenRes));
            }
            if (CultivationData.mindTechniqueResonance(player, CultivationTechniques.LIHUO_NINE_SUNS) > 0.0
                    && player.getFrozenTicks() > 0) {
                player.setFrozenTicks(0);
            }
            // 基础神魂缓慢自然恢复（若正随身携带未苏醒的裂纹古玉佩，神魂自然回补受到微弱牵引压制）
            boolean carryingUnawakenedPendant = CultivationData.remnantSoulStage(player) < 2 && hasCrackedJadePendant(player);
            double maxSoul = CultivationData.maxSoulPower(CultivationData.stage(player));
            double curSoul = CultivationData.soulPower(player);
            if (curSoul < maxSoul) {
                double soulRegen = carryingUnawakenedPendant ? 0.03 : 0.35;
                CultivationData.setSoulPower(player, Math.min(maxSoul, curSoul + soulRegen));
            }
            // 守护村庄获得「村庄英雄」时增长清正心性（单次生效）
            if (player.hasStatusEffect(StatusEffects.HERO_OF_THE_VILLAGE)) {
                if (HERO_OF_VILLAGE_TRACKED.add(player.getUuid())) {
                    CultivationData.addMindState(player, 5);
                }
            } else {
                HERO_OF_VILLAGE_TRACKED.remove(player.getUuid());
            }
            tickRemnantSoulAwakening(player);
            if (player.isSprinting() && !player.isCreative()) {
                CultivationData.setPhysique(player, CultivationData.physique(player) + 0.10);
            }
            // 狐绒暖衬盔甲：任意一件经锻造台山狐软绒加衬的盔甲皆可防冻伤，踏雪履冰时步履轻快（细雪不陷由 PowderSnowBlockMixin 生效）
            if (hasFoxFurLinedArmor(player)) {
                if (player.getFrozenTicks() > 0) {
                    player.setFrozenTicks(0);
                }
                net.minecraft.block.BlockState under = player.getEntityWorld().getBlockState(player.getBlockPos().down());
                net.minecraft.block.BlockState at = player.getEntityWorld().getBlockState(player.getBlockPos());
                if (under.isIn(net.minecraft.registry.tag.BlockTags.SNOW)
                        || under.isIn(net.minecraft.registry.tag.BlockTags.ICE)
                        || at.isIn(net.minecraft.registry.tag.BlockTags.SNOW)
                        || at.isOf(net.minecraft.block.Blocks.POWDER_SNOW)
                        || under.isOf(net.minecraft.block.Blocks.POWDER_SNOW)) {
                    player.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                            net.minecraft.entity.effect.StatusEffects.SPEED, 35, 0, false, false, false));
                }
            }
            if (doEcology && CultivationData.stage(player) != CultivationStage.MORTAL) {
                tickTravelInsight(player);
            }
            WorldAuraManager.AuraReading aura = WorldAuraManager.sample(player.getEntityWorld(), player.getBlockPos());
            absorbQi(player, aura);
            CultivationStats.apply(player);
            // 同步当前世界/区块灵气浓度与天地灵潮纪元到客户端（供常驻玉简 HUD 与修炼卷轴实时展示）
            if (ServerPlayNetworking.canSend(player, AuraDensitySyncPayload.ID)) {
                int epochOrdinal = WorldAuraManager.currentEpoch(player.getEntityWorld().getServer()).ordinal();
                ServerPlayNetworking.send(player,
                        new AuraDensitySyncPayload(aura.worldDensity(), aura.chunkBonus(), aura.totalDensity(), epochOrdinal));
            }
            if (doEcology) {
                WorldAuraManager.applyEcologicalEffects(player, aura);
            }
            // 识海外围是屏障，防止用末影珍珠/传送跑出去（掉进虚空也会被拉回）
            SeaOfConsciousness.enforceBoundary(player);
        }
    }

    /** 检查玩家四件盔甲槽中是否穿戴了任意经「山狐软绒」锻造加衬的盔甲。 */
    public static boolean hasFoxFurLinedArmor(ServerPlayerEntity player) {
        for (net.minecraft.entity.EquipmentSlot slot : ARMOR_SLOTS) {
            if (player.getEquippedStack(slot).getOrDefault(com.qingning.aura_recovery.alchemy.ModDataComponents.FOX_FUR_LINED, false)) {
                return true;
            }
        }
        return false;
    }

    /** 游历感悟：初访九州或主世界任意新群系，即刻增长游历感悟助破大小瓶颈！ */
    private static void tickTravelInsight(ServerPlayerEntity player) {
        player.getEntityWorld().getBiome(player.getBlockPos()).getKey().ifPresent(key -> {
            String biomeId = key.getValue().toString();
            if (CultivationData.recordVisitedBiome(player, biomeId, 25)) {
                CultivationData.nourishMindState(player, 2, 60);
                player.sendMessage(Text.translatable("cultivation.insight.new_biome",
                        25, CultivationData.insight(player)).withColor(0xFF8CEAD8), true);
                player.getEntityWorld().playSound(null, player.getBlockPos(),
                        SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.45F, 1.38F);
            }
        });
    }

    /** 吸纳灵气：大境与小境越高上限越大；筑基起效率更高；并受当前所在区块灵气浓度加成。 */
    private static void absorbQi(ServerPlayerEntity player, WorldAuraManager.AuraReading aura) {
        CultivationStage stage = CultivationData.stage(player);
        if (stage == CultivationStage.MORTAL) {
            return; // 凡人尚未引气入体
        }
        SubRealm sub = CultivationData.subRealm(player);
        int roots = CultivationData.spiritRoots(player);
        SpiritRootGrade grade = CultivationData.spiritRootGrade(player);
        double max = CultivationProgression.maxQi(stage, sub, roots);
        double shangqingRes = CultivationData.mindTechniqueResonance(player, CultivationTechniques.SHANGQING_PRIMORDIAL);
        if (shangqingRes > 0.0) {
            max *= (1.0 + 0.20 * shangqingRes);
        }
        if (CultivationData.qi(player) >= max) {
            return;
        }
        if (aura.totalDensity() <= 0.02) {
            return; // 末法无灵之地：被动灵气吸纳归零，须寻福地或借灵石/丹药修行
        }
        double gain = CultivationProgression.QI_ABSORB_PER_SECOND;
        if (stage.ordinal() >= CultivationStage.FOUNDATION_ESTABLISHMENT.ordinal()) {
            gain *= CultivationProgression.QI_ABSORB_FOUNDATION_MULTIPLIER;
        }
        if (stage.ordinal() >= CultivationStage.GOLDEN_CORE.ordinal()) {
            gain *= CultivationData.goldenCoreGrade(player).qiRegenMultiplier();
        }
        double qiGatherRes = CultivationData.mindTechniqueResonance(player, CultivationTechniques.QI_GATHERING);
        if (qiGatherRes > 0.0) {
            gain *= (1.0 + 0.15 * qiGatherRes);
        }
        gain *= aura.totalDensity() * grade.efficiencyMultiplier();
        CultivationData.setQi(player, Math.min(max, CultivationData.qi(player) + gain));
    }

    /** 破境祝贺：顶部水墨横幅 + 提示音 + 聊天栏（不再用全屏居中 Title 遮挡视野）。 */
    public static void announceBreakthrough(ServerPlayerEntity player, CultivationStage stage) {
        Text stageName = Text.translatable(stage.translationKey());
        com.qingning.aura_recovery.network.XianxiaBannerPayload.send(
                player,
                Text.translatable("cultivation.breakthrough.title", stageName),
                Text.translatable("cultivation.breakthrough.subtitle", stageName),
                0xFFF5D06B,
                85
        );
        // 1.21.11 里 Entity#getWorld() 已改名为 getEntityWorld()
        player.getEntityWorld().playSound(null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0F, 1.0F);
        player.sendMessage(Text.translatable("cultivation.breakthrough.chat", stageName), false);
    }

    /** 检查玩家背包或副手是否携带着「裂纹古玉佩」。 */
    public static boolean hasCrackedJadePendant(ServerPlayerEntity player) {
        if (player.getOffHandStack().isOf(ModItems.CRACKED_JADE_PENDANT)) {
            return true;
        }
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty() && stack.isOf(ModItems.CRACKED_JADE_PENDANT)) {
                return true;
            }
        }
        return false;
    }

    /** 检查玩家末影箱里是否存放着「裂纹古玉佩」（防止将玉佩妥善收在末影箱时误判为遗失重刷）。 */
    public static boolean hasPendantInEnderChest(ServerPlayerEntity player) {
        Inventory ender = player.getEnderChestInventory();
        for (int i = 0; i < ender.size(); i++) {
            ItemStack stack = ender.getStack(i);
            if (!stack.isEmpty() && stack.isOf(ModItems.CRACKED_JADE_PENDANT)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 唯一裂纹古玉佩的「野生宝箱保底 + 遗失重逢」注入逻辑：
     * <ul>
     *   <li>仅在踏入炼气及以上且残魂尚未苏醒（{@code remnantSoulStage < 2}）时触发；</li>
     *   <li>首次开启第 2~4 个未开野生战利品箱时，悄然将唯一古玉佩放入箱中；</li>
     *   <li>若玩家未拾取、丢弃或遗失超过约 180 秒（或通过 [H] 彩蛋唤起重逢），下一个未开野生宝箱必再度相逢。</li>
     * </ul>
     */
    private static void tryInjectUniqueJadePendant(ServerPlayerEntity player, LootableContainerBlockEntity chest) {
        if (CultivationData.remnantSoulStage(player) >= 2) {
            return;
        }
        if (hasCrackedJadePendant(player) || hasPendantInEnderChest(player)) {
            return;
        }
        int encounterState = CultivationData.pendantEncounterState(player);
        boolean shouldPlace = false;
        boolean isReencounter = false;
        if (encounterState == 0) {
            int opened = CultivationData.lootChestsOpened(player) + 1;
            CultivationData.setLootChestsOpened(player, opened);
            int target = CultivationData.ensurePendantTargetChest(player);
            if (opened >= target) {
                shouldPlace = true;
            }
        } else if (encounterState == 2) {
            shouldPlace = true;
            isReencounter = true;
        }
        if (!shouldPlace) {
            return;
        }
        // 先按原战利品表生成箱内物资（同时清除 lootTable，避免重复触发）
        chest.generateLoot(player);
        // 挑选一个空槽位放入唯一裂纹古玉佩（若箱满则放至末尾槽位）
        java.util.List<Integer> emptySlots = new java.util.ArrayList<>();
        int size = chest.size();
        for (int i = 0; i < size; i++) {
            if (chest.getStack(i).isEmpty()) {
                emptySlots.add(i);
            }
        }
        int targetSlot = emptySlots.isEmpty()
                ? Math.max(0, size - 1)
                : emptySlots.get(player.getRandom().nextInt(emptySlots.size()));
        chest.setStack(targetSlot, new ItemStack(ModItems.CRACKED_JADE_PENDANT));
        chest.markDirty();

        CultivationData.setPendantEncounterState(player, 1);
        CultivationData.setPendantMissingSeconds(player, 0);

        if (isReencounter) {
            player.sendMessage(Text.translatable("cultivation.pendant.reencounter").withColor(0xFF9CE8DC), true);
            player.getEntityWorld().playSound(null, player.getBlockPos(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.35F, 0.92F);
        }
    }

    /**
     * 裂纹古玉佩暗中汲取神魂 & 遗失重逢追踪（每秒检测一次）：
     * <ul>
     *   <li>兼容老存档：若已有残魂信任度则自动视为已苏醒；</li>
     *   <li>随身携带且已引气入体时，每隔约 28 秒无声汲取 4 点神魂（绝不向玩家明示玉佩或进度条，仅浮现细微体感）；</li>
     *   <li>暗中累计吸收满 36 点神魂后，青玄残魂正式苏醒；</li>
     *   <li>若现世后长期未随身携带且不在末影箱中（约 180 秒），则悄悄回到重逢池，下个未开野生宝箱必再见。</li>
     * </ul>
     */
    private static void tickRemnantSoulAwakening(ServerPlayerEntity player) {
        int soulStage = CultivationData.remnantSoulStage(player);
        if (soulStage >= 2) {
            return;
        }
        // 老存档无缝兼容：此前已经和青玄子建立过信任的角色直接解锁
        if (DialogueData.getTrust(player, RemnantSoulDialogue.SPEAKER_ID) > 0) {
            CultivationData.setRemnantSoulStage(player, 2);
            return;
        }
        boolean hasPendant = hasCrackedJadePendant(player);
        if (!hasPendant) {
            // 若玩家此前见过玉佩却丢了/忘在别处（且未存末影箱），累计约 180 秒后自动重新归入重逢池
            if (CultivationData.pendantEncounterState(player) == 1 && !hasPendantInEnderChest(player)) {
                int missing = CultivationData.pendantMissingSeconds(player) + 1;
                if (missing >= 180) {
                    CultivationData.setPendantEncounterState(player, 2);
                    CultivationData.setPendantMissingSeconds(player, 0);
                } else {
                    CultivationData.setPendantMissingSeconds(player, missing);
                }
            }
            return;
        }

        // 玩家此刻正随身携带玉佩
        if (CultivationData.pendantEncounterState(player) != 1) {
            CultivationData.setPendantEncounterState(player, 1);
        }
        CultivationData.setPendantMissingSeconds(player, 0);

        // 凡人与修士皆可被未苏醒的古玉暗中汲取神魂（需保底神魂 >= 4.0）
        double curSoul = CultivationData.soulPower(player);
        double maxSoul = CultivationData.maxSoulPower(CultivationData.stage(player));
        ServerWorld sw = player.getEntityWorld();

        // 神魂偏低时，间歇性施加短暂反胃与虚弱，倒逼玩家收起玉佩休养或生食清心兰回补神魂
        if (curSoul < maxSoul * 0.45) {
            long now = sw.getTime();
            long lastNausea = LAST_SOUL_NAUSEA_TICK.getOrDefault(player.getUuid(), 0L);
            if (now - lastNausea >= 1400L) { // 约 70 秒间歇触发一次（绝非常驻）
                LAST_SOUL_NAUSEA_TICK.put(player.getUuid(), now);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 110, 0, false, false, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 120, 0, false, false, true));
                player.sendMessage(Text.translatable("cultivation.pendant.low_soul_dizzy").withColor(0xFFC8A8B8), true);
            }
        }

        if (curSoul < 4.0) {
            return;
        }

        int carried = CultivationData.pendantCarrySeconds(player) + 1;
        CultivationData.setPendantCarrySeconds(player, carried);
        if (carried % 28 != 0) {
            return;
        }

        // 无声扣取 4 点基础神魂，累计入隐藏计数
        double drain = 4.0;
        double afterSoul = Math.max(0.0, curSoul - drain);
        CultivationData.setSoulPower(player, afterSoul);
        double absorbed = CultivationData.pendantSoulAbsorbed(player) + drain;
        CultivationData.setPendantSoulAbsorbed(player, absorbed);

        if (absorbed >= 36.0) {
            CultivationData.setRemnantSoulStage(player, 2);
            CultivationData.setHKeyPressCount(player, 0);
            LAST_SOUL_NAUSEA_TICK.remove(player.getUuid());
            sw.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                    SoundCategory.PLAYERS, 0.85F, 1.35F);
            sw.playSound(null, player.getBlockPos(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                    SoundCategory.PLAYERS, 0.5F, 1.2F);
            sw.spawnParticles(new SpiritAuraParticleEffect(0x5AE8D8),
                    player.getX(), player.getY() + 1.2, player.getZ(), 20, 0.45, 0.5, 0.45, 0.04);
            player.sendMessage(Text.translatable("cultivation.pendant.awaken").withColor(0xFF7BF2DE), false);
            return;
        }

        if (soulStage == 0 && absorbed >= 16.0) {
            CultivationData.setRemnantSoulStage(player, 1);
        }
        if (afterSoul < maxSoul * 0.45) {
            long now = sw.getTime();
            long lastNausea = LAST_SOUL_NAUSEA_TICK.getOrDefault(player.getUuid(), 0L);
            if (now - lastNausea >= 1200L) {
                LAST_SOUL_NAUSEA_TICK.put(player.getUuid(), now);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 110, 0, false, false, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 120, 0, false, false, true));
                player.sendMessage(Text.translatable("cultivation.pendant.low_soul_dizzy").withColor(0xFFC8A8B8), true);
                return;
            }
        }
        // 只给主角朦胧的自身体感，绝不提前剧透「是玉佩在吸魂」
        int variant = Math.floorMod((int) Math.round(absorbed / drain) - 1, 4);
        player.sendMessage(Text.translatable("cultivation.pendant.drain_sensation." + variant).withColor(0xFFB8D4D0), true);
    }

    /** 小境界破关祝贺（前期→中期→后期→圆满）。 */
    public static void announceMinorBreakthrough(ServerPlayerEntity player, CultivationStage stage, SubRealm nextSub) {
        Text full = Text.translatable("hud.aura_recovery.stage_sub",
                Text.translatable(stage.translationKey()),
                Text.translatable(nextSub.translationKey()));
        com.qingning.aura_recovery.network.XianxiaBannerPayload.send(
                player,
                Text.translatable("cultivation.minor_breakthrough.title", full),
                Text.translatable("cultivation.minor_breakthrough.subtitle", full),
                0xFF7BE8D8,
                70
        );
        player.getEntityWorld().playSound(null, player.getBlockPos(),
                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.9F, 1.35F);
        player.getEntityWorld().spawnParticles(new SpiritAuraParticleEffect(0x66F0DC),
                player.getX(), player.getY() + 1.1, player.getZ(), 24, 0.5, 0.5, 0.5, 0.04);
        player.sendMessage(Text.translatable("cultivation.minor_breakthrough.chat", full).withColor(0xFF8CEAD8), false);
    }

    /** 兼容体修日常打熬辅助方法。 */
    public static void grantBodyTemperingProgress(ServerPlayerEntity player, double physiqueGain, double realmGain) {
        CultivationData.setPhysique(player, CultivationData.physique(player) + physiqueGain);
    }

    /** 破凡入道：古仙残碑初引天地灵气入体，正式踏入【炼气 · 前期】！ */
    public static boolean enterBodyRefining(ServerPlayerEntity player) {
        if (CultivationData.stage(player) != CultivationStage.MORTAL) {
            return false;
        }
        CultivationData.ensureSpiritRoots(player);
        CultivationData.setStage(player, CultivationStage.QI_REFINING);
        CultivationData.setSubRealm(player, SubRealm.EARLY);
        EntityAttributeInstance realmAttr = player.getAttributeInstance(AuraRecoveryAttributes.REALM);
        if (realmAttr != null && realmAttr.getBaseValue() < 1.0) {
            realmAttr.setBaseValue(1.0);
        }
        CultivationData.setQi(player, Math.max(CultivationData.qi(player), 15.0));
        CultivationData.setSoulPower(player, Math.max(CultivationData.soulPower(player), 35.0));
        CultivationStats.apply(player);
        announceBreakthrough(player, CultivationStage.QI_REFINING);
        ServerWorld sw = player.getEntityWorld();
        sw.spawnParticles(new SpiritAuraParticleEffect(0x66F0DC),
                player.getX(), player.getY() + 1.1, player.getZ(), 28, 0.5, 0.6, 0.5, 0.05);
        return true;
    }
}
