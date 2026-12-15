package com.qingning.aura_recovery.cultivation;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.item.custom.SpiritMineralBlockItem;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * 通用灵石与灵石块动态合成拆解配方（自动保留并量化品阶与五行元素量）：
 * <ul>
 *   <li><b>4 合 1 升格</b>：4 颗灵石碎晶 → 1 颗灵石；4 颗灵石 → 1 颗棱灵石；</li>
 *   <li><b>1 拆 4 拆解</b>：1 颗棱灵石 → 4 颗灵石；1 颗灵石 → 4 颗灵石碎晶；</li>
 *   <li><b>9 合 1 灵石块</b>：9 颗常规灵石 → 1 块通用灵石块（取最低品阶并量化主次元素）；</li>
 *   <li><b>1 拆 9 灵石块</b>：1 块通用灵石块 → 9 颗常规灵石（完整保留品阶与元素量）。</li>
 * </ul>
 */
public class SpiritStoneUpgradeRecipe extends SpecialCraftingRecipe {

    public static final RecipeSerializer<SpiritStoneUpgradeRecipe> SERIALIZER = Registry.register(
            Registries.RECIPE_SERIALIZER,
            Identifier.of(Aura_Recovery.MOD_ID, "spirit_stone_upgrade"),
            new SpecialCraftingRecipe.SpecialRecipeSerializer<>(SpiritStoneUpgradeRecipe::new)
    );

    public SpiritStoneUpgradeRecipe(CraftingRecipeCategory category) {
        super(category);
    }

    public static void register() {
        Aura_Recovery.LOGGER.info("Registering SpiritStoneUpgradeRecipe serializer");
    }

    @Override
    public boolean matches(CraftingRecipeInput input, World world) {
        ItemStack singleBlock = collectSingleSpiritBlock(input);
        if (!singleBlock.isEmpty()) {
            return true;
        }

        List<SpiritStoneData> stones = collectStones(input);
        if (stones == null) {
            return false;
        }
        if (stones.size() == 9) {
            for (SpiritStoneData d : stones) {
                if (d.size() != SpiritStoneSize.STANDARD) {
                    return false;
                }
            }
            return true;
        }
        if (stones.size() == 4) {
            SpiritStoneSize size = stones.get(0).size();
            if (size == SpiritStoneSize.PRISM) {
                return false;
            }
            for (SpiritStoneData d : stones) {
                if (d.size() != size) {
                    return false;
                }
            }
            return true;
        }
        if (stones.size() == 1) {
            return stones.get(0).size() != SpiritStoneSize.SHARD;
        }
        return false;
    }

    @Override
    public ItemStack craft(CraftingRecipeInput input, RegistryWrapper.WrapperLookup registries) {
        ItemStack singleBlock = collectSingleSpiritBlock(input);
        if (!singleBlock.isEmpty()) {
            SpiritStoneData src = SpiritMineralBlockItem.getData(singleBlock);
            SpiritStoneData out = new SpiritStoneData(
                    SpiritStoneSize.STANDARD, src.grade(),
                    src.gold(), src.wood(), src.water(), src.fire(), src.dirt()
            );
            return SpiritStoneItem.createStack(out, 9);
        }

        List<SpiritStoneData> stones = collectStones(input);
        if (stones == null) {
            return ItemStack.EMPTY;
        }
        if (stones.size() == 1) {
            SpiritStoneData src = stones.get(0);
            SpiritStoneSize down = src.size() == SpiritStoneSize.PRISM ? SpiritStoneSize.STANDARD : SpiritStoneSize.SHARD;
            SpiritStoneData out = new SpiritStoneData(down, src.grade(), src.gold(), src.wood(), src.water(), src.fire(), src.dirt());
            return SpiritStoneItem.createStack(out, 4);
        }
        if (stones.size() == 9) {
            SpiritStoneData merged = mergeStones(stones, SpiritStoneSize.STANDARD);
            return SpiritMineralBlockItem.createStack(ModBlocks.SPIRIT_STONE_BLOCK, merged, 1);
        }
        if (stones.size() == 4) {
            SpiritStoneSize srcSize = stones.get(0).size();
            SpiritStoneSize up = srcSize == SpiritStoneSize.SHARD ? SpiritStoneSize.STANDARD : SpiritStoneSize.PRISM;
            return SpiritStoneItem.createStack(mergeStones(stones, up), 1);
        }
        return ItemStack.EMPTY;
    }

    private static SpiritStoneData mergeStones(List<SpiritStoneData> stones, SpiritStoneSize targetSize) {
        PillGrade minGrade = stones.get(0).grade();
        int[] totals = new int[SpiritElement.values().length];
        int totalElem = 0;
        for (SpiritStoneData d : stones) {
            if (d.grade().ordinal() < minGrade.ordinal()) {
                minGrade = d.grade();
            }
            for (SpiritElement el : SpiritElement.values()) {
                int amt = d.amountOf(el);
                totals[el.ordinal()] += amt;
                totalElem += amt;
            }
        }
        if (totalElem == 0) {
            return new SpiritStoneData(targetSize, minGrade, 0, 0, 0, 0, 0);
        }
        int firstIdx = -1, secondIdx = -1;
        for (int i = 0; i < totals.length; i++) {
            if (totals[i] <= 0) continue;
            if (firstIdx < 0 || totals[i] > totals[firstIdx]) {
                secondIdx = firstIdx;
                firstIdx = i;
            } else if (secondIdx < 0 || totals[i] > totals[secondIdx]) {
                secondIdx = i;
            }
        }
        int[] q = new int[totals.length];
        if (secondIdx >= 0 && totals[secondIdx] * 3 >= totals[firstIdx]) {
            q[firstIdx] = 50;
            q[secondIdx] = 50;
        } else if (firstIdx >= 0) {
            q[firstIdx] = 100;
        }
        return new SpiritStoneData(targetSize, minGrade, q[0], q[1], q[2], q[3], q[4]);
    }

    private static ItemStack collectSingleSpiritBlock(CraftingRecipeInput input) {
        ItemStack found = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getStackInSlot(i);
            if (s.isEmpty()) {
                continue;
            }
            if (!s.isOf(ModBlocks.SPIRIT_STONE_BLOCK.asItem()) || !found.isEmpty()) {
                return ItemStack.EMPTY;
            }
            found = s;
        }
        return found;
    }

    private static List<SpiritStoneData> collectStones(CraftingRecipeInput input) {
        List<SpiritStoneData> list = new ArrayList<>();
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getStackInSlot(i);
            if (s.isEmpty()) {
                continue;
            }
            if (!(s.getItem() instanceof SpiritStoneItem)) {
                return null;
            }
            list.add(SpiritStoneItem.getData(s));
        }
        return list.isEmpty() ? null : list;
    }

    @Override
    public RecipeSerializer<SpiritStoneUpgradeRecipe> getSerializer() {
        return SERIALIZER;
    }
}
