package com.qingning.aura_recovery.incense;

import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * 宣德篆香炉方块实体：承载压印好的「篆香」，在宽阔 10×10 灰床上沿 9×9 纹路循序慢燃、移动火星、袅袅生烟并向周身 10 格散发香韵。
 */
public class SealIncenseBurnerBlockEntity extends BlockEntity {

    public static final double BED_MIN = 3.3 / 16.0;
    public static final double BED_SPAN = 9.4 / 16.0;
    public static final double BED_Y = 7.25 / 16.0;

    private boolean hasSeal = false;
    private String patternId = IncensePattern.HUIWEN.id();
    private String scentId = IncenseScent.CYPRESS.id();
    private int quality = 2;
    private int burnTick = 0;
    private int totalBurnTicks = 3600;
    private boolean burning = false;

    public SealIncenseBurnerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SEAL_INCENSE_BURNER, pos, state);
    }

    public boolean hasSeal() {
        return this.hasSeal;
    }

    public IncensePattern pattern() {
        return IncensePattern.byId(this.patternId);
    }

    public IncenseScent scent() {
        return IncenseScent.byId(this.scentId);
    }

    public int quality() {
        return this.quality;
    }

    public int burnTick() {
        return this.burnTick;
    }

    public int totalBurnTicks() {
        return Math.max(1, this.totalBurnTicks);
    }

    public boolean isBurning() {
        return this.burning;
    }

    public float burnProgress() {
        if (!this.hasSeal) {
            return 0.0F;
        }
        return Math.clamp(this.burnTick / (float) totalBurnTicks(), 0.0F, 1.0F);
    }

    public int currentEmberIndex() {
        List<int[]> path = pattern().orderedCells();
        if (path.isEmpty()) {
            return 0;
        }
        return Math.clamp((int) (burnProgress() * path.size()), 0, path.size() - 1);
    }

    public Vec3d getEmberWorldPos() {
        List<int[]> path = pattern().orderedCells();
        if (path.isEmpty()) {
            return new Vec3d(this.pos.getX() + 0.5, this.pos.getY() + BED_Y + 0.03, this.pos.getZ() + 0.5);
        }
        int[] cell = path.get(currentEmberIndex());
        double step = BED_SPAN / IncensePattern.GRID_SIZE;
        double lx = BED_MIN + (cell[0] + 0.5) * step;
        double lz = BED_MIN + (cell[1] + 0.5) * step;
        return new Vec3d(this.pos.getX() + lx, this.pos.getY() + BED_Y + 0.03, this.pos.getZ() + lz);
    }

    public void insertSeal(SealIncenseData data) {
        this.hasSeal = true;
        this.patternId = data.patternId();
        this.scentId = data.scentId();
        this.quality = Math.clamp(data.quality(), 1, 3);
        this.burnTick = 0;
        this.totalBurnTicks = 1200 * (this.quality + 1);
        this.burning = false;
        updateBlockStateAndSync();
    }

    public boolean toggleBurning() {
        if (!this.hasSeal) {
            return false;
        }
        this.burning = !this.burning;
        updateBlockStateAndSync();
        return this.burning;
    }

    public static void serverTick(World world, BlockPos pos, BlockState state, SealIncenseBurnerBlockEntity be) {
        if (!(world instanceof ServerWorld sw) || !be.hasSeal || !be.burning) {
            return;
        }
        be.burnTick++;

        if (be.burnTick % 8 == 0) {
            Vec3d ember = be.getEmberWorldPos();
            sw.spawnParticles(ParticleTypes.SMOKE, ember.x, ember.y + 0.02, ember.z, 1, 0.01, 0.01, 0.01, 0.006);
            if (be.burnTick % 16 == 0) {
                sw.spawnParticles(new SpiritAuraParticleEffect(be.scent().smokeColor()),
                        ember.x, ember.y + 0.04, ember.z, 1, 0.02, 0.02, 0.02, 0.01);
            }
        }

        if (be.burnTick % 40 == 0) {
            Box area = new Box(pos).expand(10.0);
            IncenseScent scent = be.scent();
            for (ServerPlayerEntity player : sw.getEntitiesByClass(ServerPlayerEntity.class, area, p -> !p.isSpectator())) {
                scent.applyAuraPulse(player, be.quality);
            }
        }

        if (be.burnTick % 20 == 0) {
            be.sync();
        }

        if (be.burnTick >= be.totalBurnTicks) {
            be.hasSeal = false;
            be.burning = false;
            be.burnTick = 0;
            sw.playSound(null, pos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.35F, 1.3F);
            be.updateBlockStateAndSync();
        }
    }

    public static void clientTick(World world, BlockPos pos, BlockState state, SealIncenseBurnerBlockEntity be) {
        if (be.hasSeal && be.burning && be.burnTick < be.totalBurnTicks) {
            be.burnTick++;
        }
    }

    private void updateBlockStateAndSync() {
        if (this.world != null) {
            BlockState cur = this.world.getBlockState(this.pos);
            if (cur.getBlock() instanceof SealIncenseBurnerBlock) {
                BlockState next = cur.with(SealIncenseBurnerBlock.LIT, this.hasSeal && this.burning);
                if (next != cur) {
                    this.world.setBlockState(this.pos, next, Block.NOTIFY_ALL);
                }
            }
        }
        sync();
    }

    private void sync() {
        markDirty();
        if (this.world != null) {
            BlockState state = this.world.getBlockState(this.pos);
            this.world.updateListeners(this.pos, state, state, Block.NOTIFY_ALL);
        }
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        this.hasSeal = view.getBoolean("HasSeal", false);
        this.patternId = view.getString("Pattern", IncensePattern.HUIWEN.id());
        this.scentId = view.getString("Scent", IncenseScent.CYPRESS.id());
        this.quality = Math.clamp(view.getInt("Quality", 2), 1, 3);
        this.burnTick = Math.max(0, view.getInt("BurnTick", 0));
        this.totalBurnTicks = Math.max(1, view.getInt("TotalBurnTicks", 3600));
        this.burning = view.getBoolean("Burning", false);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        view.putBoolean("HasSeal", this.hasSeal);
        view.putString("Pattern", this.patternId);
        view.putString("Scent", this.scentId);
        view.putInt("Quality", this.quality);
        view.putInt("BurnTick", this.burnTick);
        view.putInt("TotalBurnTicks", this.totalBurnTicks);
        view.putBoolean("Burning", this.burning);
    }

    @Override
    public @Nullable Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        return createNbt(registries);
    }
}
