package com.qingning.aura_recovery.datagen;

import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.item.ModItemGroups;
import com.qingning.aura_recovery.item.ModItems;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.data.recipe.RecipeExporter;
import net.minecraft.data.recipe.RecipeGenerator;
import net.minecraft.item.*;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.ShapelessRecipe;
import net.minecraft.recipe.SmeltingRecipe;
import net.minecraft.recipe.book.CookingRecipeCategory;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.recipe.book.RecipeBookCategory;
import net.minecraft.recipe.book.RecipeCategory;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.StringIdentifiable;


import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static com.qingning.aura_recovery.block.ModBlocks.*;
import static net.minecraft.registry.RegistryKeys.ITEM;

public class AuraRecoveryRecipesProvider extends FabricRecipeProvider {

    public AuraRecoveryRecipesProvider(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registriesFuture) {
        super(output, registriesFuture);
    }

    @Override
    protected RecipeGenerator getRecipeGenerator(RegistryWrapper.WrapperLookup registryLookup, RecipeExporter recipeExporter) {
        return new RecipeGenerator(registryLookup, recipeExporter) {


            @Override
            public void generate() {

                // 花岗岩 / 闪长岩 / 安山岩 石砖变体配方（合成、熔炼裂纹、切石机）
                offerStoneBrickVariantRecipes(net.minecraft.block.Blocks.GRANITE, net.minecraft.block.Blocks.POLISHED_GRANITE,
                        GRANITE_BRICKS, CRACKED_GRANITE_BRICKS, GRANITE_BRICK_STAIRS, GRANITE_BRICK_SLAB, GRANITE_BRICK_WALL);
                offerStoneBrickVariantRecipes(net.minecraft.block.Blocks.DIORITE, net.minecraft.block.Blocks.POLISHED_DIORITE,
                        DIORITE_BRICKS, CRACKED_DIORITE_BRICKS, DIORITE_BRICK_STAIRS, DIORITE_BRICK_SLAB, DIORITE_BRICK_WALL);
                offerStoneBrickVariantRecipes(net.minecraft.block.Blocks.ANDESITE, net.minecraft.block.Blocks.POLISHED_ANDESITE,
                        ANDESITE_BRICKS, CRACKED_ANDESITE_BRICKS, ANDESITE_BRICK_STAIRS, ANDESITE_BRICK_SLAB, ANDESITE_BRICK_WALL);

                // 九州四大石材建筑装饰全套配方（磨制平滑石 / 石砖 / 楼梯 / 台阶 / 墙 / 雕纹石砖）
                offerJiuzhouStoneDecorRecipes(WITHERED_VEIN_STONE, POLISHED_WITHERED_VEIN_STONE,
                        WITHERED_VEIN_STONE_BRICKS, WITHERED_VEIN_STONE_BRICK_STAIRS, WITHERED_VEIN_STONE_BRICK_SLAB,
                        WITHERED_VEIN_STONE_BRICK_WALL, CHISELED_WITHERED_VEIN_STONE_BRICKS);
                offerJiuzhouStoneDecorRecipes(FROST_SHA_STONE, POLISHED_FROST_SHA_STONE,
                        FROST_SHA_STONE_BRICKS, FROST_SHA_STONE_BRICK_STAIRS, FROST_SHA_STONE_BRICK_SLAB,
                        FROST_SHA_STONE_BRICK_WALL, CHISELED_FROST_SHA_STONE_BRICKS);
                offerJiuzhouStoneDecorRecipes(DANXIA_RED_ROCK, POLISHED_DANXIA_RED_ROCK,
                        DANXIA_RED_ROCK_BRICKS, DANXIA_RED_ROCK_BRICK_STAIRS, DANXIA_RED_ROCK_BRICK_SLAB,
                        DANXIA_RED_ROCK_BRICK_WALL, CHISELED_DANXIA_RED_ROCK_BRICKS);
                offerJiuzhouStoneDecorRecipes(CANGMING_SLATE, POLISHED_CANGMING_SLATE,
                        CANGMING_SLATE_BRICKS, CANGMING_SLATE_BRICK_STAIRS, CANGMING_SLATE_BRICK_SLAB,
                        CANGMING_SLATE_BRICK_WALL, CHISELED_CANGMING_SLATE_BRICKS);

                // ---- 宗门古建匠作配方 ----
                // 1. 素瓦坯：2 黏土球 + 2 砂土 -> 4 素瓦坯（黏土掺砂土制坯）
                createShaped(RecipeCategory.MISC, ModItems.UNFIRED_TILE_MIX, 4)
                        .pattern("CD")
                        .pattern("DC")
                        .input('C', Items.CLAY_BALL)
                        .input('D', Items.COARSE_DIRT)
                        .criterion(hasItem(Items.CLAY_BALL), conditionsFromItem(Items.CLAY_BALL))
                        .offerTo(exporter);
                // 2. 窑烧青灰筒瓦：熔炉烧制素瓦坯 -> 青灰筒瓦
                offerSmelting(List.of(ModItems.UNFIRED_TILE_MIX), RecipeCategory.BUILDING_BLOCKS, CYAN_ROOF_TILES, 0.35F, 200, "roof_tiles");
                // 3. 灵石上釉琉璃瓦：4 青灰筒瓦 + 1 灵石 (+ 金粒) -> 4 青玉/鎏金琉璃瓦
                createShaped(RecipeCategory.BUILDING_BLOCKS, JADE_GLAZED_TILES, 4)
                        .pattern(" T ")
                        .pattern("TST")
                        .pattern(" T ")
                        .input('T', CYAN_ROOF_TILES)
                        .input('S', ModItems.SPIRIT_STONE)
                        .criterion(hasItem(CYAN_ROOF_TILES), conditionsFromItem(CYAN_ROOF_TILES))
                        .offerTo(exporter);
                createShaped(RecipeCategory.BUILDING_BLOCKS, GOLD_GLAZED_TILES, 4)
                        .pattern("GTG")
                        .pattern("TST")
                        .pattern(" T ")
                        .input('T', CYAN_ROOF_TILES)
                        .input('S', ModItems.SPIRIT_STONE)
                        .input('G', Items.GOLD_NUGGET)
                        .criterion(hasItem(CYAN_ROOF_TILES), conditionsFromItem(CYAN_ROOF_TILES))
                        .offerTo(exporter);
                // 瓦楼梯、瓦台阶与片状真瓦（工作台 + 切石机）
                offerTileVariants(CYAN_ROOF_TILES, CYAN_ROOF_TILE_STAIRS, CYAN_ROOF_TILE_SLAB, CYAN_ROOF_TILE_SHEET);
                offerTileVariants(JADE_GLAZED_TILES, JADE_GLAZED_TILE_STAIRS, JADE_GLAZED_TILE_SLAB, JADE_GLAZED_TILE_SHEET);
                offerTileVariants(GOLD_GLAZED_TILES, GOLD_GLAZED_TILE_STAIRS, GOLD_GLAZED_TILE_SLAB, GOLD_GLAZED_TILE_SHEET);
                // 中式屋顶进阶构件：斜瓦 / 正脊瓦 / 飞檐翘角 / 鸱吻脊兽
                offerRoofOrnamentRecipes(CYAN_ROOF_TILES, CYAN_SLOPED_ROOF_TILE, CYAN_ROOF_RIDGE, CYAN_FLYING_EAVE, CYAN_ROOF_FINIAL);
                offerRoofOrnamentRecipes(JADE_GLAZED_TILES, JADE_SLOPED_ROOF_TILE, JADE_ROOF_RIDGE, JADE_FLYING_EAVE, JADE_ROOF_FINIAL);
                offerRoofOrnamentRecipes(GOLD_GLAZED_TILES, GOLD_SLOPED_ROOF_TILE, GOLD_ROOF_RIDGE, GOLD_FLYING_EAVE, GOLD_ROOF_FINIAL);

                // 4. 朱红漆木柱：4 桃木原木 + 1 红色染料 -> 4 朱红漆木柱
                createShaped(RecipeCategory.BUILDING_BLOCKS, VERMILION_PILLAR, 4)
                        .pattern(" L ")
                        .pattern("LDL")
                        .pattern(" L ")
                        .input('L', PEACH_LOG)
                        .input('D', Items.RED_DYE)
                        .criterion(hasItem(PEACH_LOG), conditionsFromItem(PEACH_LOG))
                        .offerTo(exporter);
                // 5. 汉白玉雕花柱：2 闪长岩砖竖排 -> 2 汉白玉雕花柱（亦支持切石机）
                createShaped(RecipeCategory.BUILDING_BLOCKS, WHITE_JADE_PILLAR, 2)
                        .pattern("B")
                        .pattern("B")
                        .input('B', DIORITE_BRICKS)
                        .criterion(hasItem(DIORITE_BRICKS), conditionsFromItem(DIORITE_BRICKS))
                        .offerTo(exporter);
                offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, WHITE_JADE_PILLAR, DIORITE_BRICKS);
                offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, WHITE_JADE_PILLAR, net.minecraft.block.Blocks.POLISHED_DIORITE);
                // 6. 古风粉墙：4 黏土球 + 4 砂土 + 1 骨粉 -> 8 古风粉墙（石灰粉刷白墙）
                createShaped(RecipeCategory.BUILDING_BLOCKS, WHITE_PLASTER_WALL, 8)
                        .pattern("CDC")
                        .pattern("DBD")
                        .pattern("CDC")
                        .input('C', Items.CLAY_BALL)
                        .input('D', Items.COARSE_DIRT)
                        .input('B', Items.BONE_MEAL)
                        .criterion(hasItem(Items.CLAY_BALL), conditionsFromItem(Items.CLAY_BALL))
                        .offerTo(exporter);
                // 7. 青石板路砖：2 安山岩 + 2 深板岩圆石 -> 4 青石板路砖
                createShaped(RecipeCategory.BUILDING_BLOCKS, BLUESTONE_PAVING, 4)
                        .pattern("AD")
                        .pattern("DA")
                        .input('A', net.minecraft.block.Blocks.ANDESITE)
                        .input('D', net.minecraft.block.Blocks.COBBLED_DEEPSLATE)
                        .criterion(hasItem(net.minecraft.block.Blocks.ANDESITE), conditionsFromItem(net.minecraft.block.Blocks.ANDESITE))
                        .offerTo(exporter);
                offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, BLUESTONE_PAVING, ANDESITE_BRICKS);
                // 8. 桃木镂空花窗：4 桃木木板 + 4 木棍 -> 8 桃木镂空花窗
                createShaped(RecipeCategory.DECORATIONS, PEACH_LATTICE_WINDOW, 8)
                        .pattern("PSP")
                        .pattern("S S")
                        .pattern("PSP")
                        .input('P', PEACH_PLANKS)
                        .input('S', Items.STICK)
                        .criterion(hasItem(PEACH_PLANKS), conditionsFromItem(PEACH_PLANKS))
                        .offerTo(exporter);
                // 9. 宗门石灯笼：4 石砖 + 1 灵石 -> 2 宗门石灯笼
                createShaped(RecipeCategory.DECORATIONS, SECT_STONE_LANTERN, 2)
                        .pattern(" B ")
                        .pattern("BSB")
                        .pattern(" B ")
                        .input('B', net.minecraft.block.Blocks.STONE_BRICKS)
                        .input('S', ModItems.SPIRIT_STONE)
                        .criterion(hasItem(ModItems.SPIRIT_STONE), conditionsFromItem(ModItems.SPIRIT_STONE))
                        .offerTo(exporter);
                // 10. 修仙蒲团：3 白色羊毛 + 2 干草块 + 1 青色染料 -> 1 修仙蒲团
                createShaped(RecipeCategory.DECORATIONS, MEDITATION_CUSHION, 1)
                        .pattern("WDW")
                        .pattern("HWH")
                        .input('W', Items.WHITE_WOOL)
                        .input('D', Items.CYAN_DYE)
                        .input('H', Items.HAY_BLOCK)
                        .criterion(hasItem(Items.HAY_BLOCK), conditionsFromItem(Items.HAY_BLOCK))
                        .offerTo(exporter);
                // 11. 青铜三足香炉：4 铜锭 + 1 金锭 + 1 木炭 -> 1 青铜三足香炉
                createShaped(RecipeCategory.DECORATIONS, BRONZE_INCENSE_BURNER, 1)
                        .pattern("CGC")
                        .pattern("CKC")
                        .pattern(" C ")
                        .input('C', Items.COPPER_INGOT)
                        .input('G', Items.GOLD_INGOT)
                        .input('K', Items.CHARCOAL)
                        .criterion(hasItem(Items.COPPER_INGOT), conditionsFromItem(Items.COPPER_INGOT))
                        .offerTo(exporter);
                // 12. 古风山水大座屏：桃木木板 + 金锭 + 画 + 桃木原木 -> 1 古风山水大座屏
                createShaped(RecipeCategory.DECORATIONS, ANTIQUE_SCREEN, 1)
                        .pattern("PGP")
                        .pattern("PAP")
                        .pattern("L L")
                        .input('P', PEACH_PLANKS)
                        .input('G', Items.GOLD_INGOT)
                        .input('A', Items.PAINTING)
                        .input('L', PEACH_LOG)
                        .criterion(hasItem(PEACH_PLANKS), conditionsFromItem(PEACH_PLANKS))
                        .offerTo(exporter);
                // 13. 3x3x3 紫金八卦炼丹炉：铜块 + 金块 + 灵石 + 高炉 -> 1 炼丹炉
                createShaped(RecipeCategory.MISC, ALCHEMY_FURNACE, 1)
                        .pattern("CGC")
                        .pattern("CFC")
                        .pattern("CBC")
                        .input('C', Items.COPPER_BLOCK)
                        .input('G', Items.GOLD_BLOCK)
                        .input('F', ModItems.SPIRIT_STONE)
                        .input('B', Items.BLAST_FURNACE)
                        .criterion(hasItem(Items.COPPER_BLOCK), conditionsFromItem(Items.COPPER_BLOCK))
                        .offerTo(exporter);

                // ---- 符修四宝与画符案 ----
                // 黄纸符底：3 纸 + 1 黄色染料 -> 4 黄纸符底
                createShapeless(RecipeCategory.MISC, ModItems.YELLOW_TALISMAN_PAPER, 4)
                        .input(Items.PAPER, 3)
                        .input(Items.YELLOW_DYE)
                        .criterion(hasItem(Items.PAPER), conditionsFromItem(Items.PAPER))
                        .offerTo(exporter);
                // 朱砂灵墨：玻璃瓶 + 2 红石 + 红色染料 -> 4 朱砂灵墨
                createShapeless(RecipeCategory.MISC, ModItems.CINNABAR_INK, 4)
                        .input(Items.GLASS_BOTTLE)
                        .input(Items.REDSTONE, 2)
                        .input(Items.RED_DYE)
                        .criterion(hasItem(Items.REDSTONE), conditionsFromItem(Items.REDSTONE))
                        .offerTo(exporter);
                // 灵笔：木棍 + 金锭 + 羽毛
                createShaped(RecipeCategory.TOOLS, ModItems.SPIRIT_BRUSH, 1)
                        .pattern("  S")
                        .pattern(" G ")
                        .pattern("F  ")
                        .input('S', Items.STICK)
                        .input('G', Items.GOLD_INGOT)
                        .input('F', Items.FEATHER)
                        .criterion(hasItem(Items.FEATHER), conditionsFromItem(Items.FEATHER))
                        .offerTo(exporter);
                // 多形态拼接【木案】（3 木板 + 2 木棍 -> 2 木案）
                createShaped(RecipeCategory.DECORATIONS, ModBlocks.WOODEN_TABLE, 2)
                        .pattern("PPP")
                        .pattern("S S")
                        .input('P', ItemTags.PLANKS)
                        .input('S', Items.STICK)
                        .criterion(hasItem(Items.STICK), conditionsFromItem(Items.STICK))
                        .offerTo(exporter);
                // 桌面摆件【笔砚】（摆在木案上开启静案画符）
                createShaped(RecipeCategory.DECORATIONS, ModItems.BRUSH_INKSTONE, 1)
                        .pattern("YIC")
                        .pattern(" S ")
                        .input('Y', ModItems.YELLOW_TALISMAN_PAPER)
                        .input('I', Items.GOLD_NUGGET)
                        .input('C', ModItems.CINNABAR_INK)
                        .input('S', ItemTags.SLABS)
                        .criterion(hasItem(ModItems.YELLOW_TALISMAN_PAPER), conditionsFromItem(ModItems.YELLOW_TALISMAN_PAPER))
                        .offerTo(exporter);
                // 阵眼阵盘：石砖 + 金锭 + 朱砂灵墨
                createShaped(RecipeCategory.DECORATIONS, ModBlocks.ARRAY_CORE, 1)
                        .pattern("BGB")
                        .pattern("GCG")
                        .pattern("BGB")
                        .input('B', Items.STONE_BRICKS)
                        .input('G', Items.GOLD_INGOT)
                        .input('C', ModItems.CINNABAR_INK)
                        .criterion(hasItem(ModItems.CINNABAR_INK), conditionsFromItem(ModItems.CINNABAR_INK))
                        .offerTo(exporter);
                // 净尘灵布：2 白色羊毛 + 1 纸 -> 1 净尘灵布（擦拭地上灵墨阵纹）
                createShapeless(RecipeCategory.TOOLS, ModItems.INK_ERASER_CLOTH, 1)
                        .input(Items.WHITE_WOOL, 2)
                        .input(Items.PAPER)
                        .criterion(hasItem(Items.WHITE_WOOL), conditionsFromItem(Items.WHITE_WOOL))
                        .offerTo(exporter);
                // 灵石袋：皮革 + 线 + 金锭 -> 27 格修仙收纳袋
                createShaped(RecipeCategory.TOOLS, ModItems.SPIRIT_STONE_POUCH, 1)
                        .pattern(" S ")
                        .pattern("LGL")
                        .pattern(" L ")
                        .input('S', Items.STRING)
                        .input('L', Items.LEATHER)
                        .input('G', Items.GOLD_INGOT)
                        .criterion(hasItem(Items.LEATHER), conditionsFromItem(Items.LEATHER))
                        .offerTo(exporter);

                // ---- 器修三步炼器工坊与炼器灵锤 ----
                createShaped(RecipeCategory.DECORATIONS, ModBlocks.SPIRIT_SMELTER, 1)
                        .pattern("IGI")
                        .pattern("IFI")
                        .pattern("BBB")
                        .input('I', Items.IRON_INGOT)
                        .input('G', Items.GOLD_INGOT)
                        .input('F', Items.BLAST_FURNACE)
                        .input('B', Items.STONE_BRICKS)
                        .criterion(hasItem(Items.BLAST_FURNACE), conditionsFromItem(Items.BLAST_FURNACE))
                        .offerTo(exporter);
                createShaped(RecipeCategory.DECORATIONS, ModBlocks.FORGING_ANVIL, 1)
                        .pattern("III")
                        .pattern(" G ")
                        .pattern("PPP")
                        .input('I', Items.IRON_INGOT)
                        .input('G', Items.GOLD_INGOT)
                        .input('P', ItemTags.PLANKS)
                        .criterion(hasItem(Items.IRON_INGOT), conditionsFromItem(Items.IRON_INGOT))
                        .offerTo(exporter);
                createShaped(RecipeCategory.DECORATIONS, ModBlocks.QUENCHING_POOL, 1)
                        .pattern("BWB")
                        .pattern("BGB")
                        .pattern("BBB")
                        .input('B', Items.STONE_BRICKS)
                        .input('W', Items.WATER_BUCKET)
                        .input('G', Items.GOLD_INGOT)
                        .criterion(hasItem(Items.WATER_BUCKET), conditionsFromItem(Items.WATER_BUCKET))
                        .offerTo(exporter);
                createShaped(RecipeCategory.TOOLS, ModItems.REFINING_HAMMER, 1)
                        .pattern("IGI")
                        .pattern(" S ")
                        .pattern(" S ")
                        .input('I', Items.IRON_INGOT)
                        .input('G', Items.GOLD_INGOT)
                        .input('S', Items.STICK)
                        .criterion(hasItem(Items.IRON_INGOT), conditionsFromItem(Items.IRON_INGOT))
                        .offerTo(exporter);
                // 桌面摆件【刻刀架】（摆在木案上开启百工一器一艺手作）
                createShaped(RecipeCategory.DECORATIONS, ModItems.CARVING_KIT, 1)
                        .pattern("CTS")
                        .pattern(" P ")
                        .input('C', Items.COPPER_INGOT)
                        .input('T', Items.STRING)
                        .input('S', ModItems.SPIRIT_STONE)
                        .input('P', ItemTags.PLANKS)
                        .criterion(hasItem(ModItems.SPIRIT_STONE), conditionsFromItem(ModItems.SPIRIT_STONE))
                        .offerTo(exporter);
                // 书斋案头小摆件：【小香炉】、【茶盏】、【书卷】
                createShaped(RecipeCategory.DECORATIONS, ModItems.DESK_INCENSE, 1)
                        .pattern(" G ")
                        .pattern("CKC")
                        .input('G', Items.GOLD_NUGGET)
                        .input('C', Items.COPPER_INGOT)
                        .input('K', Items.CHARCOAL)
                        .criterion(hasItem(Items.COPPER_INGOT), conditionsFromItem(Items.COPPER_INGOT))
                        .offerTo(exporter);
                createShaped(RecipeCategory.DECORATIONS, ModItems.TEA_CUP, 2)
                        .pattern(" L ")
                        .pattern("C C")
                        .input('L', ItemTags.LEAVES)
                        .input('C', Items.CLAY_BALL)
                        .criterion(hasItem(Items.CLAY_BALL), conditionsFromItem(Items.CLAY_BALL))
                        .offerTo(exporter);
                createShaped(RecipeCategory.DECORATIONS, ModItems.SCROLL_STACK, 2)
                        .pattern("PS")
                        .pattern("PT")
                        .input('P', Items.PAPER)
                        .input('S', Items.STICK)
                        .input('T', Items.STRING)
                        .criterion(hasItem(Items.PAPER), conditionsFromItem(Items.PAPER))
                        .offerTo(exporter);

                // ---- 体修、灵植与灵酿匠作配方 ----
                // 1. 灵药浴桶（杉木/灵木板 + 铜锭箍圈 + 炼药锅/水桶意象）
                createShaped(RecipeCategory.DECORATIONS, ModBlocks.MEDICINAL_BATH_TUB, 1)
                        .pattern("P P")
                        .pattern("CBC")
                        .pattern("PPP")
                        .input('P', ItemTags.PLANKS)
                        .input('C', Items.COPPER_INGOT)
                        .input('B', Items.BUCKET)
                        .criterion(hasItem(Items.COPPER_INGOT), conditionsFromItem(Items.COPPER_INGOT))
                        .offerTo(exporter);

                // 2. 蕴灵沃土（泥土 + 炼丹药渣/骨粉 + 通用灵石 -> 4 蕴灵沃土）
                createShaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SPIRIT_SOIL, 4)
                        .pattern("DD")
                        .pattern("MS")
                        .input('D', Items.DIRT)
                        .input('M', ModItems.MEDICINAL_DREGS)
                        .input('S', ModItems.SPIRIT_STONE)
                        .criterion(hasItem(ModItems.SPIRIT_STONE), conditionsFromItem(ModItems.SPIRIT_STONE))
                        .offerTo(exporter);

                // 3. 灵酿酒坛（红砖/陶瓦烧制的抱坛 + 红羊毛封口布）
                createShaped(RecipeCategory.DECORATIONS, ModBlocks.BREWING_JAR, 1)
                        .pattern(" R ")
                        .pattern("B B")
                        .pattern("BBB")
                        .input('R', Items.RED_WOOL)
                        .input('B', Items.BRICK)
                        .criterion(hasItem(Items.BRICK), conditionsFromItem(Items.BRICK))
                        .offerTo(exporter);

                // 4. 灵酒葫芦（浸灵木/桃木板 + 金粒 + 红线/灵石）
                createShaped(RecipeCategory.TOOLS, ModItems.SPIRIT_WINE_GOURD, 1)
                        .pattern(" S ")
                        .pattern("PGP")
                        .pattern(" P ")
                        .input('S', ModItems.SPIRIT_STONE)
                        .input('G', Items.GOLD_NUGGET)
                        .input('P', ModBlocks.PEACH_PLANKS)
                        .criterion(hasItem(ModBlocks.PEACH_PLANKS), conditionsFromItem(ModBlocks.PEACH_PLANKS))
                        .offerTo(exporter);

                // ---- 双书指导典籍防丢失补做配方（《寻仙复道》与《仙工开物》） ----
                createShapeless(RecipeCategory.MISC, ModItems.SEEKING_IMMORTALITY_TOME, 1)
                        .input(Items.BOOK)
                        .input(ModItems.SPIRIT_STONE)
                        .criterion(hasItem(Items.BOOK), conditionsFromItem(Items.BOOK))
                        .offerTo(exporter);
                // 寻脉罗盘：观气寻龙，定位九锁封脉古洞
                createShaped(RecipeCategory.TOOLS, ModItems.VEIN_COMPASS, 1)
                        .pattern(" S ")
                        .pattern("ICI")
                        .pattern(" S ")
                        .input('S', ModItems.SPIRIT_STONE)
                        .input('I', Items.IRON_INGOT)
                        .input('C', Items.COMPASS)
                        .criterion(hasItem(Items.COMPASS), conditionsFromItem(Items.COMPASS))
                        .offerTo(exporter);

                // ---- 九州特产加工配方 ----
                // 苍冥玄铁砂：海玄石 + 粗铁研炼成锻造玄铁砂
                createShaped(RecipeCategory.MISC, ModItems.CANGMING_IRON_SAND, 4)
                        .pattern("SI")
                        .pattern("IS")
                        .input('S', ModBlocks.CANGMING_SLATE)
                        .input('I', Items.RAW_IRON)
                        .criterion(hasItem(ModBlocks.CANGMING_SLATE), conditionsFromItem(ModBlocks.CANGMING_SLATE))
                        .offerTo(exporter);
                // 天然朱砂晶直接研成朱砂墨（高效率替代配方）
                createShapeless(RecipeCategory.MISC, ModItems.CINNABAR_INK, 2)
                        .input(ModItems.NATURAL_CINNABAR)
                        .input(Items.GLASS_BOTTLE)
                        .criterion(hasItem(ModItems.NATURAL_CINNABAR), conditionsFromItem(ModItems.NATURAL_CINNABAR))
                        .offerTo(exporter, "cinnabar_ink_from_natural_cinnabar");

                // ---- 九州装饰 × 功能特色方块配方 ----
                // 霜纹冰灯：寒煞玄石 + 玄冰晶屑
                createShaped(RecipeCategory.DECORATIONS, ModBlocks.FROST_ICE_LANTERN, 2)
                        .pattern(" S ")
                        .pattern("SDS")
                        .pattern(" S ")
                        .input('S', ModBlocks.FROST_SHA_STONE)
                        .input('D', ModItems.FROST_CRYSTAL_DUST)
                        .criterion(hasItem(ModItems.FROST_CRYSTAL_DUST), conditionsFromItem(ModItems.FROST_CRYSTAL_DUST))
                        .offerTo(exporter);
                // 竹泉惊鹿：玉节竹 + 青苔灵石
                createShaped(RecipeCategory.DECORATIONS, ModBlocks.BAMBOO_SHISHI_ODOSHI, 1)
                        .pattern(" B ")
                        .pattern("B B")
                        .pattern("MMM")
                        .input('B', ModBlocks.JADE_BAMBOO)
                        .input('M', ModBlocks.MOSSY_SPIRIT_STONE)
                        .criterion(hasItem(ModBlocks.JADE_BAMBOO), conditionsFromItem(ModBlocks.JADE_BAMBOO))
                        .offerTo(exporter);
                // 驱雾幽灯：幽灯孢子 + 古柏木板 + 寒煞玄石
                createShaped(RecipeCategory.DECORATIONS, ModBlocks.MIST_DISPELLING_LANTERN, 2)
                        .pattern(" P ")
                        .pattern("PGP")
                        .pattern(" S ")
                        .input('P', ModBlocks.ANCIENT_CYPRESS_PLANKS)
                        .input('G', ModItems.GHOST_LAMP_SPORE)
                        .input('S', ModBlocks.FROST_SHA_STONE)
                        .criterion(hasItem(ModItems.GHOST_LAMP_SPORE), conditionsFromItem(ModItems.GHOST_LAMP_SPORE))
                        .offerTo(exporter);
                // 屋檐风铃：木板 + 铜锭 + 金粒 + 线
                createShaped(RecipeCategory.DECORATIONS, ModBlocks.EAVE_WIND_CHIME, 1)
                        .pattern(" P ")
                        .pattern("GCG")
                        .pattern(" S ")
                        .input('P', ItemTags.PLANKS)
                        .input('C', Items.COPPER_INGOT)
                        .input('G', Items.GOLD_NUGGET)
                        .input('S', Items.STRING)
                        .criterion(hasItem(Items.COPPER_INGOT), conditionsFromItem(Items.COPPER_INGOT))
                        .offerTo(exporter);
                // 百花蜜：蜂蜜瓶 + 蒲公英 + 虞美人
                createShapeless(RecipeCategory.FOOD, ModItems.HUNDRED_FLOWER_HONEY, 2)
                        .input(Items.HONEY_BOTTLE)
                        .input(Items.DANDELION)
                        .input(Items.POPPY)
                        .criterion(hasItem(Items.HONEY_BOTTLE), conditionsFromItem(Items.HONEY_BOTTLE))
                        .offerTo(exporter);

                // ---- 宋代雅玩 · 合香与打香篆配方 ----
                // 熏料焙炼：古柏原木 → 熏柏木，赤枫脂 → 熏枫脂
                offerSmelting(List.of(ModBlocks.ANCIENT_CYPRESS_LOG), RecipeCategory.MISC, ModItems.SMOKED_CYPRESS_WOOD, 0.35F, 200, "incense_smoke");
                offerSmelting(List.of(ModItems.CRIMSON_MAPLE_RESIN), RecipeCategory.MISC, ModItems.SMOKED_MAPLE_RESIN, 0.35F, 200, "incense_smoke");

                // 四色香粉合香研粉
                createShapeless(RecipeCategory.MISC, ModItems.CYPRESS_INCENSE_POWDER, 2)
                        .input(ModItems.SMOKED_CYPRESS_WOOD)
                        .input(Items.CHARCOAL)
                        .criterion(hasItem(ModItems.SMOKED_CYPRESS_WOOD), conditionsFromItem(ModItems.SMOKED_CYPRESS_WOOD))
                        .offerTo(exporter);
                createShapeless(RecipeCategory.MISC, ModItems.MAPLE_INCENSE_POWDER, 2)
                        .input(ModItems.SMOKED_MAPLE_RESIN)
                        .input(Items.CHARCOAL)
                        .criterion(hasItem(ModItems.SMOKED_MAPLE_RESIN), conditionsFromItem(ModItems.SMOKED_MAPLE_RESIN))
                        .offerTo(exporter);
                createShapeless(RecipeCategory.MISC, ModItems.LOTUS_INCENSE_POWDER, 2)
                        .input(ModItems.NIGHT_LOTUS_DEW)
                        .input(ModItems.SMOKED_CYPRESS_WOOD)
                        .criterion(hasItem(ModItems.NIGHT_LOTUS_DEW), conditionsFromItem(ModItems.NIGHT_LOTUS_DEW))
                        .offerTo(exporter);
                createShapeless(RecipeCategory.MISC, ModItems.GHOST_INCENSE_POWDER, 2)
                        .input(ModItems.GHOST_LAMP_SPORE)
                        .input(ModItems.SMOKED_CYPRESS_WOOD)
                        .criterion(hasItem(ModItems.GHOST_LAMP_SPORE), conditionsFromItem(ModItems.GHOST_LAMP_SPORE))
                        .offerTo(exporter);

                // 黄铜香篆压印模：金粒作提柄 + 铜锭精铸镂空模框
                createShaped(RecipeCategory.TOOLS, ModItems.INCENSE_SEAL_MOLD, 1)
                        .pattern(" G ")
                        .pattern("CGC")
                        .pattern("CCC")
                        .input('G', Items.GOLD_NUGGET)
                        .input('C', Items.COPPER_INGOT)
                        .criterion(hasItem(Items.COPPER_INGOT), conditionsFromItem(Items.COPPER_INGOT))
                        .offerTo(exporter);

                // ---- 宋式 3×3×3 古窑多方块与素胚配方 ----
                // 耐火窑砖（×4）：红砖 + 黏土球，古朴耐烧
                createShaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.KILN_BRICK, 4)
                        .pattern("BC")
                        .pattern("CB")
                        .input('B', Items.BRICK)
                        .input('C', Items.CLAY_BALL)
                        .criterion(hasItem(Items.BRICK), conditionsFromItem(Items.BRICK))
                        .offerTo(exporter);
                // 宋式瓷窑窑门：耐火窑砖围拱 + 铁锭作门枢 + 熔炉炉心
                createShaped(RecipeCategory.DECORATIONS, ModBlocks.CERAMIC_KILN, 1)
                        .pattern("KKK")
                        .pattern("KFK")
                        .pattern("KIK")
                        .input('K', ModBlocks.KILN_BRICK)
                        .input('F', Items.FURNACE)
                        .input('I', Items.IRON_INGOT)
                        .criterion(hasItem(ModBlocks.KILN_BRICK), conditionsFromItem(ModBlocks.KILN_BRICK))
                        .offerTo(exporter);
                // 素胚建盏（×2）：黏土球 + 苍冥玄铁砂手拉成型
                createShaped(RecipeCategory.MISC, ModItems.UNFIRED_JIANZHAN, 2)
                        .pattern("C C")
                        .pattern("CSC")
                        .input('C', Items.CLAY_BALL)
                        .input('S', ModItems.CANGMING_IRON_SAND)
                        .criterion(hasItem(ModItems.CANGMING_IRON_SAND), conditionsFromItem(ModItems.CANGMING_IRON_SAND))
                        .offerTo(exporter);
                // 素胚篆炉：黏土球 + 铜锭塑形，入古窑烧制成宣德篆香炉
                createShaped(RecipeCategory.MISC, ModItems.UNFIRED_SEAL_BURNER, 1)
                        .pattern("I I")
                        .pattern("C C")
                        .pattern("CIC")
                        .input('C', Items.CLAY_BALL)
                        .input('I', Items.COPPER_INGOT)
                        .criterion(hasItem(Items.COPPER_INGOT), conditionsFromItem(Items.COPPER_INGOT))
                        .offerTo(exporter);

                // 青崖丹枫木系全套合成配方
                createShapeless(RecipeCategory.BUILDING_BLOCKS, CRIMSON_MAPLE_PLANKS, 4)
                        .input(CRIMSON_MAPLE_LOG)
                        .criterion(hasItem(CRIMSON_MAPLE_LOG), conditionsFromItem(CRIMSON_MAPLE_LOG))
                        .offerTo(exporter, "crimson_maple_planks_from_log");
                createShapeless(RecipeCategory.BUILDING_BLOCKS, CRIMSON_MAPLE_PLANKS, 4)
                        .input(CRIMSON_MAPLE_WOOD)
                        .criterion(hasItem(CRIMSON_MAPLE_WOOD), conditionsFromItem(CRIMSON_MAPLE_WOOD))
                        .offerTo(exporter, "crimson_maple_planks_from_wood");
                createShapeless(RecipeCategory.BUILDING_BLOCKS, CRIMSON_MAPLE_PLANKS, 4)
                        .input(STRIPPED_CRIMSON_MAPLE_LOG)
                        .criterion(hasItem(STRIPPED_CRIMSON_MAPLE_LOG), conditionsFromItem(STRIPPED_CRIMSON_MAPLE_LOG))
                        .offerTo(exporter, "crimson_maple_planks_from_stripped_log");
                createShapeless(RecipeCategory.BUILDING_BLOCKS, CRIMSON_MAPLE_PLANKS, 4)
                        .input(STRIPPED_CRIMSON_MAPLE_WOOD)
                        .criterion(hasItem(STRIPPED_CRIMSON_MAPLE_WOOD), conditionsFromItem(STRIPPED_CRIMSON_MAPLE_WOOD))
                        .offerTo(exporter, "crimson_maple_planks_from_stripped_wood");
                offerBarkBlockRecipe(CRIMSON_MAPLE_WOOD, CRIMSON_MAPLE_LOG);
                offerBarkBlockRecipe(STRIPPED_CRIMSON_MAPLE_WOOD, STRIPPED_CRIMSON_MAPLE_LOG);
                generateFamily(com.qingning.aura_recovery.block.ModBlockFamilies.CRIMSON_MAPLE_WOOD,
                        net.minecraft.resource.featuretoggle.FeatureFlags.VANILLA_FEATURES);

                // 九州古柏木系全套合成配方
                createShapeless(RecipeCategory.BUILDING_BLOCKS, ANCIENT_CYPRESS_PLANKS, 4)
                        .input(ANCIENT_CYPRESS_LOG)
                        .criterion(hasItem(ANCIENT_CYPRESS_LOG), conditionsFromItem(ANCIENT_CYPRESS_LOG))
                        .offerTo(exporter, "ancient_cypress_planks_from_log");
                createShapeless(RecipeCategory.BUILDING_BLOCKS, ANCIENT_CYPRESS_PLANKS, 4)
                        .input(ANCIENT_CYPRESS_WOOD)
                        .criterion(hasItem(ANCIENT_CYPRESS_WOOD), conditionsFromItem(ANCIENT_CYPRESS_WOOD))
                        .offerTo(exporter, "ancient_cypress_planks_from_wood");
                createShapeless(RecipeCategory.BUILDING_BLOCKS, ANCIENT_CYPRESS_PLANKS, 4)
                        .input(STRIPPED_ANCIENT_CYPRESS_LOG)
                        .criterion(hasItem(STRIPPED_ANCIENT_CYPRESS_LOG), conditionsFromItem(STRIPPED_ANCIENT_CYPRESS_LOG))
                        .offerTo(exporter, "ancient_cypress_planks_from_stripped_log");
                createShapeless(RecipeCategory.BUILDING_BLOCKS, ANCIENT_CYPRESS_PLANKS, 4)
                        .input(STRIPPED_ANCIENT_CYPRESS_WOOD)
                        .criterion(hasItem(STRIPPED_ANCIENT_CYPRESS_WOOD), conditionsFromItem(STRIPPED_ANCIENT_CYPRESS_WOOD))
                        .offerTo(exporter, "ancient_cypress_planks_from_stripped_wood");
                offerBarkBlockRecipe(ANCIENT_CYPRESS_WOOD, ANCIENT_CYPRESS_LOG);
                offerBarkBlockRecipe(STRIPPED_ANCIENT_CYPRESS_WOOD, STRIPPED_ANCIENT_CYPRESS_LOG);
                generateFamily(com.qingning.aura_recovery.block.ModBlockFamilies.ANCIENT_CYPRESS_WOOD,
                        net.minecraft.resource.featuretoggle.FeatureFlags.VANILLA_FEATURES);

                // 云梦灵柳木系全套合成配方
                createShapeless(RecipeCategory.BUILDING_BLOCKS, SPIRIT_WILLOW_PLANKS, 4)
                        .input(SPIRIT_WILLOW_LOG)
                        .criterion(hasItem(SPIRIT_WILLOW_LOG), conditionsFromItem(SPIRIT_WILLOW_LOG))
                        .offerTo(exporter, "spirit_willow_planks_from_log");
                createShapeless(RecipeCategory.BUILDING_BLOCKS, SPIRIT_WILLOW_PLANKS, 4)
                        .input(SPIRIT_WILLOW_WOOD)
                        .criterion(hasItem(SPIRIT_WILLOW_WOOD), conditionsFromItem(SPIRIT_WILLOW_WOOD))
                        .offerTo(exporter, "spirit_willow_planks_from_wood");
                createShapeless(RecipeCategory.BUILDING_BLOCKS, SPIRIT_WILLOW_PLANKS, 4)
                        .input(STRIPPED_SPIRIT_WILLOW_LOG)
                        .criterion(hasItem(STRIPPED_SPIRIT_WILLOW_LOG), conditionsFromItem(STRIPPED_SPIRIT_WILLOW_LOG))
                        .offerTo(exporter, "spirit_willow_planks_from_stripped_log");
                createShapeless(RecipeCategory.BUILDING_BLOCKS, SPIRIT_WILLOW_PLANKS, 4)
                        .input(STRIPPED_SPIRIT_WILLOW_WOOD)
                        .criterion(hasItem(STRIPPED_SPIRIT_WILLOW_WOOD), conditionsFromItem(STRIPPED_SPIRIT_WILLOW_WOOD))
                        .offerTo(exporter, "spirit_willow_planks_from_stripped_wood");
                offerBarkBlockRecipe(SPIRIT_WILLOW_WOOD, SPIRIT_WILLOW_LOG);
                offerBarkBlockRecipe(STRIPPED_SPIRIT_WILLOW_WOOD, STRIPPED_SPIRIT_WILLOW_LOG);
                generateFamily(com.qingning.aura_recovery.block.ModBlockFamilies.SPIRIT_WILLOW_WOOD,
                        net.minecraft.resource.featuretoggle.FeatureFlags.VANILLA_FEATURES);
                createShapeless(RecipeCategory.MISC, ModItems.IMMORTAL_CRAFTS_COMPENDIUM, 1)
                        .input(Items.BOOK)
                        .input(ItemTags.PLANKS)
                        .input(ModItems.SPIRIT_STONE)
                        .criterion(hasItem(Items.BOOK), conditionsFromItem(Items.BOOK))
                        .offerTo(exporter);

                // ---- 点茶 · 茶百戏与雅室插花器物配方 ----
                createShaped(RecipeCategory.TOOLS, ModItems.BAMBOO_TEA_WHISK, 1)
                        .pattern(" B ")
                        .pattern("BSB")
                        .pattern(" I ")
                        .input('B', ModBlocks.JADE_BAMBOO)
                        .input('S', Items.STRING)
                        .input('I', ModItems.INK_BAMBOO_SAP)
                        .criterion(hasItem(ModBlocks.JADE_BAMBOO), conditionsFromItem(ModBlocks.JADE_BAMBOO))
                        .offerTo(exporter);
                createShapeless(RecipeCategory.FOOD, ModItems.BAMBOO_TEA_POWDER, 2)
                        .input(ModItems.INK_BAMBOO_SAP)
                        .input(ModBlocks.JADE_BAMBOO)
                        .criterion(hasItem(ModItems.INK_BAMBOO_SAP), conditionsFromItem(ModItems.INK_BAMBOO_SAP))
                        .offerTo(exporter);
                createShapeless(RecipeCategory.FOOD, ModItems.LOTUS_TEA_POWDER, 2)
                        .input(ModItems.NIGHT_LOTUS_DEW)
                        .input(ModBlocks.CLEAR_HEART_ORCHID)
                        .criterion(hasItem(ModItems.NIGHT_LOTUS_DEW), conditionsFromItem(ModItems.NIGHT_LOTUS_DEW))
                        .offerTo(exporter);
                createShapeless(RecipeCategory.FOOD, ModItems.HONEY_TEA_POWDER, 2)
                        .input(ModItems.HUNDRED_FLOWER_HONEY)
                        .input(ModItems.JADE_SCALE_FRUIT)
                        .criterion(hasItem(ModItems.HUNDRED_FLOWER_HONEY), conditionsFromItem(ModItems.HUNDRED_FLOWER_HONEY))
                        .offerTo(exporter);
                createShapeless(RecipeCategory.FOOD, ModItems.FROST_TEA_POWDER, 2)
                        .input(ModItems.FROST_CRYSTAL_DUST)
                        .input(ModItems.JADE_SCALE_FRUIT)
                        .criterion(hasItem(ModItems.FROST_CRYSTAL_DUST), conditionsFromItem(ModItems.FROST_CRYSTAL_DUST))
                        .offerTo(exporter);
                createShaped(RecipeCategory.MISC, ModItems.UNFIRED_VASE, 1)
                        .pattern(" C ")
                        .pattern("C C")
                        .pattern(" C ")
                        .input('C', Items.CLAY_BALL)
                        .criterion(hasItem(Items.CLAY_BALL), conditionsFromItem(Items.CLAY_BALL))
                        .offerTo(exporter);
                createShaped(RecipeCategory.DECORATIONS, ModBlocks.JADE_BAMBOO_VASE, 1)
                        .pattern("B B")
                        .pattern("BIB")
                        .pattern(" B ")
                        .input('B', ModBlocks.JADE_BAMBOO)
                        .input('I', ModItems.INK_BAMBOO_SAP)
                        .criterion(hasItem(ModBlocks.JADE_BAMBOO), conditionsFromItem(ModBlocks.JADE_BAMBOO))
                        .offerTo(exporter);

                // ---- 九州常规生灵掉落物实用合成配方 ----
                // 鹿茸养元膏：梅花鹿角 + 蜂蜜瓶 + 桃子
                createShapeless(RecipeCategory.FOOD, ModItems.DEER_ANTLER_SALVE, 1)
                        .input(ModItems.DEER_ANTLER)
                        .input(Items.HONEY_BOTTLE)
                        .input(ModItems.PEACH)
                        .criterion(hasItem(ModItems.DEER_ANTLER), conditionsFromItem(ModItems.DEER_ANTLER))
                        .offerTo(exporter);
                // 烤鹿肉（熔炉炙烤）
                offerSmelting(List.of(ModItems.RAW_VENISON), RecipeCategory.FOOD, ModItems.COOKED_VENISON, 0.35F, 200, "cooked_venison");
                // 蜥鳞耐火护符：3 岩蜥蜕鳞 + 2 铜锭 + 线
                createShaped(RecipeCategory.TOOLS, ModItems.FIRE_SCALE_CHARM, 1)
                        .pattern(" S ")
                        .pattern("CLC")
                        .pattern(" L ")
                        .input('S', Items.STRING)
                        .input('C', Items.COPPER_INGOT)
                        .input('L', ModItems.ROCK_LIZARD_SCALE)
                        .criterion(hasItem(ModItems.ROCK_LIZARD_SCALE), conditionsFromItem(ModItems.ROCK_LIZARD_SCALE))
                        .offerTo(exporter);
            }

            private void offerTileVariants(ItemConvertible tile, ItemConvertible stairs, ItemConvertible slab, ItemConvertible sheet) {
                createStairsRecipe(stairs, Ingredient.ofItems(tile))
                        .criterion(hasItem(tile), conditionsFromItem(tile))
                        .offerTo(exporter);
                offerSlabRecipe(RecipeCategory.BUILDING_BLOCKS, slab, tile);
                // 2 个瓦块横排 -> 6 片立体真瓦
                createShaped(RecipeCategory.BUILDING_BLOCKS, sheet, 6)
                        .pattern("TT")
                        .input('T', tile)
                        .criterion(hasItem(tile), conditionsFromItem(tile))
                        .offerTo(exporter);
                offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, stairs, tile);
                offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, slab, tile, 2);
                offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, sheet, tile, 3);
            }

            private void offerStoneBrickVariantRecipes(ItemConvertible rawStone, ItemConvertible polishedStone,
                                                       ItemConvertible bricks, ItemConvertible crackedBricks,
                                                       ItemConvertible stairs, ItemConvertible slab, ItemConvertible wall) {
                // 2x2 磨制石头 -> 4 石砖
                offerPolishedStoneRecipe(RecipeCategory.BUILDING_BLOCKS, bricks, polishedStone);
                // 熔炼石砖 -> 裂纹石砖
                offerCrackingRecipe(crackedBricks, bricks);
                // 工作台合成楼梯、台阶、墙
                createStairsRecipe(stairs, Ingredient.ofItems(bricks))
                        .criterion(hasItem(bricks), conditionsFromItem(bricks))
                        .offerTo(exporter);
                offerSlabRecipe(RecipeCategory.BUILDING_BLOCKS, slab, bricks);
                offerWallRecipe(RecipeCategory.DECORATIONS, wall, bricks);
                // 切石机配方：原石 / 磨制石 / 石砖 -> 各变体
                for (ItemConvertible base : List.of(rawStone, polishedStone)) {
                    offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, bricks, base);
                    offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, stairs, base);
                    offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, slab, base, 2);
                    offerStonecuttingRecipe(RecipeCategory.DECORATIONS, wall, base);
                }
                offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, stairs, bricks);
                offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, slab, bricks, 2);
                offerStonecuttingRecipe(RecipeCategory.DECORATIONS, wall, bricks);
            }

            private void offerJiuzhouStoneDecorRecipes(ItemConvertible rawStone, ItemConvertible polishedStone,
                                                       ItemConvertible bricks, ItemConvertible stairs,
                                                       ItemConvertible slab, ItemConvertible wall,
                                                       ItemConvertible chiseled) {
                // 2x2 原石 -> 4 磨制平滑石
                offerPolishedStoneRecipe(RecipeCategory.BUILDING_BLOCKS, polishedStone, rawStone);
                // 2x2 磨制平滑石 -> 4 石砖
                offerPolishedStoneRecipe(RecipeCategory.BUILDING_BLOCKS, bricks, polishedStone);
                // 工作台合成楼梯、台阶、墙、雕纹石砖
                createStairsRecipe(stairs, Ingredient.ofItems(bricks))
                        .criterion(hasItem(bricks), conditionsFromItem(bricks))
                        .offerTo(exporter);
                offerSlabRecipe(RecipeCategory.BUILDING_BLOCKS, slab, bricks);
                offerWallRecipe(RecipeCategory.DECORATIONS, wall, bricks);
                offerChiseledBlockRecipe(RecipeCategory.BUILDING_BLOCKS, chiseled, slab);
                // 切石机：原石 -> 磨制石 + 全部砖系变体
                offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, polishedStone, rawStone);
                for (ItemConvertible base : List.of(rawStone, polishedStone)) {
                    offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, bricks, base);
                    offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, stairs, base);
                    offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, slab, base, 2);
                    offerStonecuttingRecipe(RecipeCategory.DECORATIONS, wall, base);
                    offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, chiseled, base);
                }
                offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, stairs, bricks);
                offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, slab, bricks, 2);
                offerStonecuttingRecipe(RecipeCategory.DECORATIONS, wall, bricks);
                offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, chiseled, bricks);
            }

            private void offerRoofOrnamentRecipes(ItemConvertible tile, ItemConvertible sloped,
                                                  ItemConvertible ridge, ItemConvertible eave,
                                                  ItemConvertible finial) {
                // 斜瓦：斜向三格 -> 4 斜瓦
                createShaped(RecipeCategory.BUILDING_BLOCKS, sloped, 4)
                        .pattern("  T")
                        .pattern(" T ")
                        .pattern("T  ")
                        .input('T', tile)
                        .criterion(hasItem(tile), conditionsFromItem(tile))
                        .offerTo(exporter);
                // 正脊瓦：山字拱形 -> 3 正脊瓦
                createShaped(RecipeCategory.BUILDING_BLOCKS, ridge, 3)
                        .pattern(" T ")
                        .pattern("TTT")
                        .input('T', tile)
                        .criterion(hasItem(tile), conditionsFromItem(tile))
                        .offerTo(exporter);
                // 飞檐翘角：上扬翘角 -> 2 飞檐翘角
                createShaped(RecipeCategory.BUILDING_BLOCKS, eave, 2)
                        .pattern("  T")
                        .pattern("TT ")
                        .input('T', tile)
                        .criterion(hasItem(tile), conditionsFromItem(tile))
                        .offerTo(exporter);
                // 鸱吻脊兽：立柱翘尾 -> 1 鸱吻脊兽
                createShaped(RecipeCategory.DECORATIONS, finial, 1)
                        .pattern("TT")
                        .pattern("T ")
                        .pattern("TT")
                        .input('T', tile)
                        .criterion(hasItem(tile), conditionsFromItem(tile))
                        .offerTo(exporter);
                // 切石机直接切出各屋顶构件
                offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, sloped, tile, 2);
                offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, ridge, tile, 2);
                offerStonecuttingRecipe(RecipeCategory.BUILDING_BLOCKS, eave, tile, 1);
                offerStonecuttingRecipe(RecipeCategory.DECORATIONS, finial, tile, 1);
            }


        };
    }

    @Override
    public String getName() {
        return "Aura_RecoveryRecipesProvider";
    }
}
