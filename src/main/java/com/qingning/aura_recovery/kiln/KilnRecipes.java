package com.qingning.aura_recovery.kiln;

import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.item.ModItems;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * 宋式瓷窑烧制配方表：
 * 支持「素胚 + 可选釉彩添料 + 窑温档位」烧出不同窑变成品，并全面兼容青瓦、琉璃瓦、酒坛、茶盏等模组原有陶瓦器物！
 */
public final class KilnRecipes {

    /**
     * @param input      素胚或待烧原料
     * @param glaze      可选釉彩/窑变添料（null 表示无需添料）
     * @param minTemp    要求最低窑温（°C，最高 1300°C）
     * @param fireTicks  烧制所需刻数
     * @param output     产出物品与数量
     */
    public record KilnRecipe(
            Item input,
            @Nullable Item glaze,
            int minTemp,
            int fireTicks,
            ItemStack output
    ) {
        public boolean matches(ItemStack inputStack, ItemStack glazeStack) {
            if (inputStack.isEmpty() || !inputStack.isOf(this.input)) {
                return false;
            }
            if (this.glaze != null) {
                return !glazeStack.isEmpty() && glazeStack.isOf(this.glaze);
            }
            return true;
        }
    }

    private KilnRecipes() {
    }

    /**
     * 按优先级查找匹配配方（带釉彩添料的专属窑变配方优先于无釉基础配方）。
     */
    public static @Nullable KilnRecipe match(ItemStack input, ItemStack glaze) {
        if (input.isEmpty()) {
            return null;
        }
        List<KilnRecipe> all = allRecipes();
        // 1. 先匹配带釉彩添料的配方
        if (!glaze.isEmpty()) {
            for (KilnRecipe r : all) {
                if (r.glaze() != null && r.matches(input, glaze)) {
                    return r;
                }
            }
        }
        // 2. 再匹配无釉彩的基础配方
        for (KilnRecipe r : all) {
            if (r.glaze() == null && r.matches(input, glaze)) {
                return r;
            }
        }
        return null;
    }

    public static boolean isValidInput(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (KilnRecipe r : allRecipes()) {
            if (stack.isOf(r.input())) {
                return true;
            }
        }
        return false;
    }

    public static boolean isValidGlaze(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (KilnRecipe r : allRecipes()) {
            if (r.glaze() != null && stack.isOf(r.glaze())) {
                return true;
            }
        }
        return false;
    }

    public static List<KilnRecipe> allRecipes() {
        return List.of(
                // ---- 宣德篆香炉（打香篆专属宽口炉） ----
                new KilnRecipe(ModItems.UNFIRED_SEAL_BURNER, null, 850, 170, new ItemStack(ModBlocks.XUANDE_SEAL_BURNER.asItem(), 1)),

                // ---- 雅室花瓶（青瓷胆瓶 / 沉沙金屑窑变金缮梅瓶） ----
                new KilnRecipe(ModItems.UNFIRED_VASE, ModItems.SUNKEN_GOLD_DUST, 1040, 200, new ItemStack(ModBlocks.KINTSUGI_VASE.asItem(), 1)),
                new KilnRecipe(ModItems.UNFIRED_VASE, null, 860, 165, new ItemStack(ModBlocks.CELADON_VASE.asItem(), 1)),

                // ---- 宋代建盏系列（不同釉料与窑温出不同窑变！） ----
                new KilnRecipe(ModItems.UNFIRED_JIANZHAN, ModItems.SUNKEN_GOLD_DUST, 1100, 220, new ItemStack(ModItems.JIANZHAN_YOBEN, 1)),
                new KilnRecipe(ModItems.UNFIRED_JIANZHAN, ModItems.CANGMING_IRON_SAND, 920, 180, new ItemStack(ModItems.JIANZHAN_HARE_FUR, 1)),
                new KilnRecipe(ModItems.UNFIRED_JIANZHAN, null, 750, 150, new ItemStack(ModItems.JIANZHAN_BLACK, 1)),

                // ---- 模组原有古建青瓦 / 翡翠琉璃瓦 / 鎏金琉璃瓦（成窑批量高产！） ----
                new KilnRecipe(ModItems.UNFIRED_TILE_MIX, ModItems.SUNKEN_GOLD_DUST, 950, 140, new ItemStack(ModBlocks.GOLD_GLAZED_TILES.asItem(), 2)),
                new KilnRecipe(ModItems.UNFIRED_TILE_MIX, Items.GOLD_NUGGET, 950, 140, new ItemStack(ModBlocks.GOLD_GLAZED_TILES.asItem(), 2)),
                new KilnRecipe(ModItems.UNFIRED_TILE_MIX, ModItems.INK_BAMBOO_SAP, 900, 140, new ItemStack(ModBlocks.JADE_GLAZED_TILES.asItem(), 2)),
                new KilnRecipe(ModItems.UNFIRED_TILE_MIX, Items.EMERALD, 900, 140, new ItemStack(ModBlocks.JADE_GLAZED_TILES.asItem(), 2)),
                new KilnRecipe(ModItems.UNFIRED_TILE_MIX, null, 650, 120, new ItemStack(ModBlocks.CYAN_ROOF_TILES.asItem(), 2)),

                // ---- 模组原有陶瓷器物（灵酿酒坛、素瓷茶盏） ----
                new KilnRecipe(Items.CLAY, ModItems.CANGMING_IRON_SAND, 850, 180, new ItemStack(ModBlocks.BREWING_JAR.asItem(), 1)),
                new KilnRecipe(Items.CLAY_BALL, Items.LAPIS_LAZULI, 750, 130, new ItemStack(ModItems.TEA_CUP, 1)),

                // ---- 原版砖瓦陶玻（古窑增产高效烧制） ----
                new KilnRecipe(Items.CLAY_BALL, null, 550, 100, new ItemStack(Items.BRICK, 2)),
                new KilnRecipe(Items.CLAY, null, 600, 120, new ItemStack(Items.TERRACOTTA, 2)),
                new KilnRecipe(Items.SAND, null, 700, 110, new ItemStack(Items.GLASS, 2)),
                new KilnRecipe(Items.COBBLESTONE, null, 600, 100, new ItemStack(Items.STONE, 2))
        );
    }
}
