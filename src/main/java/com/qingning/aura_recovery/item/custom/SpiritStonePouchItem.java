package com.qingning.aura_recovery.item.custom;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 灵石袋（27 格修仙专属收纳袋，彻底解决多样灵石占背包问题）：
 * <ul>
 *   <li>右键：打开 27 格灵石袋界面，仅可收纳各类灵石（自动持久化到物品组件）；</li>
 *   <li>潜行右键：一键将背包内所有灵石自动归袋并合并堆叠！</li>
 * </ul>
 */
public class SpiritStonePouchItem extends Item {

    public static final int SLOT_COUNT = 27;

    public SpiritStonePouchItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack pouchStack = user.getStackInHand(hand);
        if (user.isSneaking()) {
            if (!world.isClient()) {
                int moved = vacuumSpiritStones(user.getInventory(), pouchStack);
                if (moved > 0) {
                    world.playSound(null, user.getX(), user.getY(), user.getZ(),
                            SoundEvents.ITEM_BUNDLE_INSERT, SoundCategory.PLAYERS, 0.8F, 1.25F);
                    user.sendMessage(Text.translatable("item.aura_recovery.spirit_stone_pouch.vacuumed", moved), true);
                } else {
                    user.sendMessage(Text.translatable("item.aura_recovery.spirit_stone_pouch.vacuum_none"), true);
                }
            }
            return ActionResult.SUCCESS;
        }

        if (!world.isClient()) {
            PouchInventory inv = new PouchInventory(pouchStack);
            user.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (syncId, playerInv, player) -> GenericContainerScreenHandler.createGeneric9x3(syncId, playerInv, inv),
                    pouchStack.getName()
            ));
            world.playSound(null, user.getX(), user.getY(), user.getZ(),
                    SoundEvents.ITEM_BUNDLE_DROP_CONTENTS, SoundCategory.PLAYERS, 0.5F, 1.2F);
        }
        return ActionResult.SUCCESS;
    }

    private static int vacuumSpiritStones(PlayerInventory playerInv, ItemStack pouchStack) {
        PouchInventory pouch = new PouchInventory(pouchStack);
        int movedTotal = 0;

        for (int i = 0; i < 36; i++) {
            ItemStack s = playerInv.getStack(i);
            if (s.isEmpty() || s == pouchStack || !(s.getItem() instanceof SpiritStoneItem)) {
                continue;
            }
            int before = s.getCount();
            ItemStack remaining = insertIntoPouch(pouch, s.copy());
            int moved = before - remaining.getCount();
            if (moved > 0) {
                movedTotal += moved;
                playerInv.setStack(i, remaining);
            }
        }

        if (movedTotal > 0) {
            pouch.saveToStack();
            playerInv.markDirty();
        }
        return movedTotal;
    }

    private static ItemStack insertIntoPouch(PouchInventory pouch, ItemStack toInsert) {
        // 先尝试与已有同款灵石合并堆叠
        for (int i = 0; i < SLOT_COUNT && !toInsert.isEmpty(); i++) {
            ItemStack slot = pouch.getStack(i);
            if (!slot.isEmpty() && ItemStack.areItemsAndComponentsEqual(slot, toInsert)
                    && slot.getCount() < slot.getMaxCount()) {
                int space = slot.getMaxCount() - slot.getCount();
                int transfer = Math.min(space, toInsert.getCount());
                slot.increment(transfer);
                toInsert.decrement(transfer);
            }
        }
        // 再放入空格
        for (int i = 0; i < SLOT_COUNT && !toInsert.isEmpty(); i++) {
            if (pouch.getStack(i).isEmpty()) {
                pouch.setStack(i, toInsert.copy());
                toInsert.setCount(0);
            }
        }
        return toInsert;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        ContainerComponent container = stack.getOrDefault(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT);
        DefaultedList<ItemStack> items = DefaultedList.ofSize(SLOT_COUNT, ItemStack.EMPTY);
        container.copyTo(items);
        int totalStones = 0;
        int usedSlots = 0;
        for (ItemStack s : items) {
            if (!s.isEmpty()) {
                totalStones += s.getCount();
                usedSlots++;
            }
        }
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.spirit_stone_pouch.count",
                totalStones, usedSlots, SLOT_COUNT).withColor(0xFF7BE8C8));
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.spirit_stone_pouch.hint").withColor(0xFFE8D8A6));
    }

    private static final class PouchInventory extends SimpleInventory {
        private final ItemStack pouchStack;

        PouchInventory(ItemStack pouchStack) {
            super(SLOT_COUNT);
            this.pouchStack = pouchStack;
            ContainerComponent container = pouchStack.getOrDefault(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT);
            DefaultedList<ItemStack> loaded = DefaultedList.ofSize(SLOT_COUNT, ItemStack.EMPTY);
            container.copyTo(loaded);
            for (int i = 0; i < SLOT_COUNT; i++) {
                this.setStack(i, loaded.get(i));
            }
        }

        @Override
        public boolean isValid(int slot, ItemStack stack) {
            return stack.isEmpty() || stack.getItem() instanceof SpiritStoneItem;
        }

        @Override
        public void markDirty() {
            super.markDirty();
            saveToStack();
        }

        void saveToStack() {
            List<ItemStack> list = new ArrayList<>(SLOT_COUNT);
            for (int i = 0; i < SLOT_COUNT; i++) {
                list.add(this.getStack(i).copy());
            }
            this.pouchStack.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(list));
        }
    }
}
