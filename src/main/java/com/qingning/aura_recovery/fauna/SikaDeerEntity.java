package com.qingning.aura_recovery.fauna;

import com.qingning.aura_recovery.entity.ModEntities;
import com.qingning.aura_recovery.item.ModItems;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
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
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * 梅花鹿——栖息于桃源、幽篁古林、沧溟松涛与幽雾古柏林。
 * <ul>
 *   <li>性情温顺警觉：玩家疾跑靠近时会轻跃逃离，但潜行或手持桃子/小麦靠近则会安然停步；</li>
 *   <li>成年带角公鹿可用原版「刷子」轻刷获得自然脱落的「梅花鹿角」（约 6 分钟后重新长出新角，亦会随时间自然脱落）；</li>
 *   <li>鹿角可调配「鹿茸养元膏」，掉落生鹿肉可炙烤为高饱食度的「烤鹿肉」。</li>
 * </ul>
 */
public class SikaDeerEntity extends AnimalEntity {

    private static final TrackedData<Boolean> HAS_ANTLERS =
            DataTracker.registerData(SikaDeerEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private int antlerRegrowTicks = 0;

    public SikaDeerEntity(EntityType<? extends AnimalEntity> entityType, World world) {
        super(entityType, world);
    }

    public static DefaultAttributeContainer.Builder createDeerAttributes() {
        return AnimalEntity.createAnimalAttributes()
                .add(EntityAttributes.MAX_HEALTH, 16.0)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.27);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(HAS_ANTLERS, true);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new EscapeDangerGoal(this, 1.55));
        this.goalSelector.add(2, new FleeEntityGoal<>(this, PlayerEntity.class, 7.5F, 1.25, 1.55,
                entity -> entity instanceof PlayerEntity p
                        && !p.isCreative()
                        && !p.isSpectator()
                        && !p.isSneaking()
                        && p.isSprinting()
                        && !isBreedingItem(p.getMainHandStack())
                        && !isBreedingItem(p.getOffHandStack())));
        this.goalSelector.add(3, new AnimalMateGoal(this, 1.0));
        this.goalSelector.add(4, new TemptGoal(this, 1.05, this::isBreedingItem, true));
        this.goalSelector.add(5, new FollowParentGoal(this, 1.15));
        this.goalSelector.add(6, new WanderAroundFarGoal(this, 0.9));
        this.goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(8, new LookAroundGoal(this));
    }

    public boolean hasAntlers() {
        return !this.isBaby() && this.dataTracker.get(HAS_ANTLERS);
    }

    public void setHasAntlers(boolean antlers) {
        this.dataTracker.set(HAS_ANTLERS, antlers);
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, @Nullable EntityData entityData) {
        this.setHasAntlers(this.random.nextFloat() < 0.65F);
        return super.initialize(world, difficulty, spawnReason, entityData);
    }

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return stack.isOf(ModItems.PEACH) || stack.isOf(Items.WHEAT) || stack.isOf(Items.APPLE);
    }

    @Override
    public void tickMovement() {
        super.tickMovement();
        if (!this.getEntityWorld().isClient() && !this.isBaby()) {
            if (!this.dataTracker.get(HAS_ANTLERS) && this.antlerRegrowTicks > 0) {
                this.antlerRegrowTicks--;
                if (this.antlerRegrowTicks <= 0) {
                    this.setHasAntlers(true);
                }
            }
        }
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (stack.isOf(Items.BRUSH) && this.hasAntlers()) {
            if (!this.getEntityWorld().isClient() && this.getEntityWorld() instanceof ServerWorld sw) {
                this.setHasAntlers(false);
                this.antlerRegrowTicks = 7200; // 6 分钟后再生鹿角
                this.dropItem(sw, ModItems.DEER_ANTLER);
                this.playSound(SoundEvents.ITEM_BRUSH_BRUSHING_GENERIC, 1.0F, 1.05F);
                sw.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                        this.getX(), this.getY() + 1.2, this.getZ(), 5, 0.3, 0.25, 0.3, 0.02);
                stack.damage(1, player, hand == Hand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            }
            return ActionResult.SUCCESS;
        }
        return super.interactMob(player, hand);
    }

    @Override
    protected void dropLoot(ServerWorld world, DamageSource damageSource, boolean causedByPlayer) {
        super.dropLoot(world, damageSource, causedByPlayer);
        if (!this.isBaby()) {
            int meat = 1 + this.random.nextInt(2);
            for (int i = 0; i < meat; i++) {
                this.dropItem(world, this.isOnFire() ? ModItems.COOKED_VENISON : ModItems.RAW_VENISON);
            }
            if (this.random.nextBoolean()) {
                this.dropItem(world, Items.LEATHER);
            }
            if (this.hasAntlers()) {
                this.dropItem(world, ModItems.DEER_ANTLER);
            }
        }
    }

    @Nullable
    @Override
    public PassiveEntity createChild(ServerWorld world, PassiveEntity entity) {
        return ModEntities.SIKA_DEER.create(world, SpawnReason.BREEDING);
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        view.putBoolean("HasAntlers", this.dataTracker.get(HAS_ANTLERS));
        view.putInt("AntlerRegrowTicks", this.antlerRegrowTicks);
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        this.setHasAntlers(view.getBoolean("HasAntlers", true));
        this.antlerRegrowTicks = view.getInt("AntlerRegrowTicks", 0);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_GOAT_AMBIENT;
    }

    @Nullable
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_GOAT_HURT;
    }

    @Nullable
    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_GOAT_DEATH;
    }

    @Override
    public float getSoundPitch() {
        return super.getSoundPitch() * 1.18F;
    }
}
