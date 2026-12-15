package com.qingning.aura_recovery.entity.custom;

import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.custom.SealedVeinAltarBlock;
import com.qingning.aura_recovery.compendium.CompendiumData;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.cultivation.WorldAuraEpoch;
import com.qingning.aura_recovery.cultivation.WorldAuraManager;
import com.qingning.aura_recovery.entity.ModEntities;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import com.qingning.aura_recovery.world.structure.SealedVeinChamberPiece;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 「守脉剑傀 · 陆青崖」——两阶段剑道宗师 Boss：
 * <ul>
 *   <li><b>一阶段（浊气蒙尘 · 沉重缓步）</b>：移速偏慢（0.21），动态扫描周围 14 格内所有锁脉阵核（哭泣黑曜石）并拉出紫色浊气连线；
 *       招式前摇清晰，含「浊煞重劈」（红金星芒 + 铿锵拔剑音预警，可 [B] 弹反破防）与「玄锁震地波」（地面紫环预警）；</li>
 *   <li><b>二阶段（清明回光 · 青崖三绝剑）</b>：半血破锁后恢复矫健宗师身法（移速 0.31），施展：
 *       <ul>
 *         <li>一式 · 瞬步十字斩（青金残影闪至侧方斩出交叉月牙剑气）；</li>
 *         <li>二式 · 悬剑落雨（玩家四周凝出 5 道金色剑影预警光柱，延迟坠落）；</li>
 *         <li>三式 · 青崖三叠连斩（3 拍节奏极清晰的连斩，每拍均可 [B] 连续弹反，连弹 2 次触发宗师赞叹 + 3.5 秒大破防！）。</li>
 *       </ul>
 *   </li>
 * </ul>
 */
public class SwordVeinGuardianEntity extends HostileEntity {

    // ---- 同步至客户端的动作姿态常量（驱动骨骼程序化动画，后续换自定义模型也可无缝复用） ----
    public static final int ACTION_IDLE = 0;
    public static final int ACTION_HEAVY_WINDUP = 1;    // 高举长剑蓄力（红金弹反预警）
    public static final int ACTION_HEAVY_SLASH = 2;     // 猛劈收势
    public static final int ACTION_SLAM_LEAP = 3;       // 跃起蓄力砸地
    public static final int ACTION_SLAM_IMPACT = 4;     // 剑插地面震波
    public static final int ACTION_DASH_CROSS = 5;      // 青崖一式：瞬步十字斩
    public static final int ACTION_SWORD_RAIN_CAST = 6; // 青崖二式：单手御剑引落雨
    public static final int ACTION_TRIPLE_WINDUP = 7;   // 青崖三式：拔剑连斩蓄势
    public static final int ACTION_TRIPLE_SLASH = 8;    // 青崖三式：挥剑连斩
    public static final int ACTION_STAGGERED = 9;       // 破防硬直
    // ---- 青崖剑法 · 普攻四连段（带真实位移与专属粒子/音效） ----
    public static final int ACTION_COMBO_1 = 10;        // 一段：抬剑向左下斜挥
    public static final int ACTION_COMBO_2 = 11;        // 二段：顺势转身前冲突刺
    public static final int ACTION_COMBO_3 = 12;        // 三段：撤步缩身翻腕 -> 左下向右上反撩
    public static final int ACTION_COMBO_4 = 13;        // 四段：侧身剑舞 -> 腾空侧转360°下砸（破盾）

    private static final TrackedData<Boolean> PHASE_TWO =
            DataTracker.registerData(SwordVeinGuardianEntity.class, DataTracker.class != null ? TrackedDataHandlerRegistry.BOOLEAN : TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Integer> ACTION_STATE =
            DataTracker.registerData(SwordVeinGuardianEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> ACTION_TICKS =
            DataTracker.registerData(SwordVeinGuardianEntity.class, TrackedDataHandlerRegistry.INTEGER);

    private record PendingSwordDrop(Vec3d pos, int ticksLeft) {
    }

    private final ServerBossBar bossBar;
    private int comboCooldown = 20;
    private final List<BlockPos> cachedLockCores = new ArrayList<>();
    private final List<PendingSwordDrop> pendingSwordDrops = new ArrayList<>();

    private @Nullable BlockPos altarPos;
    private int skillCooldown = 65;
    private int actionTimer = 0;
    private int tripleSlashRemaining = 0;
    private int consecutiveParries = 0;
    private int staggerTicks = 0;
    private int phaseTransitionInvulTicks = 0;
    private int skillCycle = 0;

    public SwordVeinGuardianEntity(EntityType<? extends HostileEntity> entityType, World world) {
        super(entityType, world);
        this.experiencePoints = 150;
        this.bossBar = new ServerBossBar(
                Text.translatable("entity.aura_recovery.sword_vein_guardian.boss_phase1"),
                BossBar.Color.PURPLE,
                BossBar.Style.NOTCHED_10);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(PHASE_TWO, false);
        builder.add(ACTION_STATE, ACTION_IDLE);
        builder.add(ACTION_TICKS, 0);
    }

    public boolean isPhaseTwo() {
        return this.dataTracker.get(PHASE_TWO);
    }

    public int getActionState() {
        return this.dataTracker.get(ACTION_STATE);
    }

    public int getActionTicks() {
        return this.dataTracker.get(ACTION_TICKS);
    }

    private void setActionState(int state, int durationTicks) {
        this.dataTracker.set(ACTION_STATE, state);
        this.dataTracker.set(ACTION_TICKS, 0);
        this.actionTimer = durationTicks;
    }

    public static DefaultAttributeContainer.Builder createGuardianAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 960.0)
                // 一阶段沉重缓步（0.21），防止玩家一上来被追着打死；二阶段动态提升至 0.31！
                .add(EntityAttributes.MOVEMENT_SPEED, 0.21)
                .add(EntityAttributes.ATTACK_DAMAGE, 9.5)
                .add(EntityAttributes.ARMOR, 16.0)
                .add(EntityAttributes.ARMOR_TOUGHNESS, 8.0)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.85)
                .add(EntityAttributes.FOLLOW_RANGE, 36.0);
    }

    public static @Nullable SwordVeinGuardianEntity summonFromAltar(ServerWorld world, BlockPos altarPos, ServerPlayerEntity summoner) {
        SwordVeinGuardianEntity boss = new SwordVeinGuardianEntity(ModEntities.SWORD_VEIN_GUARDIAN, world);
        boss.altarPos = altarPos.toImmutable();
        boss.refreshPositionAndAngles(
                altarPos.getX() + 0.5, altarPos.getY() + 1.05, altarPos.getZ() + 0.5,
                summoner.getYaw() + 180.0F, 0.0F);
        boss.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        boss.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
        boss.setPersistent();
        boss.setTarget(summoner);
        if (!world.spawnEntity(boss)) {
            return null;
        }
        boss.broadcastNearby(world, Text.translatable("entity.aura_recovery.sword_vein_guardian.awaken")
                .withColor(0xFFC8A6FF));
        return boss;
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(2, new MeleeAttackGoal(this, 1.0, true));
        this.goalSelector.add(5, new WanderAroundFarGoal(this, 0.7));
        this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 18.0F));
        this.goalSelector.add(7, new LookAroundGoal(this));

        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    @Override
    public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        this.bossBar.addPlayer(player);
    }

    @Override
    public void onStoppedTrackingBy(ServerPlayerEntity player) {
        super.onStoppedTrackingBy(player);
        this.bossBar.removePlayer(player);
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        this.bossBar.setPercent(Math.max(0.0F, Math.min(1.0F, this.getHealth() / this.getMaxHealth())));
        this.dataTracker.set(ACTION_TICKS, this.dataTracker.get(ACTION_TICKS) + 1);

        // 0. 推进悬剑落雨预警光柱与坠落剑气
        tickPendingSwordDrops(world);
        if (this.phaseTransitionInvulTicks > 0) {
            this.phaseTransitionInvulTicks--;
        }

        // 1. 半血转二阶段：清明回光 · 真正实力解放
        if (!isPhaseTwo() && this.getHealth() <= this.getMaxHealth() * 0.5F) {
            enterPhaseTwo(world);
        }

        // 2. 一阶段动态扫描周围 14 格内所有锁脉阵核，并绘制紫色浊气连线（完全自适应任意露天剑台布局！）
        if (!isPhaseTwo()) {
            if (this.age % 20 == 0) {
                refreshNearbyLockCores(world);
            }
            if (!this.cachedLockCores.isEmpty() && this.age % 4 == 0) {
                spawnLockCoreTetherParticles(world);
            }
        } else if (this.age % 6 == 0) {
            world.spawnParticles(new SpiritAuraParticleEffect(SpiritElement.GOLD.color()),
                    this.getX(), this.getY() + 1.15, this.getZ(),
                    2, 0.45, 0.55, 0.45, 0.01);
        }

        // 3. 破防硬直状态
        if (this.staggerTicks > 0) {
            this.staggerTicks--;
            this.setVelocity(this.getVelocity().multiply(0.25, 1.0, 0.25));
            if (this.staggerTicks % 5 == 0) {
                world.spawnParticles(new SpiritAuraParticleEffect(0xFFFFE082),
                        this.getX(), this.getY() + 1.95, this.getZ(),
                        4, 0.35, 0.15, 0.35, 0.01);
            }
            if (this.staggerTicks == 0) {
                setActionState(ACTION_IDLE, 0);
            }
            return;
        }

        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || this.squaredDistanceTo(target) > 32.0 * 32.0) {
            if (getActionState() != ACTION_IDLE) {
                setActionState(ACTION_IDLE, 0);
            }
            return;
        }

        // 4. 处理正在执行的招式状态机
        int state = getActionState();
        if (state != ACTION_IDLE) {
            tickActiveAction(world, target, state);
            return;
        }

        // 5. 招式冷却期间：穿插「青崖剑法 · 普攻四连段」，不再呆板贴脸或一直放技能！
        if (this.comboCooldown > 0) {
            this.comboCooldown--;
        }
        if (this.skillCooldown > 0) {
            this.skillCooldown--;
            if (this.comboCooldown <= 0 && this.squaredDistanceTo(target) <= 5.2 * 5.2) {
                setActionState(ACTION_COMBO_1, 20);
                this.comboCooldown = isPhaseTwo() ? 30 : 44;
                return;
            }
            return;
        }

        // 6. 根据阶段选择下一个招式
        if (!isPhaseTwo()) {
            choosePhaseOneSkill(world, target);
        } else {
            choosePhaseTwoSkill(world, target);
        }
    }

    private void choosePhaseOneSkill(ServerWorld world, LivingEntity target) {
        double distSq = this.squaredDistanceTo(target);
        this.skillCycle++;
        if (distSq <= 6.5 * 6.5 && this.skillCycle % 2 == 0) {
            // 玄锁震地波：明显地面紫环预警 + 跃起砸地
            setActionState(ACTION_SLAM_LEAP, 28);
            this.setVelocity(0.0, 0.48, 0.0);
            this.velocityDirty = true;
            playAoeWarningCue(world, this.getEntityPos(), 4.8, 0xFFB06BFF);
            this.skillCooldown = 92;
        } else {
            // 浊煞重劈：1.3 秒（26 tick）极清晰的红金星芒 + 铿锵拔剑音预警，鼓励玩家 [B] 弹反！
            setActionState(ACTION_HEAVY_WINDUP, 26);
            playParryWarningCue(world);
            this.skillCooldown = 84;
        }
    }

    private void choosePhaseTwoSkill(ServerWorld world, LivingEntity target) {
        int move = this.skillCycle % 3;
        this.skillCycle++;
        switch (move) {
            case 0 -> {
                // 青崖第一式 · 瞬步十字斩（留足 0.5s 蓄势预告再瞬步，玩家看得清！）
                setActionState(ACTION_DASH_CROSS, 24);
                playParryWarningCue(world);
                broadcastActionHint(world, "entity.aura_recovery.sword_vein_guardian.art_1", 0xFF7BF2DE);
                this.skillCooldown = 58;
            }
            case 1 -> {
                // 青崖第二式 · 悬剑落雨
                setActionState(ACTION_SWORD_RAIN_CAST, 28);
                spawnSwordRainTelegraphs(world, target);
                broadcastActionHint(world, "entity.aura_recovery.sword_vein_guardian.art_2", 0xFFFFE082);
                this.skillCooldown = 66;
            }
            default -> {
                // 青崖第三式 · 青崖三叠连斩（每拍 0.9s 蓄势，3 拍节奏拼刀极清晰！）
                this.tripleSlashRemaining = 3;
                this.consecutiveParries = 0;
                setActionState(ACTION_TRIPLE_WINDUP, 18);
                playParryWarningCue(world);
                broadcastActionHint(world, "entity.aura_recovery.sword_vein_guardian.art_3", 0xFFFFB86B);
                this.skillCooldown = 74;
            }
        }
    }

    private void tickActiveAction(ServerWorld world, LivingEntity target, int state) {
        this.getLookControl().lookAt(target, 35.0F, 35.0F);
        this.actionTimer--;

        switch (state) {
            case ACTION_HEAVY_WINDUP -> {
                // 持续在剑锋周围汇聚收缩的红金星芒预警粒子
                this.setVelocity(this.getVelocity().multiply(0.35, 1.0, 0.35));
                if (this.actionTimer % 3 == 0) {
                    spawnConvergingWarningRing(world, 0xFFFF6E5C, 0xFFFFE082, 0.55 + this.actionTimer * 0.055);
                }
                if (this.actionTimer <= 0) {
                    executeHeavySlash(world, target);
                    // 拉长重劈收招后摇（18 tick = 0.9s），给玩家清晰反击窗口
                    setActionState(ACTION_HEAVY_SLASH, 18);
                }
            }
            case ACTION_HEAVY_SLASH, ACTION_SLAM_IMPACT -> {
                this.setVelocity(this.getVelocity().multiply(0.42, 1.0, 0.42));
                if (this.actionTimer <= 0) {
                    setActionState(ACTION_IDLE, 0);
                }
            }
            case ACTION_SLAM_LEAP -> {
                if (this.actionTimer % 4 == 0) {
                    spawnGroundWarningRing(world, this.getEntityPos(), 4.8, 0xFFB06BFF);
                }
                if (this.actionTimer <= 0) {
                    executeSlamShockwave(world);
                    // 砸地收招硬直 20 tick（1.0s）
                    setActionState(ACTION_SLAM_IMPACT, 20);
                }
            }
            case ACTION_DASH_CROSS -> {
                if (this.actionTimer == 14) {
                    // 蓄势 10 tick 后化作青金残影闪至目标侧前方
                    Vec3d toTarget = new Vec3d(target.getX() - this.getX(), 0.0, target.getZ() - this.getZ());
                    if (toTarget.lengthSquared() > 0.1) {
                        Vec3d norm = toTarget.normalize();
                        Vec3d side = new Vec3d(-norm.z, 0.0, norm.x).multiply(this.random.nextBoolean() ? 2.6 : -2.6);
                        Vec3d dest = target.getEntityPos().add(norm.multiply(-2.2)).add(side);
                        spawnAfterimageTrail(world, this.getEntityPos(), dest);
                        this.refreshPositionAndAngles(dest.x, target.getY() + 0.1, dest.z, this.getYaw(), this.getPitch());
                        world.playSound(null, dest.x, dest.y, dest.z,
                                SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.HOSTILE, 0.7F, 1.45F);
                    }
                } else if (this.actionTimer == 8) {
                    // 瞬步落地停顿 0.3s 后斩出交叉双月牙剑气
                    Vec3d origin = this.getEyePos().add(0.0, -0.35, 0.0);
                    Vec3d dir = target.getEyePos().add(0.0, -0.35, 0.0).subtract(origin).normalize();
                    SlashArcEntity.spawn(world, this, origin.add(dir.multiply(0.9)), dir,
                            1.22, SlashArcEntity.STYLE_SWORD_QI, 0xFF7BF2DE, 2.5F, 35.0F, 22,
                            SpiritElement.GOLD, 1.0F, 9.0F, 2, false);
                    SlashArcEntity.spawn(world, this, origin.add(dir.multiply(0.9)), dir,
                            1.22, SlashArcEntity.STYLE_SWORD_QI, 0xFFFFE082, 2.5F, -35.0F, 22,
                            SpiritElement.GOLD, 1.0F, 9.0F, 2, false);
                    world.playSound(null, this.getX(), this.getY(), this.getZ(),
                            SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.HOSTILE, 1.0F, 1.25F);
                } else if (this.actionTimer <= 0) {
                    setActionState(ACTION_IDLE, 0);
                }
            }
            case ACTION_SWORD_RAIN_CAST -> {
                this.setVelocity(this.getVelocity().multiply(0.4, 1.0, 0.4));
                if (this.actionTimer <= 0) {
                    setActionState(ACTION_IDLE, 0);
                }
            }
            case ACTION_TRIPLE_WINDUP -> {
                this.setVelocity(this.getVelocity().multiply(0.35, 1.0, 0.35));
                if (this.actionTimer % 3 == 0) {
                    spawnConvergingWarningRing(world, 0xFFFFB86B, 0xFFFFF0A8, 0.48 + this.actionTimer * 0.06);
                }
                if (this.actionTimer <= 0) {
                    executeTripleSlashBeat(world, target, 4 - this.tripleSlashRemaining);
                    this.tripleSlashRemaining--;
                    setActionState(ACTION_TRIPLE_SLASH, 11);
                }
            }
            case ACTION_TRIPLE_SLASH -> {
                if (this.actionTimer <= 0) {
                    if (this.tripleSlashRemaining > 0) {
                        setActionState(ACTION_TRIPLE_WINDUP, 16);
                        playParryWarningCue(world);
                    } else {
                        setActionState(ACTION_IDLE, 0);
                    }
                }
            }
            // ==== 青崖剑法 · 普攻四连段（前慢蓄势预告 -> 中快爆发 -> 后稳收招） ====
            case ACTION_COMBO_1 -> tickCombo1(world, target);
            case ACTION_COMBO_2 -> tickCombo2(world, target);
            case ACTION_COMBO_3 -> tickCombo3(world, target);
            case ACTION_COMBO_4 -> tickCombo4(world, target);
            default -> setActionState(ACTION_IDLE, 0);
        }
    }

    /** 青崖剑法一段（20 tick）：0-8 抬剑蓄势预告 -> 9-12 极速左下斜挥（3D 弧光） -> 13-20 稳身收势。 */
    private void tickCombo1(ServerWorld world, LivingEntity target) {
        int elapsed = getActionTicks();
        Vec3d dir = horizontalDirTo(target);
        if (elapsed == 1) {
            // 起手剑锋寒芒一闪 + 轻微拔剑声预告
            world.spawnParticles(new SpiritAuraParticleEffect(0xFF7BF2DE),
                    this.getX() + dir.x * 0.5, this.getY() + 1.85, this.getZ() + dir.z * 0.5,
                    6, 0.18, 0.18, 0.18, 0.02);
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.HOSTILE, 0.55F, 1.45F);
        } else if (elapsed < 9) {
            this.setVelocity(this.getVelocity().multiply(0.55, 1.0, 0.55));
        } else if (elapsed == 9) {
            // 爆发挥斩：踏步进身 + 左下斜斩 3D 弧光 + 伤害判定
            this.setVelocity(dir.x * 0.34, this.getVelocity().y, dir.z * 0.34);
            this.velocityDirty = true;
            spawnDiagonalSlashParticles(world, dir, true, 0x7BF2DE);
            Vec3d slashOrigin = this.getEyePos().add(0.0, -0.35, 0.0).add(dir.multiply(1.15));
            SlashArcEntity.spawn(world, this, slashOrigin, dir,
                    0.32, SlashArcEntity.STYLE_SWORD_QI, 0xFF7BF2DE, 2.05F, -32.0F, 7,
                    SpiritElement.GOLD, 0.85F, 0.0F, 1, true);
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.HOSTILE, 0.9F, 1.15F);
            damageArcTargets(world, dir, 3.4, 7.0F, false, false, 0.25);
        } else {
            this.setVelocity(this.getVelocity().multiply(0.6, 1.0, 0.6));
        }
        if (this.actionTimer <= 0) {
            if (this.squaredDistanceTo(target) <= 7.5 * 7.5) {
                setActionState(ACTION_COMBO_2, 20);
            } else {
                setActionState(ACTION_IDLE, 0);
            }
        }
    }

    /** 青崖剑法二段（20 tick）：0-7 拧腰收剑蓄劲 -> 8-11 真实前冲直刺 -> 12-20 稳步收势。 */
    private void tickCombo2(ServerWorld world, LivingEntity target) {
        int elapsed = getActionTicks();
        Vec3d dir = horizontalDirTo(target);
        if (elapsed == 2) {
            // 剑尖聚芒预告
            world.spawnParticles(new SpiritAuraParticleEffect(0xFFFFE680),
                    this.getX() + dir.x * 0.7, this.getY() + 1.15, this.getZ() + dir.z * 0.7,
                    7, 0.14, 0.14, 0.14, 0.02);
        } else if (elapsed < 8) {
            this.setVelocity(this.getVelocity().multiply(0.5, 1.0, 0.5));
        } else if (elapsed == 8) {
            // 真实前冲突刺位移！
            this.setVelocity(dir.x * 0.86, 0.08, dir.z * 0.86);
            this.velocityDirty = true;
            // 笔直刺眼的青金流光突刺线
            SpiritAuraParticleEffect jade = new SpiritAuraParticleEffect(0x7BF2DE);
            SpiritAuraParticleEffect gold = new SpiritAuraParticleEffect(0xFFE680);
            for (int i = 1; i <= 12; i++) {
                double dist = i * 0.34;
                world.spawnParticles(i % 2 == 0 ? gold : jade,
                        this.getX() + dir.x * dist, this.getY() + 1.15, this.getZ() + dir.z * dist,
                        2, 0.05, 0.05, 0.05, 0.01);
            }
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ITEM_TRIDENT_THROW.value(), SoundCategory.HOSTILE, 0.95F, 1.35F);
            damageArcTargets(world, dir, 3.9, 8.0F, false, false, 0.35);
        } else {
            this.setVelocity(this.getVelocity().multiply(0.65, 1.0, 0.65));
        }
        if (this.actionTimer <= 0) {
            if (this.squaredDistanceTo(target) <= 8.0 * 8.0) {
                setActionState(ACTION_COMBO_3, 24);
            } else {
                setActionState(ACTION_IDLE, 0);
            }
        }
    }

    /** 青崖剑法三段（24 tick）：0-10 猛然收紧撤步缩身翻腕 -> 11-15 上步自左下向右上反撩 -> 16-24 收招。 */
    private void tickCombo3(ServerWorld world, LivingEntity target) {
        int elapsed = getActionTicks();
        Vec3d dir = horizontalDirTo(target);
        if (elapsed == 1) {
            // 真实向后撤步缩身！脚下扬起尘雾与清越剑鸣预告
            this.setVelocity(-dir.x * 0.58, 0.11, -dir.z * 0.58);
            this.velocityDirty = true;
            world.spawnParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.15, this.getZ(),
                    7, 0.3, 0.05, 0.3, 0.03);
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.HOSTILE, 0.9F, 1.6F);
        } else if (elapsed == 6) {
            // 翻腕蓄满，金芒一闪提醒即将反撩
            world.spawnParticles(new SpiritAuraParticleEffect(0xFFFFE082),
                    this.getX() + dir.x * 0.55, this.getY() + 0.95, this.getZ() + dir.z * 0.55,
                    8, 0.2, 0.15, 0.2, 0.02);
        } else if (elapsed == 11) {
            // 翻腕上步、自左下往右上反撩挑斩！
            this.setVelocity(dir.x * 0.66, 0.12, dir.z * 0.66);
            this.velocityDirty = true;
            spawnDiagonalSlashParticles(world, dir, false, 0xFFE082);
            Vec3d slashOrigin = this.getEyePos().add(0.0, -0.35, 0.0).add(dir.multiply(1.15));
            SlashArcEntity.spawn(world, this, slashOrigin, dir,
                    0.34, SlashArcEntity.STYLE_SWORD_QI, 0xFFFFE082, 2.25F, 36.0F, 8,
                    SpiritElement.GOLD, 0.95F, 0.0F, 1, true);
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.HOSTILE, 1.0F, 1.32F);
            damageArcTargets(world, dir, 3.6, 8.5F, false, false, 0.42);
        } else if (elapsed > 14) {
            this.setVelocity(this.getVelocity().multiply(0.55, 1.0, 0.55));
        }
        if (this.actionTimer <= 0) {
            // 二阶段必接第四段腾空侧转下砸；一阶段 45% 概率接第四段
            if ((isPhaseTwo() || this.random.nextFloat() < 0.45F) && this.squaredDistanceTo(target) <= 8.5 * 8.5) {
                setActionState(ACTION_COMBO_4, 30);
            } else {
                setActionState(ACTION_IDLE, 0);
            }
        }
    }

    /** 青崖剑法四段（30 tick）：0-6 屈膝蓄力预警 -> 7-18 腾空侧转360°剑舞 -> 19-21 极速下坠破盾重砸 -> 22-30 插地大后摇。 */
    private void tickCombo4(ServerWorld world, LivingEntity target) {
        int elapsed = getActionTicks();
        Vec3d dir = horizontalDirTo(target);
        if (elapsed == 1) {
            // 起跳前明确预警：地面青金微环 + 剑鸣
            this.setVelocity(this.getVelocity().multiply(0.3, 1.0, 0.3));
            spawnGroundWarningRing(world, this.getEntityPos().add(dir.multiply(2.0)), 3.2, 0xFFFFE680);
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_ANVIL_PLACE, SoundCategory.HOSTILE, 0.45F, 1.75F);
        } else if (elapsed == 7) {
            // 真实腾空前跃！
            this.setVelocity(dir.x * 0.56, 0.52, dir.z * 0.56);
            this.velocityDirty = true;
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_ENDER_DRAGON_FLAP, SoundCategory.HOSTILE, 0.55F, 1.5F);
        } else if (elapsed >= 8 && elapsed <= 18) {
            // 空中侧转剑舞：绕身绘出螺旋青金剑舞光环
            double ang = (elapsed - 7) * 0.65;
            double r = 1.4;
            SpiritAuraParticleEffect spin = new SpiritAuraParticleEffect(elapsed % 2 == 0 ? 0x7BF2DE : 0xFFE680);
            world.spawnParticles(spin,
                    this.getX() + Math.cos(ang) * r,
                    this.getY() + 1.0 + Math.sin(ang) * 0.85,
                    this.getZ() + Math.sin(ang) * r,
                    3, 0.08, 0.08, 0.08, 0.01);
        } else if (elapsed == 19) {
            // 空中旋转收势狠狠下坠砸地！
            this.setVelocity(dir.x * 0.22, -0.78, dir.z * 0.22);
            this.velocityDirty = true;
        } else if (elapsed == 21) {
            // 落地青金冲击波环 + 碎石烟尘 + 破盾重击！
            Vec3d impactPos = this.getEntityPos().add(dir.x * 1.15, 0.15, dir.z * 1.15);
            spawnGroundWarningRing(world, impactPos, 3.8, 0xFF7BF2DE);
            spawnGroundWarningRing(world, impactPos, 2.3, 0xFFFFE680);
            world.spawnParticles(ParticleTypes.EXPLOSION,
                    impactPos.x, impactPos.y + 0.2, impactPos.z,
                    2, 0.35, 0.1, 0.35, 0.0);
            world.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ENTITY_IRON_GOLEM_ATTACK, SoundCategory.HOSTILE, 1.15F, 0.82F);
            damageArcTargets(world, dir, 3.9, 11.5F, true, false, 0.55);
        } else if (elapsed > 21) {
            // 重砸插地后摇，原地稳住留出 0.45s 反击窗口
            this.setVelocity(this.getVelocity().multiply(0.25, 1.0, 0.25));
        }
        if (this.actionTimer <= 0) {
            setActionState(ACTION_IDLE, 0);
        }
    }

    private Vec3d horizontalDirTo(LivingEntity target) {
        Vec3d d = new Vec3d(target.getX() - this.getX(), 0.0, target.getZ() - this.getZ());
        return d.lengthSquared() > 1.0E-4 ? d.normalize() : this.getRotationVec(1.0F);
    }

    /** 沿身前绘出斜向（左上→右下 或 左下→右上）剑气刃光粒子弧。 */
    private void spawnDiagonalSlashParticles(ServerWorld world, Vec3d dir, boolean topRightToBottomLeft, int rgb) {
        Vec3d right = new Vec3d(-dir.z, 0.0, dir.x).normalize();
        SpiritAuraParticleEffect fx = new SpiritAuraParticleEffect(rgb);
        for (int i = -5; i <= 5; i++) {
            double t = i / 5.0;
            double x = this.getX() + dir.x * 1.45 + right.x * t * 1.25;
            double y = this.getY() + 1.15 + (topRightToBottomLeft ? (t * 0.65) : (-t * 0.65));
            double z = this.getZ() + dir.z * 1.45 + right.z * t * 1.25;
            world.spawnParticles(fx, x, y, z, 2, 0.04, 0.04, 0.04, 0.02);
        }
        world.spawnParticles(ParticleTypes.SWEEP_ATTACK,
                this.getX() + dir.x * 1.5, this.getY() + 1.1, this.getZ() + dir.z * 1.5,
                1, 0.0, 0.0, 0.0, 0.0);
    }

    /** 前方扇形剑法伤害判定（支持破除原版盾牌 5 秒或穿盾伤害）。 */
    private void damageArcTargets(ServerWorld world, Vec3d dir, double range, float damage,
                                  boolean breakShield, boolean bypassShield, double knockUp) {
        Box box = this.getBoundingBox().expand(range, 1.6, range);
        for (LivingEntity victim : world.getEntitiesByClass(LivingEntity.class, box, e -> e != this && e.isAlive())) {
            Vec3d toV = victim.getEntityPos().subtract(this.getEntityPos());
            if (toV.lengthSquared() > range * range) {
                continue;
            }
            if (toV.lengthSquared() > 0.25 && toV.normalize().dotProduct(dir) < 0.15) {
                continue;
            }
            if (breakShield && victim instanceof ServerPlayerEntity sp && sp.isBlocking()) {
                sp.getItemCooldownManager().set(sp.getActiveItem(), 100);
                sp.clearActiveItem();
                world.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                        SoundEvents.ITEM_SHIELD_BREAK.value(), SoundCategory.PLAYERS, 1.0F, 0.9F);
                sp.sendMessage(Text.translatable("entity.aura_recovery.sword_vein_guardian.shield_broken")
                        .withColor(0xFFFF7A6B), true);
            }
            DamageSource src = bypassShield ? world.getDamageSources().magic() : world.getDamageSources().mobAttack(this);
            if (victim.damage(world, src, damage) && knockUp > 0.0) {
                victim.addVelocity(dir.x * 0.35, knockUp * 0.45, dir.z * 0.35);
                victim.velocityDirty = true;
            }
        }
    }

    private void executeHeavySlash(ServerWorld world, LivingEntity target) {
        Vec3d delta = new Vec3d(target.getX() - this.getX(), 0.0, target.getZ() - this.getZ());
        if (delta.lengthSquared() > 1.0E-4) {
            Vec3d dash = delta.normalize().multiply(0.75);
            this.setVelocity(dash.x, 0.14, dash.z);
            this.velocityDirty = true;
        }
        Vec3d origin = this.getEyePos().add(0.0, -0.35, 0.0);
        Vec3d dir = target.getEyePos().add(0.0, -0.35, 0.0).subtract(origin).normalize();
        SlashArcEntity.spawn(world, this, origin.add(dir.multiply(1.0)), dir,
                0.92, SlashArcEntity.STYLE_SABER_CLEAVE, 0xFFFF7A6B, 2.7F, -14.0F, 20,
                SpiritElement.GOLD, 1.0F, 10.5F, 3, false);
        // 浊煞重劈近距同时触发破盾判定（不再能靠长按盾牌无伤抗下！）
        damageArcTargets(world, horizontalDirTo(target), 3.6, 4.0F, true, false, 0.25);
        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_IRON_GOLEM_ATTACK, SoundCategory.HOSTILE, 0.95F, 0.95F);
    }

    private void executeSlamShockwave(ServerWorld world) {
        Vec3d center = this.getEntityPos();
        world.playSound(null, center.x, center.y, center.z,
                SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 0.85F, 1.15F);
        spawnGroundWarningRing(world, center, 5.0, 0xFFD08CFF);
        world.spawnParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.5, center.z, 3, 1.2, 0.2, 1.2, 0.0);

        List<LivingEntity> victims = world.getEntitiesByClass(
                LivingEntity.class, new Box(center.add(-5.0, -1.0, -5.0), center.add(5.0, 2.2, 5.0)),
                e -> e != this && e.isAlive());
        for (LivingEntity victim : victims) {
            // 跳在半空中的玩家可完美跳过地面震波！
            if (!victim.isOnGround() && victim.getY() > this.getY() + 0.85) {
                continue;
            }
            if (victim.squaredDistanceTo(center) <= 5.0 * 5.0) {
                victim.damage(world, this.getDamageSources().mobAttack(this), 8.5F);
                Vec3d push = victim.getEntityPos().subtract(center);
                if (push.lengthSquared() > 1.0E-4) {
                    Vec3d n = push.normalize();
                    victim.addVelocity(n.x * 0.75, 0.38, n.z * 0.75);
                    victim.velocityDirty = true;
                }
            }
        }
    }

    private void spawnSwordRainTelegraphs(ServerWorld world, LivingEntity target) {
        Vec3d base = target.getEntityPos();
        playAoeWarningCue(world, base, 3.8, 0xFFFFE082);
        // 5 道金色剑影：1 道锁定当前位置 + 4 道环绕四周
        this.pendingSwordDrops.add(new PendingSwordDrop(base, 20));
        for (int i = 0; i < 4; i++) {
            double ang = i * (Math.PI * 0.5) + this.random.nextDouble() * 0.5;
            double rad = 2.6 + this.random.nextDouble() * 1.4;
            Vec3d p = base.add(Math.cos(ang) * rad, 0.0, Math.sin(ang) * rad);
            this.pendingSwordDrops.add(new PendingSwordDrop(p, 24 + i * 4));
        }
    }

    private void tickPendingSwordDrops(ServerWorld world) {
        if (this.pendingSwordDrops.isEmpty()) {
            return;
        }
        Iterator<PendingSwordDrop> it = this.pendingSwordDrops.iterator();
        List<PendingSwordDrop> nextList = new ArrayList<>();
        while (it.hasNext()) {
            PendingSwordDrop drop = it.next();
            it.remove();
            int left = drop.ticksLeft() - 1;
            Vec3d p = drop.pos();
            if (left > 0) {
                nextList.add(new PendingSwordDrop(p, left));
                if (left % 3 == 0) {
                    // 地面定位光圈 + 空中垂落的金色预警光柱
                    spawnGroundWarningRing(world, p, 1.5, 0xFFFFE082);
                    for (double h = 0.5; h <= 6.5; h += 1.2) {
                        world.spawnParticles(new SpiritAuraParticleEffect(0xFFFFE082),
                                p.x, p.y + h, p.z, 1, 0.05, 0.05, 0.05, 0.0);
                    }
                }
            } else {
                // 剑影破空坠落！
                world.playSound(null, p.x, p.y, p.z,
                        SoundEvents.ITEM_TRIDENT_THUNDER.value(), SoundCategory.HOSTILE, 0.6F, 1.5F);
                world.spawnParticles(new SpiritAuraParticleEffect(0xFFFFF2A6),
                        p.x, p.y + 1.0, p.z, 18, 0.5, 1.2, 0.5, 0.04);
                SlashArcEntity.spawn(world, this, p.add(0.0, 2.2, 0.0), new Vec3d(0.0, -1.0, 0.0),
                        0.6, SlashArcEntity.STYLE_SWORD_QI, 0xFFFFE082, 1.8F, 0.0F, 8,
                        SpiritElement.GOLD, 1.0F, 0.0F, 1, true);
                List<LivingEntity> hit = world.getEntitiesByClass(
                        LivingEntity.class, new Box(p.add(-1.8, -0.5, -1.8), p.add(1.8, 3.0, 1.8)),
                        e -> e != this && e.isAlive());
                for (LivingEntity e : hit) {
                    e.damage(world, this.getDamageSources().mobAttack(this), 8.5F);
                }
            }
        }
        this.pendingSwordDrops.addAll(nextList);
    }

    private void executeTripleSlashBeat(ServerWorld world, LivingEntity target, int beat) {
        Vec3d delta = new Vec3d(target.getX() - this.getX(), 0.0, target.getZ() - this.getZ());
        if (delta.lengthSquared() > 1.0E-4) {
            Vec3d dash = delta.normalize().multiply(0.95);
            this.setVelocity(dash.x, 0.12, dash.z);
            this.velocityDirty = true;
        }
        Vec3d origin = this.getEyePos().add(0.0, -0.35, 0.0);
        Vec3d dir = target.getEyePos().add(0.0, -0.35, 0.0).subtract(origin).normalize();
        float roll = beat == 1 ? -28.0F : (beat == 2 ? 28.0F : 0.0F);
        int color = beat == 3 ? 0xFFFFF0A8 : 0xFFFFC864;
        SlashArcEntity.spawn(world, this, origin.add(dir.multiply(0.95)), dir,
                1.18, SlashArcEntity.STYLE_SABER_CLEAVE, color, beat == 3 ? 2.9F : 2.35F, roll, 18,
                SpiritElement.GOLD, 1.1F, beat == 3 ? 10.5F : 8.0F, 2, false);
        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.HOSTILE, 1.0F, 1.05F + beat * 0.12F);
    }

    private void enterPhaseTwo(ServerWorld world) {
        this.dataTracker.set(PHASE_TWO, true);
        this.cachedLockCores.clear();
        setActionState(ACTION_IDLE, 0);
        this.phaseTransitionInvulTicks = 25;
        this.skillCooldown = 36;
        this.skillCycle = 0;

        // 震开贴脸敌人，确保玩家完整感受清明回光气场与二阶段起手
        for (LivingEntity nearby : world.getEntitiesByClass(
                LivingEntity.class, this.getBoundingBox().expand(5.5, 2.0, 5.5), e -> e != this && e.isAlive())) {
            Vec3d push = nearby.getEntityPos().subtract(this.getEntityPos());
            if (push.lengthSquared() > 1.0E-4) {
                Vec3d n = push.normalize();
                nearby.addVelocity(n.x * 0.85, 0.35, n.z * 0.85);
                nearby.velocityDirty = true;
            }
        }

        // 解放真正宗师身法移速（0.21 -> 0.31）
        EntityAttributeInstance speedAttr = this.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(0.31);
        }

        this.bossBar.setName(Text.translatable("entity.aura_recovery.sword_vein_guardian.boss_phase2"));
        this.bossBar.setColor(BossBar.Color.YELLOW);

        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.HOSTILE, 0.85F, 1.35F);
        world.spawnParticles(new SpiritAuraParticleEffect(SpiritElement.GOLD.color()),
                this.getX(), this.getY() + 1.2, this.getZ(),
                50, 1.6, 1.3, 1.6, 0.06);
        broadcastNearby(world, Text.translatable("entity.aura_recovery.sword_vein_guardian.phase2")
                .withColor(0xFFFFE082));
    }

    /** 玩家使用 [B] 武器弹反成功格挡剑傀攻击时回调！ */
    public void onParriedByPlayer(ServerPlayerEntity player) {
        if (isPhaseTwo() && (getActionState() == ACTION_TRIPLE_WINDUP || getActionState() == ACTION_TRIPLE_SLASH)) {
            this.consecutiveParries++;
            if (this.consecutiveParries < 2 && this.tripleSlashRemaining > 0) {
                player.sendMessage(Text.translatable("entity.aura_recovery.sword_vein_guardian.parry_clash",
                        this.consecutiveParries).withColor(0xFF7BF2DE), true);
                return;
            }
            // 连弹成功：宗师赞叹 + 3.5 秒大破防硬直！
            this.staggerTicks = 70;
            this.tripleSlashRemaining = 0;
            setActionState(ACTION_STAGGERED, 70);
            if (this.getEntityWorld() instanceof ServerWorld sw) {
                sw.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.BLOCK_BELL_USE, SoundCategory.HOSTILE, 1.1F, 1.4F);
                broadcastNearby(sw, Text.translatable("entity.aura_recovery.sword_vein_guardian.master_praise")
                        .withColor(0xFFFFE082));
            }
            return;
        }

        this.staggerTicks = 60;
        this.tripleSlashRemaining = 0;
        setActionState(ACTION_STAGGERED, 60);
        if (this.getEntityWorld() instanceof ServerWorld sw) {
            sw.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.BLOCK_BELL_USE, SoundCategory.HOSTILE, 1.0F, 1.3F);
            sw.spawnParticles(new SpiritAuraParticleEffect(0xFFFFE082),
                    this.getX(), this.getY() + 1.2, this.getZ(),
                    28, 0.75, 0.75, 0.75, 0.04);
        }
        player.sendMessage(Text.translatable("entity.aura_recovery.sword_vein_guardian.staggered")
                .withColor(0xFFFFE082), true);
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (this.phaseTransitionInvulTicks > 0) {
            return false;
        }
        float finalAmount = amount;
        if (this.staggerTicks > 0) {
            finalAmount *= 1.55F;
        } else {
            if (!isPhaseTwo() && !this.cachedLockCores.isEmpty()) {
                float reduction = Math.min(0.48F, this.cachedLockCores.size() * 0.12F);
                finalAmount *= (1.0F - reduction);
            }
            // 宗师护体剑罡：非破防状态下，单次超过 48 点的超高爆发超出部分衰减为 30%，防止被瞬间秒杀
            if (finalAmount > 48.0F) {
                finalAmount = 48.0F + (finalAmount - 48.0F) * 0.30F;
            }
        }
        // 一阶段锁半血兜底：单次击打不会跳过二阶段直接秒杀
        if (!isPhaseTwo()) {
            float halfHp = this.getMaxHealth() * 0.5F;
            if (this.getHealth() > halfHp && this.getHealth() - finalAmount < halfHp) {
                finalAmount = Math.max(1.0F, this.getHealth() - halfHp + 0.5F);
            }
        }
        return super.damage(world, source, finalAmount);
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);
        if (!(this.getEntityWorld() instanceof ServerWorld sw)) {
            return;
        }
        this.bossBar.clearPlayers();
        this.pendingSwordDrops.clear();

        broadcastNearby(sw, Text.translatable("entity.aura_recovery.sword_vein_guardian.defeated")
                .withColor(0xFF7BF2DE));

        this.dropStack(sw, new ItemStack(ModItems.AZURE_CLIFF_SWORD_TOKEN, 1));
        this.dropStack(sw, new ItemStack(ModItems.SPIRIT_STONE, 4));

        BlockPos altar = locateAltar(sw);
        if (altar != null) {
            BlockState st = sw.getBlockState(altar);
            if (st.isOf(ModBlocks.SEALED_VEIN_ALTAR)) {
                sw.setBlockState(altar, st.with(SealedVeinAltarBlock.UNSEALED, true), 3);
                sw.spawnParticles(new SpiritAuraParticleEffect(0x7BF2DE),
                        altar.getX() + 0.5, altar.getY() + 1.4, altar.getZ() + 0.5,
                        50, 1.4, 2.0, 1.4, 0.06);
            }
        }

        List<ServerPlayerEntity> nearbyPlayers = sw.getEntitiesByClass(
                ServerPlayerEntity.class, this.getBoundingBox().expand(28.0), Entity::isAlive);
        for (ServerPlayerEntity sp : nearbyPlayers) {
            CompendiumData.unlockNode(sp, "azure_cliff_guardian", false);
            CompendiumData.unlockNode(sp, "azure_cliff_chronicle", false);
        }

        MinecraftServer server = sw.getServer();
        if (server != null) {
            WorldAuraManager.unlockVein(server, WorldAuraEpoch.VEIN_AZURE_CLIFF_SWORD, 0.65, 0.50);
        }
    }

    // ---- 视听预警特效辅助 ----

    /** 红金“危”字闪光 + 清脆双音拔剑铿锵声（提示玩家准备 [B] 精准弹反！） */
    private void playParryWarningCue(ServerWorld world) {
        Vec3d flash = this.getEyePos().add(this.getRotationVector().multiply(0.8)).add(0.0, 0.15, 0.0);
        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.HOSTILE, 0.65F, 1.75F);
        world.playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.HOSTILE, 1.0F, 1.55F);
        // 十字星芒闪光
        for (int i = -3; i <= 3; i++) {
            world.spawnParticles(new SpiritAuraParticleEffect(0xFFFF5E4D),
                    flash.x + i * 0.16, flash.y, flash.z, 1, 0, 0, 0, 0);
            world.spawnParticles(new SpiritAuraParticleEffect(0xFFFFE680),
                    flash.x, flash.y + i * 0.16, flash.z, 1, 0, 0, 0, 0);
        }
    }

    /** 范围技能低沉蓄力音 + 地面预警光环（提示玩家跳跃或位移躲避！） */
    private void playAoeWarningCue(ServerWorld world, Vec3d center, double radius, int color) {
        world.playSound(null, center.x, center.y, center.z,
                SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.HOSTILE, 0.85F, 0.72F);
        spawnGroundWarningRing(world, center, radius, color);
    }

    private void spawnConvergingWarningRing(ServerWorld world, int innerColor, int outerColor, double radius) {
        Vec3d c = this.getEyePos().add(0.0, -0.25, 0.0);
        for (int i = 0; i < 10; i++) {
            double ang = (Math.PI * 2.0 * i) / 10.0 + this.age * 0.25;
            world.spawnParticles(new SpiritAuraParticleEffect(i % 2 == 0 ? innerColor : outerColor),
                    c.x + Math.cos(ang) * radius, c.y, c.z + Math.sin(ang) * radius,
                    1, 0.02, 0.02, 0.02, 0.0);
        }
    }

    private void spawnGroundWarningRing(ServerWorld world, Vec3d center, double radius, int color) {
        int points = Math.max(12, (int) (radius * 5));
        for (int i = 0; i < points; i++) {
            double ang = (Math.PI * 2.0 * i) / points;
            world.spawnParticles(new SpiritAuraParticleEffect(color),
                    center.x + Math.cos(ang) * radius, center.y + 0.12, center.z + Math.sin(ang) * radius,
                    1, 0.03, 0.02, 0.03, 0.0);
        }
    }

    private void spawnAfterimageTrail(ServerWorld world, Vec3d from, Vec3d to) {
        for (int i = 0; i <= 10; i++) {
            double t = i / 10.0;
            Vec3d p = from.lerp(to, t);
            world.spawnParticles(new SpiritAuraParticleEffect(0xFF7BF2DE),
                    p.x, p.y + 1.0, p.z, 3, 0.25, 0.55, 0.25, 0.01);
        }
    }

    private void refreshNearbyLockCores(ServerWorld sw) {
        this.cachedLockCores.clear();
        BlockPos center = this.altarPos != null ? this.altarPos : this.getBlockPos();
        for (BlockPos p : BlockPos.iterate(center.add(-14, -2, -14), center.add(14, 12, 14))) {
            if (sw.getBlockState(p).isOf(SealedVeinChamberPiece.LOCK_CORE_BLOCK.getBlock())) {
                this.cachedLockCores.add(p.toImmutable());
                if (this.cachedLockCores.size() >= 4) {
                    return;
                }
            }
        }
    }

    private void spawnLockCoreTetherParticles(ServerWorld sw) {
        Vec3d bossCore = this.getEyePos().add(0.0, -0.45, 0.0);
        SpiritAuraParticleEffect tetherFx = new SpiritAuraParticleEffect(0xFFA86EFF);
        for (BlockPos corePos : this.cachedLockCores) {
            Vec3d start = Vec3d.ofCenter(corePos);
            int steps = 7;
            for (int i = 1; i < steps; i++) {
                double t = (i + ((this.age * 0.15) % 1.0)) / steps;
                if (t >= 1.0) continue;
                Vec3d p = start.lerp(bossCore, t);
                sw.spawnParticles(tetherFx, p.x, p.y, p.z, 1, 0.02, 0.02, 0.02, 0.0);
            }
        }
    }

    private @Nullable BlockPos locateAltar(ServerWorld sw) {
        if (this.altarPos != null && sw.getBlockState(this.altarPos).isOf(ModBlocks.SEALED_VEIN_ALTAR)) {
            return this.altarPos;
        }
        BlockPos center = this.getBlockPos();
        for (BlockPos p : BlockPos.iterate(center.add(-14, -5, -14), center.add(14, 5, 14))) {
            if (sw.getBlockState(p).isOf(ModBlocks.SEALED_VEIN_ALTAR)) {
                return p.toImmutable();
            }
        }
        return null;
    }

    private void broadcastNearby(ServerWorld sw, Text msg) {
        List<ServerPlayerEntity> players = sw.getEntitiesByClass(
                ServerPlayerEntity.class, new Box(this.getBlockPos()).expand(30.0), Entity::isAlive);
        for (ServerPlayerEntity sp : players) {
            sp.sendMessage(msg, false);
        }
    }

    private void broadcastActionHint(ServerWorld sw, String key, int color) {
        Text msg = Text.translatable(key).withColor(color);
        List<ServerPlayerEntity> players = sw.getEntitiesByClass(
                ServerPlayerEntity.class, new Box(this.getBlockPos()).expand(30.0), Entity::isAlive);
        for (ServerPlayerEntity sp : players) {
            sp.sendMessage(msg, true);
        }
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        view.putBoolean("PhaseTwo", isPhaseTwo());
        if (this.altarPos != null) {
            view.putInt("AltarX", this.altarPos.getX());
            view.putInt("AltarY", this.altarPos.getY());
            view.putInt("AltarZ", this.altarPos.getZ());
            view.putBoolean("HasAltar", true);
        }
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        boolean p2 = view.getBoolean("PhaseTwo", false);
        this.dataTracker.set(PHASE_TWO, p2);
        if (p2) {
            this.bossBar.setName(Text.translatable("entity.aura_recovery.sword_vein_guardian.boss_phase2"));
            this.bossBar.setColor(BossBar.Color.YELLOW);
            EntityAttributeInstance speedAttr = this.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
            if (speedAttr != null) {
                speedAttr.setBaseValue(0.31);
            }
        }
        if (view.getBoolean("HasAltar", false)) {
            this.altarPos = new BlockPos(
                    view.getInt("AltarX", 0),
                    view.getInt("AltarY", 64),
                    view.getInt("AltarZ", 0));
        }
    }
}
