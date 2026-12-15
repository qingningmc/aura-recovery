package com.qingning.aura_recovery.block.entity;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.block.ModBlocks;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;


import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.entity.custom.AccumulateSpiritTableEntity;
import com.qingning.aura_recovery.block.entity.custom.AlchemyFurnaceBlockEntity;
import com.qingning.aura_recovery.block.entity.custom.ArrayCoreBlockEntity;
import com.qingning.aura_recovery.block.entity.custom.ArrayInkBlockEntity;
import com.qingning.aura_recovery.block.entity.custom.BrewingJarBlockEntity;
import com.qingning.aura_recovery.incense.SealIncenseBurnerBlockEntity;
import com.qingning.aura_recovery.kiln.CeramicKilnBlockEntity;
import com.qingning.aura_recovery.block.entity.custom.ForgingAnvilBlockEntity;
import com.qingning.aura_recovery.block.entity.custom.GuqinBlockEntity;
import com.qingning.aura_recovery.block.entity.custom.MedicinalBathTubBlockEntity;
import com.qingning.aura_recovery.block.entity.custom.QuenchingPoolBlockEntity;
import com.qingning.aura_recovery.block.entity.custom.SpiritMineralBlockEntity;
import com.qingning.aura_recovery.block.entity.custom.SpiritSmelterBlockEntity;
import com.qingning.aura_recovery.block.entity.custom.TabletopOrnamentBlockEntity;


import static com.qingning.aura_recovery.Aura_Recovery.LOGGER;

public class ModBlockEntities {

    public static final BlockEntityType<AccumulateSpiritTableEntity> ACCUMULATE_SPIRIT_TABLE;
    public static final BlockEntityType<AlchemyFurnaceBlockEntity> ALCHEMY_FURNACE;
    public static final BlockEntityType<ArrayInkBlockEntity> ARRAY_INK;
    public static final BlockEntityType<ArrayCoreBlockEntity> ARRAY_CORE;
    public static final BlockEntityType<SpiritSmelterBlockEntity> SPIRIT_SMELTER;
    public static final BlockEntityType<ForgingAnvilBlockEntity> FORGING_ANVIL;
    public static final BlockEntityType<QuenchingPoolBlockEntity> QUENCHING_POOL;
    public static final BlockEntityType<MedicinalBathTubBlockEntity> MEDICINAL_BATH_TUB;
    public static final BlockEntityType<BrewingJarBlockEntity> BREWING_JAR;
    public static final BlockEntityType<SpiritMineralBlockEntity> SPIRIT_MINERAL;
    public static final BlockEntityType<GuqinBlockEntity> GUQIN;
    public static final BlockEntityType<TabletopOrnamentBlockEntity> TABLETOP_ORNAMENTS;
    public static final BlockEntityType<SealIncenseBurnerBlockEntity> SEAL_INCENSE_BURNER;
    public static final BlockEntityType<CeramicKilnBlockEntity> CERAMIC_KILN;
    public static final BlockEntityType<com.qingning.aura_recovery.tea.PlacedTeaBowlBlockEntity> PLACED_TEA_BOWL;
    public static final BlockEntityType<com.qingning.aura_recovery.vase.FlowerVaseBlockEntity> FLOWER_VASE;


    private static <T extends BlockEntity> BlockEntityType create(String name, FabricBlockEntityTypeBuilder.Factory<? extends T> entityfactory, Block... blocks) {
        if (blocks.length == 0) {
            LOGGER.warn("Block entity type {} requires at least one valid block to be defined!", name);
        }

            Identifier id = Identifier.of(Aura_Recovery.MOD_ID, name);
            return Registry.register(Registries.BLOCK_ENTITY_TYPE, id, FabricBlockEntityTypeBuilder.<T>create(entityfactory, blocks).build());
        }

static {
        ACCUMULATE_SPIRIT_TABLE = create("accumulate_spirit_table",AccumulateSpiritTableEntity::new,ModBlocks.ACCUMULATE_SPIRIT_TABLE);
        ALCHEMY_FURNACE = create("alchemy_furnace", AlchemyFurnaceBlockEntity::new, ModBlocks.ALCHEMY_FURNACE);
        ARRAY_INK = create("array_ink", ArrayInkBlockEntity::new, ModBlocks.ARRAY_INK);
        ARRAY_CORE = create("array_core", ArrayCoreBlockEntity::new, ModBlocks.ARRAY_CORE);
        SPIRIT_SMELTER = create("spirit_smelter", SpiritSmelterBlockEntity::new, ModBlocks.SPIRIT_SMELTER);
        FORGING_ANVIL = create("forging_anvil", ForgingAnvilBlockEntity::new, ModBlocks.FORGING_ANVIL);
        QUENCHING_POOL = create("quenching_pool", QuenchingPoolBlockEntity::new, ModBlocks.QUENCHING_POOL);
        MEDICINAL_BATH_TUB = create("medicinal_bath_tub", MedicinalBathTubBlockEntity::new, ModBlocks.MEDICINAL_BATH_TUB);
        BREWING_JAR = create("brewing_jar", BrewingJarBlockEntity::new, ModBlocks.BREWING_JAR);
        SPIRIT_MINERAL = create("spirit_mineral", SpiritMineralBlockEntity::new, ModBlocks.SPIRIT_CRYSTAL_CLUSTER, ModBlocks.SPIRIT_STONE_BLOCK);
        GUQIN = create("guqin", GuqinBlockEntity::new, ModBlocks.GUQIN);
        TABLETOP_ORNAMENTS = create("tabletop_ornaments", TabletopOrnamentBlockEntity::new, ModBlocks.TABLETOP_ORNAMENTS);
        SEAL_INCENSE_BURNER = create("seal_incense_burner", SealIncenseBurnerBlockEntity::new, ModBlocks.XUANDE_SEAL_BURNER);
        CERAMIC_KILN = create("ceramic_kiln", CeramicKilnBlockEntity::new, ModBlocks.CERAMIC_KILN);
        PLACED_TEA_BOWL = create("placed_tea_bowl", com.qingning.aura_recovery.tea.PlacedTeaBowlBlockEntity::new, ModBlocks.PLACED_TEA_BOWL);
        FLOWER_VASE = create("flower_vase", com.qingning.aura_recovery.vase.FlowerVaseBlockEntity::new,
                ModBlocks.CELADON_VASE, ModBlocks.KINTSUGI_VASE, ModBlocks.JADE_BAMBOO_VASE);
}

    public static void registerBlockEntities() {

    }





}
