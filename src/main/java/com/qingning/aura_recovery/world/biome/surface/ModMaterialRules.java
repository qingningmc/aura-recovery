package com.qingning.aura_recovery.world.biome.surface;

import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.world.biome.ModBiomes;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.world.gen.surfacebuilder.MaterialRules;


public class ModMaterialRules {
    private static final MaterialRules.MaterialRule DIRT = makeRule(Blocks.DIRT);
    private static final MaterialRules.MaterialRule COARSE_DIRT = makeRule(Blocks.COARSE_DIRT);
    private static final MaterialRules.MaterialRule GRASS_BLOCK = makeRule(Blocks.GRASS_BLOCK);
    private static final MaterialRules.MaterialRule ANDESITE = makeRule(Blocks.ANDESITE);
    private static final MaterialRules.MaterialRule TUFF = makeRule(Blocks.TUFF);
    private static final MaterialRules.MaterialRule DEEPSLATE = makeRule(Blocks.DEEPSLATE);
    private static final MaterialRules.MaterialRule STONE = makeRule(Blocks.STONE);
    private static final MaterialRules.MaterialRule SNOW_BLOCK = makeRule(Blocks.SNOW_BLOCK);
    private static final MaterialRules.MaterialRule CRACKED_DROUGHT_SOIL = makeRule(ModBlocks.CRACKED_DROUGHT_SOIL);
    private static final MaterialRules.MaterialRule WITHERED_VEIN_STONE = makeRule(ModBlocks.WITHERED_VEIN_STONE);
    private static final MaterialRules.MaterialRule FROST_SHA_STONE = makeRule(ModBlocks.FROST_SHA_STONE);
    private static final MaterialRules.MaterialRule MOSSY_SPIRIT_STONE = makeRule(ModBlocks.MOSSY_SPIRIT_STONE);

    public static MaterialRules.MaterialRule makeRules() {
        MaterialRules.MaterialCondition isAtOrAboveWaterLevel = MaterialRules.water(-1, 0);
        MaterialRules.MaterialRule grassSurface = MaterialRules.sequence(MaterialRules.condition(isAtOrAboveWaterLevel, GRASS_BLOCK), DIRT);

        MaterialRules.MaterialRule taoYuanRule = MaterialRules.condition(MaterialRules.biome(ModBiomes.TAO_YUAN),
                MaterialRules.condition(MaterialRules.surface(),
                        MaterialRules.condition(MaterialRules.STONE_DEPTH_FLOOR, grassSurface)));

        // 青崖剑冢：
        // - 极高剑脊（Y >= 148）与陡峭断崖（steepSlope）大面积裸露冷峻深板岩/凝灰岩/安山岩，
        //   勾勒出刀削斧劈的玄青剑峰质感；
        // - 中高海拔（Y >= 118）以安山岩裸岩为主；
        // - 山腰平缓台地铺设水墨灰青草地，衬托绯红丹枫与断剑石冢。
        MaterialRules.MaterialRule azureCliffRule = MaterialRules.condition(
                MaterialRules.biome(ModBiomes.AZURE_CLIFF_SWORD_GRAVE),
                MaterialRules.condition(MaterialRules.surface(),
                        MaterialRules.sequence(
                                MaterialRules.condition(
                                        MaterialRules.aboveY(net.minecraft.world.gen.YOffset.fixed(148), 0),
                                        MaterialRules.sequence(
                                                MaterialRules.condition(MaterialRules.steepSlope(), DEEPSLATE),
                                                MaterialRules.condition(MaterialRules.STONE_DEPTH_FLOOR, TUFF)
                                        )),
                                MaterialRules.condition(MaterialRules.steepSlope(),
                                        MaterialRules.sequence(
                                                MaterialRules.condition(MaterialRules.stoneDepth(0, false, 0, net.minecraft.util.math.VerticalSurfaceType.FLOOR), ANDESITE),
                                                TUFF
                                        )),
                                MaterialRules.condition(
                                        MaterialRules.aboveY(net.minecraft.world.gen.YOffset.fixed(118), 0),
                                        MaterialRules.condition(MaterialRules.STONE_DEPTH_FLOOR, ANDESITE)),
                                MaterialRules.condition(MaterialRules.STONE_DEPTH_FLOOR,
                                        MaterialRules.sequence(
                                                MaterialRules.condition(isAtOrAboveWaterLevel, GRASS_BLOCK),
                                                STONE
                                        ))
                        )));

        // 枯脉荒原：枯脉灰岩与粗土交替铺陈
        MaterialRules.MaterialRule witheredWastesRule = MaterialRules.condition(
                MaterialRules.biome(ModBiomes.WITHERED_VEIN_WASTES),
                MaterialRules.condition(MaterialRules.surface(),
                        MaterialRules.sequence(
                                MaterialRules.condition(MaterialRules.steepSlope(), WITHERED_VEIN_STONE),
                                MaterialRules.condition(MaterialRules.STONE_DEPTH_FLOOR,
                                        MaterialRules.sequence(
                                                MaterialRules.condition(MaterialRules.aboveY(net.minecraft.world.gen.YOffset.fixed(78), 0), WITHERED_VEIN_STONE),
                                                COARSE_DIRT
                                        ))
                        )));

        // 青霖旱谷：大面积龟裂旱土
        MaterialRules.MaterialRule qinglinValleyRule = MaterialRules.condition(
                MaterialRules.biome(ModBiomes.QINGLIN_DROUGHT_VALLEY),
                MaterialRules.condition(MaterialRules.surface(),
                        MaterialRules.condition(MaterialRules.STONE_DEPTH_FLOOR, CRACKED_DROUGHT_SOIL)));

        // 幽篁古林：陡坡与溪边显露青苔灵石，平地为水墨青草地
        MaterialRules.MaterialRule mistyBambooRule = MaterialRules.condition(
                MaterialRules.biome(ModBiomes.MISTY_BAMBOO_WOODS),
                MaterialRules.condition(MaterialRules.surface(),
                        MaterialRules.sequence(
                                MaterialRules.condition(MaterialRules.steepSlope(), MOSSY_SPIRIT_STONE),
                                MaterialRules.condition(MaterialRules.STONE_DEPTH_FLOOR, grassSurface)
                        )));

        // 寒煞灵墟：高处覆雪，陡坡与基底显露寒煞玄石
        MaterialRules.MaterialRule frostShaRule = MaterialRules.condition(
                MaterialRules.biome(ModBiomes.FROST_SHA_RUINS),
                MaterialRules.condition(MaterialRules.surface(),
                        MaterialRules.sequence(
                                MaterialRules.condition(MaterialRules.steepSlope(), FROST_SHA_STONE),
                                MaterialRules.condition(MaterialRules.aboveY(net.minecraft.world.gen.YOffset.fixed(112), 0),
                                        MaterialRules.condition(MaterialRules.STONE_DEPTH_FLOOR, SNOW_BLOCK)),
                                MaterialRules.condition(MaterialRules.STONE_DEPTH_FLOOR, FROST_SHA_STONE)
                        )));

        return MaterialRules.sequence(taoYuanRule, azureCliffRule, witheredWastesRule, qinglinValleyRule, mistyBambooRule, frostShaRule);
    }

    private static MaterialRules.MaterialRule makeRule(Block block) {
        return MaterialRules.block(block.getDefaultState());
    }
}
