package com.qingning.aura_recovery.block.entity.custom;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.entity.ImplementedInventory;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.data.AccumulateSpiritTableData;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.screen.AccumulateSpiritTableScreenHandler;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

public class AccumulateSpiritTableEntity extends BlockEntity implements ExtendedScreenHandlerFactory<AccumulateSpiritTableData>, ImplementedInventory {


    public AccumulateSpiritTableEntity( BlockPos pos, BlockState state) {

        super(ModBlockEntities.ACCUMULATE_SPIRIT_TABLE,pos, state);

        this.propertyDelegate = new PropertyDelegate() {
            @Override
            public int get(int index) {
                return switch (index){
                    case 0 -> AccumulateSpiritTableEntity.this.progress;
                    case 1 -> AccumulateSpiritTableEntity.this.maxProgress;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
                switch (index){
                    case 0 -> AccumulateSpiritTableEntity.this.progress = value;
                    case 1 -> AccumulateSpiritTableEntity.this.maxProgress = value;
                }

            }

            @Override
            public int size() {
                return 2;
            }
        };
    }
    private final DefaultedList<ItemStack> inventory = DefaultedList.ofSize(2, ItemStack.EMPTY);

    private static final int INPUT_SLOT = 0;
    private static final int OUTPUT_SLOT = 1;
    private static final int[] INPUT_SLOTS = new int[]{INPUT_SLOT};
    private static final int[] OUTPUT_SLOTS = new int[]{OUTPUT_SLOT};

    /** 存档时写入合成进度的键名。 */
    private static final String PROGRESS_KEY = "Progress";

    protected final PropertyDelegate propertyDelegate;

    private int progress=0;

    private int maxProgress=72;


    @Override
    public DefaultedList<ItemStack> getItems() {
        return this.inventory;
    }

    @Override
    public int[] getAvailableSlots(Direction side) {
        return side == Direction.DOWN ? OUTPUT_SLOTS : INPUT_SLOTS;
    }

    @Override
    public boolean isValid(int slot, ItemStack stack) {
        return slot == INPUT_SLOT && stack.isOf(ModItems.SPIRIT_STONE);
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack, @Nullable Direction side) {
        return side != Direction.DOWN && slot == INPUT_SLOT && isValid(slot, stack);
    }

    @Override
    public boolean canExtract(int slot, ItemStack stack, Direction side) {
        return side == Direction.DOWN && slot == OUTPUT_SLOT;
    }


    @Override
    public Text getDisplayName() {
        return Text.translatable("container.accumulate_spirit_table");
    }

    @Override
    public @Nullable ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        return new AccumulateSpiritTableScreenHandler(syncId, playerInventory, this.propertyDelegate,this);
    }


    @Override
    public AccumulateSpiritTableData getScreenOpeningData(ServerPlayerEntity player) {
        return new AccumulateSpiritTableData(pos);
    }

    // 1.21.6 起 BlockEntity 的存档接口由 writeNbt/readNbt 换成了 WriteView/ReadView，
    // 之前的旧写法编译不过才被整段注释掉，结果背包与进度从来不会被保存。
    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        Inventories.readData(view, this.inventory);
        this.progress = view.getInt(PROGRESS_KEY, 0);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        Inventories.writeData(view, this.inventory);
        view.putInt(PROGRESS_KEY, this.progress);
    }

    @Override
    public int getMaxCountPerStack() {
        return 64;
    }

    public void tick(World world, BlockPos pos, BlockState state) {
        if (world.isClient()) {
            return;
        }
        if (isOutputSlotAvailable()) {
            if (hasRecipe()) {
                increaseCraftProgress();
                markDirty(world, pos, state);

                if (hasCraftingFinished()) {
                    craftItem();
                    resetProgress();
                }
            } else {
                resetProgress();
            }
        } else {
            resetProgress();
            markDirty(world, pos, state);
        }
    }
    private boolean isOutputSlotAvailable() {
        // 原来用的是 <=，永远成立，等于没有判断
        return this.getStack(OUTPUT_SLOT).isEmpty() ||
                this.getStack(OUTPUT_SLOT).getCount() < this.getMaxCountPerStack();
    }

    /** 本配方唯一的产物来源，判定与实际产出共用，避免两者不一致。 */
    private ItemStack getRecipeResult() {
        ItemStack input = getStack(INPUT_SLOT);
        if (!input.isOf(ModItems.SPIRIT_STONE)) {
            return ItemStack.EMPTY;
        }
        return input.copyWithCount(1);
    }

    private boolean hasRecipe() {
        ItemStack result = getRecipeResult();
        if (result.isEmpty()) {
            return false;
        }
        return canInsertAmountIntoOutputSlot(result) && canInsertIntoOutputSlot(result);
    }
    private boolean canInsertIntoOutputSlot(ItemStack result) {
        ItemStack out = this.getStack(OUTPUT_SLOT);
        return out.isEmpty() || ItemStack.areItemsAndComponentsEqual(out, result);
    }

    private boolean canInsertAmountIntoOutputSlot(ItemStack result) {
        return this.getStack(OUTPUT_SLOT).getCount() + result.getCount() <= this.getMaxCountPerStack();
    }
    private void increaseCraftProgress() {
        this.progress++;
    }
    private boolean hasCraftingFinished() {
        return this.progress >= this.maxProgress;
    }

    private void craftItem() {
        ItemStack result = getRecipeResult();
        if (result.isEmpty()) {
            return;
        }
        ItemStack out = this.getStack(OUTPUT_SLOT);
        if (out.isEmpty()) {
            this.setStack(OUTPUT_SLOT, result.copy());
        } else {
            out.increment(result.getCount());
        }
        this.removeStack(INPUT_SLOT, 1);
    }
    private void resetProgress() {
        this.progress = 0;
    }


}
