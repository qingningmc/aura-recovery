package com.qingning.aura_recovery.vase;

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
import net.minecraft.util.math.BlockPos;

/**
 * 雅室插花容器：
 * <ul>
 *   <li>槽 0..2：三才花位（主枝 / 客枝 / 衬花），严格校验仅限植物类放入，每槽上限 1；</li>
 *   <li>槽 3..38：玩家行囊 3×9 + 快捷栏 1×9，优雅排布于右侧宣纸卷轴面板下半部；</li>
 *   <li>通过 {@link #onButtonClick} 实时微调三支花枝的高低、倾角与 8 向旋转。</li>
 * </ul>
 */
public class FlowerVaseScreenHandler extends ScreenHandler {

    public static final int PANEL_W = 216;
    public static final int PANEL_H = 260;

    private final Inventory vaseInventory;
    private final PropertyDelegate properties;
    private final BlockPos vasePos;

    /** 客户端扩展工厂构造器。 */
    public FlowerVaseScreenHandler(int syncId, PlayerInventory playerInventory, FlowerVaseOpenData data) {
        this(syncId, playerInventory, new SimpleInventory(FlowerVaseBlockEntity.SLOT_COUNT),
                new ArrayPropertyDelegate(FlowerVaseBlockEntity.PROP_COUNT), data.pos());
    }

    /** 服务端完整构造器。 */
    public FlowerVaseScreenHandler(int syncId, PlayerInventory playerInventory, Inventory vaseInventory,
                                   PropertyDelegate properties, BlockPos vasePos) {
        super(ModScreenHandlers.FLOWER_VASE_SCREEN_HANDLER, syncId);
        checkSize(vaseInventory, FlowerVaseBlockEntity.SLOT_COUNT);
        checkDataCount(properties, FlowerVaseBlockEntity.PROP_COUNT);
        this.vaseInventory = vaseInventory;
        this.properties = properties;
        this.vasePos = vasePos;
        addProperties(properties);

        // 三才花位槽（纵向排布于宣纸卷轴上半部左侧，右侧留给高低/倾角/旋转微调）
        int[] slotY = {42, 74, 106};
        for (int i = 0; i < FlowerVaseBlockEntity.SLOT_COUNT; i++) {
            addSlot(new PlantOnlySlot(vaseInventory, i, 24, slotY[i]));
        }

        // 玩家行囊 3×9（面板下半部，精致居中于 216px 卷轴宽内：x = 27..189）
        int invX = 27;
        int invY = 158;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, invX + col * 18, invY + row * 18));
            }
        }
        // 玩家快捷栏 1×9
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, invX + col * 18, invY + 58));
        }
    }

    public BlockPos getVasePos() {
        return this.vasePos;
    }

    public int getHeightOffset(int slot) {
        return this.properties.get(slot);
    }

    public int getTiltStep(int slot) {
        return this.properties.get(3 + slot);
    }

    public int getYawStep(int slot) {
        return this.properties.get(6 + slot);
    }

    @Override
    public boolean onButtonClick(PlayerEntity player, int id) {
        if (id < 0 || id >= FlowerVaseBlockEntity.SLOT_COUNT * 6) {
            return false;
        }
        int slot = id / 6;
        int action = id % 6;
        if (this.vaseInventory instanceof FlowerVaseBlockEntity be) {
            switch (action) {
                case 0 -> be.adjustHeight(slot, -1);
                case 1 -> be.adjustHeight(slot, 1);
                case 2 -> be.adjustTilt(slot, -1);
                case 3 -> be.adjustTilt(slot, 1);
                case 4 -> be.adjustYaw(slot, -1);
                case 5 -> be.adjustYaw(slot, 1);
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return this.vaseInventory.canPlayerUse(player);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slotIndex) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        result = stack.copy();

        if (slotIndex < FlowerVaseBlockEntity.SLOT_COUNT) {
            // 从花瓶取出回背包
            if (!insertItem(stack, FlowerVaseBlockEntity.SLOT_COUNT, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            // 仅植物类可 Shift 快速插入花瓶（每槽只收 1 株）
            if (!FlowerVasePlantValidator.isValidPlant(stack)) {
                return ItemStack.EMPTY;
            }
            boolean placed = false;
            for (int i = 0; i < FlowerVaseBlockEntity.SLOT_COUNT; i++) {
                Slot target = this.slots.get(i);
                if (!target.hasStack()) {
                    target.setStack(stack.split(1));
                    placed = true;
                    break;
                }
            }
            if (!placed) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.setStack(ItemStack.EMPTY);
        } else {
            slot.markDirty();
        }
        return result;
    }

    private static class PlantOnlySlot extends Slot {
        PlantOnlySlot(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean canInsert(ItemStack stack) {
            return FlowerVasePlantValidator.isValidPlant(stack);
        }

        @Override
        public int getMaxItemCount() {
            return 1;
        }
    }
}
