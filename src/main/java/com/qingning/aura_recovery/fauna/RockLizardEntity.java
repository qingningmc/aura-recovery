package com.qingning.aura_recovery.fauna;

import com.qingning.aura_recovery.entity.ModEntities;
import com.qingning.aura_recovery.item.ModItems;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.AnimalMateGoal;
import net.minecraft.entity.ai.goal.EscapeDangerGoal;
import net.minecraft.entity.ai.goal.FleeEntityGoal;
import net.minecraft.entity.ai.goal.FollowParentGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.TemptGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * 岩蜥——栖息于青霖旱谷、枯脉荒原与丹霞赤峰。
 * <ul>
 *   <li>天生耐火耐炽热，白日爱趴在暖石/砂岩/陶瓦上静静晒太阳；</li>
 *   <li><b>经典断尾逃生机制</b>：遭到攻击时若尾巴完好，会立刻断尾遗留一片耐火的「岩蜥蜕鳞」并疾速逃逸（约 3 分钟后长出新尾）；</li>
 *   <li>晒石期间每隔数分钟亦会自然蜕下一片「岩蜥蜕鳞」，可用于打造「蜥鳞耐火护符」（防火、灭火）。</li>
 * </ul>
 */
public class RockLizardEntity extends AnimalEntity {

    private static final TrackedData<Boolean> TAIL_DETACHED =
            DataTracker.registerData(RockLizardEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> BASKING =
            DataTracker.registerData(RockLizardEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private int tailRegrowTicks = 0;
    private int scaleShedCooldown = 5000;

    public RockLizardEntity(EntityType<? extends AnimalEntity> entityType, World world) {
        super(entityType, world);
        this.scaleShedCooldown = 4200 + this.random.nextInt(3200);
    }

    public static DefaultAttributeContainer.Builder createLizardAttributes() {
        return AnimalEntity.createAnimalAttributes()
                .add(EntityAttributes.MAX_HEALTH, 10.0)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.28);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(TAIL_DETACHED, false);
        builder.add(BASKING, false);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new EscapeDangerGoal(this, 1.65));
        this.goalSelector.add(2, new FleeEntityGoal<>(this, PlayerEntity.class, 5.5F, 1.35, 1.65,
                entity -> entity instanceof PlayerEntity p
                        && !p.isCreative()
                        && !p.isSpectator()
                        && !p.isSneaking()
                        && !isBreedingItem(p.getMainHandStack())));
        this.goalSelector.add(3, new AnimalMateGoal(this, 1.0));
        this.goalSelector.add(4, new TemptGoal(this, 1.05, this::isBreedingItem, true));
        this.goalSelector.add(5, new FollowParentGoal(this, 1.1));
        this.goalSelector.add(6, new WanderAroundFarGoal(this, 0.85));
        this.goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 6.0F));
        this.goalSelector.add(8, new LookAroundGoal(this));
    }

    public boolean isTailDetached() {
        return this.dataTracker.get(TAIL_DETACHED);
    }

    public void setTailDetached(boolean detached) {
        this.dataTracker.set(TAIL_DETACHED, detached);
    }

    public boolean isBasking() {
        return this.dataTracker.get(BASKING);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack.isOf(Items.SPIDER_EYE) || stack.isOf(Items.SWEET_BERRIES);
    }

    @Override
    public void tickMovement() {
        super.tickMovement();
        if (!this.getEntityWorld().isClient()) {
            if (isTailDetached()) {
                if (this.tailRegrowTicks > 0) {
                    this.tailRegrowTicks--;
                }
                if (this.tailRegrowTicks <= 0) {
                    setTailDetached(false);
                }
            }

            long timeOfDay = this.getEntityWorld().getTimeOfDay() % 24000L;
            boolean sunnyDay = timeOfDay < 12000L && !this.getEntityWorld().isRaining();
            BlockState below = this.getEntityWorld().getBlockState(this.getBlockPos().down());
            boolean warmRock = below.isIn(BlockTags.BASE_STONE_OVERWORLD) || below.isIn(BlockTags.TERRACOTTA) || below.isIn(BlockTags.SAND);
            boolean moving = this.getVelocity().horizontalLengthSquared() > 0.002;
            boolean basking = sunnyDay && warmRock && !moving && this.hurtTime == 0;
            if (basking != isBasking()) {
                this.dataTracker.set(BASKING, basking);
            }

            if (basking && !this.isBaby() && this.isAlive()) {
                this.scaleShedCooldown -= 2; // 晒石加速自然蜕鳞
            } else if (!this.isBaby() && this.isAlive()) {
                this.scaleShedCooldown--;
            }
            if (this.scaleShedCooldown <= 0 && !this.isBaby()) {
                this.scaleShedCooldown = 4800 + this.random.nextInt(3200);
                if (this.getEntityWorld() instanceof ServerWorld sw) {
                    this.dropItem(sw, ModItems.ROCK_LIZARD_SCALE);
                    this.playSound(SoundEvents.ENTITY_TURTLE_EGG_CRACK, 0.55F, 1.35F);
                }
            }
        }
    }

    @Override
    protected void applyDamage(ServerWorld world, DamageSource source, float amount) {
        // 断尾逃生：尾巴完好时受击立即断尾脱身并遗落一枚「岩蜥蜕鳞」！
        if (!isTailDetached() && !this.isBaby() && amount > 0.5F && this.isAlive()) {
            setTailDetached(true);
            this.tailRegrowTicks = 3600; // 3 分钟长出新尾
            this.dropItem(world, ModItems.ROCK_LIZARD_SCALE);
            this.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 60, 1, false, false));
            world.spawnParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.25, this.getZ(), 8, 0.25, 0.1, 0.25, 0.03);
            this.playSound(SoundEvents.ENTITY_SILVERFISH_HURT, 0.85F, 0.8F);
            // 断尾抵消一半本次冲击伤害，助其逃生
            super.applyDamage(world, source, amount * 0.5F);
            return;
        }
        super.applyDamage(world, source, amount);
    }

    @Override
    protected void dropLoot(ServerWorld world, DamageSource damageSource, boolean causedByPlayer) {
        super.dropLoot(world, damageSource, causedByPlayer);
        if (!this.isBaby() && !isTailDetached()) {
            this.dropItem(world, ModItems.ROCK_LIZARD_SCALE);
        }
    }

    @Nullable
    @Override
    public PassiveEntity createChild(ServerWorld world, PassiveEntity entity) {
        return ModEntities.ROCK_LIZARD.create(world, SpawnReason.BREEDING);
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        view.putBoolean("TailDetached", isTailDetached());
        view.putInt("TailRegrowTicks", this.tailRegrowTicks);
        view.putInt("ScaleShedCooldown", this.scaleShedCooldown);
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        setTailDetached(view.getBoolean("TailDetached", false));
        this.tailRegrowTicks = view.getInt("TailRegrowTicks", 0);
        this.scaleShedCooldown = view.getInt("ScaleShedCooldown", 5000);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_SILVERFISH_AMBIENT;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_SILVERFISH_HURT;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_SILVERFISH_DEATH;
    }

    @Override
    public float getSoundPitch() {
        return super.getSoundPitch() * 0.65F;
    }
}
