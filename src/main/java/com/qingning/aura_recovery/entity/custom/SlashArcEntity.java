package com.qingning.aura_recovery.entity.custom;

import com.qingning.aura_recovery.artifact.WeaponCombatManager;
import com.qingning.aura_recovery.cultivation.ElementalReactionManager;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.entity.ModEntities;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * 3D 发光半透明月牙剑气 / 霸道刀芒实体：
 * <ul>
 *   <li>客户端由 {@link com.qingning.aura_recovery.entity.client.SlashArcEntityRenderer} 渲染为带炽白锋刃与外圈五行灵芒拖尾的 3D 立体月牙斩击，
 *       并在两翼边缘实时洒落灵气火花；</li>
 *   <li>服务端逐刻推进飞行，顺手斩断杂草与蛛网、劈反迎面箭矢弹幕、穿透命中的多目标并触发五行灵印反应与弹反破绽增伤！</li>
 * </ul>
 */
public class SlashArcEntity extends Entity {

    public static final byte STYLE_SWORD_QI = 0;
    public static final byte STYLE_SABER_CLEAVE = 1;
    public static final byte STYLE_SPEAR_THRUST = 2;
    public static final byte STYLE_HAMMER_SHOCKWAVE = 3;

    private static final TrackedData<Integer> COLOR =
            DataTracker.registerData(SlashArcEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> ARC_WIDTH =
            DataTracker.registerData(SlashArcEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> TILT_ROLL =
            DataTracker.registerData(SlashArcEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Byte> STYLE =
            DataTracker.registerData(SlashArcEntity.class, TrackedDataHandlerRegistry.BYTE);
    private static final TrackedData<Integer> MAX_AGE =
            DataTracker.registerData(SlashArcEntity.class, TrackedDataHandlerRegistry.INTEGER);

    private @Nullable UUID ownerUuid;
    private @Nullable SpiritElement element;
    private float potencyMult = 1.0F;
    private float baseDamage = 0.0F;
    private int maxPierces = 3;
    private boolean visualOnly = false;
    private final Set<Integer> hitEntityIds = new HashSet<>();

    public SlashArcEntity(EntityType<? extends SlashArcEntity> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public static SlashArcEntity spawn(
            ServerWorld world,
            @Nullable LivingEntity owner,
            Vec3d origin,
            Vec3d direction,
            double speed,
            byte style,
            int color,
            float arcWidth,
            float tiltRollDeg,
            int maxAgeTicks,
            @Nullable SpiritElement element,
            float potencyMult,
            float baseDamage,
            int maxPierces,
            boolean visualOnly
    ) {
        SlashArcEntity entity = new SlashArcEntity(ModEntities.SLASH_ARC, world);
        Vec3d dir = direction.lengthSquared() < 1.0E-5 ? new Vec3d(0, 0, 1) : direction.normalize();
        float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
        float pitch = (float) Math.toDegrees(Math.atan2(-dir.y, Math.hypot(dir.x, dir.z)));

        entity.refreshPositionAndAngles(origin.x, origin.y, origin.z, yaw, pitch);
        entity.setVelocity(dir.multiply(speed));
        entity.velocityDirty = true;

        entity.ownerUuid = owner != null ? owner.getUuid() : null;
        entity.element = element;
        entity.potencyMult = potencyMult;
        entity.baseDamage = baseDamage;
        entity.maxPierces = maxPierces;
        entity.visualOnly = visualOnly;

        entity.dataTracker.set(COLOR, color & 0xFFFFFF);
        entity.dataTracker.set(ARC_WIDTH, arcWidth);
        entity.dataTracker.set(TILT_ROLL, tiltRollDeg);
        entity.dataTracker.set(STYLE, style);
        entity.dataTracker.set(MAX_AGE, Math.max(3, maxAgeTicks));

        world.spawnEntity(entity);
        return entity;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(COLOR, 0x6EEAD6);
        builder.add(ARC_WIDTH, 2.8F);
        builder.add(TILT_ROLL, -22.0F);
        builder.add(STYLE, STYLE_SWORD_QI);
        builder.add(MAX_AGE, 14);
    }

    public int getArcColor() {
        return this.dataTracker.get(COLOR);
    }

    public float getArcWidth() {
        return this.dataTracker.get(ARC_WIDTH);
    }

    public float getTiltRoll() {
        return this.dataTracker.get(TILT_ROLL);
    }

    public byte getStyle() {
        return this.dataTracker.get(STYLE);
    }

    public int getMaxAge() {
        return this.dataTracker.get(MAX_AGE);
    }

    @Override
    public boolean hasNoGravity() {
        return true;
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldRender(double distance) {
        return distance < 96.0 * 96.0;
    }

    @Override
    protected void readCustomData(ReadView view) {
        this.dataTracker.set(COLOR, view.getInt("ArcColor", 0x6EEAD6));
        this.dataTracker.set(ARC_WIDTH, view.getFloat("ArcWidth", 2.8F));
        this.dataTracker.set(TILT_ROLL, view.getFloat("TiltRoll", -22.0F));
        this.dataTracker.set(STYLE, (byte) view.getInt("Style", 0));
        this.dataTracker.set(MAX_AGE, view.getInt("MaxAge", 14));
        this.visualOnly = view.getBoolean("VisualOnly", false);
    }

    @Override
    protected void writeCustomData(WriteView view) {
        view.putInt("ArcColor", getArcColor());
        view.putFloat("ArcWidth", getArcWidth());
        view.putFloat("TiltRoll", getTiltRoll());
        view.putInt("Style", getStyle());
        view.putInt("MaxAge", getMaxAge());
        view.putBoolean("VisualOnly", this.visualOnly);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3d vel = this.getVelocity();
        Vec3d prev = this.getEntityPos();
        Vec3d next = prev.add(vel);

        if (this.getEntityWorld().isClient()) {
            this.setPosition(next.x, next.y, next.z);
            spawnClientEdgeSparks(vel);
            return;
        }

        ServerWorld sw = (ServerWorld) this.getEntityWorld();
        if (this.age > getMaxAge() || (!this.visualOnly && this.maxPierces <= 0)) {
            this.discard();
            return;
        }

        Entity ownerEnt = this.ownerUuid != null ? sw.getEntity(this.ownerUuid) : null;
        LivingEntity owner = ownerEnt instanceof LivingEntity le ? le : null;

        // 1. 阻挡检测（顺手斩断蜘蛛网与杂草，撞到实心墙则爆发灵气火花消散）
        if (!this.visualOnly) {
            BlockPos bp = BlockPos.ofFloored(next);
            BlockState bs = sw.getBlockState(bp);
            if (bs.isOf(Blocks.COBWEB) || bs.isIn(BlockTags.REPLACEABLE_BY_TREES)) {
                if (!bs.isAir() && bs.getHardness(sw, bp) == 0.0F) {
                    sw.breakBlock(bp, true, owner);
                }
            } else {
                BlockHitResult bHit = sw.raycast(new RaycastContext(
                        prev, next, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this));
                if (bHit.getType() == HitResult.Type.BLOCK) {
                    Vec3d hp = bHit.getPos();
                    sw.spawnParticles(new SpiritAuraParticleEffect(getArcColor()),
                            hp.x, hp.y, hp.z, 16, 0.35, 0.35, 0.35, 0.06);
                    sw.spawnParticles(ParticleTypes.CRIT,
                            hp.x, hp.y, hp.z, 8, 0.25, 0.25, 0.25, 0.10);
                    this.discard();
                    return;
                }
            }
        }

        this.setPosition(next.x, next.y, next.z);
        if (this.visualOnly) {
            return;
        }

        double halfW = getArcWidth() * 0.55;
        boolean isSaber = getStyle() == STYLE_SABER_CLEAVE;
        Box hitBox = new Box(prev, next).expand(halfW, isSaber ? 1.1 : 0.95, halfW);

        // 2. 斩落/弹反迎面飞来的箭矢弹幕
        Vec3d normVel = vel.lengthSquared() > 1.0E-4 ? vel.normalize() : new Vec3d(0, 0, 1);
        for (ProjectileEntity proj : sw.getEntitiesByClass(ProjectileEntity.class, hitBox, ProjectileEntity::isAlive)) {
            if (owner != null && proj.getOwner() == owner) {
                continue;
            }
            proj.setVelocity(normVel.multiply(1.45));
            if (owner != null) {
                proj.setOwner(owner);
            }
            proj.velocityDirty = true;
            sw.spawnParticles(ParticleTypes.CRIT, proj.getX(), proj.getY(), proj.getZ(), 6, 0.12, 0.12, 0.12, 0.08);
        }

        // 3. 命中敌方目标（穿透递减 + 寒锋破甲 / 弹反破绽 + 五行灵印连携）
        for (LivingEntity target : sw.getEntitiesByClass(LivingEntity.class, hitBox,
                e -> e.isAlive() && (owner == null || e != owner) && !(e instanceof PlayerEntity))) {
            if (!this.hitEntityIds.add(target.getId())) {
                continue;
            }
            float frostMult = ElementalReactionManager.consumeFrostShatterMultiplier(sw, target);
            float parryMult = owner instanceof ServerPlayerEntity sp
                    ? WeaponCombatManager.consumeParryExposedForArc(sw, sp, target)
                    : 1.0F;
            float dealt = this.baseDamage * frostMult * parryMult;

            DamageSource src = owner instanceof PlayerEntity p
                    ? sw.getDamageSources().playerAttack(p)
                    : sw.getDamageSources().magic();
            target.damage(sw, src, dealt);
            if (isSaber && owner != null) {
                target.takeKnockback(0.75, owner.getX() - target.getX(), owner.getZ() - target.getZ());
            }
            ElementalReactionManager.applyElementAndReact(sw, target, owner,
                    this.element, this.potencyMult, this.baseDamage);
            sw.spawnParticles(new SpiritAuraParticleEffect(getArcColor()),
                    target.getX(), target.getY() + 1.0, target.getZ(), 16, 0.35, 0.42, 0.35, 0.06);
            sw.spawnParticles(ParticleTypes.CRIT,
                    target.getX(), target.getY() + 1.0, target.getZ(), 8, 0.25, 0.3, 0.25, 0.10);

            this.baseDamage *= 0.84F;
            if (--this.maxPierces <= 0) {
                this.discard();
                return;
            }
        }
    }

    /** 客户端在月牙两翼与尾缘实时洒落灵气火花与寒光微粒，增强高速飞斩的空气撕裂感。 */
    private void spawnClientEdgeSparks(Vec3d vel) {
        World world = this.getEntityWorld();
        Vec3d dir = vel.lengthSquared() > 1.0E-5 ? vel.normalize() : new Vec3d(0, 0, 1);
        Vec3d worldUp = Math.abs(dir.y) > 0.92 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0);
        Vec3d right = dir.crossProduct(worldUp).normalize();
        Vec3d up = right.crossProduct(dir).normalize();

        double rollRad = Math.toRadians(getTiltRoll());
        Vec3d wingDir = right.multiply(Math.cos(rollRad)).add(up.multiply(Math.sin(rollRad)));
        double halfSpan = getArcWidth() * 0.48;
        int color = getArcColor();
        boolean isSaber = getStyle() == STYLE_SABER_CLEAVE;

        int sparkCount = isSaber ? 4 : 3;
        for (int i = 0; i < sparkCount; i++) {
            double t = (world.random.nextDouble() * 2.0 - 1.0);
            double sweepBack = -t * t * (isSaber ? 0.85 : 0.65);
            Vec3d p = this.getEntityPos()
                    .add(wingDir.multiply(t * halfSpan))
                    .add(dir.multiply(sweepBack));
            world.addParticleClient(new SpiritAuraParticleEffect(color),
                    p.x, p.y, p.z,
                    -dir.x * 0.08 + (world.random.nextDouble() - 0.5) * 0.06,
                    -dir.y * 0.08 + (world.random.nextDouble() - 0.5) * 0.05,
                    -dir.z * 0.08 + (world.random.nextDouble() - 0.5) * 0.06);
        }
        // 两翼尖端偶发耀白星芒
        if (this.age % 2 == 0) {
            double sideSign = (this.age % 4 == 0) ? 1.0 : -1.0;
            Vec3d tip = this.getEntityPos()
                    .add(wingDir.multiply(sideSign * halfSpan * 0.92))
                    .add(dir.multiply(isSaber ? -0.75 : -0.58));
            world.addParticleClient(ParticleTypes.END_ROD,
                    tip.x, tip.y, tip.z,
                    -dir.x * 0.05, -dir.y * 0.05, -dir.z * 0.05);
        }
    }
}
