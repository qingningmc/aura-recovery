package com.qingning.aura_recovery.registry;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.block.custom.AccumulateSpiritTable;
import com.qingning.aura_recovery.block.custom.AlchemyFurnaceBlock;
import com.qingning.aura_recovery.block.custom.AncientDaoSteleBlock;
import com.qingning.aura_recovery.block.custom.AncientSwordSteleBlock;
import com.qingning.aura_recovery.block.custom.AntiqueScreenBlock;
import com.qingning.aura_recovery.block.custom.BrewingJarBlock;
import com.qingning.aura_recovery.block.custom.BronzeIncenseBurnerBlock;
import com.qingning.aura_recovery.block.custom.ConnectedPillarBlock;
import com.qingning.aura_recovery.block.custom.ConnectedPlasterWallBlock;
import com.qingning.aura_recovery.block.custom.MedicinalBathTubBlock;
import com.qingning.aura_recovery.block.custom.MeditationCushionBlock;
import com.qingning.aura_recovery.block.custom.PeachBlossomClusterBlock;
import com.qingning.aura_recovery.block.custom.PeachBlossomLeavesBlock;
import com.qingning.aura_recovery.block.custom.RoofTileSheetBlock;
import com.qingning.aura_recovery.block.custom.ArrayCoreBlock;
import com.qingning.aura_recovery.block.custom.ArrayInkBlock;
import com.qingning.aura_recovery.block.custom.ForgingAnvilBlock;
import com.qingning.aura_recovery.block.custom.QuenchingPoolBlock;
import com.qingning.aura_recovery.block.custom.SectStoneLanternBlock;
import com.qingning.aura_recovery.block.custom.SpiritCrystalClusterBlock;
import com.qingning.aura_recovery.block.custom.SpiritHerbBlock;
import com.qingning.aura_recovery.block.custom.SpiritSmelterBlock;
import com.qingning.aura_recovery.block.custom.SpiritSoilBlock;
import com.qingning.aura_recovery.block.custom.SpiritStoneBlock;
import com.qingning.aura_recovery.block.custom.UniversalBuddingSpiritBlock;
import com.qingning.aura_recovery.block.custom.UniversalSpiritOreBlock;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/**
 * 把自定义方块类的 codec 注册进 {@code Registries.BLOCK_TYPE}（原版由 BlockTypes 做这件事）。
 *
 * 为什么必须做：{@code BlockState.CODEC = createCodec(Registries.BLOCK.getCodec(), ...)}，
 * 也就是方块状态在数据包（configured_feature 里的 simple_state_provider 等）中序列化时
 * 会走方块类型注册表。自定义类如果不注册，datagen 写 JSON 或世界加载解析时会找不到类型。
 */
public class AuraRecoveryBlockTypes {

    public static void register() {
        register("accumulate_spirit_table", AccumulateSpiritTable.CODEC);
        register("peach_blossom_cluster", PeachBlossomClusterBlock.CODEC);
        register("peach_blossom_leaves", PeachBlossomLeavesBlock.CODEC);
        register("meditation_cushion", MeditationCushionBlock.CODEC);
        register("sect_stone_lantern", SectStoneLanternBlock.CODEC);
        register("connected_pillar", ConnectedPillarBlock.CODEC);
        register("connected_plaster_wall", ConnectedPlasterWallBlock.CODEC);
        register("roof_tile_sheet", RoofTileSheetBlock.CODEC);
        register("bronze_incense_burner", BronzeIncenseBurnerBlock.CODEC);
        register("antique_screen", AntiqueScreenBlock.CODEC);
        register("alchemy_furnace", AlchemyFurnaceBlock.CODEC);
        register("wooden_table", com.qingning.aura_recovery.block.custom.ConnectedTableBlock.CODEC);
        register("tabletop_ornaments", com.qingning.aura_recovery.block.custom.TabletopOrnamentBlock.CODEC);
        register("guqin", com.qingning.aura_recovery.block.custom.GuqinBlock.CODEC);
        register("array_core", ArrayCoreBlock.CODEC);
        register("array_ink", ArrayInkBlock.CODEC);
        register("spirit_crystal_cluster", SpiritCrystalClusterBlock.CODEC);
        register("spirit_stone_block", SpiritStoneBlock.CODEC);
        register("universal_budding_spirit", UniversalBuddingSpiritBlock.CODEC);
        register("universal_spirit_ore", UniversalSpiritOreBlock.CODEC);
        register("spirit_smelter", SpiritSmelterBlock.CODEC);
        register("forging_anvil", ForgingAnvilBlock.CODEC);
        register("quenching_pool", QuenchingPoolBlock.CODEC);
        register("spirit_herb", SpiritHerbBlock.CODEC);
        register("ancient_dao_stele", AncientDaoSteleBlock.CODEC);
        register("ancient_sword_stele", AncientSwordSteleBlock.CODEC);
        register("medicinal_bath_tub", MedicinalBathTubBlock.CODEC);
        register("spirit_soil", SpiritSoilBlock.CODEC);
        register("brewing_jar", BrewingJarBlock.CODEC);
        register("kiln_brick", com.qingning.aura_recovery.kiln.KilnBrickBlock.CODEC);
        register("ceramic_kiln", com.qingning.aura_recovery.kiln.CeramicKilnBlock.CODEC);
        register("kiln_core", com.qingning.aura_recovery.kiln.KilnCoreBlock.CODEC);
        register("xuande_seal_burner", com.qingning.aura_recovery.incense.SealIncenseBurnerBlock.CODEC);
        register("placed_tea_bowl", com.qingning.aura_recovery.tea.PlacedTeaBowlBlock.CODEC);
        register("flower_vase", com.qingning.aura_recovery.vase.FlowerVaseBlock.CODEC);
    }

    private static void register(String name, MapCodec<? extends Block> codec) {
        Registry.register(Registries.BLOCK_TYPE, Identifier.of(Aura_Recovery.MOD_ID, name), codec);
    }
}
