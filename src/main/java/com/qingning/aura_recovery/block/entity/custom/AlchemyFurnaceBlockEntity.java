package com.qingning.aura_recovery.block.entity.custom;

import com.qingning.aura_recovery.alchemy.HerbProperty;
import com.qingning.aura_recovery.alchemy.HerbTrait;
import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.block.custom.AlchemyFurnaceBlock;
import com.qingning.aura_recovery.block.entity.ImplementedInventory;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.item.custom.CultivationPillItem;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import com.qingning.aura_recovery.screen.AlchemyFurnaceScreenHandler;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 3×3×3 紫金八卦炼丹炉方块实体（位于几何中心 {@code px=1, py=1, pz=1}）：
 * <ul>
 *   <li>槽位 0..5：药材（6 格）</li>
 *   <li>槽位 6：燃料（1 格，支持煤炭/木炭/烈焰棒/原木/木板及各类精炼灵石）</li>
 *   <li>槽位 7：成丹槽（1 格）；槽位 8：药渣/副产物槽（1 格）</li>
 *   <li>有人打开界面时自动掀开炉盖（{@code OPEN = true}），关闭时合盖；</li>
 *   <li>炼制完成后自动从正面出丹口弹出成品丹药，并在副产物槽生成药渣。</li>
 * </ul>
 */
public class AlchemyFurnaceBlockEntity extends BlockEntity implements NamedScreenHandlerFactory, ImplementedInventory {

    public static final int HERB_SLOT_COUNT = 6;
    public static final int FUEL_SLOT = 6;
    public static final int PILL_OUTPUT_SLOT = 7;
    public static final int DREGS_OUTPUT_SLOT = 8;
    public static final int TOTAL_SLOTS = 9;

    private static final int[] TOP_SLOTS = new int[]{0, 1, 2, 3, 4, 5};
    private static final int[] SIDE_SLOTS = new int[]{FUEL_SLOT};
    private static final int[] BOTTOM_SLOTS = new int[]{PILL_OUTPUT_SLOT, DREGS_OUTPUT_SLOT};

    private final DefaultedList<ItemStack> inventory = DefaultedList.ofSize(TOTAL_SLOTS, ItemStack.EMPTY);

    private int burnTime = 0;
    private int maxBurnTime = 0;
    private int fuelQuality = 0;
    private int progress = 0;
    private int maxProgress = 120;
    private int viewerCount = 0;

    protected final PropertyDelegate propertyDelegate = new PropertyDelegate() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> burnTime;
                case 1 -> maxBurnTime;
                case 2 -> progress;
                case 3 -> maxProgress;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> burnTime = value;
                case 1 -> maxBurnTime = value;
                case 2 -> progress = value;
                case 3 -> maxProgress = value;
            }
        }

        @Override
        public int size() {
            return 4;
        }
    };

    public AlchemyFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ALCHEMY_FURNACE, pos, state);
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
        if (slot >= 0 && slot < HERB_SLOT_COUNT) {
            return isHerbIngredient(stack) || stack.getItem() instanceof SpiritStoneItem;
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
        if (slot == FUEL_SLOT) {
            return side != Direction.UP && getFuelBurnTicks(stack) > 0;
        }
        if (slot >= 0 && slot < HERB_SLOT_COUNT) {
            return (side == null || side == Direction.UP) && isValid(slot, stack);
        }
        return false;
    }

    @Override
    public boolean canExtract(int slot, ItemStack stack, Direction side) {
        return side == Direction.DOWN && (slot == PILL_OUTPUT_SLOT || slot == DREGS_OUTPUT_SLOT);
    }

    @Override
    public Text getDisplayName() {
        return Text.translatable("container.alchemy_furnace");
    }

    @Override
    public @Nullable ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        return new AlchemyFurnaceScreenHandler(syncId, playerInventory, this, this.propertyDelegate);
    }

    @Override
    public void onOpen(net.minecraft.entity.ContainerUser user) {
        if (this.world != null && !this.world.isClient()) {
            this.viewerCount++;
            if (this.viewerCount == 1) {
                setLidOpen(true);
            }
        }
    }

    @Override
    public void onClose(net.minecraft.entity.ContainerUser user) {
        if (this.world != null && !this.world.isClient()) {
            this.viewerCount = Math.max(0, this.viewerCount - 1);
            if (this.viewerCount == 0) {
                setLidOpen(false);
            }
        }
    }

    private void setLidOpen(boolean open) {
        if (this.world == null) {
            return;
        }
        BlockState state = this.world.getBlockState(this.pos);
        if (state.getBlock() instanceof AlchemyFurnaceBlock && state.get(AlchemyFurnaceBlock.OPEN) != open) {
            this.world.setBlockState(this.pos, state.with(AlchemyFurnaceBlock.OPEN, open), Block.NOTIFY_ALL);
            this.world.playSound(null, this.pos,
                    open ? SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN : SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE,
                    SoundCategory.BLOCKS, 0.7F, open ? 0.78F : 0.68F);
        }
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        Inventories.readData(view, this.inventory);
        this.burnTime = view.getInt("BurnTime", 0);
        this.maxBurnTime = view.getInt("MaxBurnTime", 0);
        this.fuelQuality = view.getInt("FuelQuality", 0);
        this.progress = view.getInt("Progress", 0);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        Inventories.writeData(view, this.inventory);
        view.putInt("BurnTime", this.burnTime);
        view.putInt("MaxBurnTime", this.maxBurnTime);
        view.putInt("FuelQuality", this.fuelQuality);
        view.putInt("Progress", this.progress);
    }

    public static int getFuelQuality(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        if (stack.getItem() instanceof SpiritStoneItem) {
            return 2;
        }
        if (stack.isOf(Items.BLAZE_ROD)) {
            return 1;
        }
        return 0;
    }

    public static int getFuelBurnTicks(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        if (stack.getItem() instanceof SpiritStoneItem) {
            var data = SpiritStoneItem.getData(stack);
            return Math.max(400, Math.round(1200 * data.size().multiplier() * data.grade().potencyMultiplier()));
        }
        if (stack.isOf(Items.BLAZE_ROD)) {
            return 1600;
        }
        if (stack.isOf(Items.COAL) || stack.isOf(Items.CHARCOAL)) {
            return 800;
        }
        if (stack.isOf(Items.COAL_BLOCK)) {
            return 7200;
        }
        if (stack.isIn(ItemTags.LOGS) || stack.isIn(ItemTags.PLANKS)) {
            return 300;
        }
        return 0;
    }

    private static boolean isHerbIngredient(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() instanceof SpiritStoneItem) {
            return false;
        }
        return HerbTrait.isHerb(stack)
                || stack.isOf(ModItems.PEACH)
                || stack.contains(DataComponentTypes.FOOD)
                || stack.isIn(ItemTags.FLOWERS)
                || stack.isIn(ItemTags.SAPLINGS)
                || stack.isOf(Items.SUGAR)
                || stack.isOf(Items.WHEAT)
                || stack.isOf(Items.NETHER_WART)
                || stack.isOf(Items.GLISTERING_MELON_SLICE);
    }

    private int findSpiritStoneHerbSlot() {
        for (int i = 0; i < HERB_SLOT_COUNT; i++) {
            ItemStack s = this.inventory.get(i);
            if (!s.isEmpty() && s.getItem() instanceof SpiritStoneItem) {
                return i;
            }
        }
        return -1;
    }

    private int findOrganicHerbSlot() {
        for (int i = 0; i < HERB_SLOT_COUNT; i++) {
            if (isHerbIngredient(this.inventory.get(i))) {
                return i;
            }
        }
        return -1;
    }

    private boolean hasValidRecipe() {
        return findSpiritStoneHerbSlot() >= 0 && findOrganicHerbSlot() >= 0;
    }

    private boolean canAcceptDregs() {
        ItemStack dregs = this.inventory.get(DREGS_OUTPUT_SLOT);
        return dregs.isEmpty() || (dregs.isOf(ModItems.MEDICINAL_DREGS) && dregs.getCount() < dregs.getMaxCount());
    }

    public void tick(World world, BlockPos pos, BlockState state) {
        boolean wasLit = this.burnTime > 0;
        boolean dirty = false;

        if (this.burnTime > 0) {
            this.burnTime--;
        }

        boolean canBrew = hasValidRecipe() && canAcceptDregs();
        if (this.burnTime == 0 && canBrew) {
            ItemStack fuel = this.inventory.get(FUEL_SLOT);
            int fuelTicks = getFuelBurnTicks(fuel);
            if (fuelTicks > 0) {
                this.burnTime = fuelTicks;
                this.maxBurnTime = fuelTicks;
                this.fuelQuality = getFuelQuality(fuel);
                fuel.decrement(1);
                dirty = true;
            }
        }

        if (this.burnTime > 0 && canBrew) {
            this.progress++;
            if (this.progress >= this.maxProgress) {
                this.progress = 0;
                completeBrew(world, pos, state);
            }
            dirty = true;
        } else if (this.progress > 0) {
            this.progress = Math.max(0, this.progress - 2);
            dirty = true;
        }

        boolean isLit = this.burnTime > 0;
        if (wasLit != isLit && state.getBlock() instanceof AlchemyFurnaceBlock) {
            world.setBlockState(pos, state.with(AlchemyFurnaceBlock.LIT, isLit), Block.NOTIFY_ALL);
            dirty = true;
        }

        if (dirty) {
            markDirty();
        }
    }

    private void completeBrew(World world, BlockPos pos, BlockState state) {
        int stoneSlot = findSpiritStoneHerbSlot();
        int fallbackHerbSlot = findOrganicHerbSlot();
        if (stoneSlot < 0 || fallbackHerbSlot < 0) {
            return;
        }

        // 收集炉内所有带双轴药性的灵草槽位，合炉同炼（每槽消耗 1 株）
        List<Integer> spiritHerbSlots = new ArrayList<>();
        Map<HerbProperty, Integer> propertyCounts = new LinkedHashMap<>();
        Set<Item> distinctHerbItems = new HashSet<>();
        int yinYangSum = 0;
        int ageScoreBonus = 0;
        boolean hasHarmony = false;

        for (int i = 0; i < HERB_SLOT_COUNT; i++) {
            ItemStack s = this.inventory.get(i);
            HerbTrait trait = HerbTrait.get(s);
            if (trait != null) {
                spiritHerbSlots.add(i);
                distinctHerbItems.add(s.getItem());
                yinYangSum += trait.yinYang().polarity();
                ageScoreBonus += com.qingning.aura_recovery.item.custom.SpiritHerbBlockItem.getAge(s).alchemyScoreBonus();
                propertyCounts.merge(trait.property(), 1, Integer::sum);
                if (trait.property() == HerbProperty.HARMONY) {
                    hasHarmony = true;
                }
            }
        }

        // 消耗 1 颗灵石与对应药材
        this.inventory.get(stoneSlot).decrement(1);
        Item pillItem;
        PillGrade grade;
        List<HerbProperty> bonusProperties = new ArrayList<>();
        int absYinYang = Math.abs(yinYangSum);
        boolean wellBalanced;
        int pillCount;

        if (spiritHerbSlots.isEmpty()) {
            // 原版植物/食物兜底：产出凡品聚气丹
            this.inventory.get(fallbackHerbSlot).decrement(1);
            pillItem = ModItems.QI_GATHERING_PILL;
            grade = PillGrade.MORTAL;
            absYinYang = 0;
            wellBalanced = false;
            pillCount = 1;
        } else {
            for (int slot : spiritHerbSlots) {
                this.inventory.get(slot).decrement(1);
            }

            // 判定主药性（若存在非「调和」药性，则「调和」仅在严格占多数时成为主药性，方便做辅药配平）
            HerbProperty dominant = selectDominantProperty(propertyCounts);
            for (HerbProperty prop : propertyCounts.keySet()) {
                if (prop != dominant && bonusProperties.size() < 2) {
                    bonusProperties.add(prop);
                }
            }

            // 综合品阶评分：灵草配伍数 + 年份药力加成 + 阴阳平衡度 + 调和加成 + 炉火品质，并受守炉修士大境界品阶上限约束
            int herbBonus = Math.min(4, spiritHerbSlots.size());
            int balanceBonus = absYinYang == 0 ? 3 : (absYinYang == 1 ? 2 : (absYinYang == 2 ? 0 : -1));
            int harmonyBonus = hasHarmony ? 1 : 0;
            int score = herbBonus + Math.min(5, ageScoreBonus) + balanceBonus + harmonyBonus + this.fuelQuality;
            PillGrade rawGrade = PillGrade.fromScore(score);
            PillGrade capGrade = resolveNearbyAlchemistCap(world, pos, absYinYang == 0 && score >= 9);
            grade = rawGrade.ordinal() <= capGrade.ordinal() ? rawGrade : capGrade;

            // 特殊秘方触发：三味及以上不同灵草 + 阴阳圆满（总极性 0）+ 旺火（烈焰棒/灵石燃料）→ 破境丹
            boolean isFoundation = distinctHerbItems.size() >= 3 && absYinYang == 0 && this.fuelQuality >= 1;
            if (isFoundation) {
                pillItem = ModItems.FOUNDATION_PILL;
                // 破境丹保留至多 2 条副药性词条
                bonusProperties.clear();
                for (HerbProperty prop : propertyCounts.keySet()) {
                    if (bonusProperties.size() < 2) {
                        bonusProperties.add(prop);
                    }
                }
                wellBalanced = true;
                pillCount = grade == PillGrade.INNATE ? 2 : 1;
            } else {
                pillItem = mapPropertyToPill(dominant);
                wellBalanced = absYinYang <= 1 || hasHarmony;
                pillCount = wellBalanced ? 2 : 1;
            }
        }

        // 副产物药渣写入槽位 8（阴阳调和时少产药渣，失衡时必产药渣）
        if (!wellBalanced || world.random.nextBoolean()) {
            ItemStack dregsSlot = this.inventory.get(DREGS_OUTPUT_SLOT);
            if (dregsSlot.isEmpty()) {
                this.inventory.set(DREGS_OUTPUT_SLOT, new ItemStack(ModItems.MEDICINAL_DREGS, 1));
            } else if (dregsSlot.isOf(ModItems.MEDICINAL_DREGS) && dregsSlot.getCount() < dregsSlot.getMaxCount()) {
                dregsSlot.increment(1);
            }
        }

        // 构造带品阶、副药性与自定义丹纹模型数据的成丹，从正面出丹口（FACING）弹出！
        ItemStack pillStack = CultivationPillItem.createStack(pillItem, pillCount, grade, bonusProperties, absYinYang);
        Direction facing = state.get(AlchemyFurnaceBlock.FACING);
        double sx = pos.getX() + 0.5 + facing.getOffsetX() * 1.68;
        double sy = pos.getY() + 0.25;
        double sz = pos.getZ() + 0.5 + facing.getOffsetZ() * 1.68;

        ItemEntity pillEntity = new ItemEntity(world, sx, sy, sz, pillStack);
        pillEntity.setVelocity(
                facing.getOffsetX() * 0.16 + (world.random.nextDouble() - 0.5) * 0.03,
                0.18,
                facing.getOffsetZ() * 0.16 + (world.random.nextDouble() - 0.5) * 0.03
        );
        world.spawnEntity(pillEntity);

        if (world instanceof ServerWorld sw) {
            int gradeRgb = grade.color() & 0xFFFFFF;
            int count = 16 + grade.ordinal() * 6;
            sw.spawnParticles(new SpiritAuraParticleEffect(gradeRgb), sx, sy + 0.15, sz, count, 0.24, 0.24, 0.24, 0.04);
            sw.spawnParticles(new SpiritAuraParticleEffect(0x6EEAD6), sx, sy + 0.2, sz, 10, 0.25, 0.25, 0.25, 0.03);
            sw.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.9F, 1.15F + grade.ordinal() * 0.08F);
            sw.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.BLOCKS, 0.65F, 0.9F);
            if (grade.ordinal() >= PillGrade.HEAVEN.ordinal()) {
                sw.playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.BLOCKS, 0.45F, 1.35F);
            }
        }
    }

    private static PillGrade resolveNearbyAlchemistCap(World world, BlockPos pos, boolean perfectHighScore) {
        PlayerEntity best = null;
        int bestCap = -1;
        for (PlayerEntity p : world.getPlayers()) {
            if (p.isSpectator() || p.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 144.0) {
                continue;
            }
            if (p.isCreative()) {
                return PillGrade.INNATE;
            }
            com.qingning.aura_recovery.cultivation.CultivationStage stage =
                    com.qingning.aura_recovery.cultivation.CultivationData.stage(p);
            int cap = PillGrade.capForStage(stage).ordinal();
            if (perfectHighScore
                    && stage.ordinal() >= com.qingning.aura_recovery.cultivation.CultivationStage.QI_REFINING.ordinal()
                    && com.qingning.aura_recovery.cultivation.CultivationData.spiritRootGrade(p).ordinal()
                    >= com.qingning.aura_recovery.cultivation.SpiritRootGrade.HEAVEN.ordinal()) {
                cap = Math.min(PillGrade.INNATE.ordinal(), cap + 1);
            }
            if (cap > bestCap) {
                bestCap = cap;
                best = p;
            }
        }
        // 无人值守自动炼丹最多凝成灵品丹药
        return best != null ? PillGrade.values()[bestCap] : PillGrade.SPIRIT;
    }

    private static HerbProperty selectDominantProperty(Map<HerbProperty, Integer> counts) {
        HerbProperty bestNonHarmony = null;
        int bestNonHarmonyCount = 0;
        int harmonyCount = counts.getOrDefault(HerbProperty.HARMONY, 0);

        for (Map.Entry<HerbProperty, Integer> entry : counts.entrySet()) {
            if (entry.getKey() == HerbProperty.HARMONY) {
                continue;
            }
            if (entry.getValue() > bestNonHarmonyCount) {
                bestNonHarmony = entry.getKey();
                bestNonHarmonyCount = entry.getValue();
            }
        }
        if (bestNonHarmony == null || harmonyCount > bestNonHarmonyCount) {
            return HerbProperty.HARMONY;
        }
        return bestNonHarmony;
    }

    private static Item mapPropertyToPill(HerbProperty property) {
        return switch (property) {
            case QI_GATHER -> ModItems.QI_GATHERING_PILL;
            case HEALING -> ModItems.REJUVENATION_PILL;
            case BODY_TEMPER -> ModItems.BODY_TEMPERING_PILL;
            case SOUL_NOURISH -> ModItems.SOUL_NOURISHING_PILL;
            case HARMONY -> ModItems.HARMONY_PILL;
        };
    }
}
