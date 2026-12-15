package com.qingning.aura_recovery.kiln;

import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.entity.ImplementedInventory;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

/**
 * 宋式 3×3×3 瓷窑方块实体：
 * <ul>
 *   <li>槽位 0..3：4 格素胚/陶瓦并行烧制位；</li>
 *   <li>槽位 4：1 格釉彩/窑变添料位（沉沙金屑 / 苍冥玄铁砂 / 墨竹沥 / 青金石等）；</li>
 *   <li>槽位 5：1 格燃料位（木炭 / 煤炭 / 原木 / 木板 / 煤块 / 烈焰棒）；</li>
 *   <li>槽位 6..9：4 格出窑成品位；</li>
 *   <li>真实窑温曲线（20°C ~ 1300°C）：低温陶烧 → 中温釉烧 → 高温窑变，停火后窑温缓慢回落。</li>
 * </ul>
 */
public class CeramicKilnBlockEntity extends BlockEntity implements NamedScreenHandlerFactory, ImplementedInventory {

    public static final int INPUT_COUNT = 4;
    public static final int GLAZE_SLOT = 4;
    public static final int FUEL_SLOT = 5;
    public static final int OUTPUT_START = 6;
    public static final int TOTAL_SLOTS = 10;

    private static final int[] TOP_SLOTS = new int[]{0, 1, 2, 3};
    private static final int[] SIDE_SLOTS = new int[]{FUEL_SLOT, GLAZE_SLOT};
    private static final int[] BOTTOM_SLOTS = new int[]{6, 7, 8, 9};
    public static final int MAX_TEMP = 1300;
    public static final int AMBIENT_TEMP = 20;

    private final DefaultedList<ItemStack> inventory = DefaultedList.ofSize(TOTAL_SLOTS, ItemStack.EMPTY);

    private int burnTime = 0;
    private int maxBurnTime = 0;
    private int temperature = AMBIENT_TEMP;
    /** 风门控温档位：0 = 文火（780°C 省柴），1 = 中火（1020°C 釉烧），2 = 武火（1300°C 窑变猛火）。 */
    private int damperMode = 1;
    private final int[] slotProgress = new int[INPUT_COUNT];
    private final int[] slotMaxProgress = new int[]{150, 150, 150, 150};
    private int coolTick = 0;
    private int fuelTickCounter = 0;

    protected final PropertyDelegate propertyDelegate = new PropertyDelegate() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> burnTime;
                case 1 -> maxBurnTime;
                case 2 -> temperature;
                case 3 -> percent(0);
                case 4 -> percent(1);
                case 5 -> percent(2);
                case 6 -> percent(3);
                case 7 -> damperMode;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> burnTime = value;
                case 1 -> maxBurnTime = value;
                case 2 -> temperature = value;
                case 3 -> slotProgress[0] = value;
                case 4 -> slotProgress[1] = value;
                case 5 -> slotProgress[2] = value;
                case 6 -> slotProgress[3] = value;
                case 7 -> damperMode = Math.clamp(value, 0, 2);
                default -> { }
            }
        }

        @Override
        public int size() {
            return 8;
        }

        private int percent(int slot) {
            int max = Math.max(1, slotMaxProgress[slot]);
            return Math.clamp(Math.round(slotProgress[slot] * 100.0F / max), 0, 100);
        }
    };

    public CeramicKilnBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CERAMIC_KILN, pos, state);
    }

    @Override
    public DefaultedList<ItemStack> getItems() {
        return this.inventory;
    }

    @Override
    public int[] getAvailableSlots(Direction side) {
        if (side == Direction.DOWN) {
            return BOTTOM_SLOTS;
        }
        return side == Direction.UP ? TOP_SLOTS : SIDE_SLOTS;
    }

    @Override
    public boolean isValid(int slot, ItemStack stack) {
        if (slot >= 0 && slot < INPUT_COUNT) {
            return KilnRecipes.isValidInput(stack);
        }
        if (slot == GLAZE_SLOT) {
            return KilnRecipes.isValidGlaze(stack);
        }
        if (slot == FUEL_SLOT) {
            return getFuelBurnTicks(stack) > 0;
        }
        return false;
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack, @Nullable Direction side) {
        if (side == Direction.DOWN) {
            return false;
        }
        if (slot >= 0 && slot < INPUT_COUNT) {
            return (side == null || side == Direction.UP) && KilnRecipes.isValidInput(stack);
        }
        if (slot == GLAZE_SLOT) {
            return side != Direction.UP && KilnRecipes.isValidGlaze(stack);
        }
        if (slot == FUEL_SLOT) {
            return side != Direction.UP && getFuelBurnTicks(stack) > 0;
        }
        return false;
    }

    @Override
    public boolean canExtract(int slot, ItemStack stack, Direction side) {
        return side == Direction.DOWN && slot >= OUTPUT_START && slot < TOTAL_SLOTS;
    }

    @Override
    public Text getDisplayName() {
        return Text.literal("古窑烧瓷");
    }

    public int targetTempForDamper() {
        return switch (this.damperMode) {
            case 0 -> 780;
            case 1 -> 1020;
            default -> MAX_TEMP;
        };
    }

    public void setDamperMode(int mode) {
        int clamped = Math.clamp(mode, 0, 2);
        if (this.damperMode != clamped) {
            this.damperMode = clamped;
            markDirty();
        }
    }

    @Override
    public @Nullable ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        return new CeramicKilnScreenHandler(syncId, playerInventory, this, this.propertyDelegate);
    }

    public static int getFuelBurnTicks(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        if (stack.isOf(Items.COAL_BLOCK)) return 2400;
        if (stack.isOf(Items.BLAZE_ROD)) return 1600;
        if (stack.isOf(Items.COAL) || stack.isOf(Items.CHARCOAL)) return 600;
        if (stack.isIn(ItemTags.LOGS)) return 300;
        if (stack.isIn(ItemTags.PLANKS)) return 150;
        if (stack.isOf(Items.STICK)) return 80;
        return 0;
    }

    public static void serverTick(World world, BlockPos pos, BlockState state, CeramicKilnBlockEntity be) {
        if (!state.get(CeramicKilnBlock.FORMED)) {
            return;
        }
        boolean wasLit = be.burnTime > 0;
        boolean dirty = false;

        boolean hasAnyWork = be.hasAnyFirableSlot();

        if (be.burnTime > 0) {
            // 文火每 2 刻才耗 1 刻柴（省柴 50%），中火正常，武火耗柴加快但升温极猛
            be.fuelTickCounter++;
            int burnStep = switch (be.damperMode) {
                case 0 -> (be.fuelTickCounter % 2 == 0) ? 1 : 0;
                case 2 -> 2;
                default -> 1;
            };
            be.burnTime = Math.max(0, be.burnTime - burnStep);

            int target = be.targetTempForDamper();
            if (be.temperature < target) {
                int heatRate = be.damperMode == 2 ? 5 : (be.damperMode == 1 ? 3 : 2);
                be.temperature = Math.min(target, be.temperature + heatRate);
            } else if (be.temperature > target) {
                // 调低风门时，窑温平稳回落到设定温区
                be.temperature = Math.max(target, be.temperature - 2);
            }
            dirty = true;
        } else if (hasAnyWork) {
            ItemStack fuel = be.inventory.get(FUEL_SLOT);
            int fuelTicks = getFuelBurnTicks(fuel);
            if (fuelTicks > 0) {
                be.burnTime = fuelTicks;
                be.maxBurnTime = fuelTicks;
                fuel.decrement(1);
                dirty = true;
            }
        }

        // 未添火时窑温缓慢散失，保留砖窑余温
        if (be.burnTime == 0 && be.temperature > AMBIENT_TEMP) {
            be.coolTick++;
            if (be.coolTick >= 3) {
                be.coolTick = 0;
                be.temperature = Math.max(AMBIENT_TEMP, be.temperature - 1);
                dirty = true;
            }
        }

        // 4 个素胚位并行推进烧制
        ItemStack glaze = be.inventory.get(GLAZE_SLOT);
        for (int i = 0; i < INPUT_COUNT; i++) {
            ItemStack input = be.inventory.get(i);
            KilnRecipes.KilnRecipe recipe = KilnRecipes.match(input, glaze);
            if (recipe == null || !be.canAcceptOutput(OUTPUT_START + i, recipe.output())) {
                if (be.slotProgress[i] != 0) {
                    be.slotProgress[i] = 0;
                    dirty = true;
                }
                continue;
            }
            be.slotMaxProgress[i] = recipe.fireTicks();
            if (be.temperature >= recipe.minTemp()) {
                int speed = be.temperature >= recipe.minTemp() + 200 ? 2 : 1;
                be.slotProgress[i] += speed;
                dirty = true;
                if (be.slotProgress[i] >= recipe.fireTicks()) {
                    be.slotProgress[i] = 0;
                    input.decrement(1);
                    if (recipe.glaze() != null && !glaze.isEmpty()) {
                        glaze.decrement(1);
                    }
                    be.insertOutput(OUTPUT_START + i, recipe.output().copy());
                    world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.45F, 1.35F);
                }
            }
        }

        boolean isLit = be.burnTime > 0;
        if (wasLit != isLit) {
            world.setBlockState(pos, state.with(CeramicKilnBlock.LIT, isLit), Block.NOTIFY_ALL);
            Direction facing = state.get(CeramicKilnBlock.FACING);
            BlockPos corePos = pos.offset(facing.getOpposite()).up();
            BlockState coreState = world.getBlockState(corePos);
            if (coreState.isOf(ModBlocks.KILN_CORE)) {
                world.setBlockState(corePos, coreState.with(KilnCoreBlock.LIT, isLit), Block.NOTIFY_ALL);
            }
            dirty = true;
        }

        if (dirty) {
            be.markDirty();
        }
    }

    private boolean hasAnyFirableSlot() {
        ItemStack glaze = this.inventory.get(GLAZE_SLOT);
        for (int i = 0; i < INPUT_COUNT; i++) {
            KilnRecipes.KilnRecipe recipe = KilnRecipes.match(this.inventory.get(i), glaze);
            if (recipe != null && canAcceptOutput(OUTPUT_START + i, recipe.output())) {
                return true;
            }
        }
        return false;
    }

    private boolean canAcceptOutput(int slot, ItemStack result) {
        ItemStack cur = this.inventory.get(slot);
        if (cur.isEmpty()) {
            return true;
        }
        return ItemStack.areItemsAndComponentsEqual(cur, result)
                && cur.getCount() + result.getCount() <= cur.getMaxCount();
    }

    private void insertOutput(int slot, ItemStack result) {
        ItemStack cur = this.inventory.get(slot);
        if (cur.isEmpty()) {
            this.inventory.set(slot, result);
        } else {
            cur.increment(result.getCount());
        }
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        Inventories.readData(view, this.inventory);
        this.burnTime = view.getInt("BurnTime", 0);
        this.maxBurnTime = view.getInt("MaxBurnTime", 0);
        this.temperature = Math.clamp(view.getInt("Temperature", AMBIENT_TEMP), AMBIENT_TEMP, MAX_TEMP);
        this.damperMode = Math.clamp(view.getInt("DamperMode", 1), 0, 2);
        for (int i = 0; i < INPUT_COUNT; i++) {
            this.slotProgress[i] = Math.max(0, view.getInt("Prog" + i, 0));
        }
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        Inventories.writeData(view, this.inventory);
        view.putInt("BurnTime", this.burnTime);
        view.putInt("MaxBurnTime", this.maxBurnTime);
        view.putInt("Temperature", this.temperature);
        view.putInt("DamperMode", this.damperMode);
        for (int i = 0; i < INPUT_COUNT; i++) {
            view.putInt("Prog" + i, this.slotProgress[i]);
        }
    }
}
