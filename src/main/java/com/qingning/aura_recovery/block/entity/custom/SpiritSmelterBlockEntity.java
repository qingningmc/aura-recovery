package com.qingning.aura_recovery.block.entity.custom;

import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.artifact.HotBlankData;
import com.qingning.aura_recovery.block.custom.QuenchingPoolBlock;
import com.qingning.aura_recovery.block.custom.SpiritSmelterBlock;
import com.qingning.aura_recovery.block.entity.ImplementedInventory;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.cultivation.SpiritStoneData;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.item.custom.HotSpiritBlankItem;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.SmeltingRecipe;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.screen.FurnaceScreenHandler;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.world.ServerWorld;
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

import java.util.List;
import java.util.Optional;

/**
 * 熔灵炉方块实体（支持标准熔炉 GUI 界面 + 3×3×3 地火熔灵大阵）：
 * <ul>
 *   <li>槽位 0：熔炼原料（支持全部原版熔炉配方，以 2 倍修仙炉速高速烧炼）；</li>
 *   <li>槽位 1：燃料槽（支持全部原版燃料 + 本模组灵石高阶灵火）；</li>
 *   <li>槽位 2：成品输出槽；</li>
 *   <li>成阵为 3×3×3 地火熔灵大阵后，燃料槽自动为顶部 2×2 岩浆池供热烘烤，大幅提速并提升赤热灵胚初始纯度！</li>
 * </ul>
 */
public class SpiritSmelterBlockEntity extends BlockEntity implements NamedScreenHandlerFactory, ImplementedInventory {

    public static final int INPUT_SLOT = 0;
    public static final int FUEL_SLOT = 1;
    public static final int OUTPUT_SLOT = 2;
    public static final int TOTAL_SLOTS = 3;

    private static final int[] TOP_SLOTS = new int[]{INPUT_SLOT};
    private static final int[] SIDE_SLOTS = new int[]{FUEL_SLOT};
    private static final int[] BOTTOM_SLOTS = new int[]{OUTPUT_SLOT, FUEL_SLOT};

    public static final int BASE_SMELT_TICKS = 80;
    public static final int FURNACE_COOK_TICKS = 100;

    private final DefaultedList<ItemStack> inventory = DefaultedList.ofSize(TOTAL_SLOTS, ItemStack.EMPTY);

    private boolean formed = false;
    private int fuelTicks = 0;
    private int maxFuelTicks = 0;
    private int heatTier = 1; // 1=普通炭火, 2=烈焰地火, 3=灵石仙火

    // 标准熔炉槽位烧炼进度
    private int cookTime = 0;
    private int cookTimeTotal = FURNACE_COOK_TICKS;

    // 顶部 2×2 岩浆池炼器灵胚槽
    private int materialTier = 0;
    private boolean hasCore = false;
    private PillGrade coreGrade = PillGrade.MORTAL;
    private String coreElementId = "";
    private int blankProgress = 0;

    private final PropertyDelegate propertyDelegate = new PropertyDelegate() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> fuelTicks;
                case 1 -> maxFuelTicks;
                case 2 -> cookTime;
                case 3 -> cookTimeTotal;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> fuelTicks = value;
                case 1 -> maxFuelTicks = value;
                case 2 -> cookTime = value;
                case 3 -> cookTimeTotal = value;
            }
        }

        @Override
        public int size() {
            return 4;
        }
    };

    public SpiritSmelterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPIRIT_SMELTER, pos, state);
    }

    @Override
    public DefaultedList<ItemStack> getItems() {
        return this.inventory;
    }

    private boolean isFuelItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.isOf(ModItems.SPIRIT_STONE)) {
            return true;
        }
        return this.world != null && this.world.getFuelRegistry().getFuelTicks(stack) > 0;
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
        if (slot == OUTPUT_SLOT) {
            return false;
        }
        if (slot == FUEL_SLOT) {
            ItemStack current = this.inventory.get(FUEL_SLOT);
            return isFuelItem(stack) || (stack.isOf(Items.BUCKET) && !current.isOf(Items.BUCKET));
        }
        return slot == INPUT_SLOT;
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack, @Nullable Direction side) {
        if (side == Direction.DOWN) {
            return false;
        }
        if (slot == INPUT_SLOT) {
            return side == null || side == Direction.UP;
        }
        if (slot == FUEL_SLOT) {
            return side != Direction.UP && isValid(FUEL_SLOT, stack);
        }
        return false;
    }

    @Override
    public boolean canExtract(int slot, ItemStack stack, Direction side) {
        if (side == Direction.DOWN) {
            if (slot == OUTPUT_SLOT) {
                return true;
            }
            if (slot == FUEL_SLOT) {
                return stack.isOf(Items.BUCKET);
            }
        }
        return false;
    }

    @Override
    public Text getDisplayName() {
        return Text.translatable(this.formed
                ? "block.aura_recovery.spirit_smelter.formed"
                : "block.aura_recovery.spirit_smelter");
    }

    @Override
    public @Nullable ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        return new FurnaceScreenHandler(syncId, playerInventory, this, this.propertyDelegate);
    }

    public static int materialTierOf(ItemStack stack) {
        if (stack.isOf(Items.IRON_INGOT)) return 1;
        if (stack.isOf(Items.GOLD_INGOT)) return 2;
        if (stack.isOf(Items.DIAMOND)) return 3;
        if (stack.isOf(Items.NETHERITE_INGOT)) return 4;
        return 0;
    }

    public static int fuelTicksOf(ServerWorld sw, ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.isOf(ModItems.SPIRIT_STONE)) return 1200;
        return sw.getFuelRegistry().getFuelTicks(stack);
    }

    public static int heatTierOf(ItemStack stack) {
        if (stack.isOf(ModItems.SPIRIT_STONE)) return 3;
        if (stack.isOf(Items.BLAZE_ROD) || stack.isOf(Items.LAVA_BUCKET)) return 2;
        return 1;
    }

    public boolean isFormed() {
        return this.formed;
    }

    public void setFormed(boolean formed) {
        this.formed = formed;
        markDirty();
    }

    public boolean hasFuel() {
        return this.fuelTicks > 0;
    }

    public int getFuelSeconds() {
        return this.fuelTicks / 20;
    }

    public int getHeatTier() {
        return this.fuelTicks > 0 ? this.heatTier : 0;
    }

    public void addFuel(int ticks, int tier) {
        this.fuelTicks = Math.min(24000, this.fuelTicks + ticks);
        this.maxFuelTicks = Math.max(this.maxFuelTicks, ticks);
        this.heatTier = Math.max(this.heatTier, Math.clamp(tier, 1, 3));
        markDirty();
    }

    public boolean hasMaterial() {
        return this.materialTier > 0;
    }

    public boolean hasCore() {
        return this.hasCore;
    }

    public boolean isSmeltingBlank() {
        return this.materialTier > 0 && this.hasCore;
    }

    public boolean loadMaterial(int tier) {
        if (this.materialTier > 0 || tier <= 0) {
            return false;
        }
        this.materialTier = tier;
        markDirty();
        return true;
    }

    public boolean loadCore(SpiritStoneData data) {
        if (this.hasCore) {
            return false;
        }
        this.hasCore = true;
        this.coreGrade = data.grade();
        SpiritElement dom = data.dominantElement();
        this.coreElementId = dom == null ? "" : dom.id();
        markDirty();
        return true;
    }

    public void tick(World world, BlockPos pos, BlockState state) {
        if (world.isClient() || !(world instanceof ServerWorld sw)) {
            return;
        }

        // 1. 成阵完整性校验
        SpiritSmelterBlock.MultiblockMatch match = null;
        if (this.formed) {
            if (sw.getTime() % 20 == 0 || isSmeltingBlank()) {
                match = SpiritSmelterBlock.matchMultiblock(sw, pos);
                if (match == null) {
                    this.formed = false;
                    SpiritSmelterBlock.clearNearbyFormedBricks(sw, pos);
                    markDirty();
                }
            }
        }

        boolean dirty = false;
        if (this.fuelTicks > 0) {
            this.fuelTicks--;
            if (this.fuelTicks == 0) {
                this.heatTier = 1;
                dirty = true;
            }
        }

        // 2. 标准熔炉配方检查（支持全部原版熔炉配方）
        ItemStack input = this.inventory.get(INPUT_SLOT);
        ItemStack output = this.inventory.get(OUTPUT_SLOT);
        ItemStack recipeResult = ItemStack.EMPTY;
        if (!input.isEmpty()) {
            SingleStackRecipeInput recipeInput = new SingleStackRecipeInput(input);
            Optional<RecipeEntry<SmeltingRecipe>> entry = sw.getRecipeManager()
                    .getFirstMatch(RecipeType.SMELTING, recipeInput, sw);
            if (entry.isPresent()) {
                ItemStack candidate = entry.get().value().craft(recipeInput, sw.getRegistryManager());
                if (!candidate.isEmpty() && canAcceptOutput(output, candidate)) {
                    recipeResult = candidate;
                }
            }
        }

        boolean needFuelForFurnace = !recipeResult.isEmpty();
        boolean needFuelForMultiblock = this.formed && isSmeltingBlank();

        // 若燃料耗尽且有烧炼需求，自动消耗燃料槽（槽位 1）
        if (this.fuelTicks <= 0 && (needFuelForFurnace || needFuelForMultiblock)) {
            ItemStack fuelStack = this.inventory.get(FUEL_SLOT);
            int gain = fuelTicksOf(sw, fuelStack);
            if (gain > 0) {
                this.fuelTicks = gain;
                this.maxFuelTicks = gain;
                this.heatTier = heatTierOf(fuelStack);
                if (fuelStack.isOf(Items.LAVA_BUCKET)) {
                    this.inventory.set(FUEL_SLOT, new ItemStack(Items.BUCKET));
                } else {
                    fuelStack.decrement(1);
                }
                dirty = true;
            }
        }

        // 3. 标准熔炉高速烧炼进度
        if (needFuelForFurnace && this.fuelTicks > 0) {
            this.cookTimeTotal = FURNACE_COOK_TICKS;
            this.cookTime++;
            if (this.cookTime >= this.cookTimeTotal) {
                this.cookTime = 0;
                if (output.isEmpty()) {
                    this.inventory.set(OUTPUT_SLOT, recipeResult.copy());
                } else {
                    output.increment(recipeResult.getCount());
                }
                input.decrement(1);
                dirty = true;
            }
        } else if (this.cookTime > 0) {
            this.cookTime = Math.max(0, this.cookTime - 2);
        }

        // 4. 3×3×3 成阵顶部 2×2 岩浆池炼器灵胚逻辑
        if (this.formed && isSmeltingBlank() && match != null) {
            List<BlockPos> pools = match.pools();
            int lavaMb = QuenchingPoolBlock.totalLavaMb(sw, pools);
            if (lavaMb > 0) {
                int step = this.fuelTicks > 0 ? (1 + this.heatTier) : 1;
                int targetTicks = this.fuelTicks > 0 ? BASE_SMELT_TICKS : (BASE_SMELT_TICKS + 40);
                this.blankProgress += step;

                double cx = 0, cy = 0, cz = 0;
                for (BlockPos pp : pools) {
                    cx += pp.getX() + 0.5;
                    cy += pp.getY() + 0.85;
                    cz += pp.getZ() + 0.5;
                }
                cx /= pools.size();
                cy /= pools.size();
                cz /= pools.size();

                if (sw.getTime() % 6 == 0) {
                    sw.spawnParticles(ParticleTypes.FLAME, cx, cy, cz, 4, 0.35, 0.1, 0.35, 0.02);
                    sw.spawnParticles(ParticleTypes.LAVA, cx, cy, cz, 2, 0.3, 0.08, 0.3, 0.02);
                    if (this.fuelTicks > 0) {
                        sw.spawnParticles(new SpiritAuraParticleEffect(0xFF9A38), cx, cy + 0.15, cz, 3, 0.35, 0.15, 0.35, 0.03);
                    }
                }

                if (this.blankProgress >= targetTicks) {
                    int heatBonus = this.fuelTicks > 0 ? (6 + this.heatTier * 5) : 0;
                    int lavaBonus = lavaMb >= 2000 ? 6 : 2;
                    int initPurity = Math.min(65, 22 + this.coreGrade.ordinal() * 5 + heatBonus + lavaBonus);
                    HotBlankData blank = new HotBlankData(this.materialTier, this.coreGrade, this.coreElementId, initPurity, 0);
                    ItemStack out = HotSpiritBlankItem.createStack(blank);

                    QuenchingPoolBlock.consumeFluidFromPoolMb(sw, pools, 250);

                    ItemEntity entity = new ItemEntity(sw, cx, cy + 0.1, cz, out);
                    entity.setVelocity(0.0, 0.32, 0.0);
                    entity.setPickupDelay(10);
                    sw.spawnEntity(entity);

                    sw.spawnParticles(new SpiritAuraParticleEffect(0xFF9A38), cx, cy + 0.2, cz, 26, 0.4, 0.3, 0.4, 0.05);
                    sw.playSound(null, pos, SoundEvents.BLOCK_LAVA_EXTINGUISH, SoundCategory.BLOCKS, 0.65F, 1.25F);
                    sw.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.85F, 1.2F);
                    resetBlankSlot();
                    dirty = true;
                }
            }
        }

        boolean shouldLit = this.fuelTicks > 0 || (this.formed && isSmeltingBlank());
        if (state.getBlock() instanceof SpiritSmelterBlock && state.get(SpiritSmelterBlock.LIT) != shouldLit) {
            world.setBlockState(pos, state.with(SpiritSmelterBlock.LIT, shouldLit), Block.NOTIFY_ALL);
        }

        if (dirty) {
            markDirty();
        }
    }

    private static boolean canAcceptOutput(ItemStack output, ItemStack result) {
        if (output.isEmpty()) return true;
        if (!ItemStack.areItemsAndComponentsEqual(output, result)) return false;
        return output.getCount() + result.getCount() <= output.getMaxCount();
    }

    private void resetBlankSlot() {
        this.materialTier = 0;
        this.hasCore = false;
        this.coreGrade = PillGrade.MORTAL;
        this.coreElementId = "";
        this.blankProgress = 0;
        markDirty();
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        Inventories.readData(view, this.inventory);
        this.formed = view.getBoolean("Formed", false);
        this.fuelTicks = Math.max(0, view.getInt("FuelTicks", 0));
        this.maxFuelTicks = Math.max(0, view.getInt("MaxFuelTicks", 0));
        this.heatTier = Math.clamp(view.getInt("HeatTier", 1), 1, 3);
        this.cookTime = Math.max(0, view.getInt("CookTime", 0));
        this.cookTimeTotal = Math.max(1, view.getInt("CookTimeTotal", FURNACE_COOK_TICKS));
        this.materialTier = view.getInt("MaterialTier", 0);
        this.hasCore = view.getBoolean("HasCore", false);
        PillGrade[] grades = PillGrade.values();
        this.coreGrade = grades[Math.clamp(view.getInt("CoreGrade", 0), 0, grades.length - 1)];
        this.coreElementId = view.getString("CoreElement", "");
        this.blankProgress = view.getInt("BlankProgress", 0);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        Inventories.writeData(view, this.inventory);
        view.putBoolean("Formed", this.formed);
        view.putInt("FuelTicks", this.fuelTicks);
        view.putInt("MaxFuelTicks", this.maxFuelTicks);
        view.putInt("HeatTier", this.heatTier);
        view.putInt("CookTime", this.cookTime);
        view.putInt("CookTimeTotal", this.cookTimeTotal);
        view.putInt("MaterialTier", this.materialTier);
        view.putBoolean("HasCore", this.hasCore);
        view.putInt("CoreGrade", this.coreGrade.ordinal());
        view.putString("CoreElement", this.coreElementId);
        view.putInt("BlankProgress", this.blankProgress);
    }
}
