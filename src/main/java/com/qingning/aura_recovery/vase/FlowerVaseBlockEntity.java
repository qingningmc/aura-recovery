package com.qingning.aura_recovery.vase;

import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;

/**
 * 花瓶方块实体：
 * <ul>
 *   <li>3 槽花材（0 = 主枝，1 = 客枝，2 = 衬花），严格校验仅限植物类入瓶；</li>
 *   <li>每槽独立记录高低（-3..+3）、倾角（-4..+4）与朝向（0..7 × 45°）；</li>
 *   <li>每次插花或调整姿势即刻同步客户端，使左侧特写镜头里的 3D 花枝丝滑实时响应。</li>
 * </ul>
 */
public class FlowerVaseBlockEntity extends BlockEntity
        implements Inventory, ExtendedScreenHandlerFactory<FlowerVaseOpenData> {

    public static final int SLOT_COUNT = 3;
    public static final int PROP_COUNT = 9; // 3×(height, tilt, yaw)

    public static final int MIN_HEIGHT = -3;
    public static final int MAX_HEIGHT = 3;
    public static final int MIN_TILT = -4;
    public static final int MAX_TILT = 4;

    private final DefaultedList<ItemStack> items = DefaultedList.ofSize(SLOT_COUNT, ItemStack.EMPTY);
    private final int[] heightOffsets = {0, -1, -2};
    private final int[] tiltSteps = {0, 2, -2};
    private final int[] yawSteps = {0, 2, 5};

    private final PropertyDelegate properties = new PropertyDelegate() {
        @Override
        public int get(int index) {
            if (index >= 0 && index < 3) return heightOffsets[index];
            if (index >= 3 && index < 6) return tiltSteps[index - 3];
            if (index >= 6 && index < 9) return yawSteps[index - 6];
            return 0;
        }

        @Override
        public void set(int index, int value) {
            if (index >= 0 && index < 3) heightOffsets[index] = Math.clamp(value, MIN_HEIGHT, MAX_HEIGHT);
            else if (index >= 3 && index < 6) tiltSteps[index - 3] = Math.clamp(value, MIN_TILT, MAX_TILT);
            else if (index >= 6 && index < 9) yawSteps[index - 6] = Math.floorMod(value, 8);
        }

        @Override
        public int size() {
            return PROP_COUNT;
        }
    };

    public FlowerVaseBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FLOWER_VASE, pos, state);
    }

    public int getHeightOffset(int slot) {
        return (slot >= 0 && slot < SLOT_COUNT) ? this.heightOffsets[slot] : 0;
    }

    public int getTiltStep(int slot) {
        return (slot >= 0 && slot < SLOT_COUNT) ? this.tiltSteps[slot] : 0;
    }

    public int getYawStep(int slot) {
        return (slot >= 0 && slot < SLOT_COUNT) ? this.yawSteps[slot] : 0;
    }

    public void adjustHeight(int slot, int delta) {
        if (slot < 0 || slot >= SLOT_COUNT) return;
        this.heightOffsets[slot] = Math.clamp(this.heightOffsets[slot] + delta, MIN_HEIGHT, MAX_HEIGHT);
        syncToClient();
    }

    public void adjustTilt(int slot, int delta) {
        if (slot < 0 || slot >= SLOT_COUNT) return;
        this.tiltSteps[slot] = Math.clamp(this.tiltSteps[slot] + delta, MIN_TILT, MAX_TILT);
        syncToClient();
    }

    public void adjustYaw(int slot, int delta) {
        if (slot < 0 || slot >= SLOT_COUNT) return;
        this.yawSteps[slot] = Math.floorMod(this.yawSteps[slot] + delta, 8);
        syncToClient();
    }

    public FlowerVaseStyle getVaseStyle() {
        BlockState bs = getCachedState();
        if (bs.getBlock() instanceof FlowerVaseBlock fb) {
            return fb.style();
        }
        return FlowerVaseStyle.CELADON;
    }

    private void updateLitState() {
        if (this.world == null || this.world.isClient()) {
            return;
        }
        boolean shouldLit = false;
        for (ItemStack s : this.items) {
            if (FlowerVasePlantValidator.isLuminousPlant(s)) {
                shouldLit = true;
                break;
            }
        }
        BlockState bs = getCachedState();
        if (bs.contains(FlowerVaseBlock.LIT) && bs.get(FlowerVaseBlock.LIT) != shouldLit) {
            this.world.setBlockState(this.pos, bs.with(FlowerVaseBlock.LIT, shouldLit), 3);
        }
    }

    private void syncToClient() {
        markDirty();
        updateLitState();
        if (this.world != null && !this.world.isClient()) {
            this.world.updateListeners(this.pos, getCachedState(), getCachedState(), 3);
        }
    }

    // ---------- Inventory ----------

    @Override
    public int size() {
        return SLOT_COUNT;
    }

    @Override
    public int getMaxCountPerStack() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack s : this.items) {
            if (!s.isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getStack(int slot) {
        return (slot >= 0 && slot < SLOT_COUNT) ? this.items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        ItemStack res = Inventories.splitStack(this.items, slot, amount);
        if (!res.isEmpty()) {
            syncToClient();
        }
        return res;
    }

    @Override
    public ItemStack removeStack(int slot) {
        ItemStack res = Inventories.removeStack(this.items, slot);
        if (!res.isEmpty()) {
            syncToClient();
        }
        return res;
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SLOT_COUNT) return;
        if (!stack.isEmpty() && !FlowerVasePlantValidator.isValidPlant(stack)) {
            return;
        }
        this.items.set(slot, stack);
        if (stack.getCount() > getMaxCountPerStack()) {
            stack.setCount(getMaxCountPerStack());
        }
        syncToClient();
    }

    @Override
    public boolean isValid(int slot, ItemStack stack) {
        return slot >= 0 && slot < SLOT_COUNT && FlowerVasePlantValidator.isValidPlant(stack);
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        return Inventory.canPlayerUse(this, player);
    }

    @Override
    public void clear() {
        this.items.clear();
        syncToClient();
    }

    // ---------- ScreenHandlerFactory ----------

    @Override
    public Text getDisplayName() {
        return Text.literal(getVaseStyle().displayName() + " · 插花");
    }

    @Override
    public FlowerVaseOpenData getScreenOpeningData(ServerPlayerEntity player) {
        return new FlowerVaseOpenData(this.pos);
    }

    @Override
    public @Nullable ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        return new FlowerVaseScreenHandler(syncId, playerInventory, this, this.properties, this.pos);
    }

    // ---------- Persistence & Client Sync ----------

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        Inventories.writeData(view, this.items);
        for (int i = 0; i < SLOT_COUNT; i++) {
            view.putInt("H" + i, this.heightOffsets[i]);
            view.putInt("T" + i, this.tiltSteps[i]);
            view.putInt("Y" + i, this.yawSteps[i]);
        }
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        this.items.clear();
        Inventories.readData(view, this.items);
        int[] defH = {0, -1, -2};
        int[] defT = {0, 2, -2};
        int[] defY = {0, 2, 5};
        for (int i = 0; i < SLOT_COUNT; i++) {
            this.heightOffsets[i] = Math.clamp(view.getInt("H" + i, defH[i]), MIN_HEIGHT, MAX_HEIGHT);
            this.tiltSteps[i] = Math.clamp(view.getInt("T" + i, defT[i]), MIN_TILT, MAX_TILT);
            this.yawSteps[i] = Math.floorMod(view.getInt("Y" + i, defY[i]), 8);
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
