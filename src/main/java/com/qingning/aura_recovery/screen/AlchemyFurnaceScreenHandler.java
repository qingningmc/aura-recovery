package com.qingning.aura_recovery.screen;

import com.qingning.aura_recovery.block.entity.custom.AlchemyFurnaceBlockEntity;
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
 * 炼丹炉 9 格容器逻辑：
 * 0..5 药材（3×2 格）、6 燃料（1 格）、7 成丹（1 格）、8 药渣/副产物（1 格）。
 */
public class AlchemyFurnaceScreenHandler extends ScreenHandler {

    private final Inventory inventory;
    private final PropertyDelegate propertyDelegate;

    public AlchemyFurnaceScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(AlchemyFurnaceBlockEntity.TOTAL_SLOTS), new ArrayPropertyDelegate(4));
    }

    public AlchemyFurnaceScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory, PropertyDelegate propertyDelegate) {
        super(ModScreenHandlers.ALCHEMY_FURNACE_SCREEN_HANDLER, syncId);
        checkSize(inventory, AlchemyFurnaceBlockEntity.TOTAL_SLOTS);
        this.inventory = inventory;
        this.propertyDelegate = propertyDelegate;
        inventory.onOpen(playerInventory.player);

        // 0..5: 药材 6 格 (3 列 × 2 行，位于左侧)
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new Slot(inventory, row * 3 + col, 16 + col * 20, 26 + row * 20));
            }
        }

        // 6: 燃料 1 格（中下方）
        this.addSlot(new Slot(inventory, AlchemyFurnaceBlockEntity.FUEL_SLOT, 84, 58) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return AlchemyFurnaceBlockEntity.getFuelBurnTicks(stack) > 0;
            }
        });

        // 7: 成丹槽（右上）
        this.addSlot(new Slot(inventory, AlchemyFurnaceBlockEntity.PILL_OUTPUT_SLOT, 134, 26) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return false;
            }
        });

        // 8: 药渣/副产物槽（右下）
        this.addSlot(new Slot(inventory, AlchemyFurnaceBlockEntity.DREGS_OUTPUT_SLOT, 134, 52) {
            @Override
            public boolean canInsert(ItemStack stack) {
                return false;
            }
        });

        // 玩家背包 (3×9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 96 + row * 18));
            }
        }
        // 快捷栏 (1×9)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 154));
        }

        this.addProperties(propertyDelegate);
    }

    public int getBurnTime() {
        return this.propertyDelegate.get(0);
    }

    public int getMaxBurnTime() {
        return this.propertyDelegate.get(1);
    }

    public int getProgress() {
        return this.propertyDelegate.get(2);
    }

    public int getMaxProgress() {
        return this.propertyDelegate.get(3);
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return this.inventory.canPlayerUse(player);
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        this.inventory.onClose(player);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int invSlot) {
        ItemStack newStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(invSlot);
        if (slot != null && slot.hasStack()) {
            ItemStack original = slot.getStack();
            newStack = original.copy();
            if (invSlot < AlchemyFurnaceBlockEntity.TOTAL_SLOTS) {
                if (!this.insertItem(original, AlchemyFurnaceBlockEntity.TOTAL_SLOTS, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                // 优先尝试放入燃料槽或药材槽
                if (AlchemyFurnaceBlockEntity.getFuelBurnTicks(original) > 0
                        && this.insertItem(original, AlchemyFurnaceBlockEntity.FUEL_SLOT, AlchemyFurnaceBlockEntity.FUEL_SLOT + 1, false)) {
                    // moved to fuel
                } else if (!this.insertItem(original, 0, AlchemyFurnaceBlockEntity.HERB_SLOT_COUNT, false)) {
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
}
