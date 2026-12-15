package com.qingning.aura_recovery.item;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.artifact.ArtifactData;
import com.qingning.aura_recovery.artifact.ForgingWeaponType;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.cultivation.SpiritStoneData;
import com.qingning.aura_recovery.cultivation.SpiritStoneSize;
import com.qingning.aura_recovery.entity.ModSigns;
import com.qingning.aura_recovery.item.custom.CultivationPillItem;
import com.qingning.aura_recovery.item.custom.FlyingSwordItem;
import com.qingning.aura_recovery.item.custom.SpiritHerbBlockItem;
import com.qingning.aura_recovery.item.custom.SpiritMineralBlockItem;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import com.qingning.aura_recovery.item.custom.SpiritWineGourdItem;
import com.qingning.aura_recovery.item.custom.TalismanItem;
import com.qingning.aura_recovery.planting.HerbAge;
import com.qingning.aura_recovery.planting.SpiritWineType;
import com.qingning.aura_recovery.talisman.TalismanKind;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;

/**
 * 模组创造模式物品栏分类：
 * 功能方块、自然方块、建筑方块、工具与器物、灵矿、原材料、功法秘籍、灵食丹药。
 */
public class ModItemGroups {

    /** 1. 功能方块 */
    public static final ItemGroup FUNCTIONAL_BLOCKS = register("functional_blocks",
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.aura_recovery.functional_blocks"))
                    .icon(() -> new ItemStack(ModBlocks.ACCUMULATE_SPIRIT_TABLE))
                    .entries((displayContext, entries) -> {
                        entries.add(ModBlocks.ACCUMULATE_SPIRIT_TABLE);
                        entries.add(ModBlocks.ALCHEMY_FURNACE);
                        entries.add(ModBlocks.WOODEN_TABLE);
                        entries.add(ModItems.BRUSH_INKSTONE);
                        entries.add(ModItems.CARVING_KIT);
                        entries.add(ModItems.DESK_INCENSE);
                        entries.add(ModItems.TEA_CUP);
                        entries.add(ModItems.SCROLL_STACK);
                        entries.add(ModBlocks.ARRAY_CORE);
                        entries.add(ModBlocks.SPIRIT_FURNACE_BRICKS);
                        entries.add(ModBlocks.SPIRIT_SMELTER);
                        entries.add(ModBlocks.FORGING_ANVIL);
                        entries.add(ModBlocks.QUENCHING_POOL);
                        entries.add(ModBlocks.ANCIENT_DESK);
                        entries.add(ModBlocks.ANCIENT_DAO_STELE);
                        entries.add(ModBlocks.ANCIENT_SWORD_STELE);
                        entries.add(ModBlocks.AZURE_CLIFF_STELE);
                        entries.add(ModBlocks.SEALED_VEIN_ALTAR);
                        entries.add(ModBlocks.MEDICINAL_BATH_TUB);
                        entries.add(ModBlocks.SPIRIT_SOIL);
                        entries.add(ModBlocks.BREWING_JAR);
                        entries.add(ModBlocks.MEDITATION_CUSHION);
                        entries.add(ModBlocks.SECT_STONE_LANTERN);
                        entries.add(ModBlocks.BRONZE_INCENSE_BURNER);
                        entries.add(ModBlocks.XUANDE_SEAL_BURNER);
                        entries.add(ModBlocks.CELADON_VASE);
                        entries.add(ModBlocks.KINTSUGI_VASE);
                        entries.add(ModBlocks.JADE_BAMBOO_VASE);
                        entries.add(ModBlocks.GEOTHERMAL_VENT);
                        entries.add(ModBlocks.FROST_ICE_LANTERN);
                        entries.add(ModBlocks.BAMBOO_SHISHI_ODOSHI);
                        entries.add(ModBlocks.MIST_DISPELLING_LANTERN);
                        entries.add(ModBlocks.DRIED_SPRING_EYE);
                        entries.add(ModBlocks.EAVE_WIND_CHIME);
                        entries.add(ModBlocks.CERAMIC_KILN);
                        entries.add(ModBlocks.KILN_BRICK);
                        if (ModSigns.spiritwoodsignItem != null) {
                            entries.add(ModSigns.spiritwoodsignItem);
                        }
                        if (ModSigns.spiritwoodhangingSignItem != null) {
                            entries.add(ModSigns.spiritwoodhangingSignItem);
                        }
                    })
                    .build());

    /** 2. 自然方块 */
    public static final ItemGroup NATURAL_BLOCKS = register("natural_blocks",
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.aura_recovery.natural_blocks"))
                    .icon(() -> new ItemStack(ModBlocks.PEACH_BLOSSOM_CLUSTER))
                    .entries((displayContext, entries) -> {
                        // 新版通用灵石矿、母岩与 3 阶段 3D 灵石晶体簇
                        entries.add(ModBlocks.SPIRIT_STONE_ORE);
                        entries.add(ModBlocks.SPIRIT_MOTHER_ROCK);
                        entries.add(ModBlocks.SPIRIT_CRYSTAL_CLUSTER);

                        // 浸灵树
                        entries.add(ModBlocks.SPIRIT_LOG);
                        entries.add(ModBlocks.SPIRIT_LEAVES);
                        entries.add(ModBlocks.SPIRIT_SAPLING);

                        // 桃树与桃花
                        entries.add(ModBlocks.PEACH_LOG);
                        entries.add(ModBlocks.PEACH_LEAVES);
                        entries.add(ModBlocks.PEACH_BLOSSOM_LEAVES);
                        entries.add(ModBlocks.PEACH_BLOSSOM_CLUSTER);
                        entries.add(ModBlocks.PEACH_SAPLING);

                        // 青崖丹枫
                        entries.add(ModBlocks.CRIMSON_MAPLE_LOG);
                        entries.add(ModBlocks.CRIMSON_MAPLE_LEAVES);
                        entries.add(ModBlocks.CRIMSON_MAPLE_SAPLING);

                        // 九州古柏 & 末法地貌自然方块
                        entries.add(ModBlocks.ANCIENT_CYPRESS_LOG);
                        entries.add(ModBlocks.ANCIENT_CYPRESS_LEAVES);
                        entries.add(ModBlocks.ANCIENT_CYPRESS_SAPLING);
                        entries.add(ModBlocks.CRACKED_DROUGHT_SOIL);
                        entries.add(ModBlocks.WITHERED_VEIN_STONE);
                        entries.add(ModBlocks.FROST_SHA_STONE);
                        entries.add(ModBlocks.MOSSY_SPIRIT_STONE);
                        entries.add(ModBlocks.DANXIA_RED_ROCK);
                        entries.add(ModBlocks.CANGMING_SLATE);
                        entries.add(ModBlocks.SPIRIT_LOTUS);
                        entries.add(ModBlocks.DANXIA_HOT_SPRING_STONE);
                        entries.add(ModBlocks.FROST_CRYSTAL_BLOCK);
                        entries.add(ModBlocks.SPIRIT_WILLOW_LOG);
                        entries.add(ModBlocks.SPIRIT_WILLOW_LEAVES);
                        entries.add(ModBlocks.SPIRIT_WILLOW_VINES);
                        entries.add(ModBlocks.SPIRIT_WILLOW_SAPLING);

                        // 九州特产生态方块
                        entries.add(ModBlocks.RESIN_CRIMSON_MAPLE_LOG);
                        entries.add(ModBlocks.JADE_BAMBOO);
                        entries.add(ModBlocks.ETERNAL_FROST_CORE);
                        entries.add(ModBlocks.LIGHTNING_STRUCK_LOG);
                        entries.add(ModBlocks.NIGHT_GLOW_LOTUS);
                        entries.add(ModBlocks.NIGHT_LOTUS_PAD);
                        entries.add(ModBlocks.CINNABAR_ORE);
                        entries.add(ModBlocks.GHOST_LAMP_MUSHROOM);
                        entries.add(ModBlocks.JADE_FRUIT_LEAVES);
                        entries.add(ModBlocks.JADE_FRUIT_SAPLING);

                        // 百草灵药
                        entries.add(ModBlocks.SPIRIT_GATHERING_GRASS);
                        entries.add(ModBlocks.BLOOD_CLOT_HERB);
                        entries.add(ModBlocks.CLEAR_HEART_ORCHID);
                        entries.add(ModBlocks.MYSTIC_LICORICE);
                        entries.add(ModBlocks.SNOW_LOTUS);
                        entries.add(ModBlocks.CRIMSON_LINGZHI);
                        entries.add(SpiritHerbBlockItem.createAgedStack(ModBlocks.SPIRIT_GATHERING_GRASS.asItem(), 1, HerbAge.TEN_YEAR));
                        entries.add(SpiritHerbBlockItem.createAgedStack(ModBlocks.CLEAR_HEART_ORCHID.asItem(), 1, HerbAge.HUNDRED_YEAR));
                        entries.add(SpiritHerbBlockItem.createAgedStack(ModBlocks.CRIMSON_LINGZHI.asItem(), 1, HerbAge.THOUSAND_YEAR));
                        entries.add(SpiritHerbBlockItem.createAgedStack(ModBlocks.SNOW_LOTUS.asItem(), 1, HerbAge.THOUSAND_YEAR));
                    })
                    .build());

    /** 3. 建筑方块 */
    public static final ItemGroup BUILDING_BLOCKS = register("building_blocks",
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.aura_recovery.building_blocks"))
                    .icon(() -> new ItemStack(ModBlocks.SPIRIT_PLANKS))
                    .entries((displayContext, entries) -> {
                        // 浸灵木建筑全套
                        entries.add(ModBlocks.SPIRIT_LOG);
                        entries.add(ModBlocks.SPIRIT_WOOD);
                        entries.add(ModBlocks.STRIPPED_SPIRIT_LOG);
                        entries.add(ModBlocks.STRIPPED_SPIRIT_WOOD);
                        entries.add(ModBlocks.SPIRIT_PLANKS);
                        entries.add(ModBlocks.SPIRIT_WOOD_STAIRS);
                        entries.add(ModBlocks.SPIRIT_WOOD_SLAB);
                        entries.add(ModBlocks.SPIRIT_WOOD_FENCE);
                        entries.add(ModBlocks.SPIRIT_WOOD_GATE);
                        entries.add(ModBlocks.SPIRIT_WOOD_DOOR);
                        entries.add(ModBlocks.SPIRIT_WOOD_TRAPDOOR);
                        entries.add(ModBlocks.SPIRIT_WOOD_PRESSURE_PLATE);
                        entries.add(ModBlocks.SPIRIT_WOOD_BUTTON);

                        // 桃木建筑全套
                        entries.add(ModBlocks.PEACH_LOG);
                        entries.add(ModBlocks.PEACH_WOOD);
                        entries.add(ModBlocks.STRIPPED_PEACH_LOG);
                        entries.add(ModBlocks.STRIPPED_PEACH_WOOD);
                        entries.add(ModBlocks.PEACH_PLANKS);
                        entries.add(ModBlocks.PEACH_WOOD_STAIRS);
                        entries.add(ModBlocks.PEACH_WOOD_SLAB);
                        entries.add(ModBlocks.PEACH_WOOD_FENCE);
                        entries.add(ModBlocks.PEACH_WOOD_GATE);
                        entries.add(ModBlocks.PEACH_WOOD_DOOR);
                        entries.add(ModBlocks.PEACH_WOOD_TRAPDOOR);
                        entries.add(ModBlocks.PEACH_WOOD_PRESSURE_PLATE);
                        entries.add(ModBlocks.PEACH_WOOD_BUTTON);

                        // 青崖丹枫木系建筑方块
                        entries.add(ModBlocks.CRIMSON_MAPLE_LOG);
                        entries.add(ModBlocks.CRIMSON_MAPLE_WOOD);
                        entries.add(ModBlocks.STRIPPED_CRIMSON_MAPLE_LOG);
                        entries.add(ModBlocks.STRIPPED_CRIMSON_MAPLE_WOOD);
                        entries.add(ModBlocks.CRIMSON_MAPLE_PLANKS);
                        entries.add(ModBlocks.CRIMSON_MAPLE_STAIRS);
                        entries.add(ModBlocks.CRIMSON_MAPLE_SLAB);
                        entries.add(ModBlocks.CRIMSON_MAPLE_FENCE);
                        entries.add(ModBlocks.CRIMSON_MAPLE_FENCE_GATE);
                        entries.add(ModBlocks.CRIMSON_MAPLE_DOOR);
                        entries.add(ModBlocks.CRIMSON_MAPLE_TRAPDOOR);
                        entries.add(ModBlocks.CRIMSON_MAPLE_PRESSURE_PLATE);
                        entries.add(ModBlocks.CRIMSON_MAPLE_BUTTON);

                        // 九州古柏木系建筑方块
                        entries.add(ModBlocks.ANCIENT_CYPRESS_LOG);
                        entries.add(ModBlocks.ANCIENT_CYPRESS_WOOD);
                        entries.add(ModBlocks.STRIPPED_ANCIENT_CYPRESS_LOG);
                        entries.add(ModBlocks.STRIPPED_ANCIENT_CYPRESS_WOOD);
                        entries.add(ModBlocks.ANCIENT_CYPRESS_PLANKS);
                        entries.add(ModBlocks.ANCIENT_CYPRESS_STAIRS);
                        entries.add(ModBlocks.ANCIENT_CYPRESS_SLAB);
                        entries.add(ModBlocks.ANCIENT_CYPRESS_FENCE);
                        entries.add(ModBlocks.ANCIENT_CYPRESS_FENCE_GATE);
                        entries.add(ModBlocks.ANCIENT_CYPRESS_DOOR);
                        entries.add(ModBlocks.ANCIENT_CYPRESS_TRAPDOOR);
                        entries.add(ModBlocks.ANCIENT_CYPRESS_PRESSURE_PLATE);
                        entries.add(ModBlocks.ANCIENT_CYPRESS_BUTTON);

                        // 云梦灵柳木系建筑方块
                        entries.add(ModBlocks.SPIRIT_WILLOW_LOG);
                        entries.add(ModBlocks.SPIRIT_WILLOW_WOOD);
                        entries.add(ModBlocks.STRIPPED_SPIRIT_WILLOW_LOG);
                        entries.add(ModBlocks.STRIPPED_SPIRIT_WILLOW_WOOD);
                        entries.add(ModBlocks.SPIRIT_WILLOW_PLANKS);
                        entries.add(ModBlocks.SPIRIT_WILLOW_STAIRS);
                        entries.add(ModBlocks.SPIRIT_WILLOW_SLAB);
                        entries.add(ModBlocks.SPIRIT_WILLOW_FENCE);
                        entries.add(ModBlocks.SPIRIT_WILLOW_FENCE_GATE);
                        entries.add(ModBlocks.SPIRIT_WILLOW_DOOR);
                        entries.add(ModBlocks.SPIRIT_WILLOW_TRAPDOOR);
                        entries.add(ModBlocks.SPIRIT_WILLOW_PRESSURE_PLATE);
                        entries.add(ModBlocks.SPIRIT_WILLOW_BUTTON);

                        // 花岗岩 / 闪长岩 / 安山岩 石砖变体
                        entries.add(ModBlocks.GRANITE_BRICKS);
                        entries.add(ModBlocks.CRACKED_GRANITE_BRICKS);
                        entries.add(ModBlocks.GRANITE_BRICK_STAIRS);
                        entries.add(ModBlocks.GRANITE_BRICK_SLAB);
                        entries.add(ModBlocks.GRANITE_BRICK_WALL);

                        entries.add(ModBlocks.DIORITE_BRICKS);
                        entries.add(ModBlocks.CRACKED_DIORITE_BRICKS);
                        entries.add(ModBlocks.DIORITE_BRICK_STAIRS);
                        entries.add(ModBlocks.DIORITE_BRICK_SLAB);
                        entries.add(ModBlocks.DIORITE_BRICK_WALL);

                        entries.add(ModBlocks.ANDESITE_BRICKS);
                        entries.add(ModBlocks.CRACKED_ANDESITE_BRICKS);
                        entries.add(ModBlocks.ANDESITE_BRICK_STAIRS);
                        entries.add(ModBlocks.ANDESITE_BRICK_SLAB);
                        entries.add(ModBlocks.ANDESITE_BRICK_WALL);

                        // 九州四大石材建筑装饰套（磨制石 / 石砖 / 楼梯 / 台阶 / 墙 / 雕纹石砖）
                        entries.add(ModBlocks.POLISHED_WITHERED_VEIN_STONE);
                        entries.add(ModBlocks.WITHERED_VEIN_STONE_BRICKS);
                        entries.add(ModBlocks.WITHERED_VEIN_STONE_BRICK_STAIRS);
                        entries.add(ModBlocks.WITHERED_VEIN_STONE_BRICK_SLAB);
                        entries.add(ModBlocks.WITHERED_VEIN_STONE_BRICK_WALL);
                        entries.add(ModBlocks.CHISELED_WITHERED_VEIN_STONE_BRICKS);

                        entries.add(ModBlocks.POLISHED_FROST_SHA_STONE);
                        entries.add(ModBlocks.FROST_SHA_STONE_BRICKS);
                        entries.add(ModBlocks.FROST_SHA_STONE_BRICK_STAIRS);
                        entries.add(ModBlocks.FROST_SHA_STONE_BRICK_SLAB);
                        entries.add(ModBlocks.FROST_SHA_STONE_BRICK_WALL);
                        entries.add(ModBlocks.CHISELED_FROST_SHA_STONE_BRICKS);

                        entries.add(ModBlocks.POLISHED_DANXIA_RED_ROCK);
                        entries.add(ModBlocks.DANXIA_RED_ROCK_BRICKS);
                        entries.add(ModBlocks.DANXIA_RED_ROCK_BRICK_STAIRS);
                        entries.add(ModBlocks.DANXIA_RED_ROCK_BRICK_SLAB);
                        entries.add(ModBlocks.DANXIA_RED_ROCK_BRICK_WALL);
                        entries.add(ModBlocks.CHISELED_DANXIA_RED_ROCK_BRICKS);

                        entries.add(ModBlocks.POLISHED_CANGMING_SLATE);
                        entries.add(ModBlocks.CANGMING_SLATE_BRICKS);
                        entries.add(ModBlocks.CANGMING_SLATE_BRICK_STAIRS);
                        entries.add(ModBlocks.CANGMING_SLATE_BRICK_SLAB);
                        entries.add(ModBlocks.CANGMING_SLATE_BRICK_WALL);
                        entries.add(ModBlocks.CHISELED_CANGMING_SLATE_BRICKS);

                        // 宗门古建装饰方块（青瓦/琉璃瓦、片瓦/斜瓦/正脊/飞檐/鸱吻、连接柱、连接粉墙等）
                        entries.add(ModBlocks.CYAN_ROOF_TILES);
                        entries.add(ModBlocks.CYAN_ROOF_TILE_STAIRS);
                        entries.add(ModBlocks.CYAN_ROOF_TILE_SLAB);
                        entries.add(ModBlocks.CYAN_ROOF_TILE_SHEET);
                        entries.add(ModBlocks.CYAN_SLOPED_ROOF_TILE);
                        entries.add(ModBlocks.CYAN_ROOF_RIDGE);
                        entries.add(ModBlocks.CYAN_FLYING_EAVE);
                        entries.add(ModBlocks.CYAN_ROOF_FINIAL);
                        entries.add(ModBlocks.JADE_GLAZED_TILES);
                        entries.add(ModBlocks.JADE_GLAZED_TILE_STAIRS);
                        entries.add(ModBlocks.JADE_GLAZED_TILE_SLAB);
                        entries.add(ModBlocks.JADE_GLAZED_TILE_SHEET);
                        entries.add(ModBlocks.JADE_SLOPED_ROOF_TILE);
                        entries.add(ModBlocks.JADE_ROOF_RIDGE);
                        entries.add(ModBlocks.JADE_FLYING_EAVE);
                        entries.add(ModBlocks.JADE_ROOF_FINIAL);
                        entries.add(ModBlocks.GOLD_GLAZED_TILES);
                        entries.add(ModBlocks.GOLD_GLAZED_TILE_STAIRS);
                        entries.add(ModBlocks.GOLD_GLAZED_TILE_SLAB);
                        entries.add(ModBlocks.GOLD_GLAZED_TILE_SHEET);
                        entries.add(ModBlocks.GOLD_SLOPED_ROOF_TILE);
                        entries.add(ModBlocks.GOLD_ROOF_RIDGE);
                        entries.add(ModBlocks.GOLD_FLYING_EAVE);
                        entries.add(ModBlocks.GOLD_ROOF_FINIAL);
                        entries.add(ModBlocks.VERMILION_PILLAR);
                        entries.add(ModBlocks.WHITE_JADE_PILLAR);
                        entries.add(ModBlocks.WHITE_PLASTER_WALL);
                        entries.add(ModBlocks.BLUESTONE_PAVING);
                        entries.add(ModBlocks.PEACH_LATTICE_WINDOW);
                        entries.add(ModBlocks.SECT_STONE_LANTERN);
                        entries.add(ModBlocks.MEDITATION_CUSHION);
                        entries.add(ModBlocks.BRONZE_INCENSE_BURNER);
                        entries.add(ModBlocks.XUANDE_SEAL_BURNER);
                        entries.add(ModBlocks.CELADON_VASE);
                        entries.add(ModBlocks.KINTSUGI_VASE);
                        entries.add(ModBlocks.JADE_BAMBOO_VASE);
                        entries.add(ModBlocks.ANTIQUE_SCREEN);
                        entries.add(ModBlocks.WOODEN_TABLE);
                        entries.add(ModItems.DESK_INCENSE);
                        entries.add(ModItems.TEA_CUP);
                        entries.add(ModItems.SCROLL_STACK);

                        // 通用灵石块（纯净与五行代表色）
                        entries.add(SpiritMineralBlockItem.createStack(ModBlocks.SPIRIT_STONE_BLOCK, SpiritStoneData.PURE_DEFAULT, 1));
                        for (SpiritElement el : SpiritElement.FIVE_ELEMENTS) {
                            entries.add(SpiritMineralBlockItem.createStack(ModBlocks.SPIRIT_STONE_BLOCK,
                                    SpiritStoneData.singleElement(SpiritStoneSize.STANDARD, PillGrade.SPIRIT, el, 100), 1));
                        }
                    })
                    .build());

    /** 4. 工具与器物 */
    public static final ItemGroup TOOLS = register("tools",
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.aura_recovery.tools"))
                    .icon(() -> new ItemStack(ModItems.SPIRIT_WOOD_BOAT))
                    .entries((displayContext, entries) -> {
                        entries.add(ModItems.SEEKING_IMMORTALITY_TOME);
                        entries.add(ModItems.IMMORTAL_CRAFTS_COMPENDIUM);
                        entries.add(ModItems.VEIN_COMPASS);
                        entries.add(ModItems.AZURE_CLIFF_SWORD_TOKEN);
                        entries.add(ModItems.SPIRIT_BRUSH);
                        entries.add(ModItems.INK_ERASER_CLOTH);
                        entries.add(ModItems.SPIRIT_STONE_POUCH);
                        entries.add(ModItems.SPIRIT_WINE_GOURD);
                        entries.add(ModItems.INCENSE_SEAL_MOLD);
                        entries.add(ModItems.BAMBOO_TEA_WHISK);
                        entries.add(ModItems.JIANZHAN_BLACK);
                        entries.add(ModItems.JIANZHAN_HARE_FUR);
                        entries.add(ModItems.JIANZHAN_YOBEN);
                        entries.add(com.qingning.aura_recovery.tea.WhiskedTeaBowlItem.createStack(
                                new com.qingning.aura_recovery.tea.WhiskedTeaData("yoben", "bamboo_dew", 3,
                                        com.qingning.aura_recovery.tea.WhiskedTeaData.BLANK_ART)));
                        entries.add(com.qingning.aura_recovery.incense.SealIncenseItem.createStack(
                                com.qingning.aura_recovery.incense.IncensePattern.HUIWEN,
                                com.qingning.aura_recovery.incense.IncenseScent.CYPRESS, 3));
                        entries.add(com.qingning.aura_recovery.incense.SealIncenseItem.createStack(
                                com.qingning.aura_recovery.incense.IncensePattern.CLOUD,
                                com.qingning.aura_recovery.incense.IncenseScent.MAPLE, 3));
                        entries.add(com.qingning.aura_recovery.incense.SealIncenseItem.createStack(
                                com.qingning.aura_recovery.incense.IncensePattern.LOTUS,
                                com.qingning.aura_recovery.incense.IncenseScent.LOTUS, 3));
                        entries.add(com.qingning.aura_recovery.incense.SealIncenseItem.createStack(
                                com.qingning.aura_recovery.incense.IncensePattern.BAGUA,
                                com.qingning.aura_recovery.incense.IncenseScent.GHOST, 3));
                        entries.add(SpiritWineGourdItem.createStack(SpiritWineType.PEACH_BLOSSOM, PillGrade.SPIRIT, 8));
                        entries.add(SpiritWineGourdItem.createStack(SpiritWineType.AZURE_SWORD, PillGrade.HEAVEN, 8));
                        entries.add(SpiritWineGourdItem.createStack(SpiritWineType.BLAZING_TIGER, PillGrade.HEAVEN, 8));
                        entries.add(SpiritWineGourdItem.createStack(SpiritWineType.IMMORTAL_NECTAR, PillGrade.INNATE, 8));
                        entries.add(ModItems.CRACKED_JADE_PENDANT);
                        entries.add(ModItems.REFINING_HAMMER);
                        entries.add(FlyingSwordItem.createStack(ForgingWeaponType.FLYING_SWORD, new ArtifactData(PillGrade.EARTH, "fire", 85, 3, "", "", 0)));
                        entries.add(FlyingSwordItem.createStack(ForgingWeaponType.FLYING_SWORD, new ArtifactData(PillGrade.INNATE, "gold", 98, 4, "swift_step", "", PillGrade.HEAVEN.ordinal())));
                        entries.add(FlyingSwordItem.createStack(ForgingWeaponType.SPIRIT_SABER, new ArtifactData(PillGrade.EARTH, "fire", 88, 3, "", "", 0)));
                        entries.add(FlyingSwordItem.createStack(ForgingWeaponType.SPIRIT_SPEAR, new ArtifactData(PillGrade.HEAVEN, "water", 92, 3, "", "", 0)));
                        entries.add(FlyingSwordItem.createStack(ForgingWeaponType.SPIRIT_HAMMER, new ArtifactData(PillGrade.HEAVEN, "dirt", 90, 4, "", "", 0)));
                        entries.add(com.qingning.aura_recovery.item.custom.GuqinItem.createStack(new ArtifactData(PillGrade.HEAVEN, "wood", 92, 4, "", "", 0)));
                        entries.add(com.qingning.aura_recovery.item.custom.MusicalArtifactItem.createStack(ModItems.JADE_FLUTE, new ArtifactData(PillGrade.HEAVEN, "water", 94, 4, "", "", 0)));
                        entries.add(com.qingning.aura_recovery.item.custom.SpiritFanItem.createStack(new ArtifactData(PillGrade.INNATE, "gold", 96, 4, "", "", 0)));
                        entries.add(com.qingning.aura_recovery.item.custom.SpiritFanItem.createStack(
                                new ArtifactData(PillGrade.HEAVEN, "water", 92, 4, "", "", 0),
                                com.qingning.aura_recovery.item.custom.SpiritFanItem.VARIANT_CRANE_FEATHER));
                        entries.add(com.qingning.aura_recovery.item.custom.SpiritFanItem.createStack(
                                new ArtifactData(PillGrade.EARTH, "fire", 86, 3, "", "", 0),
                                com.qingning.aura_recovery.item.custom.SpiritFanItem.VARIANT_TALISMAN_PAPER));
                        entries.add(TalismanItem.createStack(TalismanKind.QI_GATHER_FU, "", PillGrade.SPIRIT, 58, false));
                        entries.add(TalismanItem.createStack(TalismanKind.SWIFT_STEP_FU, "", PillGrade.EARTH, 72, false));
                        entries.add(TalismanItem.createStack(TalismanKind.BINDING_FU, "", PillGrade.HEAVEN, 86, false));
                        entries.add(TalismanItem.createStack(TalismanKind.HEART_GUARD_FU, "", PillGrade.INNATE, 96, true));
                        entries.add(TalismanItem.createStack(TalismanKind.ELEMENTAL_STRIKE, "fire", PillGrade.HEAVEN, 85, false));
                        entries.add(ModItems.SPIRIT_WOOD_BOAT);
                        entries.add(ModItems.SPIRIT_WOOD_CHEST_BOAT);
                        entries.add(ModItems.CRANE_FEATHER);
                        entries.add(ModItems.DEER_ANTLER);
                        entries.add(ModItems.RAW_VENISON);
                        entries.add(ModItems.COOKED_VENISON);
                        entries.add(ModItems.DEER_ANTLER_SALVE);
                        entries.add(ModItems.FOX_PELT_TUFT);
                        entries.add(ModItems.KOI_BUCKET);
                        entries.add(ModItems.ROCK_LIZARD_SCALE);
                        entries.add(ModItems.FIRE_SCALE_CHARM);
                        entries.add(ModItems.WHITE_CRANE_SPAWN_EGG);
                        entries.add(ModItems.SIKA_DEER_SPAWN_EGG);
                        entries.add(ModItems.KOI_FISH_SPAWN_EGG);
                        entries.add(ModItems.ROCK_LIZARD_SPAWN_EGG);
                    })
                    .build());

    /** 5. 矿石（通用灵石矿、灵石母岩与 3 阶段 3D 灵石晶体簇） */
    public static final ItemGroup ORES = register("ores",
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.aura_recovery.ores"))
                    .icon(() -> new ItemStack(ModBlocks.SPIRIT_STONE_ORE))
                    .entries((displayContext, entries) -> {
                        entries.add(ModBlocks.SPIRIT_STONE_ORE);
                        entries.add(ModBlocks.SPIRIT_MOTHER_ROCK);
                        entries.add(SpiritMineralBlockItem.createStack(ModBlocks.SPIRIT_STONE_BLOCK, SpiritStoneData.PURE_DEFAULT, 1));
                        for (SpiritElement el : SpiritElement.FIVE_ELEMENTS) {
                            entries.add(SpiritMineralBlockItem.createStack(ModBlocks.SPIRIT_STONE_BLOCK,
                                    SpiritStoneData.singleElement(SpiritStoneSize.STANDARD, PillGrade.SPIRIT, el, 100), 1));
                        }
                        entries.add(SpiritMineralBlockItem.createStack(ModBlocks.SPIRIT_CRYSTAL_CLUSTER, SpiritStoneData.PURE_DEFAULT, 1));
                        for (SpiritElement el : SpiritElement.FIVE_ELEMENTS) {
                            entries.add(SpiritMineralBlockItem.createStack(ModBlocks.SPIRIT_CRYSTAL_CLUSTER,
                                    SpiritStoneData.singleElement(SpiritStoneSize.STANDARD, PillGrade.MORTAL, el, 100), 1));
                        }
                    })
                    .build());

    /** 6. 原材料（新版通用灵石与各类修仙素材） */
    public static final ItemGroup RAW_MATERIALS = register("raw_materials",
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.aura_recovery.raw_materials"))
                    .icon(() -> SpiritStoneItem.createStack(
                            SpiritStoneData.singleElement(SpiritStoneSize.PRISM, PillGrade.HEAVEN, SpiritElement.WATER, 100), 1))
                    .entries((displayContext, entries) -> {
                        // 新版通用灵石（碎晶 / 灵石 / 棱灵石 × 品阶 × 动态元素混色）
                        entries.add(SpiritStoneItem.createStack(new SpiritStoneData(SpiritStoneSize.SHARD, PillGrade.MORTAL, 0, 0, 0, 0, 0), 1));
                        entries.add(SpiritStoneItem.createStack(new SpiritStoneData(SpiritStoneSize.STANDARD, PillGrade.SPIRIT, 0, 0, 0, 0, 0), 1));
                        entries.add(SpiritStoneItem.createStack(new SpiritStoneData(SpiritStoneSize.PRISM, PillGrade.EARTH, 0, 0, 0, 0, 0), 1));
                        entries.add(SpiritStoneItem.createStack(SpiritStoneData.singleElement(SpiritStoneSize.SHARD, PillGrade.SPIRIT, SpiritElement.GOLD, 100), 1));
                        entries.add(SpiritStoneItem.createStack(SpiritStoneData.singleElement(SpiritStoneSize.STANDARD, PillGrade.EARTH, SpiritElement.WOOD, 100), 1));
                        entries.add(SpiritStoneItem.createStack(SpiritStoneData.singleElement(SpiritStoneSize.PRISM, PillGrade.HEAVEN, SpiritElement.WATER, 100), 1));
                        entries.add(SpiritStoneItem.createStack(SpiritStoneData.singleElement(SpiritStoneSize.STANDARD, PillGrade.HEAVEN, SpiritElement.FIRE, 100), 1));
                        entries.add(SpiritStoneItem.createStack(SpiritStoneData.singleElement(SpiritStoneSize.PRISM, PillGrade.EARTH, SpiritElement.DIRT, 100), 1));
                        entries.add(SpiritStoneItem.createStack(new SpiritStoneData(SpiritStoneSize.PRISM, PillGrade.INNATE, 50, 0, 50, 50, 0), 1));
                        entries.add(ModItems.UNFIRED_TILE_MIX);
                        entries.add(ModItems.YELLOW_TALISMAN_PAPER);
                        entries.add(ModItems.CINNABAR_INK);
                        entries.add(ModItems.MEDICINAL_DREGS);
                        // 九州地域风物特产
                        entries.add(ModItems.CRIMSON_MAPLE_RESIN);
                        entries.add(ModItems.FROST_CRYSTAL_DUST);
                        entries.add(ModItems.CANGMING_IRON_SAND);
                        entries.add(ModItems.LIGHTNING_WOOD_CORE);
                        entries.add(ModItems.INK_BAMBOO_SAP);
                        entries.add(ModItems.NIGHT_LOTUS_DEW);
                        entries.add(ModItems.NATURAL_CINNABAR);
                        entries.add(ModItems.SUNKEN_GOLD_DUST);
                        entries.add(ModItems.GHOST_LAMP_SPORE);
                        entries.add(ModItems.HUNDRED_FLOWER_HONEY);
                        entries.add(ModItems.JADE_SCALE_FRUIT);
                        // 合香熏料与四色香粉
                        entries.add(ModItems.SMOKED_CYPRESS_WOOD);
                        entries.add(ModItems.SMOKED_MAPLE_RESIN);
                        entries.add(ModItems.CYPRESS_INCENSE_POWDER);
                        entries.add(ModItems.MAPLE_INCENSE_POWDER);
                        entries.add(ModItems.LOTUS_INCENSE_POWDER);
                        entries.add(ModItems.GHOST_INCENSE_POWDER);
                        entries.add(ModItems.UNFIRED_JIANZHAN);
                        entries.add(ModItems.UNFIRED_SEAL_BURNER);
                        entries.add(ModItems.UNFIRED_VASE);
                        entries.add(ModItems.BAMBOO_TEA_POWDER);
                        entries.add(ModItems.LOTUS_TEA_POWDER);
                        entries.add(ModItems.HONEY_TEA_POWDER);
                        entries.add(ModItems.FROST_TEA_POWDER);
                        // 灵草药材
                        entries.add(ModBlocks.SPIRIT_GATHERING_GRASS);
                        entries.add(ModBlocks.BLOOD_CLOT_HERB);
                        entries.add(ModBlocks.CLEAR_HEART_ORCHID);
                        entries.add(ModBlocks.MYSTIC_LICORICE);
                        entries.add(ModBlocks.SNOW_LOTUS);
                        entries.add(ModBlocks.CRIMSON_LINGZHI);
                        entries.add(SpiritHerbBlockItem.createAgedStack(ModBlocks.SPIRIT_GATHERING_GRASS.asItem(), 1, HerbAge.TEN_YEAR));
                        entries.add(SpiritHerbBlockItem.createAgedStack(ModBlocks.CLEAR_HEART_ORCHID.asItem(), 1, HerbAge.HUNDRED_YEAR));
                        entries.add(SpiritHerbBlockItem.createAgedStack(ModBlocks.CRIMSON_LINGZHI.asItem(), 1, HerbAge.THOUSAND_YEAR));
                        entries.add(SpiritHerbBlockItem.createAgedStack(ModBlocks.SNOW_LOTUS.asItem(), 1, HerbAge.THOUSAND_YEAR));
                    })
                    .build());

    /** 7. 功法秘籍 */
    public static final ItemGroup TECHNIQUES = register("techniques",
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.aura_recovery.techniques"))
                    .icon(() -> new ItemStack(ModItems.AZURE_SWORD_ART_SLIP))
                    .entries((displayContext, entries) -> {
                        entries.add(ModItems.SEEKING_IMMORTALITY_TOME);
                        entries.add(ModItems.IMMORTAL_CRAFTS_COMPENDIUM);
                        entries.add(ModItems.VEIN_COMPASS);
                        entries.add(ModItems.AZURE_CLIFF_SWORD_TOKEN);
                        entries.add(ModItems.BASIC_BODY_TEMPERING_SLIP);
                        entries.add(ModItems.QI_GATHERING_SLIP);
                        entries.add(ModItems.SHANGQING_PRIMORDIAL_SLIP);
                        entries.add(ModItems.TAIBAI_GOLD_SWORD_SLIP);
                        entries.add(ModItems.EVERGREEN_WOOD_SLIP);
                        entries.add(ModItems.XUANMING_WAVE_SLIP);
                        entries.add(ModItems.LIHUO_NINE_SUNS_SLIP);
                        entries.add(ModItems.AZURE_SWORD_ART_SLIP);
                        entries.add(ModItems.THUNDER_SWIFT_SWORD_SLIP);
                        entries.add(ModItems.RAGING_WAVE_SABER_SLIP);
                        entries.add(ModItems.ROAMING_DRAGON_SPEAR_SLIP);
                        entries.add(ModItems.MOUNTAIN_SHAKER_HAMMER_SLIP);
                        entries.add(ModItems.EIGHT_WASTES_FIST_SLIP);
                        entries.add(ModItems.NINE_TURNS_BODY_SLIP);
                        entries.add(ModItems.GOLD_MYRIAD_BLADES_SLIP);
                        entries.add(ModItems.WOOD_VINE_BIND_SLIP);
                        entries.add(ModItems.WATER_MIRROR_SHIELD_SLIP);
                        entries.add(ModItems.FIRE_CRIMSON_LOTUS_SLIP);
                        entries.add(ModItems.DIRT_EARTH_RIDGE_SLIP);
                        entries.add(ModItems.WIND_SOARING_GALE_SLIP);
                        entries.add(ModItems.LIGHTNING_NINE_HEAVENS_SLIP);
                        entries.add(ModItems.ICE_FROST_CONES_SLIP);
                    })
                    .build());

    /** 8. 额外分组：灵食丹药（桃子及六大基础丹药全品阶展示） */
    public static final ItemGroup FOOD_AND_PILLS = register("food_and_pills",
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.aura_recovery.food_and_pills"))
                    .icon(() -> CultivationPillItem.createStack(ModItems.FOUNDATION_PILL, 1, PillGrade.INNATE, List.of(), 0))
                    .entries((displayContext, entries) -> {
                        entries.add(ModItems.PEACH);
                        Item[] pills = {
                                ModItems.QI_GATHERING_PILL,
                                ModItems.REJUVENATION_PILL,
                                ModItems.BODY_TEMPERING_PILL,
                                ModItems.SOUL_NOURISHING_PILL,
                                ModItems.HARMONY_PILL,
                                ModItems.FOUNDATION_PILL
                        };
                        for (Item pill : pills) {
                            for (PillGrade grade : PillGrade.values()) {
                                entries.add(CultivationPillItem.createStack(pill, 1, grade, List.of(), 0));
                            }
                        }
                    })
                    .build());

    private static ItemGroup register(String id, ItemGroup group) {
        return Registry.register(Registries.ITEM_GROUP, Identifier.of(Aura_Recovery.MOD_ID, id), group);
    }

    public static void registerModItemGroups() {
        Aura_Recovery.LOGGER.info("Registering Aura_Recovery Item Groups");
    }
}
