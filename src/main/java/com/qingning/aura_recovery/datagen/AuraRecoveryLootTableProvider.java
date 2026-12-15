package com.qingning.aura_recovery.datagen;

import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.item.ModItems;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootTableProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLootTableProvider;
import net.minecraft.component.type.EnchantableComponent;
import net.minecraft.data.DataWriter;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.entry.LeafEntry;
import net.minecraft.loot.entry.LootPoolEntry;
import net.minecraft.loot.function.ApplyBonusLootFunction;
import net.minecraft.loot.function.SetCountLootFunction;
import net.minecraft.loot.provider.number.UniformLootNumberProvider;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

public class AuraRecoveryLootTableProvider extends FabricBlockLootTableProvider {


    public AuraRecoveryLootTableProvider(FabricDataOutput dataOutput, CompletableFuture<RegistryWrapper.WrapperLookup> registryLookup) {
        super(dataOutput, registryLookup);
    }

    @Override
    public void generate() {
        addDrop(ModBlocks.SPIRIT_LOG);
        addDrop(ModBlocks.SPIRIT_WOOD);
        addDrop(ModBlocks.STRIPPED_SPIRIT_LOG);
        addDrop(ModBlocks.STRIPPED_SPIRIT_WOOD);
        addDrop(ModBlocks.SPIRIT_PLANKS);
        addDrop(ModBlocks.SPIRIT_WOOD_DOOR, doorDrops(ModBlocks.SPIRIT_WOOD_DOOR));
        addDrop(ModBlocks.SPIRIT_WOOD_TRAPDOOR);
        addDrop(ModBlocks.SPIRIT_WOOD_BUTTON);
        addDrop(ModBlocks.SPIRIT_WOOD_FENCE);
        addDrop(ModBlocks.SPIRIT_WOOD_GATE);
        addDrop(ModBlocks.SPIRIT_WOOD_PRESSURE_PLATE);
        addDrop(ModBlocks.SPIRIT_WOOD_SLAB, slabDrops(ModBlocks.SPIRIT_WOOD_SLAB));
        addDrop(ModBlocks.SPIRIT_WOOD_STAIRS);

        addDrop(ModBlocks.PEACH_LOG);
        addDrop(ModBlocks.PEACH_WOOD);
        addDrop(ModBlocks.STRIPPED_PEACH_LOG);
        addDrop(ModBlocks.STRIPPED_PEACH_WOOD);
        addDrop(ModBlocks.PEACH_PLANKS);
        addDrop(ModBlocks.PEACH_WOOD_DOOR, doorDrops(ModBlocks.PEACH_WOOD_DOOR));
        addDrop(ModBlocks.PEACH_WOOD_TRAPDOOR);
        addDrop(ModBlocks.PEACH_WOOD_BUTTON);
        addDrop(ModBlocks.PEACH_WOOD_FENCE);
        addDrop(ModBlocks.PEACH_WOOD_GATE);
        addDrop(ModBlocks.PEACH_WOOD_PRESSURE_PLATE);
        addDrop(ModBlocks.PEACH_WOOD_SLAB, slabDrops(ModBlocks.PEACH_WOOD_SLAB));
        addDrop(ModBlocks.PEACH_WOOD_STAIRS);

        // 蕴灵台、古籍案、古仙残碑与古剑碑
        addDrop(ModBlocks.ACCUMULATE_SPIRIT_TABLE);
        addDrop(ModBlocks.ANCIENT_DESK);
        addDrop(ModBlocks.ANCIENT_DAO_STELE);
        addDrop(ModBlocks.ANCIENT_SWORD_STELE);
        // 2x2x2 灵药浴桶：仅主控角(part=0)掉落本体（其余 7 格破坏时由 MedicinalBathTubBlock#onBreak 补掉 1 个）
        addDrop(ModBlocks.MEDICINAL_BATH_TUB, block -> LootTable.builder().pool(
                addSurvivesExplosionCondition(block, net.minecraft.loot.LootPool.builder()
                        .rolls(net.minecraft.loot.provider.number.ConstantLootNumberProvider.create(1.0F))
                        .with(ItemEntry.builder(block))
                        .conditionally(net.minecraft.loot.condition.BlockStatePropertyLootCondition.builder(block)
                                .properties(net.minecraft.predicate.StatePredicate.Builder.create()
                                        .exactMatch(com.qingning.aura_recovery.block.custom.MedicinalBathTubBlock.PART, 0))))));
        addDrop(ModBlocks.SPIRIT_SOIL);
        addDrop(ModBlocks.BREWING_JAR);

        // 花岗岩 / 闪长岩 / 安山岩 石砖变体
        addDrop(ModBlocks.GRANITE_BRICKS);
        addDrop(ModBlocks.CRACKED_GRANITE_BRICKS);
        addDrop(ModBlocks.GRANITE_BRICK_STAIRS);
        addDrop(ModBlocks.GRANITE_BRICK_SLAB, slabDrops(ModBlocks.GRANITE_BRICK_SLAB));
        addDrop(ModBlocks.GRANITE_BRICK_WALL);

        addDrop(ModBlocks.DIORITE_BRICKS);
        addDrop(ModBlocks.CRACKED_DIORITE_BRICKS);
        addDrop(ModBlocks.DIORITE_BRICK_STAIRS);
        addDrop(ModBlocks.DIORITE_BRICK_SLAB, slabDrops(ModBlocks.DIORITE_BRICK_SLAB));
        addDrop(ModBlocks.DIORITE_BRICK_WALL);

        addDrop(ModBlocks.ANDESITE_BRICKS);
        addDrop(ModBlocks.CRACKED_ANDESITE_BRICKS);
        addDrop(ModBlocks.ANDESITE_BRICK_STAIRS);
        addDrop(ModBlocks.ANDESITE_BRICK_SLAB, slabDrops(ModBlocks.ANDESITE_BRICK_SLAB));
        addDrop(ModBlocks.ANDESITE_BRICK_WALL);

        // 宗门古建装饰方块
        addDrop(ModBlocks.CYAN_ROOF_TILES);
        addDrop(ModBlocks.CYAN_ROOF_TILE_STAIRS);
        addDrop(ModBlocks.CYAN_ROOF_TILE_SLAB, slabDrops(ModBlocks.CYAN_ROOF_TILE_SLAB));
        addDrop(ModBlocks.CYAN_ROOF_TILE_SHEET);
        addDrop(ModBlocks.JADE_GLAZED_TILES);
        addDrop(ModBlocks.JADE_GLAZED_TILE_STAIRS);
        addDrop(ModBlocks.JADE_GLAZED_TILE_SLAB, slabDrops(ModBlocks.JADE_GLAZED_TILE_SLAB));
        addDrop(ModBlocks.JADE_GLAZED_TILE_SHEET);
        addDrop(ModBlocks.GOLD_GLAZED_TILES);
        addDrop(ModBlocks.GOLD_GLAZED_TILE_STAIRS);
        addDrop(ModBlocks.GOLD_GLAZED_TILE_SLAB, slabDrops(ModBlocks.GOLD_GLAZED_TILE_SLAB));
        addDrop(ModBlocks.GOLD_GLAZED_TILE_SHEET);
        addDrop(ModBlocks.VERMILION_PILLAR);
        addDrop(ModBlocks.WHITE_JADE_PILLAR);
        addDrop(ModBlocks.WHITE_PLASTER_WALL);
        addDrop(ModBlocks.BLUESTONE_PAVING);
        addDrop(ModBlocks.PEACH_LATTICE_WINDOW);
        addDrop(ModBlocks.SECT_STONE_LANTERN);
        addDrop(ModBlocks.MEDITATION_CUSHION);
        addDrop(ModBlocks.BRONZE_INCENSE_BURNER);
        addDrop(ModBlocks.XUANDE_SEAL_BURNER);
        addDrop(ModBlocks.WOODEN_TABLE);
        addDrop(ModBlocks.ARRAY_CORE);
        addDrop(ModBlocks.SPIRIT_FURNACE_BRICKS);
        addDrop(ModBlocks.SPIRIT_SMELTER);
        addDrop(ModBlocks.KILN_BRICK);
        addDrop(ModBlocks.CERAMIC_KILN);
        addDrop(ModBlocks.FORGING_ANVIL);
        addDrop(ModBlocks.QUENCHING_POOL);
        // 3x2 山水大座屏：仅中心底层格(col=1, row=0)掉落本体（其余 5 格破坏时由 AntiqueScreenBlock#onBreak 补掉 1 个）
        addDrop(ModBlocks.ANTIQUE_SCREEN, block -> LootTable.builder().pool(
                addSurvivesExplosionCondition(block, net.minecraft.loot.LootPool.builder()
                        .rolls(net.minecraft.loot.provider.number.ConstantLootNumberProvider.create(1.0F))
                        .with(ItemEntry.builder(block))
                        .conditionally(net.minecraft.loot.condition.BlockStatePropertyLootCondition.builder(block)
                                .properties(net.minecraft.predicate.StatePredicate.Builder.create()
                                        .exactMatch(com.qingning.aura_recovery.block.custom.AntiqueScreenBlock.COL, 1)
                                        .exactMatch(com.qingning.aura_recovery.block.custom.AntiqueScreenBlock.ROW, 0))))));
        // 3x3x3 紫金八卦炼丹炉：仅几何中心(1,1,1)掉落本体（其余 26 格破坏时由 onBreak 补掉 1 个）
        addDrop(ModBlocks.ALCHEMY_FURNACE, block -> LootTable.builder().pool(
                addSurvivesExplosionCondition(block, net.minecraft.loot.LootPool.builder()
                        .rolls(net.minecraft.loot.provider.number.ConstantLootNumberProvider.create(1.0F))
                        .with(ItemEntry.builder(block))
                        .conditionally(net.minecraft.loot.condition.BlockStatePropertyLootCondition.builder(block)
                                .properties(net.minecraft.predicate.StatePredicate.Builder.create()
                                        .exactMatch(com.qingning.aura_recovery.block.custom.AlchemyFurnaceBlock.PART_X, 1)
                                        .exactMatch(com.qingning.aura_recovery.block.custom.AlchemyFurnaceBlock.PART_Y, 1)
                                        .exactMatch(com.qingning.aura_recovery.block.custom.AlchemyFurnaceBlock.PART_Z, 1))))));

        // 树苗同样漏了掉落表
        addDrop(ModBlocks.SPIRIT_SAPLING);
        addDrop(ModBlocks.PEACH_SAPLING);
        addDrop(ModBlocks.CRIMSON_MAPLE_SAPLING);
        addDrop(ModBlocks.CRIMSON_MAPLE_LOG);
        addDrop(ModBlocks.CRIMSON_MAPLE_WOOD);
        addDrop(ModBlocks.STRIPPED_CRIMSON_MAPLE_LOG);
        addDrop(ModBlocks.STRIPPED_CRIMSON_MAPLE_WOOD);
        addDrop(ModBlocks.CRIMSON_MAPLE_PLANKS);
        addDrop(ModBlocks.CRIMSON_MAPLE_STAIRS);
        addDrop(ModBlocks.CRIMSON_MAPLE_SLAB, slabDrops(ModBlocks.CRIMSON_MAPLE_SLAB));
        addDrop(ModBlocks.CRIMSON_MAPLE_BUTTON);
        addDrop(ModBlocks.CRIMSON_MAPLE_PRESSURE_PLATE);
        addDrop(ModBlocks.CRIMSON_MAPLE_FENCE);
        addDrop(ModBlocks.CRIMSON_MAPLE_FENCE_GATE);
        addDrop(ModBlocks.CRIMSON_MAPLE_DOOR, doorDrops(ModBlocks.CRIMSON_MAPLE_DOOR));
        addDrop(ModBlocks.CRIMSON_MAPLE_TRAPDOOR);
        addDrop(ModBlocks.ANCIENT_CYPRESS_SAPLING);
        addDrop(ModBlocks.ANCIENT_CYPRESS_LOG);
        addDrop(ModBlocks.ANCIENT_CYPRESS_WOOD);
        addDrop(ModBlocks.STRIPPED_ANCIENT_CYPRESS_LOG);
        addDrop(ModBlocks.STRIPPED_ANCIENT_CYPRESS_WOOD);
        addDrop(ModBlocks.ANCIENT_CYPRESS_PLANKS);
        addDrop(ModBlocks.ANCIENT_CYPRESS_STAIRS);
        addDrop(ModBlocks.ANCIENT_CYPRESS_SLAB, slabDrops(ModBlocks.ANCIENT_CYPRESS_SLAB));
        addDrop(ModBlocks.ANCIENT_CYPRESS_BUTTON);
        addDrop(ModBlocks.ANCIENT_CYPRESS_PRESSURE_PLATE);
        addDrop(ModBlocks.ANCIENT_CYPRESS_FENCE);
        addDrop(ModBlocks.ANCIENT_CYPRESS_FENCE_GATE);
        addDrop(ModBlocks.ANCIENT_CYPRESS_DOOR, doorDrops(ModBlocks.ANCIENT_CYPRESS_DOOR));
        addDrop(ModBlocks.ANCIENT_CYPRESS_TRAPDOOR);
        addDrop(ModBlocks.SPIRIT_WILLOW_SAPLING);
        addDrop(ModBlocks.SPIRIT_WILLOW_VINES);
        addDrop(ModBlocks.SPIRIT_WILLOW_LOG);
        addDrop(ModBlocks.SPIRIT_WILLOW_WOOD);
        addDrop(ModBlocks.STRIPPED_SPIRIT_WILLOW_LOG);
        addDrop(ModBlocks.STRIPPED_SPIRIT_WILLOW_WOOD);
        addDrop(ModBlocks.SPIRIT_WILLOW_PLANKS);
        addDrop(ModBlocks.SPIRIT_WILLOW_STAIRS);
        addDrop(ModBlocks.SPIRIT_WILLOW_SLAB, slabDrops(ModBlocks.SPIRIT_WILLOW_SLAB));
        addDrop(ModBlocks.SPIRIT_WILLOW_BUTTON);
        addDrop(ModBlocks.SPIRIT_WILLOW_PRESSURE_PLATE);
        addDrop(ModBlocks.SPIRIT_WILLOW_FENCE);
        addDrop(ModBlocks.SPIRIT_WILLOW_FENCE_GATE);
        addDrop(ModBlocks.SPIRIT_WILLOW_DOOR, doorDrops(ModBlocks.SPIRIT_WILLOW_DOOR));
        addDrop(ModBlocks.SPIRIT_WILLOW_TRAPDOOR);
        addDrop(ModBlocks.CRACKED_DROUGHT_SOIL);
        addDrop(ModBlocks.WITHERED_VEIN_STONE);
        addDrop(ModBlocks.FROST_SHA_STONE);
        addDrop(ModBlocks.MOSSY_SPIRIT_STONE);
        addDrop(ModBlocks.DANXIA_RED_ROCK);
        addDrop(ModBlocks.CANGMING_SLATE);
        addDrop(ModBlocks.SPIRIT_LOTUS);
        addDrop(ModBlocks.DANXIA_HOT_SPRING_STONE);
        addDrop(ModBlocks.FROST_CRYSTAL_BLOCK);
        // 九州四大石材建筑装饰套
        addDrop(ModBlocks.POLISHED_WITHERED_VEIN_STONE);
        addDrop(ModBlocks.WITHERED_VEIN_STONE_BRICKS);
        addDrop(ModBlocks.WITHERED_VEIN_STONE_BRICK_STAIRS);
        addDrop(ModBlocks.WITHERED_VEIN_STONE_BRICK_SLAB, slabDrops(ModBlocks.WITHERED_VEIN_STONE_BRICK_SLAB));
        addDrop(ModBlocks.WITHERED_VEIN_STONE_BRICK_WALL);
        addDrop(ModBlocks.CHISELED_WITHERED_VEIN_STONE_BRICKS);
        addDrop(ModBlocks.POLISHED_FROST_SHA_STONE);
        addDrop(ModBlocks.FROST_SHA_STONE_BRICKS);
        addDrop(ModBlocks.FROST_SHA_STONE_BRICK_STAIRS);
        addDrop(ModBlocks.FROST_SHA_STONE_BRICK_SLAB, slabDrops(ModBlocks.FROST_SHA_STONE_BRICK_SLAB));
        addDrop(ModBlocks.FROST_SHA_STONE_BRICK_WALL);
        addDrop(ModBlocks.CHISELED_FROST_SHA_STONE_BRICKS);
        addDrop(ModBlocks.POLISHED_DANXIA_RED_ROCK);
        addDrop(ModBlocks.DANXIA_RED_ROCK_BRICKS);
        addDrop(ModBlocks.DANXIA_RED_ROCK_BRICK_STAIRS);
        addDrop(ModBlocks.DANXIA_RED_ROCK_BRICK_SLAB, slabDrops(ModBlocks.DANXIA_RED_ROCK_BRICK_SLAB));
        addDrop(ModBlocks.DANXIA_RED_ROCK_BRICK_WALL);
        addDrop(ModBlocks.CHISELED_DANXIA_RED_ROCK_BRICKS);
        addDrop(ModBlocks.POLISHED_CANGMING_SLATE);
        addDrop(ModBlocks.CANGMING_SLATE_BRICKS);
        addDrop(ModBlocks.CANGMING_SLATE_BRICK_STAIRS);
        addDrop(ModBlocks.CANGMING_SLATE_BRICK_SLAB, slabDrops(ModBlocks.CANGMING_SLATE_BRICK_SLAB));
        addDrop(ModBlocks.CANGMING_SLATE_BRICK_WALL);
        addDrop(ModBlocks.CHISELED_CANGMING_SLATE_BRICKS);
        // 古建中式真瓦进阶构件
        addDrop(ModBlocks.CYAN_SLOPED_ROOF_TILE);
        addDrop(ModBlocks.CYAN_ROOF_RIDGE);
        addDrop(ModBlocks.CYAN_FLYING_EAVE);
        addDrop(ModBlocks.CYAN_ROOF_FINIAL);
        addDrop(ModBlocks.JADE_SLOPED_ROOF_TILE);
        addDrop(ModBlocks.JADE_ROOF_RIDGE);
        addDrop(ModBlocks.JADE_FLYING_EAVE);
        addDrop(ModBlocks.JADE_ROOF_FINIAL);
        addDrop(ModBlocks.GOLD_SLOPED_ROOF_TILE);
        addDrop(ModBlocks.GOLD_ROOF_RIDGE);
        addDrop(ModBlocks.GOLD_FLYING_EAVE);
        addDrop(ModBlocks.GOLD_ROOF_FINIAL);
        addDrop(ModBlocks.AZURE_CLIFF_STELE);

        // 百草灵药
        addDrop(ModBlocks.SPIRIT_GATHERING_GRASS);
        addDrop(ModBlocks.BLOOD_CLOT_HERB);
        addDrop(ModBlocks.CLEAR_HEART_ORCHID);
        addDrop(ModBlocks.MYSTIC_LICORICE);
        addDrop(ModBlocks.SNOW_LOTUS);
        addDrop(ModBlocks.CRIMSON_LINGZHI);

        // 树叶与橡木/白桦一致：剪刀或精准采集掉本体，否则按概率掉树苗
        addDrop(ModBlocks.SPIRIT_LEAVES, block -> leavesDrops(block, ModBlocks.SPIRIT_SAPLING, SAPLING_DROP_CHANCE));
        addDrop(ModBlocks.PEACH_LEAVES, block -> leavesDrops(block, ModBlocks.PEACH_SAPLING, SAPLING_DROP_CHANCE));

        // 特殊桃花树叶：同样是树叶掉落（成熟阶段右键才额外给桃子，见 PeachBlossomLeavesBlock#onUse）
        addDrop(ModBlocks.PEACH_BLOSSOM_LEAVES, block -> leavesDrops(block, ModBlocks.PEACH_SAPLING, SAPLING_DROP_CHANCE));
        addDrop(ModBlocks.CRIMSON_MAPLE_LEAVES, block -> leavesDrops(block, ModBlocks.CRIMSON_MAPLE_SAPLING, SAPLING_DROP_CHANCE));
        addDrop(ModBlocks.ANCIENT_CYPRESS_LEAVES, block -> leavesDrops(block, ModBlocks.ANCIENT_CYPRESS_SAPLING, SAPLING_DROP_CHANCE));
        addDrop(ModBlocks.SPIRIT_WILLOW_LEAVES, block -> leavesDrops(block, ModBlocks.SPIRIT_WILLOW_SAPLING, SAPLING_DROP_CHANCE));
        // 桃花花簇：像原版粉红色花簇一样按花瓣数量掉落
        addDrop(ModBlocks.PEACH_BLOSSOM_CLUSTER, segmentedDrops(ModBlocks.PEACH_BLOSSOM_CLUSTER));

        // ---- 九州特产生态方块掉落表 ----
        addDrop(ModBlocks.RESIN_CRIMSON_MAPLE_LOG, ModBlocks.CRIMSON_MAPLE_LOG);
        addDrop(ModBlocks.JADE_BAMBOO);
        addDrop(ModBlocks.NIGHT_GLOW_LOTUS);
        addDrop(ModBlocks.NIGHT_LOTUS_PAD);
        // 万年冰髓：精准采集掉整块冰髓，普通挖掘掉 2~4 玄冰晶屑（受时运加成）
        addDrop(ModBlocks.ETERNAL_FROST_CORE, block -> oreDrops(block, ModItems.FROST_CRYSTAL_DUST));
        // 雷击木：精准采集掉雷击木原木，普通砍伐掉 1~2 雷击木芯
        addDrop(ModBlocks.LIGHTNING_STRUCK_LOG, block -> dropsWithSilkTouch(block,
                applyExplosionDecay(block, net.minecraft.loot.entry.ItemEntry.builder(ModItems.LIGHTNING_WOOD_CORE)
                        .apply(net.minecraft.loot.function.SetCountLootFunction.builder(
                                net.minecraft.loot.provider.number.UniformLootNumberProvider.create(1.0F, 2.0F))))));
        // 天然朱砂矿：精准采集掉矿石，普通挖掘掉天然朱砂晶（受时运加成）
        addDrop(ModBlocks.CINNABAR_ORE, block -> oreDrops(block, ModItems.NATURAL_CINNABAR));
        // 幽灯菇：精准采集掉蘑菇本体，普通采集掉 1~2 幽灯孢子
        addDrop(ModBlocks.GHOST_LAMP_MUSHROOM, block -> dropsWithSilkTouch(block,
                applyExplosionDecay(block, net.minecraft.loot.entry.ItemEntry.builder(ModItems.GHOST_LAMP_SPORE)
                        .apply(net.minecraft.loot.function.SetCountLootFunction.builder(
                                net.minecraft.loot.provider.number.UniformLootNumberProvider.create(1.0F, 2.0F))))));

        // ---- 九州装饰 × 功能特色方块掉落表 ----
        addDrop(ModBlocks.GEOTHERMAL_VENT);
        addDrop(ModBlocks.FROST_ICE_LANTERN);
        addDrop(ModBlocks.BAMBOO_SHISHI_ODOSHI);
        addDrop(ModBlocks.MIST_DISPELLING_LANTERN);
        addDrop(ModBlocks.DRIED_SPRING_EYE);
        addDrop(ModBlocks.EAVE_WIND_CHIME);
        addDrop(ModBlocks.JADE_FRUIT_SAPLING);
        addDrop(ModBlocks.JADE_FRUIT_LEAVES, block -> leavesDrops(block, ModBlocks.JADE_FRUIT_SAPLING, SAPLING_DROP_CHANCE));

        // ---- 雅室插花器皿掉落表 ----
        addDrop(ModBlocks.CELADON_VASE);
        addDrop(ModBlocks.KINTSUGI_VASE);
        addDrop(ModBlocks.JADE_BAMBOO_VASE);

    }
}