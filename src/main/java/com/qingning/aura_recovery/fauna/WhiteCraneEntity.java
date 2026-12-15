package com.qingning.aura_recovery.fauna;

import com.qingning.aura_recovery.entity.ModEntities;
import com.qingning.aura_recovery.item.ModItems;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.AnimalMateGoal;
import net.minecraft.entity.ai.goal.EscapeDangerGoal;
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
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.PassiveEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * 白鹤（丹顶鹤）——栖息于云梦烟泽、桃源水畔与幽篁涧边。
 * <ul>
 *   <li>高处下落时展翼缓降，绝不摔伤；</li>
 *   <li>喜食鲜鱼（鳕鱼/鲑鱼/热带鱼）：喂食后除了繁殖，还会展翅起舞并优雅褪下一根「鹤羽」（无伤采集！）；</li>
 *   <li>平日涉水漫步时每隔数分钟亦会自然褪落鹤羽，掉落物可制「白鹤羽扇」。</li>
 * </ul>
 */
public class WhiteCraneEntity extends AnimalEntity {

    private static final TrackedData<Integer> DANCE_TICKS =
            DataTracker.registerData(WhiteCraneEntity.class, TrackedDataHandlerRegistry.INTEGER);

    private int featherShedCooldown = 6000;
    private int feedDanceCooldown = 0;

    public WhiteCraneEntity(EntityType<? extends AnimalEntity> entityType, World world) {
        super(entityType, world);
        this.featherShedCooldown = 4800 + this.random.nextInt(3600);
    }

    public static DefaultAttributeContainer.Builder createCraneAttributes() {
        return AnimalEntity.createAnimalAttributes()
                .add(EntityAttributes.MAX_HEALTH, 12.0)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.24);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(DANCE_TICKS, 0);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new EscapeDangerGoal(this, 1.35));
        this.goalSelector.add(2, new AnimalMateGoal(this, 1.0));
        this.goalSelector.add(3, new TemptGoal(this, 1.1, this::isBreedingItem, false));
        this.goalSelector.add(4, new FollowParentGoal(this, 1.1));
        this.goalSelector.add(5, new WanderAroundFarGoal(this, 0.85));
        this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 7.0F));
        this.goalSelector.add(7, new LookAroundGoal(this));
    }

    public int getDanceTicks() {
        return this.dataTracker.get(DANCE_TICKS);
    }

    public boolean isDancing() {
        return getDanceTicks() > 0;
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack.isOf(Items.COD) || stack.isOf(Items.SALMON) || stack.isOf(Items.TROPICAL_FISH);
    }

    @Override
    public void tickMovement() {
        super.tickMovement();
        // 展翅缓降
        Vec3d vel = this.getVelocity();
        if (!this.isOnGround() && vel.y < 0.0) {
            this.setVelocity(vel.x, vel.y * 0.62, vel.z);
        }
        if (!this.getEntityWorld().isClient()) {
            int dance = getDanceTicks();
            if (dance > 0) {
                this.dataTracker.set(DANCE_TICKS, dance - 1);
            }
            if (this.feedDanceCooldown > 0) {
                this.feedDanceCooldown--;
            }
            if (!this.isBaby() && this.isAlive()) {
                this.featherShedCooldown--;
                if (this.featherShedCooldown <= 0) {
                    this.featherShedCooldown = 5400 + this.random.nextInt(3600);
                    if (this.getEntityWorld() instanceof ServerWorld sw) {
                        this.dropItem(sw, ModItems.CRANE_FEATHER);
                        this.playSound(SoundEvents.ENTITY_PARROT_FLY, 0.6F, 1.15F);
                    }
                }
            }
        }
    }

    @Override
    public boolean handleFallDamage(double fallDistance, float damagePerDistance, DamageSource damageSource) {
        return false;
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (this.isBreedingItem(stack) && !this.isBaby()) {
            if (!this.getEntityWorld().isClient() && this.getEntityWorld() instanceof ServerWorld sw) {
                if (this.feedDanceCooldown <= 0) {
                    this.feedDanceCooldown = 1200; // 60 秒后可再次喂鱼起舞赠羽
                    this.dataTracker.set(DANCE_TICKS, 44);
                    this.dropItem(sw, ModItems.CRANE_FEATHER);
                    this.playSound(SoundEvents.ENTITY_PARROT_AMBIENT, 0.9F, 1.35F);
                    sw.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                            this.getX(), this.getY() + 1.1, this.getZ(), 6, 0.35, 0.3, 0.35, 0.02);
                }
            }
        }
        return super.interactMob(player, hand);
    }

    @Override
    protected void dropLoot(ServerWorld world, DamageSource damageSource, boolean causedByPlayer) {
        super.dropLoot(world, damageSource, causedByPlayer);
        if (!this.isBaby()) {
            int count = 1 + this.random.nextInt(2);
            for (int i = 0; i < count; i++) {
                this.dropItem(world, ModItems.CRANE_FEATHER);
            }
        }
    }

    @Nullable
    @Override
    public PassiveEntity createChild(ServerWorld world, PassiveEntity entity) {
        return ModEntities.WHITE_CRANE.create(world, SpawnReason.BREEDING);
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        view.putInt("FeatherShedCooldown", this.featherShedCooldown);
        view.putInt("FeedDanceCooldown", this.feedDanceCooldown);
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        this.featherShedCooldown = view.getInt("FeatherShedCooldown", 6000);
        this.feedDanceCooldown = view.getInt("FeedDanceCooldown", 0);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_PARROT_AMBIENT;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_PARROT_HURT;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_PARROT_DEATH;
    }

    @Override
    public float getSoundPitch() {
        return super.getSoundPitch() * 0.72F;
    }
}
