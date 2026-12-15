package com.qingning.aura_recovery.screen;

import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

/**
 * 打坐运功界面容器：
 * <ul>
 *   <li>槽位 0～2：三才辅佐灵石槽（仅允许放入精炼灵石，关闭界面时剩余灵石自动退回背包）；</li>
 *   <li>槽位 3～38：玩家背包与快捷栏。</li>
 * </ul>
 */
public class MeditationScreenHandler extends ScreenHandler {

    public static final int STONE_SLOTS = 3;

    private final Inventory stoneInventory;
    /** 灵石消耗充能进度（每 5 次运功消耗 1 颗灵石）。 */
    private int stoneCharge = 0;

    public MeditationScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(STONE_SLOTS));
    }

    public MeditationScreenHandler(int syncId, PlayerInventory playerInventory, Inventory stoneInventory) {
        super(ModScreenHandlers.MEDITATION_SCREEN_HANDLER, syncId);
        checkSize(stoneInventory, STONE_SLOTS);
        this.stoneInventory = stoneInventory;
        stoneInventory.onOpen(playerInventory.player);

        // 三才灵石槽（天/地/人）
        int[] slotXs = {36, 80, 124};
        for (int i = 0; i < STONE_SLOTS; i++) {
            this.addSlot(new Slot(stoneInventory, i, slotXs[i], 26) {
                @Override
                public boolean canInsert(ItemStack stack) {
                    return stack.getItem() instanceof SpiritStoneItem;
                }
            });
        }

        // 玩家背包 3×9
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 94 + row * 18));
            }
        }
        // 快捷栏 1×9
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 152));
        }
    }

    public Inventory stoneInventory() {
        return this.stoneInventory;
    }

    public int incrementStoneCharge() {
        this.stoneCharge++;
        return this.stoneCharge;
    }

    public void resetStoneCharge() {
        this.stoneCharge = 0;
    }

    /** 查找第一个含精炼灵石的槽位索引；无则返回 -1。 */
    public int findActiveStoneSlot() {
        for (int i = 0; i < STONE_SLOTS; i++) {
            ItemStack stack = this.stoneInventory.getStack(i);
            if (!stack.isEmpty() && stack.getItem() instanceof SpiritStoneItem) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slotIndex) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot != null && slot.hasStack()) {
            ItemStack original = slot.getStack();
            result = original.copy();
            if (slotIndex < STONE_SLOTS) {
                if (!this.insertItem(original, STONE_SLOTS, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (original.getItem() instanceof SpiritStoneItem) {
                if (!this.insertItem(original, 0, STONE_SLOTS, false)) {
                    return ItemStack.EMPTY;
                }
            } else {
                return ItemStack.EMPTY;
            }
            if (original.isEmpty()) {
                slot.setStack(ItemStack.EMPTY);
            } else {
                slot.markDirty();
            }
        }
        return result;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return player.isAlive();
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        this.dropInventory(player, this.stoneInventory);
        if (player instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
            com.qingning.aura_recovery.artifact.PlayerArtifactPoseManager.broadcastPose(
                    sp.getEntityWorld(), sp,
                    com.qingning.aura_recovery.artifact.ArtifactPoseType.NONE, 0);
        }
    }
}
