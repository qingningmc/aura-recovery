package com.qingning.aura_recovery.npc;

import com.qingning.aura_recovery.dialogue.DialogueManager;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * 九州六大特殊匠人常驻 NPC 实体：
 * <ul>
 *   <li>全部接入 YSM 规范 `.geo.json` 模型渲染管线，每个匠人拥有独立模型与贴图路径，随时可热替换 Blockbench 二次元精模；</li>
 *   <li>自带固定居所锚点（{@code homePos} + {@code tetherRadius}）：永不刷没、在工坊院落周边自在活动，偏离过远自动漫步回院，
 *       天然适配未来各州出生点大型主城/工坊基地；</li>
 *   <li>右键展开四维情境动态对话（感知玩家修为、世界灵潮纪元、实时昼夜天气与所在群系）并接入通用委托悬赏系统！</li>
 * </ul>
 */
public class ArtisanNpcEntity extends PathAwareEntity {

    private static final TrackedData<String> ARTISAN_ID =
            DataTracker.registerData(ArtisanNpcEntity.class, TrackedDataHandlerRegistry.STRING);
    private static final TrackedData<Integer> WAVE_TICKS =
            DataTracker.registerData(ArtisanNpcEntity.class, TrackedDataHandlerRegistry.INTEGER);

    private BlockPos homePos = null;
    private int tetherRadius = 14;

    public ArtisanNpcEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
        this.setPersistent();
    }

    public static DefaultAttributeContainer.Builder createArtisanAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, 60.0)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.25)
                .add(EntityAttributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(ARTISAN_ID, ArtisanProfile.CHAI_YAN.id());
        builder.add(WAVE_TICKS, 0);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new ReturnToWorkshopGoal(this));
        this.goalSelector.add(2, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(3, new WanderAroundFarGoal(this, 0.65));
        this.goalSelector.add(4, new LookAroundGoal(this));
    }

    public ArtisanProfile getProfile() {
        return ArtisanProfile.byId(this.dataTracker.get(ARTISAN_ID));
    }

    public void setProfile(ArtisanProfile profile) {
        ArtisanProfile safe = profile == null ? ArtisanProfile.CHAI_YAN : profile;
        this.dataTracker.set(ARTISAN_ID, safe.id());
        this.setCustomName(Text.literal(safe.realName() + " · " + safe.nickname()));
        this.setCustomNameVisible(true);
    }

    public void setHomeAnchor(BlockPos pos, int radius) {
        this.homePos = pos.toImmutable();
        this.tetherRadius = Math.clamp(radius, 4, 48);
    }

    public BlockPos getHomePos() {
        return this.homePos;
    }

    public int getTetherRadius() {
        return this.tetherRadius;
    }

    public int getWaveTicks() {
        return this.dataTracker.get(WAVE_TICKS);
    }

    @Override
    public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, @Nullable EntityData entityData) {
        if (this.homePos == null) {
            this.homePos = this.getBlockPos().toImmutable();
        }
        // 按生成所在群系自动匹配对应九州匠人（便于自然刷出或刷怪蛋测试）
        var biomeKey = world.getBiome(this.getBlockPos()).getKey().orElse(null);
        if (biomeKey != null) {
            for (ArtisanProfile p : ArtisanProfile.values()) {
                if (p.homeBiome().equals(biomeKey)) {
                    setProfile(p);
                    break;
                }
            }
        }
        if (this.getCustomName() == null) {
            setProfile(getProfile());
        }
        return super.initialize(world, difficulty, spawnReason, entityData);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.getEntityWorld().isClient()) {
            if (this.homePos == null) {
                this.homePos = this.getBlockPos().toImmutable();
            }
            int wave = getWaveTicks();
            if (wave > 0) {
                this.dataTracker.set(WAVE_TICKS, wave - 1);
            }
            // 常驻 NPC 缓慢回血，避免野外偶发跌落误伤
            if (this.age % 60 == 0 && this.getHealth() < this.getMaxHealth()) {
                this.heal(2.0F);
            }
            // 若被意外推挤离工坊极远，安全瞬步回院落
            if (this.age % 100 == 0 && this.homePos != null && this.squaredDistanceTo(this.homePos.getX() + 0.5, this.homePos.getY(), this.homePos.getZ() + 0.5) > 48.0 * 48.0) {
                this.refreshPositionAndAngles(this.homePos.getX() + 0.5, this.homePos.getY(), this.homePos.getZ() + 0.5, this.getYaw(), 0.0F);
            }
        }
    }

    @Override
    protected void applyDamage(ServerWorld world, DamageSource source, float amount) {
        // 保护常驻剧情匠人免受怪物误杀（仅创造模式玩家或虚空可清除）
        if (source.getAttacker() instanceof PlayerEntity p && p.isCreative()) {
            super.applyDamage(world, source, amount);
            return;
        }
        if (source.isOf(net.minecraft.entity.damage.DamageTypes.OUT_OF_WORLD)) {
            super.applyDamage(world, source, amount);
        }
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND) {
            return ActionResult.PASS;
        }
        if (!this.getEntityWorld().isClient() && player instanceof ServerPlayerEntity sp) {
            this.getLookControl().lookAt(player, 30.0F, 30.0F);
            this.dataTracker.set(WAVE_TICKS, 22);
            DialogueManager.open(sp, getProfile().speakerId());
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    protected void writeCustomData(WriteView view) {
        super.writeCustomData(view);
        view.putString("ArtisanId", getProfile().id());
        if (this.homePos != null) {
            view.putInt("HomeX", this.homePos.getX());
            view.putInt("HomeY", this.homePos.getY());
            view.putInt("HomeZ", this.homePos.getZ());
        }
        view.putInt("TetherRadius", this.tetherRadius);
    }

    @Override
    protected void readCustomData(ReadView view) {
        super.readCustomData(view);
        setProfile(ArtisanProfile.byId(view.getString("ArtisanId", ArtisanProfile.CHAI_YAN.id())));
        int hx = view.getInt("HomeX", Integer.MIN_VALUE);
        int hy = view.getInt("HomeY", Integer.MIN_VALUE);
        int hz = view.getInt("HomeZ", Integer.MIN_VALUE);
        if (hx != Integer.MIN_VALUE && hy != Integer.MIN_VALUE && hz != Integer.MIN_VALUE) {
            this.homePos = new BlockPos(hx, hy, hz);
        }
        this.tetherRadius = view.getInt("TetherRadius", 14);
    }

    /** 偏离固定工坊范围时，悠然散步返回居所锚点。 */
    private static final class ReturnToWorkshopGoal extends Goal {
        private final ArtisanNpcEntity npc;

        ReturnToWorkshopGoal(ArtisanNpcEntity npc) {
            this.npc = npc;
            this.setControls(EnumSet.of(Control.MOVE));
        }

        @Override
        public boolean canStart() {
            BlockPos home = npc.getHomePos();
            if (home == null) {
                return false;
            }
            double r = npc.getTetherRadius();
            return npc.squaredDistanceTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5) > r * r;
        }

        @Override
        public boolean shouldContinue() {
            BlockPos home = npc.getHomePos();
            if (home == null || npc.getNavigation().isIdle()) {
                return false;
            }
            double halfR = Math.max(3.0, npc.getTetherRadius() * 0.45);
            return npc.squaredDistanceTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5) > halfR * halfR;
        }

        @Override
        public void start() {
            BlockPos home = npc.getHomePos();
            if (home != null) {
                npc.getNavigation().startMovingTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 0.85);
            }
        }
    }
}
