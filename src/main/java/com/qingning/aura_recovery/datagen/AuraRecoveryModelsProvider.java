package com.qingning.aura_recovery.datagen;

import com.qingning.aura_recovery.block.ModBlockFamilies;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.entity.ModSigns;
import com.qingning.aura_recovery.item.ModItems;
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.block.BlockState;
import net.minecraft.client.data.BlockStateModelGenerator;
import net.minecraft.client.data.ItemModelGenerator;
import net.minecraft.client.data.Models;
import net.minecraft.data.family.BlockFamily;

public class AuraRecoveryModelsProvider extends FabricModelProvider {
    public AuraRecoveryModelsProvider(FabricDataOutput output) {
        super(output);
    }

    @Override
    public void generateBlockStateModels(BlockStateModelGenerator blockStateModelGenerator) {
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.SPIRIT_STONE_ORE);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.SPIRIT_MOTHER_ROCK);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.ANCIENT_DESK);
        // 宗门古建装饰方块：连接柱、连接粉墙、片状真瓦、3D石灯笼、花窗与蒲团使用 src/main/resources 自定义 3D 模型
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.BLUESTONE_PAVING);
        // 蕴灵台使用 Blockbench 自定义 3D 模型（放在 src/main/resources），不走 datagen 覆盖

        blockStateModelGenerator.createLogTexturePool(ModBlocks.SPIRIT_LOG).log(ModBlocks.SPIRIT_LOG).wood(ModBlocks.SPIRIT_WOOD);
        blockStateModelGenerator.createLogTexturePool(ModBlocks.STRIPPED_SPIRIT_LOG).log(ModBlocks.STRIPPED_SPIRIT_LOG).wood(ModBlocks.STRIPPED_SPIRIT_WOOD);
//        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.SPIRIT_PLANKS);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.SPIRIT_LEAVES);
        blockStateModelGenerator.registerTintableCross(ModBlocks.SPIRIT_SAPLING, BlockStateModelGenerator.CrossType.NOT_TINTED);

        blockStateModelGenerator.createLogTexturePool(ModBlocks.PEACH_LOG).log(ModBlocks.PEACH_LOG).wood(ModBlocks.PEACH_WOOD);
        blockStateModelGenerator.createLogTexturePool(ModBlocks.STRIPPED_PEACH_LOG).log(ModBlocks.STRIPPED_PEACH_LOG).wood(ModBlocks.STRIPPED_PEACH_WOOD);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.PEACH_LEAVES);
        blockStateModelGenerator.registerTintableCross(ModBlocks.PEACH_SAPLING, BlockStateModelGenerator.CrossType.NOT_TINTED);

        blockStateModelGenerator.createLogTexturePool(ModBlocks.CRIMSON_MAPLE_LOG)
                .log(ModBlocks.CRIMSON_MAPLE_LOG).wood(ModBlocks.CRIMSON_MAPLE_WOOD);
        blockStateModelGenerator.createLogTexturePool(ModBlocks.STRIPPED_CRIMSON_MAPLE_LOG)
                .log(ModBlocks.STRIPPED_CRIMSON_MAPLE_LOG).wood(ModBlocks.STRIPPED_CRIMSON_MAPLE_WOOD);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.CRIMSON_MAPLE_LEAVES);
        blockStateModelGenerator.registerTintableCross(ModBlocks.CRIMSON_MAPLE_SAPLING, BlockStateModelGenerator.CrossType.NOT_TINTED);

        blockStateModelGenerator.createLogTexturePool(ModBlocks.ANCIENT_CYPRESS_LOG)
                .log(ModBlocks.ANCIENT_CYPRESS_LOG).wood(ModBlocks.ANCIENT_CYPRESS_WOOD);
        blockStateModelGenerator.createLogTexturePool(ModBlocks.STRIPPED_ANCIENT_CYPRESS_LOG)
                .log(ModBlocks.STRIPPED_ANCIENT_CYPRESS_LOG).wood(ModBlocks.STRIPPED_ANCIENT_CYPRESS_WOOD);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.ANCIENT_CYPRESS_LEAVES);
        blockStateModelGenerator.registerTintableCross(ModBlocks.ANCIENT_CYPRESS_SAPLING, BlockStateModelGenerator.CrossType.NOT_TINTED);

        // 云梦灵柳全套模型（木板/楼梯/台阶/门/活板门/栅栏/按钮/压力板由 ModBlockFamilies 自动生成）
        blockStateModelGenerator.createLogTexturePool(ModBlocks.SPIRIT_WILLOW_LOG)
                .log(ModBlocks.SPIRIT_WILLOW_LOG).wood(ModBlocks.SPIRIT_WILLOW_WOOD);
        blockStateModelGenerator.createLogTexturePool(ModBlocks.STRIPPED_SPIRIT_WILLOW_LOG)
                .log(ModBlocks.STRIPPED_SPIRIT_WILLOW_LOG).wood(ModBlocks.STRIPPED_SPIRIT_WILLOW_WOOD);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.SPIRIT_WILLOW_LEAVES);
        blockStateModelGenerator.registerTintableCross(ModBlocks.SPIRIT_WILLOW_SAPLING, BlockStateModelGenerator.CrossType.NOT_TINTED);

        // 末法九州专属自然地貌方块（启用 4 向随机水平旋转，打碎大面积平铺时的重复网格感！）
        blockStateModelGenerator.registerRandomHorizontalRotations(
                net.minecraft.client.data.TexturedModel.CUBE_ALL,
                ModBlocks.CRACKED_DROUGHT_SOIL,
                ModBlocks.WITHERED_VEIN_STONE,
                ModBlocks.FROST_SHA_STONE,
                ModBlocks.MOSSY_SPIRIT_STONE,
                ModBlocks.DANXIA_RED_ROCK,
                ModBlocks.CANGMING_SLATE);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.POLISHED_WITHERED_VEIN_STONE);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.POLISHED_FROST_SHA_STONE);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.POLISHED_DANXIA_RED_ROCK);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.POLISHED_CANGMING_SLATE);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.DANXIA_HOT_SPRING_STONE);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.FROST_CRYSTAL_BLOCK);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.ETERNAL_FROST_CORE);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.CINNABAR_ORE);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.GEOTHERMAL_VENT);
        blockStateModelGenerator.registerSimpleCubeAll(ModBlocks.FROST_ICE_LANTERN);

        // 百草灵药（交叉植物模型 + 物品图标）
        blockStateModelGenerator.registerTintableCross(ModBlocks.SPIRIT_GATHERING_GRASS, BlockStateModelGenerator.CrossType.NOT_TINTED);
        blockStateModelGenerator.registerTintableCross(ModBlocks.BLOOD_CLOT_HERB, BlockStateModelGenerator.CrossType.NOT_TINTED);
        blockStateModelGenerator.registerTintableCross(ModBlocks.CLEAR_HEART_ORCHID, BlockStateModelGenerator.CrossType.NOT_TINTED);
        blockStateModelGenerator.registerTintableCross(ModBlocks.MYSTIC_LICORICE, BlockStateModelGenerator.CrossType.NOT_TINTED);
        blockStateModelGenerator.registerTintableCross(ModBlocks.SNOW_LOTUS, BlockStateModelGenerator.CrossType.NOT_TINTED);
        blockStateModelGenerator.registerTintableCross(ModBlocks.CRIMSON_LINGZHI, BlockStateModelGenerator.CrossType.NOT_TINTED);
        blockStateModelGenerator.registerTintableCross(ModBlocks.GHOST_LAMP_MUSHROOM, BlockStateModelGenerator.CrossType.NOT_TINTED);
        blockStateModelGenerator.registerTintableCross(ModBlocks.JADE_FRUIT_SAPLING, BlockStateModelGenerator.CrossType.NOT_TINTED);

//    blockStateModelGenerator.registerCubeAllModelTexturePool(ModSigns.spiritwoodhangingSign);

        ModBlockFamilies.getFamilies()
                .filter(BlockFamily::shouldGenerateModels)
                .forEach(blockFamily -> {blockStateModelGenerator.registerCubeAllModelTexturePool(blockFamily.getBaseBlock())
                        .family(blockFamily);
                });

    }


    @Override
    public void generateItemModels(ItemModelGenerator itemModelGenerator) {
//       itemModelGenerator.register(ModItems.SPIRIT_WOOD_HANGING_SIGN, Models.GENERATED);

        itemModelGenerator.register(ModItems.SPIRIT_WOOD_BOAT, Models.GENERATED);
        itemModelGenerator.register(ModItems.SPIRIT_WOOD_CHEST_BOAT, Models.GENERATED);
        itemModelGenerator.register(ModItems.UNFIRED_TILE_MIX, Models.GENERATED);
        // 六大丹药与成品符箓均使用 src/main/resources 自定义分品阶叠层模型（items/*.json + models/item/*_*.json）
        itemModelGenerator.register(ModItems.MEDICINAL_DREGS, Models.GENERATED);
        itemModelGenerator.register(ModItems.YELLOW_TALISMAN_PAPER, Models.GENERATED);
        itemModelGenerator.register(ModItems.CINNABAR_INK, Models.GENERATED);
        itemModelGenerator.register(ModItems.SPIRIT_BRUSH, Models.GENERATED);
        itemModelGenerator.register(ModItems.INK_ERASER_CLOTH, Models.GENERATED);
        itemModelGenerator.register(ModItems.SPIRIT_STONE_POUCH, Models.GENERATED);
        itemModelGenerator.register(ModItems.CRACKED_JADE_PENDANT, Models.GENERATED);
        itemModelGenerator.register(ModItems.SEEKING_IMMORTALITY_TOME, Models.GENERATED);
        itemModelGenerator.register(ModItems.IMMORTAL_CRAFTS_COMPENDIUM, Models.GENERATED);
        itemModelGenerator.register(ModItems.VEIN_COMPASS, Models.GENERATED);
        itemModelGenerator.register(ModItems.AZURE_CLIFF_SWORD_TOKEN, Models.GENERATED);
        itemModelGenerator.register(ModItems.REFINING_HAMMER, Models.HANDHELD);
        itemModelGenerator.register(ModItems.HOT_SPIRIT_BLANK, Models.GENERATED);

        itemModelGenerator.register(ModItems.BASIC_BODY_TEMPERING_SLIP, Models.GENERATED);
        itemModelGenerator.register(ModItems.QI_GATHERING_SLIP, Models.GENERATED);
        itemModelGenerator.register(ModItems.NINE_TURNS_BODY_SLIP, Models.GENERATED);
        itemModelGenerator.register(ModItems.AZURE_SWORD_ART_SLIP, Models.GENERATED);

        // 新增 18 枚功法玉简：贴图未就位时按类别优雅回退至已有玉简贴图
        registerJadeSlipWithFallback(itemModelGenerator, ModItems.SHANGQING_PRIMORDIAL_SLIP, "shangqing_primordial_slip", ModItems.QI_GATHERING_SLIP);
        registerJadeSlipWithFallback(itemModelGenerator, ModItems.TAIBAI_GOLD_SWORD_SLIP, "taibai_gold_sword_slip", ModItems.QI_GATHERING_SLIP);
        registerJadeSlipWithFallback(itemModelGenerator, ModItems.EVERGREEN_WOOD_SLIP, "evergreen_wood_slip", ModItems.QI_GATHERING_SLIP);
        registerJadeSlipWithFallback(itemModelGenerator, ModItems.XUANMING_WAVE_SLIP, "xuanming_wave_slip", ModItems.QI_GATHERING_SLIP);
        registerJadeSlipWithFallback(itemModelGenerator, ModItems.LIHUO_NINE_SUNS_SLIP, "lihuo_nine_suns_slip", ModItems.QI_GATHERING_SLIP);

        registerJadeSlipWithFallback(itemModelGenerator, ModItems.THUNDER_SWIFT_SWORD_SLIP, "thunder_swift_sword_slip", ModItems.AZURE_SWORD_ART_SLIP);
        registerJadeSlipWithFallback(itemModelGenerator, ModItems.RAGING_WAVE_SABER_SLIP, "raging_wave_saber_slip", ModItems.AZURE_SWORD_ART_SLIP);
        registerJadeSlipWithFallback(itemModelGenerator, ModItems.ROAMING_DRAGON_SPEAR_SLIP, "roaming_dragon_spear_slip", ModItems.AZURE_SWORD_ART_SLIP);
        registerJadeSlipWithFallback(itemModelGenerator, ModItems.MOUNTAIN_SHAKER_HAMMER_SLIP, "mountain_shaker_hammer_slip", ModItems.AZURE_SWORD_ART_SLIP);
        registerJadeSlipWithFallback(itemModelGenerator, ModItems.EIGHT_WASTES_FIST_SLIP, "eight_wastes_fist_slip", ModItems.NINE_TURNS_BODY_SLIP);

        registerJadeSlipWithFallback(itemModelGenerator, ModItems.GOLD_MYRIAD_BLADES_SLIP, "gold_myriad_blades_slip", ModItems.QI_GATHERING_SLIP);
        registerJadeSlipWithFallback(itemModelGenerator, ModItems.WOOD_VINE_BIND_SLIP, "wood_vine_bind_slip", ModItems.QI_GATHERING_SLIP);
        registerJadeSlipWithFallback(itemModelGenerator, ModItems.WATER_MIRROR_SHIELD_SLIP, "water_mirror_shield_slip", ModItems.QI_GATHERING_SLIP);
        registerJadeSlipWithFallback(itemModelGenerator, ModItems.FIRE_CRIMSON_LOTUS_SLIP, "fire_crimson_lotus_slip", ModItems.QI_GATHERING_SLIP);
        registerJadeSlipWithFallback(itemModelGenerator, ModItems.DIRT_EARTH_RIDGE_SLIP, "dirt_earth_ridge_slip", ModItems.QI_GATHERING_SLIP);
        registerJadeSlipWithFallback(itemModelGenerator, ModItems.WIND_SOARING_GALE_SLIP, "wind_soaring_gale_slip", ModItems.QI_GATHERING_SLIP);
        registerJadeSlipWithFallback(itemModelGenerator, ModItems.LIGHTNING_NINE_HEAVENS_SLIP, "lightning_nine_heavens_slip", ModItems.QI_GATHERING_SLIP);
        registerJadeSlipWithFallback(itemModelGenerator, ModItems.ICE_FROST_CONES_SLIP, "ice_frost_cones_slip", ModItems.QI_GATHERING_SLIP);

        // 九州地域特产
        itemModelGenerator.register(ModItems.CRIMSON_MAPLE_RESIN, Models.GENERATED);
        itemModelGenerator.register(ModItems.FROST_CRYSTAL_DUST, Models.GENERATED);
        itemModelGenerator.register(ModItems.CANGMING_IRON_SAND, Models.GENERATED);
        itemModelGenerator.register(ModItems.LIGHTNING_WOOD_CORE, Models.GENERATED);
        itemModelGenerator.register(ModItems.INK_BAMBOO_SAP, Models.GENERATED);
        itemModelGenerator.register(ModItems.NIGHT_LOTUS_DEW, Models.GENERATED);
        itemModelGenerator.register(ModItems.NATURAL_CINNABAR, Models.GENERATED);
        itemModelGenerator.register(ModItems.SUNKEN_GOLD_DUST, Models.GENERATED);
        itemModelGenerator.register(ModItems.GHOST_LAMP_SPORE, Models.GENERATED);
        itemModelGenerator.register(ModItems.HUNDRED_FLOWER_HONEY, Models.GENERATED);
        itemModelGenerator.register(ModItems.JADE_SCALE_FRUIT, Models.GENERATED);

        // 宋代合香与打香篆
        itemModelGenerator.register(ModItems.SMOKED_CYPRESS_WOOD, Models.GENERATED);
        itemModelGenerator.register(ModItems.SMOKED_MAPLE_RESIN, Models.GENERATED);
        itemModelGenerator.register(ModItems.CYPRESS_INCENSE_POWDER, Models.GENERATED);
        itemModelGenerator.register(ModItems.MAPLE_INCENSE_POWDER, Models.GENERATED);
        itemModelGenerator.register(ModItems.LOTUS_INCENSE_POWDER, Models.GENERATED);
        itemModelGenerator.register(ModItems.GHOST_INCENSE_POWDER, Models.GENERATED);
        itemModelGenerator.register(ModItems.INCENSE_SEAL_MOLD, Models.GENERATED);
        itemModelGenerator.register(ModItems.SEAL_INCENSE, Models.GENERATED);

        // 宋式古窑素胚与建盏
        itemModelGenerator.register(ModItems.UNFIRED_JIANZHAN, Models.GENERATED);
        itemModelGenerator.register(ModItems.JIANZHAN_BLACK, Models.GENERATED);
        itemModelGenerator.register(ModItems.JIANZHAN_HARE_FUR, Models.GENERATED);
        itemModelGenerator.register(ModItems.JIANZHAN_YOBEN, Models.GENERATED);
        itemModelGenerator.register(ModItems.UNFIRED_SEAL_BURNER, Models.GENERATED);

        // 点茶与插花素胚
        itemModelGenerator.register(ModItems.BAMBOO_TEA_WHISK, Models.GENERATED);
        itemModelGenerator.register(ModItems.BAMBOO_TEA_POWDER, Models.GENERATED);
        itemModelGenerator.register(ModItems.LOTUS_TEA_POWDER, Models.GENERATED);
        itemModelGenerator.register(ModItems.HONEY_TEA_POWDER, Models.GENERATED);
        itemModelGenerator.register(ModItems.FROST_TEA_POWDER, Models.GENERATED);
        itemModelGenerator.register(ModItems.WHISKED_TEA_BOWL, Models.GENERATED);
        itemModelGenerator.register(ModItems.UNFIRED_VASE, Models.GENERATED);

        // 九州生灵掉落物、造物与生成蛋（匠人及云游修士 NPC 刷怪蛋贴图已下架）
        itemModelGenerator.register(ModItems.CRANE_FEATHER, Models.GENERATED);
        itemModelGenerator.register(ModItems.DEER_ANTLER, Models.GENERATED);
        itemModelGenerator.register(ModItems.RAW_VENISON, Models.GENERATED);
        itemModelGenerator.register(ModItems.COOKED_VENISON, Models.GENERATED);
        itemModelGenerator.register(ModItems.DEER_ANTLER_SALVE, Models.GENERATED);
        itemModelGenerator.register(ModItems.FOX_PELT_TUFT, Models.GENERATED);
        itemModelGenerator.register(ModItems.KOI_BUCKET, Models.GENERATED);
        itemModelGenerator.register(ModItems.ROCK_LIZARD_SCALE, Models.GENERATED);
        itemModelGenerator.register(ModItems.FIRE_SCALE_CHARM, Models.GENERATED);
        itemModelGenerator.register(ModItems.WHITE_CRANE_SPAWN_EGG, Models.GENERATED);
        itemModelGenerator.register(ModItems.SIKA_DEER_SPAWN_EGG, Models.GENERATED);
        itemModelGenerator.register(ModItems.KOI_FISH_SPAWN_EGG, Models.GENERATED);
        itemModelGenerator.register(ModItems.ROCK_LIZARD_SPAWN_EGG, Models.GENERATED);

    }

    private static void registerJadeSlipWithFallback(ItemModelGenerator gen, net.minecraft.item.Item slip,
                                                     String slipId, net.minecraft.item.Item fallbackSlip) {
        java.nio.file.Path cwd = java.nio.file.Path.of("").toAbsolutePath();
        boolean exists = false;
        java.nio.file.Path dir = cwd;
        for (int depth = 0; depth < 5 && dir != null; depth++) {
            java.nio.file.Path candidate = dir.resolve("src/main/resources/assets/aura_recovery/textures/item/" + slipId + ".png");
            if (java.nio.file.Files.exists(candidate)) {
                exists = true;
                break;
            }
            dir = dir.getParent();
        }
        if (exists) {
            gen.register(slip, Models.GENERATED);
        } else {
            net.minecraft.util.Identifier modelId = Models.GENERATED.upload(
                    net.minecraft.client.data.ModelIds.getItemModelId(slip),
                    net.minecraft.client.data.TextureMap.layer0(fallbackSlip),
                    gen.modelCollector);
            gen.output.accept(slip, net.minecraft.client.data.ItemModels.basic(modelId));
        }
    }

}
