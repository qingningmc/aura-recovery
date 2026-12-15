package com.qingning.aura_recovery.kiln;

import com.qingning.aura_recovery.screen.ModScreenHandlers;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

/**
 * 宋式瓷窑 10 格容器（宽幅宋韵横卷布局）：
 * <ul>
 *   <li>0..3：4 格素胚位（左侧 2×2）；</li>
 *   <li>4：1 格釉彩/窑变添料位（中上）；</li>
 *   <li>5：1 格柴炭燃料位（中下）；</li>
 *   <li>6..9：4 格出窑成品位（右侧 2×2）；</li>
 *   <li>下方无缝承接玩家 3×9 背包 + 1×9 快捷栏。</li>
 * </ul>
 */
public class CeramicKilnScreenHandler extends ScreenHandler {

    private final Inventory inventory;
    private final PropertyDelegate properties;

    public CeramicKilnScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(CeramicKilnBlockEntity.TOTAL_SLOTS), new ArrayPropertyDelegate(8));
    }

    public CeramicKilnScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory, PropertyDelegate properties) {
        super(ModScreenHandlers.CERAMIC_KILN_SCREEN_HANDLER, syncId);
        checkSize(inventory, CeramicKilnBlockEntity.TOTAL_SLOTS);
        this.inventory = inventory;
        this.properties = properties;
        inventory.onOpen(playerInventory.player);

        // 0..3: 4 格素胚位（左侧 2×2，坐标相对 236×214 宽卷画心）
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 2; col++) {
                this.addSlot(new Slot(inventory, row * 2 + col, 24 + col * 24, 38 + row * 24));
            }
        }

        // 4: 釉彩/窑变添料位（中上方）
        this.addSlot(new Slot(inventory, CeramicKilnBlockEntity.GLAZE_SLOT, 110, 32));

        // 5: 燃料位（中下方）
        this.addSlot(new Slot(inventory, CeramicKilnBlockEntity.FUEL_SLOT, 110, 74) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return CeramicKilnBlockEntity.getFuelBurnTicks(stack) > 0;
            }
        });

        // 6..9: 4 格出窑成品位（右侧 2×2）
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 2; col++) {
                this.addSlot(new Slot(inventory, CeramicKilnBlockEntity.OUTPUT_START + row * 2 + col, 172 + col * 24, 38 + row * 24) {
                    @Override
                    public boolean canInsert(ItemStack stack) {
                        return false;
                    }
                });
            }
        }

        // 玩家背包（3×9，居中于 236 宽卷中：左起 38）
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 38 + col * 18, 124 + row * 18));
            }
        }
        // 快捷栏（1×9）
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 38 + col * 18, 182));
        }

        this.addProperties(properties);
    }

    public int getBurnTime() {
        return this.properties.get(0);
    }

    public int getMaxBurnTime() {
        return this.properties.get(1);
    }

    public int getTemperature() {
        return this.properties.get(2);
    }

    public int getSlotPercent(int slot) {
        if (slot < 0 || slot >= 4) {
            return 0;
        }
        return this.properties.get(3 + slot);
    }

    public int getDamperMode() {
        return Math.clamp(this.properties.get(7), 0, 2);
    }

    @Override
    public boolean onButtonClick(PlayerEntity player, int id) {
        if (id >= 0 && id <= 2) {
            if (this.inventory instanceof CeramicKilnBlockEntity be) {
                be.setDamperMode(id);
            } else {
                this.properties.set(7, id);
            }
            return true;
        }
        return super.onButtonClick(player, id);
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return this.inventory.canPlayerUse(player);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int invSlot) {
        ItemStack newStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(invSlot);
        if (slot != null && slot.hasStack()) {
            ItemStack original = slot.getStack();
            newStack = original.copy();
            if (invSlot < CeramicKilnBlockEntity.TOTAL_SLOTS) {
                if (!this.insertItem(original, CeramicKilnBlockEntity.TOTAL_SLOTS, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (CeramicKilnBlockEntity.getFuelBurnTicks(original) > 0) {
                    if (!this.insertItem(original, CeramicKilnBlockEntity.FUEL_SLOT, CeramicKilnBlockEntity.FUEL_SLOT + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (KilnRecipes.isValidGlaze(original)) {
                    if (!this.insertItem(original, CeramicKilnBlockEntity.GLAZE_SLOT, CeramicKilnBlockEntity.GLAZE_SLOT + 1, false)) {
                        return ItemStack.EMPTY;
                    }
                } else if (KilnRecipes.isValidInput(original)) {
                    if (!this.insertItem(original, 0, CeramicKilnBlockEntity.INPUT_COUNT, false)) {
                        return ItemStack.EMPTY;
                    }
                } else {
                    return ItemStack.EMPTY;
                }
            }
            if (original.isEmpty()) {
                slot.setStack(ItemStack.EMPTY);
            } else {
                slot.markDirty();
            }
        }
        return newStack;
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        this.inventory.onClose(player);
    }
}
