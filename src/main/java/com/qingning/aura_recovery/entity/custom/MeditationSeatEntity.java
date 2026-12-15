package com.qingning.aura_recovery.entity.custom;

import com.qingning.aura_recovery.block.ModBlocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * 修仙蒲团隐形打坐座椅实体：
 * <ul>
 *   <li>玩家右键蒲团后骑乘于此，客户端模型自动切换为「双盘膝 + 结印」打坐姿态；</li>
 *   <li>无碰撞、无敌、不可推动；玩家按 Shift 起身或蒲团被破坏时自动销毁，绝不残留幽灵实体。</li>
 * </ul>
 */
public class MeditationSeatEntity extends Entity {

    public MeditationSeatEntity(EntityType<?> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readCustomData(ReadView view) {
    }

    @Override
    protected void writeCustomData(WriteView view) {
    }

    @Override
    public boolean hasNoGravity() {
        return true;
    }

    @Override
    public boolean isInvisible() {
        return true;
    }

    @Override
    public Vec3d getPassengerRidingPos(Entity passenger) {
        return new Vec3d(this.getX(), this.getY() - 0.02, this.getZ());
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.getEntityWorld().isClient()) {
            BlockPos pos = this.getBlockPos();
            if (!this.hasPassengers() || !this.getEntityWorld().getBlockState(pos).isOf(ModBlocks.MEDITATION_CUSHION)) {
                this.discard();
            }
        }
    }
}
