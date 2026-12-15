package com.qingning.aura_recovery.compendium;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * 书内右页可视化配方 / 器物陈列卡片：
 * <ul>
 *   <li>{@link Kind#CRAFTING_3X3}：手绘宣纸 3×3 合成图谱；</li>
 *   <li>{@link Kind#KILN_FIRING}：古窑烧制卡片（素胚 + 可选釉料 + 风门火候 → 窑变成品）；</li>
 *   <li>{@link Kind#SHOWCASE}：关联风物 / 成品器物图鉴陈列格。</li>
 * </ul>
 */
public record CompendiumRecipeCard(
        Kind kind,
        String caption,
        List<Supplier<ItemStack>> inputs,
        @Nullable Supplier<ItemStack> glaze,
        @Nullable Supplier<ItemStack> output,
        int outputCount,
        String extraTag
) {
    public enum Kind {
        CRAFTING_3X3,
        KILN_FIRING,
        SHOWCASE
    }

    public static CompendiumRecipeCard crafting(String caption, List<Supplier<ItemStack>> grid9,
                                                Supplier<ItemStack> output, int count) {
        return new CompendiumRecipeCard(Kind.CRAFTING_3X3, caption, grid9, null, output, count, "");
    }

    public static CompendiumRecipeCard kiln(String caption, Supplier<ItemStack> input,
                                            @Nullable Supplier<ItemStack> glaze, String fireTag,
                                            Supplier<ItemStack> output, int count) {
        return new CompendiumRecipeCard(Kind.KILN_FIRING, caption, List.of(input), glaze, output, count, fireTag);
    }

    public static CompendiumRecipeCard showcase(String caption, List<Supplier<ItemStack>> items, String note) {
        return new CompendiumRecipeCard(Kind.SHOWCASE, caption, items, null, null, 0, note);
    }

    public static Supplier<ItemStack> of(Item item) {
        return () -> new ItemStack(item);
    }

    public static Supplier<ItemStack> empty() {
        return () -> ItemStack.EMPTY;
    }
}
