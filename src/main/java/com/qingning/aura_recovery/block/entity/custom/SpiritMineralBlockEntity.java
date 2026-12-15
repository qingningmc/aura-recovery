package com.qingning.aura_recovery.block.entity.custom;

import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.cultivation.SpiritStoneData;
import com.qingning.aura_recovery.cultivation.SpiritStoneSize;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;

/**
 * 灵石晶簇与通用灵石块共用的灵矿数据方块实体：
 * <ul>
 *   <li>自然生成且尚未绑定时，自动按所在区块灵脉决定元素色泽；</li>
 *   <li>母岩萌发或玩家放置后，锁定自身的 {@link SpiritStoneData}，移栽搬家绝不因区块变化而变色或串属性！</li>
 * </ul>
 */
public class SpiritMineralBlockEntity extends BlockEntity {

    private boolean initialized = false;
    private SpiritStoneData stoneData = SpiritStoneData.PURE_DEFAULT;

    public SpiritMineralBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPIRIT_MINERAL, pos, state);
    }

    public boolean isInitialized() {
        return this.initialized;
    }

    public SpiritStoneData getStoneData() {
        return this.stoneData;
    }

    public static SpiritStoneData chunkDefaultData(@Nullable BlockPos pos) {
        if (pos == null) {
            return SpiritStoneData.PURE_DEFAULT;
        }
        SpiritElement el = SpiritStoneData.chunkDominantElement(pos);
        return el == null
                ? SpiritStoneData.PURE_DEFAULT
                : SpiritStoneData.singleElement(SpiritStoneSize.STANDARD, PillGrade.MORTAL, el, 100);
    }

    public SpiritStoneData getEffectiveData() {
        return this.initialized ? this.stoneData : SpiritStoneData.PURE_DEFAULT;
    }

    public int getTintColor() {
        return getEffectiveData().blendColor();
    }

    /**
     * 立即写入灵矿数据（供客户端放置首帧同步预测及世界生成结构件直接定色使用，不触发服务端跨线程发包）。
     */
    public void setStoneDataImmediate(SpiritStoneData data) {
        this.initialized = true;
        this.stoneData = data == null ? SpiritStoneData.PURE_DEFAULT : data;
        markDirty();
    }

    public void setStoneData(SpiritStoneData data) {
        this.initialized = true;
        this.stoneData = data == null ? SpiritStoneData.PURE_DEFAULT : data;
        sync();
    }

    public void initFromChunk(BlockPos veinPos) {
        setStoneData(chunkDefaultData(veinPos));
    }

    public void sync() {
        markDirty();
        if (this.world != null) {
            BlockState state = getCachedState();
            this.world.updateListeners(this.pos, state, state, Block.NOTIFY_ALL | Block.REDRAW_ON_MAIN_THREAD);
        }
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        view.putBoolean("Initialized", this.initialized);
        if (this.initialized) {
            view.putInt("Grade", this.stoneData.grade().ordinal());
            view.putInt("Gold", this.stoneData.gold());
            view.putInt("Wood", this.stoneData.wood());
            view.putInt("Water", this.stoneData.water());
            view.putInt("Fire", this.stoneData.fire());
            view.putInt("Dirt", this.stoneData.dirt());
        }
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        boolean prevInit = this.initialized;
        int prevColor = getTintColor();

        this.initialized = view.getBoolean("Initialized", false);
        if (this.initialized) {
            PillGrade[] grades = PillGrade.values();
            PillGrade grade = grades[Math.clamp(view.getInt("Grade", 0), 0, grades.length - 1)];
            int g = view.getInt("Gold", 0);
            int w = view.getInt("Wood", 0);
            int wa = view.getInt("Water", 0);
            int f = view.getInt("Fire", 0);
            int d = view.getInt("Dirt", 0);
            this.stoneData = new SpiritStoneData(SpiritStoneSize.STANDARD, grade, g, w, wa, f, d);
        } else {
            this.stoneData = SpiritStoneData.PURE_DEFAULT;
        }

        if (this.world != null && this.world.isClient() && (prevInit != this.initialized || prevColor != getTintColor())) {
            BlockState state = getCachedState();
            this.world.updateListeners(this.pos, state, state, Block.NOTIFY_LISTENERS | Block.REDRAW_ON_MAIN_THREAD);
        }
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
