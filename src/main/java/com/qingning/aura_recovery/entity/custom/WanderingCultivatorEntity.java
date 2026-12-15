package com.qingning.aura_recovery.entity.custom;

import com.qingning.aura_recovery.dialogue.DialogueManager;
import com.qingning.aura_recovery.dialogue.WanderingCultivatorDialogue;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * 第一位修仙世界人形 NPC：云游散修 / 青云宗外门接引修士「清风道人」。
 * 右键即可呼出古风对话框进行交友、交易、拜师与每日请教。
 */
public class WanderingCultivatorEntity extends PathAwareEntity {

    public WanderingCultivatorEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
    }

    public static DefaultAttributeContainer.Builder createCultivatorAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, 40.0)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.28)
                .add(EntityAttributes.ATTACK_DAMAGE, 6.0)
                .add(EntityAttributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(2, new WanderAroundFarGoal(this, 0.75));
        this.goalSelector.add(3, new LookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getEntityWorld().isClient() && this.age % 18 == 0 && this.random.nextInt(3) == 0) {
            this.getEntityWorld().addParticleClient(
                    new SpiritAuraParticleEffect(0x5AE8D8),
                    this.getX() + (this.random.nextDouble() - 0.5) * 0.7,
                    this.getY() + 0.8 + this.random.nextDouble() * 0.8,
                    this.getZ() + (this.random.nextDouble() - 0.5) * 0.7,
                    0.0, 0.02, 0.0);
        }
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND) {
            return ActionResult.PASS;
        }
        if (!this.getEntityWorld().isClient() && player instanceof ServerPlayerEntity serverPlayer) {
            this.getLookControl().lookAt(player, 30.0F, 30.0F);
            DialogueManager.open(serverPlayer, WanderingCultivatorDialogue.SPEAKER_ID);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }
}
