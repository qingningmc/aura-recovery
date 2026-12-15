package com.qingning.aura_recovery.fauna;

import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.item.ModItems;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.passive.FishEntity;
import net.minecraft.entity.passive.SchoolingFishEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 锦鲤（红白 / 鎏金 / 墨纹三色 / 青玉背四色花纹）——游弋于桃源溪流、云梦烟泽与幽篁水潭。
 * <ul>
 *   <li>可用水桶直接捞取为「锦鲤水桶」，并完整保留原花色变体，放进自家庭院鱼池观赏；</li>
 *   <li>庭院水池聚养 3 条以上锦鲤时，每日临池观鱼可静心怡情（心性 +2，伴随柔和清涟粒子）。</li>
 * </ul>
 */
public class KoiFishEntity extends SchoolingFishEntity {

    public static final int PATTERN_KOHAKU = 0;      // 红白锦鲤
    public static final int PATTERN_GOLD = 1;        // 鎏金锦鲤
    public static final int PATTERN_INK_CALICO = 2;  // 墨纹三色
    public static final int PATTERN_CELADON = 3;     // 青玉背锦鲤

    private static final TrackedData<Integer> PATTERN =
            DataTracker.registerData(KoiFishEntity.class, TrackedDataHandlerRegistry.INTEGER);

    /** 记录每位玩家上次触发「观鱼怡情」的游戏日，避免刷屏。 */
    private static final Map<UUID, Long> LAST_POND_CALM_DAY = new ConcurrentHashMap<>();

    public KoiFishEntity(EntityType<? extends SchoolingFishEntity> entityType, World world) {
        super(entityType, world);
    }

    public static DefaultAttributeContainer.Builder createKoiAttributes() {
        return FishEntity.createFishAttributes()
                .add(EntityAttributes.MAX_HEALTH, 6.0);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(PATTERN, PATTERN_KOHAKU);
    }

    public int getPattern() {
        return this.dataTracker.get(PATTERN);
    }

    public void setPattern(int pattern) {
        this.dataTracker.set(PATTERN, Math.clamp(pattern, 0, 3));
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, @Nullable EntityData entityData) {
        if (spawnReason != SpawnReason.BUCKET) {
            setPattern(this.random.nextInt(4));
        }
        return super.initialize(world, difficulty, spawnReason, entityData);
    }

    @Override
    public void tick() {
        super.tick();
        // 每 5 秒由池中任意锦鲤检测一次周围是否有驻足观鱼的玩家
        if (!this.getEntityWorld().isClient() && this.age % 100 == 0 && this.isTouchingWater()
                && this.getEntityWorld() instanceof ServerWorld sw) {
            Box area = this.getBoundingBox().expand(5.0, 3.0, 5.0);
            List<ServerPlayerEntity> players = sw.getEntitiesByClass(ServerPlayerEntity.class, area, p -> !p.isSpectator());
            if (!players.isEmpty()) {
                List<KoiFishEntity> peers = sw.getEntitiesByClass(KoiFishEntity.class, this.getBoundingBox().expand(6.0, 3.0, 6.0),
                        k -> k.isAlive() && k.isTouchingWater());
                if (peers.size() >= 3) {
                    long day = sw.getTimeOfDay() / 24000L;
                    for (ServerPlayerEntity sp : players) {
                        Long last = LAST_POND_CALM_DAY.get(sp.getUuid());
                        if (last == null || last != day) {
                            LAST_POND_CALM_DAY.put(sp.getUuid(), day);
                            CultivationData.addMindState(sp, 2);
                            sp.sendMessage(Text.translatable("fauna.aura_recovery.koi.pond_calm").withColor(0xFF9EE8D8), true);
                            sw.spawnParticles(ParticleTypes.SPLASH, this.getX(), this.getY() + 0.35, this.getZ(), 8, 0.3, 0.1, 0.3, 0.02);
                        }
                    }
                }
            }
        }
    }

    @Override
    public ItemStack getBucketItem() {
        return new ItemStack(ModItems.KOI_BUCKET);
    }

    @Override
    public void copyDataToStack(ItemStack stack) {
        super.copyDataToStack(stack);
        NbtComponent.set(DataComponentTypes.BUCKET_ENTITY_DATA, stack, nbt -> nbt.putInt("KoiPattern", getPattern()));
    }

    @Override
    public void copyDataFromNbt(NbtCompound nbt) {
        super.copyDataFromNbt(nbt);
        nbt.getInt("KoiPattern").ifPresent(this::setPattern);
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        view.putInt("KoiPattern", getPattern());
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        setPattern(view.getInt("KoiPattern", PATTERN_KOHAKU));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_SALMON_AMBIENT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_SALMON_DEATH;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_SALMON_HURT;
    }

    @Override
    protected SoundEvent getFlopSound() {
        return SoundEvents.ENTITY_SALMON_FLOP;
    }

    public static void clearSessionCache() {
        LAST_POND_CALM_DAY.clear();
    }
}
