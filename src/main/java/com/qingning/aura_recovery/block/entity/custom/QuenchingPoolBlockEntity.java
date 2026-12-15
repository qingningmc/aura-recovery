package com.qingning.aura_recovery.block.entity.custom;

import com.qingning.aura_recovery.block.custom.QuenchingPoolBlock;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.item.ModItems;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * 通用玄石灵池方块实体：
 * <ul>
 *   <li>支持双流体模式：清水/灵泉（{@link #FLUID_WATER}，用于淬火与灵泉化）与熔岩（{@link #FLUID_LAVA}，搭配 3×3×3 多方块熔炉用于丢材熔炼灵胚）；</li>
 *   <li>以毫桶（0..1000 mB）精确记录液量，连通大池液面绝对齐平；</li>
 *   <li>每 5 tick 检测池内掉落物，实现 Q 键直接丢入淬火、灵石灵泉化与岩浆熔池投料！</li>
 * </ul>
 */
public class QuenchingPoolBlockEntity extends BlockEntity {

    public static final int FLUID_EMPTY = 0;
    public static final int FLUID_WATER = 1;
    public static final int FLUID_LAVA = 2;

    public static final int DEFAULT_WATER_TINT = 0x38AEE6;
    public static final int DEFAULT_LAVA_TINT = 0xFFFFFF;
    public static final int MAX_SPIRIT_POWER = 100;
    public static final int MAX_WATER_MB = 1000;

    private int fluidType = FLUID_EMPTY;
    private int waterMb = 0;
    private int spiritPower = 0;
    private int waterTint = DEFAULT_WATER_TINT;

    public QuenchingPoolBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.QUENCHING_POOL, pos, state);
    }

    public int getFluidType() {
        return this.waterMb <= 0 ? FLUID_EMPTY : this.fluidType;
    }

    public int getWaterMb() {
        return this.waterMb;
    }

    public float getWaterFraction() {
        return Math.clamp(this.waterMb / (float) MAX_WATER_MB, 0.0F, 1.0F);
    }

    public void setFluid(int fluidType, int mb) {
        int clamped = Math.clamp(mb, 0, MAX_WATER_MB);
        int nextType = clamped <= 0 ? FLUID_EMPTY : Math.clamp(fluidType, FLUID_EMPTY, FLUID_LAVA);
        if (this.waterMb != clamped || this.fluidType != nextType) {
            this.waterMb = clamped;
            this.fluidType = nextType;
            if (this.fluidType == FLUID_EMPTY) {
                this.spiritPower = 0;
                this.waterTint = DEFAULT_WATER_TINT;
            } else if (this.fluidType == FLUID_LAVA && this.spiritPower == 0) {
                this.waterTint = DEFAULT_LAVA_TINT;
            }
            sync();
        }
    }

    public int getSpiritPower() {
        return this.spiritPower;
    }

    public int getWaterTint() {
        return this.waterTint;
    }

    public void setSpiritInfusion(int power, int tint) {
        this.spiritPower = Math.clamp(power, 0, MAX_SPIRIT_POWER);
        int fallback = this.fluidType == FLUID_LAVA ? DEFAULT_LAVA_TINT : DEFAULT_WATER_TINT;
        this.waterTint = this.spiritPower <= 0 ? fallback : (tint & 0xFFFFFF);
        sync();
    }

    public void clearInfusion() {
        int fallback = this.fluidType == FLUID_LAVA ? DEFAULT_LAVA_TINT : DEFAULT_WATER_TINT;
        if (this.spiritPower != 0 || this.waterTint != fallback) {
            this.spiritPower = 0;
            this.waterTint = fallback;
            sync();
        }
    }

    public static void tickServer(World world, BlockPos pos, BlockState state, QuenchingPoolBlockEntity be) {
        if (!(world instanceof ServerWorld sw)) {
            return;
        }
        if (be.waterMb <= 0 || be.fluidType == FLUID_EMPTY) {
            if (be.spiritPower > 0) {
                be.clearInfusion();
            }
            return;
        }
        if ((sw.getTime() + pos.asLong()) % 5 != 0) {
            return;
        }

        Box basinBox = new Box(
                pos.getX() + 0.06, pos.getY() + 0.12, pos.getZ() + 0.06,
                pos.getX() + 0.94, pos.getY() + 0.88, pos.getZ() + 0.94
        );
        List<ItemEntity> items = sw.getEntitiesByClass(ItemEntity.class, basinBox,
                e -> e.isAlive() && !e.cannotPickup() && !e.getStack().isEmpty());
        if (items.isEmpty()) {
            return;
        }

        if (be.fluidType == FLUID_WATER) {
            for (ItemEntity itemEntity : items) {
                ItemStack stack = itemEntity.getStack();
                if (stack.isOf(ModItems.HOT_SPIRIT_BLANK)) {
                    if (QuenchingPoolBlock.tryQuenchDroppedBlank(sw, pos, state, itemEntity)) {
                        return;
                    }
                } else if (stack.isOf(ModItems.SPIRIT_STONE)) {
                    if (QuenchingPoolBlock.tryInfuseDroppedSpiritStone(sw, pos, itemEntity)) {
                        return;
                    }
                }
            }
        } else if (be.fluidType == FLUID_LAVA) {
            for (ItemEntity itemEntity : items) {
                ItemStack stack = itemEntity.getStack();
                if (stack.isOf(ModItems.HOT_SPIRIT_BLANK)) {
                    if (QuenchingPoolBlock.tryReheatBlankInLava(sw, pos, itemEntity)) {
                        return;
                    }
                } else if (SpiritSmelterBlockEntity.materialTierOf(stack) > 0 || stack.isOf(ModItems.SPIRIT_STONE)) {
                    if (QuenchingPoolBlock.tryFeedLavaPoolItem(sw, pos, itemEntity)) {
                        return;
                    }
                }
            }
        }
    }

    private void sync() {
        markDirty();
        if (this.world != null) {
            BlockState state = getCachedState();
            this.world.updateListeners(this.pos, state, state, Block.NOTIFY_LISTENERS);
        }
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        this.waterMb = Math.clamp(view.getInt("WaterMb", 0), 0, MAX_WATER_MB);
        this.fluidType = Math.clamp(view.getInt("FluidType", this.waterMb > 0 ? FLUID_WATER : FLUID_EMPTY), FLUID_EMPTY, FLUID_LAVA);
        this.spiritPower = Math.clamp(view.getInt("SpiritPower", 0), 0, MAX_SPIRIT_POWER);
        int fallback = this.fluidType == FLUID_LAVA ? DEFAULT_LAVA_TINT : DEFAULT_WATER_TINT;
        this.waterTint = view.getInt("WaterTint", fallback) & 0xFFFFFF;
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        view.putInt("WaterMb", this.waterMb);
        view.putInt("FluidType", this.fluidType);
        view.putInt("SpiritPower", this.spiritPower);
        view.putInt("WaterTint", this.waterTint);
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
