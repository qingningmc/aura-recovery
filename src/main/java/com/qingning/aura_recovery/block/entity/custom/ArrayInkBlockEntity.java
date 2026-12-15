package com.qingning.aura_recovery.block.entity.custom;

import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.cultivation.SpiritStoneData;
import com.qingning.aura_recovery.cultivation.SpiritStoneSize;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;

/**
 * 灵墨阵纹方块实体：
 * <ul>
 *   <li>每格方块表面存储 16×16 子像素画布（16 个 16-bit 行掩码，仅 64 字节，极速同步与持久化）；</li>
 *   <li>支持在阵纹上镶嵌 1 颗五行灵石作为「阵脚节点」，提升阵法品阶与决定属性方向；</li>
 *   <li>激活时记录关联的阵眼坐标 {@code linkedCorePos}，任一笔迹被破坏时即时通知阵眼破阵。</li>
 * </ul>
 */
public class ArrayInkBlockEntity extends BlockEntity {

    public static final int DEFAULT_INK_COLOR = 0xFFC92A22;

    private final int[] rows = new int[16];
    private int inkColor = DEFAULT_INK_COLOR;
    private boolean active = false;
    private String nodeElementId = "";
    private final DefaultedList<ItemStack> nodeStoneSlot = DefaultedList.ofSize(1, ItemStack.EMPTY);
    private @Nullable BlockPos linkedCorePos = null;

    public ArrayInkBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARRAY_INK, pos, state);
    }

    public int[] getRows() {
        return this.rows;
    }

    public int getInkColor() {
        return this.inkColor;
    }

    public boolean isActive() {
        return this.active;
    }

    public String getNodeElementId() {
        return this.nodeElementId;
    }

    public @Nullable SpiritElement getNodeElement() {
        if (this.nodeElementId == null || this.nodeElementId.isEmpty()) {
            return null;
        }
        for (SpiritElement el : SpiritElement.values()) {
            if (el.id().equals(this.nodeElementId)) {
                return el;
            }
        }
        return null;
    }

    public void setNodeElement(@Nullable SpiritElement element) {
        setNodeStone(element == null ? ItemStack.EMPTY : spiritStoneStackFor(element));
    }

    public ItemStack getNodeStone() {
        return this.nodeStoneSlot.get(0);
    }

    public boolean hasNodeStone() {
        return !this.nodeStoneSlot.get(0).isEmpty();
    }

    public void setNodeStone(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            this.nodeStoneSlot.set(0, ItemStack.EMPTY);
            this.nodeElementId = "";
        } else {
            ItemStack single = stack.copyWithCount(1);
            this.nodeStoneSlot.set(0, single);
            SpiritElement el = SpiritStoneItem.getData(single).dominantElement();
            this.nodeElementId = (el == null ? SpiritElement.WOOD : el).id();
        }
        sync();
    }

    public ItemStack takeNodeStone() {
        ItemStack taken = this.nodeStoneSlot.get(0).copy();
        this.nodeStoneSlot.set(0, ItemStack.EMPTY);
        this.nodeElementId = "";
        sync();
        return taken;
    }

    public void clearNodeStoneSilently() {
        this.nodeStoneSlot.set(0, ItemStack.EMPTY);
        this.nodeElementId = "";
    }

    @Override
    public void onBlockReplaced(BlockPos pos, BlockState oldState) {
        super.onBlockReplaced(pos, oldState);
        if (this.world != null && !this.world.isClient()) {
            ItemStack drop = this.nodeStoneSlot.get(0);
            if (!drop.isEmpty()) {
                this.nodeStoneSlot.set(0, ItemStack.EMPTY);
                this.nodeElementId = "";
                ItemScatterer.spawn(this.world, pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, drop);
            }
            BlockPos corePos = this.linkedCorePos;
            this.linkedCorePos = null;
            if (corePos != null && this.world.getBlockEntity(corePos) instanceof ArrayCoreBlockEntity core) {
                core.onInkBroken(this.world, pos);
            }
        }
    }

    public @Nullable BlockPos getLinkedCorePos() {
        return this.linkedCorePos;
    }

    public void setFormationState(boolean active, int color, @Nullable BlockPos corePos) {
        this.active = active;
        this.inkColor = active ? color : DEFAULT_INK_COLOR;
        this.linkedCorePos = active ? corePos : null;
        sync();
    }

    /**
     * 在当前 16×16 子像素画布的 (gx, gz) 处以指定笔宽落墨或拭墨（widthMode: 0=细 1px, 1=中 2~3px, 2=粗 4~5px）。
     */
    public boolean paint(int gx, int gz, int widthMode) {
        return modifyPixels(gx, gz, widthMode, true);
    }

    /**
     * 在当前 16×16 子像素画布的 (gx, gz) 处以指定笔宽擦除笔迹。
     */
    public boolean erase(int gx, int gz, int widthMode) {
        return modifyPixels(gx, gz, widthMode, false);
    }

    private boolean modifyPixels(int gx, int gz, int widthMode, boolean draw) {
        int r = Math.clamp(widthMode, 0, 2);
        boolean changed = false;
        for (int dz = -r; dz <= r; dz++) {
            int nz = gz + dz;
            if (nz < 0 || nz >= 16) {
                continue;
            }
            for (int dx = -r; dx <= r; dx++) {
                int nx = gx + dx;
                if (nx < 0 || nx >= 16) {
                    continue;
                }
                if (r == 0 || (dx * dx + dz * dz <= r * r + 1)) {
                    int bit = 1 << nx;
                    if (draw) {
                        if ((this.rows[nz] & bit) == 0) {
                            this.rows[nz] |= bit;
                            changed = true;
                        }
                    } else {
                        if ((this.rows[nz] & bit) != 0) {
                            this.rows[nz] &= ~bit;
                            changed = true;
                        }
                    }
                }
            }
        }
        if (changed) {
            sync();
        }
        return changed;
    }

    public boolean isEmpty() {
        for (int r : this.rows) {
            if ((r & 0xFFFF) != 0) {
                return false;
            }
        }
        return true;
    }

    public int countPixels() {
        int total = 0;
        for (int r : this.rows) {
            total += Integer.bitCount(r & 0xFFFF);
        }
        return total;
    }

    public boolean hasPixelInQuad(int qx, int qz) {
        int x0 = qx * 4;
        int z0 = qz * 4;
        int mask = 0xF << x0;
        for (int z = z0; z < z0 + 4; z++) {
            if ((this.rows[z] & mask) != 0) {
                return true;
            }
        }
        return false;
    }

    public static ItemStack spiritStoneStackFor(@Nullable SpiritElement el) {
        if (el == null) {
            return ItemStack.EMPTY;
        }
        return SpiritStoneItem.createStack(
                SpiritStoneData.singleElement(SpiritStoneSize.STANDARD, PillGrade.MORTAL, el, 100), 1);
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
        for (int z = 0; z < 16; z++) {
            this.rows[z] = view.getInt("r" + z, 0) & 0xFFFF;
        }
        this.inkColor = view.getInt("InkColor", DEFAULT_INK_COLOR);
        this.active = view.getBoolean("Active", false);
        this.nodeElementId = view.getString("NodeElement", "");
        this.nodeStoneSlot.clear();
        Inventories.readData(view, this.nodeStoneSlot);
        if (this.nodeStoneSlot.get(0).isEmpty() && !this.nodeElementId.isEmpty()) {
            // 兼容旧存档：仅有 NodeElement 字段时回退构造对应属性标准灵石
            SpiritElement legacy = getNodeElement();
            if (legacy != null) {
                this.nodeStoneSlot.set(0, spiritStoneStackFor(legacy));
            }
        } else if (!this.nodeStoneSlot.get(0).isEmpty() && this.nodeElementId.isEmpty()) {
            SpiritElement el = SpiritStoneItem.getData(this.nodeStoneSlot.get(0)).dominantElement();
            this.nodeElementId = (el == null ? SpiritElement.WOOD : el).id();
        }
        if (view.getBoolean("HasCore", false)) {
            this.linkedCorePos = new BlockPos(
                    view.getInt("CoreX", 0),
                    view.getInt("CoreY", 0),
                    view.getInt("CoreZ", 0)
            );
        } else {
            this.linkedCorePos = null;
        }
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        for (int z = 0; z < 16; z++) {
            view.putInt("r" + z, this.rows[z] & 0xFFFF);
        }
        view.putInt("InkColor", this.inkColor);
        view.putBoolean("Active", this.active);
        view.putString("NodeElement", this.nodeElementId);
        Inventories.writeData(view, this.nodeStoneSlot);
        if (this.linkedCorePos != null) {
            view.putBoolean("HasCore", true);
            view.putInt("CoreX", this.linkedCorePos.getX());
            view.putInt("CoreY", this.linkedCorePos.getY());
            view.putInt("CoreZ", this.linkedCorePos.getZ());
        } else {
            view.putBoolean("HasCore", false);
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
