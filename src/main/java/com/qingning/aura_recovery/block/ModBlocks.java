package com.qingning.aura_recovery.block;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.alchemy.HerbProperty;
import com.qingning.aura_recovery.alchemy.HerbYinYang;
import com.qingning.aura_recovery.block.custom.AccumulateSpiritTable;
import com.qingning.aura_recovery.block.custom.AlchemyFurnaceBlock;
import com.qingning.aura_recovery.block.custom.AntiqueScreenBlock;
import com.qingning.aura_recovery.block.custom.BronzeIncenseBurnerBlock;
import com.qingning.aura_recovery.block.custom.ConnectedPillarBlock;
import com.qingning.aura_recovery.block.custom.ConnectedPlasterWallBlock;
import com.qingning.aura_recovery.block.custom.MeditationCushionBlock;
import com.qingning.aura_recovery.block.custom.PeachBlossomClusterBlock;
import com.qingning.aura_recovery.block.custom.PeachBlossomLeavesBlock;
import com.qingning.aura_recovery.block.custom.RoofTileSheetBlock;
import com.qingning.aura_recovery.block.custom.SectStoneLanternBlock;
import com.qingning.aura_recovery.block.custom.SpiritHerbBlock;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.entity.ModSigns;
import com.qingning.aura_recovery.item.custom.SpiritHerbBlockItem;
import com.qingning.aura_recovery.world.tree.ModTreeGenerator;
import com.terraformersmc.terraform.sign.api.block.TerraformSignBlockHelper;
import net.minecraft.block.*;
import net.minecraft.block.enums.NoteBlockInstrument;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.BlockItem;
import net.minecraft.item.HangingSignItem;
import net.minecraft.item.Item;
import net.minecraft.item.SignItem;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;


import java.util.function.Function;

import static com.qingning.aura_recovery.entity.ModSigns.*;
import static net.minecraft.block.Blocks.*;


public class ModBlocks {

    public static final Block ACCUMULATE_SPIRIT_TABLE = register("accumulate_spirit_table", AccumulateSpiritTable::new,AbstractBlock.Settings.create().requiresTool().strength(1.0f,3.0f));

    /** 古籍案：考古学家村民的工作站点方块（放置在村庄内即可吸引失业村民转职为考古学家）。 */
    public static final Block ANCIENT_DESK = register("ancient_desk",
            AbstractBlock.Settings.create().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());

    // ---- 花岗岩 / 闪长岩 / 安山岩 石砖变体（石砖、裂纹石砖、楼梯、台阶、墙）----
    public static final Block GRANITE_BRICKS = register("granite_bricks", AbstractBlock.Settings.copy(Blocks.GRANITE));
    public static final Block CRACKED_GRANITE_BRICKS = register("cracked_granite_bricks", AbstractBlock.Settings.copy(Blocks.GRANITE));
    public static final Block GRANITE_BRICK_STAIRS = registerOldStairsBlock("granite_brick_stairs", GRANITE_BRICKS);
    public static final Block GRANITE_BRICK_SLAB = register("granite_brick_slab", SlabBlock::new, AbstractBlock.Settings.copy(Blocks.GRANITE));
    public static final Block GRANITE_BRICK_WALL = register("granite_brick_wall", WallBlock::new, AbstractBlock.Settings.copy(Blocks.GRANITE).solid());

    public static final Block DIORITE_BRICKS = register("diorite_bricks", AbstractBlock.Settings.copy(Blocks.DIORITE));
    public static final Block CRACKED_DIORITE_BRICKS = register("cracked_diorite_bricks", AbstractBlock.Settings.copy(Blocks.DIORITE));
    public static final Block DIORITE_BRICK_STAIRS = registerOldStairsBlock("diorite_brick_stairs", DIORITE_BRICKS);
    public static final Block DIORITE_BRICK_SLAB = register("diorite_brick_slab", SlabBlock::new, AbstractBlock.Settings.copy(Blocks.DIORITE));
    public static final Block DIORITE_BRICK_WALL = register("diorite_brick_wall", WallBlock::new, AbstractBlock.Settings.copy(Blocks.DIORITE).solid());

    public static final Block ANDESITE_BRICKS = register("andesite_bricks", AbstractBlock.Settings.copy(Blocks.ANDESITE));
    public static final Block CRACKED_ANDESITE_BRICKS = register("cracked_andesite_bricks", AbstractBlock.Settings.copy(Blocks.ANDESITE));
    public static final Block ANDESITE_BRICK_STAIRS = registerOldStairsBlock("andesite_brick_stairs", ANDESITE_BRICKS);
    public static final Block ANDESITE_BRICK_SLAB = register("andesite_brick_slab", SlabBlock::new, AbstractBlock.Settings.copy(Blocks.ANDESITE));
    public static final Block ANDESITE_BRICK_WALL = register("andesite_brick_wall", WallBlock::new, AbstractBlock.Settings.copy(Blocks.ANDESITE).solid());

    // ---- 宗门古建装饰方块（青瓦/琉璃瓦、片状真瓦、连接柱、连接粉墙、青石板、花窗、3D石灯笼、蒲团）----
    public static final Block CYAN_ROOF_TILES = register("cyan_roof_tiles", AbstractBlock.Settings.copy(Blocks.TERRACOTTA).strength(1.8F, 5.0F));
    public static final Block CYAN_ROOF_TILE_STAIRS = registerOldStairsBlock("cyan_roof_tile_stairs", CYAN_ROOF_TILES);
    public static final Block CYAN_ROOF_TILE_SLAB = register("cyan_roof_tile_slab", SlabBlock::new, AbstractBlock.Settings.copy(CYAN_ROOF_TILES));
    public static final Block CYAN_ROOF_TILE_SHEET = register("cyan_roof_tile_sheet", RoofTileSheetBlock::new, AbstractBlock.Settings.copy(CYAN_ROOF_TILES).nonOpaque());

    public static final Block JADE_GLAZED_TILES = register("jade_glazed_tiles", AbstractBlock.Settings.copy(Blocks.TERRACOTTA).strength(2.0F, 6.0F));
    public static final Block JADE_GLAZED_TILE_STAIRS = registerOldStairsBlock("jade_glazed_tile_stairs", JADE_GLAZED_TILES);
    public static final Block JADE_GLAZED_TILE_SLAB = register("jade_glazed_tile_slab", SlabBlock::new, AbstractBlock.Settings.copy(JADE_GLAZED_TILES));
    public static final Block JADE_GLAZED_TILE_SHEET = register("jade_glazed_tile_sheet", RoofTileSheetBlock::new, AbstractBlock.Settings.copy(JADE_GLAZED_TILES).nonOpaque());

    public static final Block GOLD_GLAZED_TILES = register("gold_glazed_tiles", AbstractBlock.Settings.copy(Blocks.TERRACOTTA).strength(2.0F, 6.0F));
    public static final Block GOLD_GLAZED_TILE_STAIRS = registerOldStairsBlock("gold_glazed_tile_stairs", GOLD_GLAZED_TILES);
    public static final Block GOLD_GLAZED_TILE_SLAB = register("gold_glazed_tile_slab", SlabBlock::new, AbstractBlock.Settings.copy(GOLD_GLAZED_TILES));
    public static final Block GOLD_GLAZED_TILE_SHEET = register("gold_glazed_tile_sheet", RoofTileSheetBlock::new, AbstractBlock.Settings.copy(GOLD_GLAZED_TILES).nonOpaque());

    public static final Block VERMILION_PILLAR = register("vermilion_pillar", ConnectedPillarBlock::new,
            AbstractBlock.Settings.create().instrument(NoteBlockInstrument.BASS).strength(2.0F, 4.0F).sounds(BlockSoundGroup.WOOD).nonOpaque().burnable());
    public static final Block WHITE_JADE_PILLAR = register("white_jade_pillar", ConnectedPillarBlock::new,
            AbstractBlock.Settings.copy(Blocks.QUARTZ_PILLAR).nonOpaque());
    public static final Block WHITE_PLASTER_WALL = register("white_plaster_wall", ConnectedPlasterWallBlock::new,
            AbstractBlock.Settings.copy(Blocks.WHITE_TERRACOTTA).strength(1.5F, 4.0F));
    public static final Block BLUESTONE_PAVING = register("bluestone_paving",
            AbstractBlock.Settings.copy(Blocks.STONE_BRICKS));
    public static final Block PEACH_LATTICE_WINDOW = register("peach_lattice_window", PaneBlock::new,
            AbstractBlock.Settings.create().instrument(NoteBlockInstrument.BASS).strength(1.2F, 2.0F).sounds(BlockSoundGroup.WOOD).nonOpaque().burnable());
    public static final Block SECT_STONE_LANTERN = register("sect_stone_lantern", SectStoneLanternBlock::new,
            AbstractBlock.Settings.copy(Blocks.STONE_BRICKS).nonOpaque().luminance(state -> 15));
    public static final Block MEDITATION_CUSHION = register("meditation_cushion", MeditationCushionBlock::new,
            AbstractBlock.Settings.create().strength(0.6F).sounds(BlockSoundGroup.WOOL).nonOpaque());
    public static final Block BRONZE_INCENSE_BURNER = register("bronze_incense_burner", BronzeIncenseBurnerBlock::new,
            AbstractBlock.Settings.copy(Blocks.COPPER_BLOCK).nonOpaque().luminance(state -> state.get(BronzeIncenseBurnerBlock.LIT) ? 5 : 0));
    public static final Block ANTIQUE_SCREEN = register("antique_screen", AntiqueScreenBlock::new,
            AbstractBlock.Settings.create().instrument(NoteBlockInstrument.BASS).strength(1.8F, 3.0F).sounds(BlockSoundGroup.WOOD).nonOpaque().burnable());
    public static final Block ALCHEMY_FURNACE = register("alchemy_furnace", AlchemyFurnaceBlock::new,
            AbstractBlock.Settings.copy(Blocks.COPPER_BLOCK).strength(3.0F, 8.0F).nonOpaque().luminance(state -> state.get(AlchemyFurnaceBlock.LIT) ? 13 : 0));
    /** 多形态智能拼接【木案】（支持直线、2×2、L形、T形无中腿拼接，桌面齐平可混搭四象限摆件与古琴）。 */
    public static final Block WOODEN_TABLE = register("wooden_table", com.qingning.aura_recovery.block.custom.ConnectedTableBlock::new,
            AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).strength(2.0F, 4.0F).nonOpaque());
    /** 同桌面四象限多摆件承载方块（由【笔砚】【刻刀架】放置自动生成）。 */
    public static final Block TABLETOP_ORNAMENTS = registerWithoutItem("tabletop_ornaments", com.qingning.aura_recovery.block.custom.TabletopOrnamentBlock::new,
            AbstractBlock.Settings.create().strength(0.4F).sounds(BlockSoundGroup.WOOD).nonOpaque());
    /** 1×2 可放置立体【古琴】方块（可横陈于木案上抚奏，潜行空手收回完整保留品阶与赐名）。 */
    public static final Block GUQIN = registerGuqin("guqin",
            AbstractBlock.Settings.copy(Blocks.OAK_PLANKS).strength(1.5F, 3.0F).nonOpaque());
    /** 阵眼阵盘（阵法核心锚点：灵石充能后右键点睛起阵）。 */
    public static final Block ARRAY_CORE = register("array_core", com.qingning.aura_recovery.block.custom.ArrayCoreBlock::new,
            AbstractBlock.Settings.copy(Blocks.STONE).strength(2.5F, 6.0F).nonOpaque()
                    .luminance(state -> state.get(com.qingning.aura_recovery.block.custom.ArrayCoreBlock.LIT) ? 11 : 0));
    /** 灵墨阵纹（由灵笔直接落墨于方块表面，内部承载 16×16 子像素画布与阵脚节点）。 */
    public static final Block ARRAY_INK = registerWithoutItem("array_ink", com.qingning.aura_recovery.block.custom.ArrayInkBlock::new,
            AbstractBlock.Settings.create().noCollision().nonOpaque().strength(0.1F).sounds(BlockSoundGroup.POWDER_SNOW));

    // ---- 通用灵石矿、灵石母岩、通用灵石块与 3 阶段 3D 灵石晶体簇 ----
    public static final Block SPIRIT_STONE_ORE = register("spirit_stone_ore",
            com.qingning.aura_recovery.block.custom.UniversalSpiritOreBlock::new,
            AbstractBlock.Settings.copy(Blocks.IRON_ORE).strength(3.0F, 3.0F).requiresTool().luminance(s -> 4));
    public static final Block SPIRIT_MOTHER_ROCK = register("spirit_mother_rock",
            com.qingning.aura_recovery.block.custom.UniversalBuddingSpiritBlock::new,
            AbstractBlock.Settings.copy(Blocks.BUDDING_AMETHYST).strength(2.0F, 4.0F).requiresTool().luminance(s -> 5));
    public static final Block SPIRIT_STONE_BLOCK = registerSpiritMineral("spirit_stone_block",
            com.qingning.aura_recovery.block.custom.SpiritStoneBlock::new,
            AbstractBlock.Settings.copy(Blocks.AMETHYST_BLOCK).strength(2.5F, 5.0F).requiresTool().luminance(s -> 8));
    public static final Block SPIRIT_CRYSTAL_CLUSTER = registerSpiritMineral("spirit_crystal_cluster",
            com.qingning.aura_recovery.block.custom.SpiritCrystalClusterBlock::new,
            AbstractBlock.Settings.copy(Blocks.AMETHYST_CLUSTER).strength(1.5F).nonOpaque()
                    .luminance(s -> {
                        int st = s.get(com.qingning.aura_recovery.block.custom.SpiritCrystalClusterBlock.STAGE);
                        return st == 0 ? 3 : (st == 1 ? 6 : 10);
                    }));

    // ---- 器修三步炼器工坊（熔灵炉 + 玄石炉砖 + 锻灵砧 + 通用玄石灵池）与古碑 ----
    public static final Block ANCIENT_DAO_STELE = register("ancient_dao_stele",
            com.qingning.aura_recovery.block.custom.AncientDaoSteleBlock::new,
            AbstractBlock.Settings.copy(Blocks.DEEPSLATE_BRICKS).strength(3.5F, 10.0F).requiresTool().nonOpaque().luminance(s -> 6));
    public static final Block ANCIENT_SWORD_STELE = register("ancient_sword_stele",
            com.qingning.aura_recovery.block.custom.AncientSwordSteleBlock::new,
            AbstractBlock.Settings.copy(Blocks.DEEPSLATE_BRICKS).strength(3.5F, 10.0F).requiresTool().nonOpaque().luminance(s -> 7));
    /** 青崖残碑：记录青崖古宗末法封脉往事的可交互石碑。 */
    public static final Block AZURE_CLIFF_STELE = register("azure_cliff_stele",
            com.qingning.aura_recovery.block.custom.AzureCliffSteleBlock::new,
            AbstractBlock.Settings.copy(Blocks.DEEPSLATE_BRICKS).strength(3.5F, 10.0F).requiresTool().nonOpaque().luminance(s -> 3));
    /** 九锁封脉灵眼：封脉古洞核心祭坛，叩阵唤醒守脉剑傀，破封后喷涌灵脉。 */
    public static final Block SEALED_VEIN_ALTAR = register("sealed_vein_altar",
            com.qingning.aura_recovery.block.custom.SealedVeinAltarBlock::new,
            AbstractBlock.Settings.copy(Blocks.DEEPSLATE_BRICKS).strength(-1.0F, 3600000.0F).dropsNothing()
                    .luminance(s -> s.get(com.qingning.aura_recovery.block.custom.SealedVeinAltarBlock.UNSEALED) ? 14 : 6));
    /** 2×2×2 灵药浴桶（体修药浴淬体，下方生火加热，支持投入药渣/灵草/淬体丹）。 */
    public static final Block MEDICINAL_BATH_TUB = register("medicinal_bath_tub",
            com.qingning.aura_recovery.block.custom.MedicinalBathTubBlock::new,
            AbstractBlock.Settings.copy(Blocks.SPRUCE_PLANKS).strength(2.5F, 5.0F).nonOpaque());
    /** 蕴灵沃土（灵植修专属木框灵田，支持药渣追肥与聚灵阵孕育百/千年灵草）。 */
    public static final Block SPIRIT_SOIL = register("spirit_soil",
            com.qingning.aura_recovery.block.custom.SpiritSoilBlock::new,
            AbstractBlock.Settings.copy(Blocks.FARMLAND).strength(0.8F).sounds(BlockSoundGroup.ROOTED_DIRT)
                    .luminance(s -> s.get(com.qingning.aura_recovery.block.custom.SpiritSoilBlock.NURTURE) >= 6 ? 6
                            : (s.get(com.qingning.aura_recovery.block.custom.SpiritSoilBlock.NURTURE) >= 4 ? 3 : 0)));
    /** 灵酿酒坛（拟真抱坛尺寸，敞口投料 + 红绸封泥发酵陈酿）。 */
    public static final Block BREWING_JAR = register("brewing_jar",
            com.qingning.aura_recovery.block.custom.BrewingJarBlock::new,
            AbstractBlock.Settings.copy(Blocks.TERRACOTTA).strength(1.8F, 4.0F).nonOpaque());
    public static final Block SPIRIT_FURNACE_BRICKS = register("spirit_furnace_bricks",
            com.qingning.aura_recovery.block.custom.SpiritFurnaceBricksBlock::new,
            AbstractBlock.Settings.copy(Blocks.DEEPSLATE_BRICKS).strength(3.0F, 8.0F).requiresTool()
                    .luminance(s -> s.get(com.qingning.aura_recovery.block.custom.SpiritFurnaceBricksBlock.FORMED) ? 7 : 0));
    public static final Block SPIRIT_SMELTER = register("spirit_smelter",
            com.qingning.aura_recovery.block.custom.SpiritSmelterBlock::new,
            AbstractBlock.Settings.copy(Blocks.BLAST_FURNACE).strength(3.5F, 6.0F)
                    .luminance(s -> s.get(com.qingning.aura_recovery.block.custom.SpiritSmelterBlock.LIT) ? 14 : 0));
    public static final Block FORGING_ANVIL = register("forging_anvil",
            com.qingning.aura_recovery.block.custom.ForgingAnvilBlock::new,
            AbstractBlock.Settings.copy(Blocks.ANVIL).strength(4.0F, 10.0F).nonOpaque());
    public static final Block QUENCHING_POOL = register("quenching_pool",
            com.qingning.aura_recovery.block.custom.QuenchingPoolBlock::new,
            AbstractBlock.Settings.copy(Blocks.STONE_BRICKS).strength(2.5F, 6.0F).nonOpaque()
                    .luminance(s -> s.get(com.qingning.aura_recovery.block.custom.QuenchingPoolBlock.FLUID_TYPE) == 2
                            ? 14
                            : (s.get(com.qingning.aura_recovery.block.custom.QuenchingPoolBlock.WATER_LEVEL) > 0 ? 5 : 0)));

    // ---- 百草灵药第一批（6 种生态灵草，均含独立阴阳极性 + 主药性）----
    public static final Block SPIRIT_GATHERING_GRASS = registerHerb("spirit_gathering_grass", HerbYinYang.BALANCED, HerbProperty.QI_GATHER, 3);
    public static final Block BLOOD_CLOT_HERB = registerHerb("blood_clot_herb", HerbYinYang.MINOR_YANG, HerbProperty.HEALING, 0);
    public static final Block CLEAR_HEART_ORCHID = registerHerb("clear_heart_orchid", HerbYinYang.MINOR_YIN, HerbProperty.SOUL_NOURISH, 3);
    public static final Block MYSTIC_LICORICE = registerHerb("mystic_licorice", HerbYinYang.BALANCED, HerbProperty.HARMONY, 0);
    public static final Block SNOW_LOTUS = registerHerb("snow_lotus", HerbYinYang.PURE_YIN, HerbProperty.HEALING, 5);
    public static final Block CRIMSON_LINGZHI = registerHerb("crimson_lingzhi", HerbYinYang.PURE_YANG, HerbProperty.BODY_TEMPER, 5);

    public static final Block SPIRIT_LOG = register("spirit_log", PillarBlock::new, AbstractBlock.Settings.create().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block SPIRIT_WOOD = register("spirit_wood", PillarBlock::new, AbstractBlock.Settings.create().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());

    public static final Block STRIPPED_SPIRIT_LOG = register("stripped_spirit_log", PillarBlock::new, AbstractBlock.Settings.create().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());

    public static final Block STRIPPED_SPIRIT_WOOD = register("stripped_spirit_wood", PillarBlock::new, AbstractBlock.Settings.create().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block SPIRIT_LEAVES = register("spirit_leaves", settings -> new TintedParticleLeavesBlock(0.01F,settings),createLeavesSettings(BlockSoundGroup.GRASS));
    public static final Block SPIRIT_PLANKS = register("spirit_planks", Block::new, AbstractBlock.Settings.create().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block SPIRIT_WOOD_STAIRS =  registerOldStairsBlock("spirit_wood_stairs", ModBlocks.SPIRIT_PLANKS);
    public static final Block SPIRIT_WOOD_SLAB = register("spirit_wood_slab", SlabBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block SPIRIT_WOOD_BUTTON = register("spirit_wood_button",(settings) -> new ButtonBlock(BlockSetType.OAK,30,settings),createButtonSettings());
    public static final Block SPIRIT_WOOD_PRESSURE_PLATE = register("spirit_wood_pressure_plate",settings -> new PressurePlateBlock( BlockSetType.OAK, settings), AbstractBlock.Settings.create().solid().sounds(BlockSoundGroup.WOOD).strength(0.5F).burnable());
    public static final Block SPIRIT_WOOD_FENCE = register("spirit_wood_fence",FenceBlock::new, AbstractBlock.Settings.create().mapColor(SPIRIT_PLANKS.getDefaultMapColor()).solid().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block SPIRIT_WOOD_GATE = register("spirit_wood_gate", (settings) -> new FenceGateBlock(WoodType.OAK, settings), AbstractBlock.Settings.create().mapColor(SPIRIT_PLANKS.getDefaultMapColor()).solid().instrument(NoteBlockInstrument.BASS).strength(1.2F, 3.0F).burnable());
    public static final Block SPIRIT_WOOD_DOOR = register("spirit_wood_door", (settings) -> new DoorBlock(BlockSetType.OAK, settings), AbstractBlock.Settings.create().mapColor(SPIRIT_PLANKS.getDefaultMapColor()).solid().instrument(NoteBlockInstrument.BASS).nonOpaque().strength(1.2F, 3.0F).burnable());

//    public static final Block SPIRIT_WOOD_PRESSURE_WALL = register("spirit_wood_pressure_wall", (settings) -> new DoorBlock(BlockSetType.OAK, settings), AbstractBlock.Settings.create().mapColor(SPIRIT_PLANKS.getDefaultMapColor()).solid().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).burnable());

    public static final Block SPIRIT_WOOD_TRAPDOOR = register("spirit_wood_trapdoor", (settings) -> new TrapdoorBlock(BlockSetType.OAK, settings), AbstractBlock.Settings.create().mapColor(SPIRIT_PLANKS.getDefaultMapColor()).instrument(NoteBlockInstrument.BASS).strength(3.0F, 3.0F).nonOpaque().allowsSpawning(Blocks::never).burnable());

    public static final Block SPIRIT_SAPLING = register("spirit_tree_sapling",settings -> new SaplingBlock(ModTreeGenerator.SPIRIT_TREE,settings), AbstractBlock.Settings.copy(OAK_SAPLING));

    public static final Block PEACH_SAPLING = register("peach_tree_sapling",settings -> new SaplingBlock(ModTreeGenerator.PEACH_TREE,settings), AbstractBlock.Settings.copy(OAK_SAPLING));


    public static final Block PEACH_LOG = register("peach_log", PillarBlock::new, AbstractBlock.Settings.create().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block PEACH_WOOD = register("peach_wood", PillarBlock::new, AbstractBlock.Settings.create().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());

    public static final Block STRIPPED_PEACH_LOG = register("stripped_peach_log", PillarBlock::new, AbstractBlock.Settings.create().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());

    public static final Block STRIPPED_PEACH_WOOD = register("stripped_peach_wood", PillarBlock::new, AbstractBlock.Settings.create().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block PEACH_LEAVES = register("peach_leaves", settings -> new TintedParticleLeavesBlock(0.01F,settings),createLeavesSettings(BlockSoundGroup.GRASS));

    // 桃花花簇：照原版粉红色花簇（FlowerbedBlock）做的，但支撑方块额外允许树叶，
    // 所以能"跟随桃花树叶生成"（由 PeachBlossomTreeDecorator 撒在树冠朝上的表面）。
    public static final Block PEACH_BLOSSOM_CLUSTER = register("peach_blossom_cluster",
            PeachBlossomClusterBlock::new, AbstractBlock.Settings.copy(Blocks.PINK_PETALS));

    // 特殊桃花树叶：待放(0)/盛开(1)/结果(2)/成熟(3)，成熟时右键掉一个桃。
    public static final Block PEACH_BLOSSOM_LEAVES = register("peach_blossom_leaves",
            PeachBlossomLeavesBlock::new, createLeavesSettings(BlockSoundGroup.GRASS));

    // 青崖丹枫：孤峰冷岩间的秋红枫树叶、树苗与全套枫木建筑衍生方块
    public static final Block CRIMSON_MAPLE_LEAVES = register("crimson_maple_leaves",
            com.qingning.aura_recovery.block.custom.CrimsonMapleLeavesBlock::new, createLeavesSettings(BlockSoundGroup.GRASS));
    public static final Block CRIMSON_MAPLE_SAPLING = register("crimson_maple_sapling",
            settings -> new SaplingBlock(ModTreeGenerator.CRIMSON_MAPLE_TREE, settings), AbstractBlock.Settings.copy(OAK_SAPLING));
    public static final Block CRIMSON_MAPLE_LOG = register("crimson_maple_log", PillarBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.TERRACOTTA_RED).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block CRIMSON_MAPLE_WOOD = register("crimson_maple_wood", PillarBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.TERRACOTTA_RED).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block STRIPPED_CRIMSON_MAPLE_LOG = register("stripped_crimson_maple_log", PillarBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.TERRACOTTA_RED).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block STRIPPED_CRIMSON_MAPLE_WOOD = register("stripped_crimson_maple_wood", PillarBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.TERRACOTTA_RED).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block CRIMSON_MAPLE_PLANKS = register("crimson_maple_planks", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.TERRACOTTA_RED).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block CRIMSON_MAPLE_STAIRS = registerOldStairsBlock("crimson_maple_stairs", CRIMSON_MAPLE_PLANKS);
    public static final Block CRIMSON_MAPLE_SLAB = register("crimson_maple_slab", SlabBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.TERRACOTTA_RED).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block CRIMSON_MAPLE_BUTTON = register("crimson_maple_button",
            settings -> new ButtonBlock(BlockSetType.OAK, 30, settings), createButtonSettings());
    public static final Block CRIMSON_MAPLE_PRESSURE_PLATE = register("crimson_maple_pressure_plate",
            settings -> new PressurePlateBlock(BlockSetType.OAK, settings), AbstractBlock.Settings.create().mapColor(MapColor.TERRACOTTA_RED).solid().sounds(BlockSoundGroup.WOOD).strength(0.5F).burnable());
    public static final Block CRIMSON_MAPLE_FENCE = register("crimson_maple_fence", FenceBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.TERRACOTTA_RED).solid().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block CRIMSON_MAPLE_FENCE_GATE = register("crimson_maple_fence_gate",
            settings -> new FenceGateBlock(WoodType.OAK, settings), AbstractBlock.Settings.create().mapColor(MapColor.TERRACOTTA_RED).solid().instrument(NoteBlockInstrument.BASS).strength(1.2F, 3.0F).burnable());
    public static final Block CRIMSON_MAPLE_DOOR = register("crimson_maple_door",
            settings -> new DoorBlock(BlockSetType.OAK, settings), AbstractBlock.Settings.create().mapColor(MapColor.TERRACOTTA_RED).solid().instrument(NoteBlockInstrument.BASS).nonOpaque().strength(1.2F, 3.0F).burnable());
    public static final Block CRIMSON_MAPLE_TRAPDOOR = register("crimson_maple_trapdoor",
            settings -> new TrapdoorBlock(BlockSetType.OAK, settings), AbstractBlock.Settings.create().mapColor(MapColor.TERRACOTTA_RED).instrument(NoteBlockInstrument.BASS).strength(3.0F, 3.0F).nonOpaque().allowsSpawning(Blocks::never).burnable());

    // 九州古柏：苍翠耐旱的东方道观/古宗针叶名木（全套原木、木板、建筑衍生方块、树叶与树苗）
    public static final Block ANCIENT_CYPRESS_LEAVES = register("ancient_cypress_leaves",
            settings -> new TintedParticleLeavesBlock(0.008F, settings), createLeavesSettings(BlockSoundGroup.GRASS));
    public static final Block ANCIENT_CYPRESS_SAPLING = register("ancient_cypress_sapling",
            settings -> new SaplingBlock(ModTreeGenerator.ANCIENT_CYPRESS_TREE, settings), AbstractBlock.Settings.copy(OAK_SAPLING));
    public static final Block ANCIENT_CYPRESS_LOG = register("ancient_cypress_log", PillarBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.SPRUCE_BROWN).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block ANCIENT_CYPRESS_WOOD = register("ancient_cypress_wood", PillarBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.SPRUCE_BROWN).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block STRIPPED_ANCIENT_CYPRESS_LOG = register("stripped_ancient_cypress_log", PillarBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block STRIPPED_ANCIENT_CYPRESS_WOOD = register("stripped_ancient_cypress_wood", PillarBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block ANCIENT_CYPRESS_PLANKS = register("ancient_cypress_planks", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block ANCIENT_CYPRESS_STAIRS = registerOldStairsBlock("ancient_cypress_stairs", ANCIENT_CYPRESS_PLANKS);
    public static final Block ANCIENT_CYPRESS_SLAB = register("ancient_cypress_slab", SlabBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block ANCIENT_CYPRESS_BUTTON = register("ancient_cypress_button",
            settings -> new ButtonBlock(BlockSetType.OAK, 30, settings), createButtonSettings());
    public static final Block ANCIENT_CYPRESS_PRESSURE_PLATE = register("ancient_cypress_pressure_plate",
            settings -> new PressurePlateBlock(BlockSetType.OAK, settings), AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).solid().sounds(BlockSoundGroup.WOOD).strength(0.5F).burnable());
    public static final Block ANCIENT_CYPRESS_FENCE = register("ancient_cypress_fence", FenceBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).solid().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block ANCIENT_CYPRESS_FENCE_GATE = register("ancient_cypress_fence_gate",
            settings -> new FenceGateBlock(WoodType.OAK, settings), AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).solid().instrument(NoteBlockInstrument.BASS).strength(1.2F, 3.0F).burnable());
    public static final Block ANCIENT_CYPRESS_DOOR = register("ancient_cypress_door",
            settings -> new DoorBlock(BlockSetType.OAK, settings), AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).solid().instrument(NoteBlockInstrument.BASS).nonOpaque().strength(1.2F, 3.0F).burnable());
    public static final Block ANCIENT_CYPRESS_TRAPDOOR = register("ancient_cypress_trapdoor",
            settings -> new TrapdoorBlock(BlockSetType.OAK, settings), AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).instrument(NoteBlockInstrument.BASS).strength(3.0F, 3.0F).nonOpaque().allowsSpawning(Blocks::never).burnable());

    // 末法九州专属自然地貌方块（龟裂旱土 / 枯脉灰岩 / 寒煞玄石 / 青苔灵石）
    public static final Block CRACKED_DROUGHT_SOIL = register("cracked_drought_soil", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.DIRT_BROWN).strength(0.65F, 0.8F).sounds(BlockSoundGroup.ROOTED_DIRT));
    public static final Block WITHERED_VEIN_STONE = register("withered_vein_stone", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.STONE_GRAY).instrument(NoteBlockInstrument.BASEDRUM).requiresTool().strength(1.6F, 6.0F).sounds(BlockSoundGroup.STONE));
    public static final Block FROST_SHA_STONE = register("frost_sha_stone", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.DEEPSLATE_GRAY).instrument(NoteBlockInstrument.BASEDRUM).requiresTool().strength(2.4F, 6.5F).sounds(BlockSoundGroup.DEEPSLATE));
    public static final Block MOSSY_SPIRIT_STONE = register("mossy_spirit_stone", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.LICHEN_GREEN).instrument(NoteBlockInstrument.BASEDRUM).requiresTool().strength(1.5F, 6.0F).sounds(BlockSoundGroup.STONE));
    public static final Block DANXIA_RED_ROCK = register("danxia_red_rock", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.TERRACOTTA_RED).instrument(NoteBlockInstrument.BASEDRUM).requiresTool().strength(1.8F, 6.0F).sounds(BlockSoundGroup.STONE));
    public static final Block CANGMING_SLATE = register("cangming_slate", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.DEEPSLATE_GRAY).instrument(NoteBlockInstrument.BASEDRUM).requiresTool().strength(2.2F, 6.5F).sounds(BlockSoundGroup.DEEPSLATE));

    // ---- 九州特色生态点睛方块（云梦灵荷花 / 丹霞赤炎泉石 / 玄霜灵冰晶） ----
    public static final Block SPIRIT_LOTUS = registerWaterPlant("spirit_lotus",
            com.qingning.aura_recovery.block.custom.SpiritLotusBlock::new,
            AbstractBlock.Settings.copy(Blocks.LILY_PAD).luminance(state -> 3));
    public static final Block DANXIA_HOT_SPRING_STONE = register("danxia_hot_spring_stone",
            com.qingning.aura_recovery.block.custom.HotSpringStoneBlock::new,
            AbstractBlock.Settings.copy(DANXIA_RED_ROCK).luminance(state -> 6));
    public static final Block FROST_CRYSTAL_BLOCK = register("frost_crystal_block",
            net.minecraft.block.TranslucentBlock::new,
            AbstractBlock.Settings.copy(Blocks.BLUE_ICE).nonOpaque().luminance(state -> 6).sounds(BlockSoundGroup.AMETHYST_BLOCK));

    // ---- 九州四大石材全套建筑装饰方块（磨制平滑石 / 石砖 / 石砖楼梯 / 石砖台阶 / 石砖墙 / 回纹雕纹石砖） ----
    // 1. 枯脉灰岩系
    public static final Block POLISHED_WITHERED_VEIN_STONE = register("polished_withered_vein_stone", Block::new,
            AbstractBlock.Settings.copy(WITHERED_VEIN_STONE));
    public static final Block WITHERED_VEIN_STONE_BRICKS = register("withered_vein_stone_bricks", Block::new,
            AbstractBlock.Settings.copy(WITHERED_VEIN_STONE));
    public static final Block WITHERED_VEIN_STONE_BRICK_STAIRS = registerOldStairsBlock("withered_vein_stone_brick_stairs", WITHERED_VEIN_STONE_BRICKS);
    public static final Block WITHERED_VEIN_STONE_BRICK_SLAB = register("withered_vein_stone_brick_slab", SlabBlock::new,
            AbstractBlock.Settings.copy(WITHERED_VEIN_STONE_BRICKS));
    public static final Block WITHERED_VEIN_STONE_BRICK_WALL = register("withered_vein_stone_brick_wall", WallBlock::new,
            AbstractBlock.Settings.copy(WITHERED_VEIN_STONE_BRICKS));
    public static final Block CHISELED_WITHERED_VEIN_STONE_BRICKS = register("chiseled_withered_vein_stone_bricks", Block::new,
            AbstractBlock.Settings.copy(WITHERED_VEIN_STONE_BRICKS));

    // 2. 寒煞玄石系
    public static final Block POLISHED_FROST_SHA_STONE = register("polished_frost_sha_stone", Block::new,
            AbstractBlock.Settings.copy(FROST_SHA_STONE));
    public static final Block FROST_SHA_STONE_BRICKS = register("frost_sha_stone_bricks", Block::new,
            AbstractBlock.Settings.copy(FROST_SHA_STONE));
    public static final Block FROST_SHA_STONE_BRICK_STAIRS = registerOldStairsBlock("frost_sha_stone_brick_stairs", FROST_SHA_STONE_BRICKS);
    public static final Block FROST_SHA_STONE_BRICK_SLAB = register("frost_sha_stone_brick_slab", SlabBlock::new,
            AbstractBlock.Settings.copy(FROST_SHA_STONE_BRICKS));
    public static final Block FROST_SHA_STONE_BRICK_WALL = register("frost_sha_stone_brick_wall", WallBlock::new,
            AbstractBlock.Settings.copy(FROST_SHA_STONE_BRICKS));
    public static final Block CHISELED_FROST_SHA_STONE_BRICKS = register("chiseled_frost_sha_stone_bricks", Block::new,
            AbstractBlock.Settings.copy(FROST_SHA_STONE_BRICKS));

    // 3. 丹霞赤岩系
    public static final Block POLISHED_DANXIA_RED_ROCK = register("polished_danxia_red_rock", Block::new,
            AbstractBlock.Settings.copy(DANXIA_RED_ROCK));
    public static final Block DANXIA_RED_ROCK_BRICKS = register("danxia_red_rock_bricks", Block::new,
            AbstractBlock.Settings.copy(DANXIA_RED_ROCK));
    public static final Block DANXIA_RED_ROCK_BRICK_STAIRS = registerOldStairsBlock("danxia_red_rock_brick_stairs", DANXIA_RED_ROCK_BRICKS);
    public static final Block DANXIA_RED_ROCK_BRICK_SLAB = register("danxia_red_rock_brick_slab", SlabBlock::new,
            AbstractBlock.Settings.copy(DANXIA_RED_ROCK_BRICKS));
    public static final Block DANXIA_RED_ROCK_BRICK_WALL = register("danxia_red_rock_brick_wall", WallBlock::new,
            AbstractBlock.Settings.copy(DANXIA_RED_ROCK_BRICKS));
    public static final Block CHISELED_DANXIA_RED_ROCK_BRICKS = register("chiseled_danxia_red_rock_bricks", Block::new,
            AbstractBlock.Settings.copy(DANXIA_RED_ROCK_BRICKS));

    // 4. 沧溟海玄石系
    public static final Block POLISHED_CANGMING_SLATE = register("polished_cangming_slate", Block::new,
            AbstractBlock.Settings.copy(CANGMING_SLATE));
    public static final Block CANGMING_SLATE_BRICKS = register("cangming_slate_bricks", Block::new,
            AbstractBlock.Settings.copy(CANGMING_SLATE));
    public static final Block CANGMING_SLATE_BRICK_STAIRS = registerOldStairsBlock("cangming_slate_brick_stairs", CANGMING_SLATE_BRICKS);
    public static final Block CANGMING_SLATE_BRICK_SLAB = register("cangming_slate_brick_slab", SlabBlock::new,
            AbstractBlock.Settings.copy(CANGMING_SLATE_BRICKS));
    public static final Block CANGMING_SLATE_BRICK_WALL = register("cangming_slate_brick_wall", WallBlock::new,
            AbstractBlock.Settings.copy(CANGMING_SLATE_BRICKS));
    public static final Block CHISELED_CANGMING_SLATE_BRICKS = register("chiseled_cangming_slate_bricks", Block::new,
            AbstractBlock.Settings.copy(CANGMING_SLATE_BRICKS));

    // ---- 古建中式真瓦进阶构件（斜瓦[支持自动内外转角] / 正脊瓦 / 飞檐翘角 / 鸱吻脊兽，青灰/碧玉/鎏金三色全配齐） ----
    public static final Block CYAN_SLOPED_ROOF_TILE = register("cyan_sloped_roof_tile",
            com.qingning.aura_recovery.block.custom.SlopedRoofTileBlock::new,
            AbstractBlock.Settings.copy(CYAN_ROOF_TILE_SHEET));
    public static final Block CYAN_ROOF_RIDGE = register("cyan_roof_ridge",
            s -> new com.qingning.aura_recovery.block.custom.RoofOrnamentBlock("ridge", s),
            AbstractBlock.Settings.copy(CYAN_ROOF_TILE_SHEET));
    public static final Block CYAN_FLYING_EAVE = register("cyan_flying_eave",
            s -> new com.qingning.aura_recovery.block.custom.RoofOrnamentBlock("eave", s),
            AbstractBlock.Settings.copy(CYAN_ROOF_TILE_SHEET));
    public static final Block CYAN_ROOF_FINIAL = register("cyan_roof_finial",
            s -> new com.qingning.aura_recovery.block.custom.RoofOrnamentBlock("finial", s),
            AbstractBlock.Settings.copy(CYAN_ROOF_TILE_SHEET));

    public static final Block JADE_SLOPED_ROOF_TILE = register("jade_sloped_roof_tile",
            com.qingning.aura_recovery.block.custom.SlopedRoofTileBlock::new,
            AbstractBlock.Settings.copy(JADE_GLAZED_TILE_SHEET));
    public static final Block JADE_ROOF_RIDGE = register("jade_roof_ridge",
            s -> new com.qingning.aura_recovery.block.custom.RoofOrnamentBlock("ridge", s),
            AbstractBlock.Settings.copy(JADE_GLAZED_TILE_SHEET));
    public static final Block JADE_FLYING_EAVE = register("jade_flying_eave",
            s -> new com.qingning.aura_recovery.block.custom.RoofOrnamentBlock("eave", s),
            AbstractBlock.Settings.copy(JADE_GLAZED_TILE_SHEET));
    public static final Block JADE_ROOF_FINIAL = register("jade_roof_finial",
            s -> new com.qingning.aura_recovery.block.custom.RoofOrnamentBlock("finial", s),
            AbstractBlock.Settings.copy(JADE_GLAZED_TILE_SHEET));

    public static final Block GOLD_SLOPED_ROOF_TILE = register("gold_sloped_roof_tile",
            com.qingning.aura_recovery.block.custom.SlopedRoofTileBlock::new,
            AbstractBlock.Settings.copy(GOLD_GLAZED_TILE_SHEET));
    public static final Block GOLD_ROOF_RIDGE = register("gold_roof_ridge",
            s -> new com.qingning.aura_recovery.block.custom.RoofOrnamentBlock("ridge", s),
            AbstractBlock.Settings.copy(GOLD_GLAZED_TILE_SHEET));
    public static final Block GOLD_FLYING_EAVE = register("gold_flying_eave",
            s -> new com.qingning.aura_recovery.block.custom.RoofOrnamentBlock("eave", s),
            AbstractBlock.Settings.copy(GOLD_GLAZED_TILE_SHEET));
    public static final Block GOLD_ROOF_FINIAL = register("gold_roof_finial",
            s -> new com.qingning.aura_recovery.block.custom.RoofOrnamentBlock("finial", s),
            AbstractBlock.Settings.copy(GOLD_GLAZED_TILE_SHEET));
    // 云梦灵柳：烟波水乡古柳名木（完整 15 件套原木、木板、建筑衍生方块、树叶、可穿过垂柳丝与树苗）
    public static final Block SPIRIT_WILLOW_LEAVES = register("spirit_willow_leaves",
            settings -> new TintedParticleLeavesBlock(0.012F, settings), createLeavesSettings(BlockSoundGroup.GRASS));
    public static final Block SPIRIT_WILLOW_VINES = register("spirit_willow_vines",
            com.qingning.aura_recovery.block.custom.SpiritWillowVinesBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.DARK_GREEN).replaceable().noCollision().breakInstantly().sounds(BlockSoundGroup.VINE).burnable().nonOpaque());
    public static final Block SPIRIT_WILLOW_SAPLING = register("spirit_willow_sapling",
            settings -> new SaplingBlock(ModTreeGenerator.SPIRIT_WILLOW_TREE, settings), AbstractBlock.Settings.copy(OAK_SAPLING));

    // ---- 九州特产生态交互方块 ----
    /** 泌脂红枫木：青崖红枫低层树干概率生成的带洞树干，随时间渗脂，剪刀可剪取赤枫脂。 */
    public static final Block RESIN_CRIMSON_MAPLE_LOG = register("resin_crimson_maple_log",
            com.qingning.aura_recovery.block.custom.ResinMapleLogBlock::new,
            AbstractBlock.Settings.create().instrument(NoteBlockInstrument.BASS).strength(2.2F, 3.0F)
                    .sounds(BlockSoundGroup.WOOD).burnable().ticksRandomly());
    /** 玉节竹：幽篁古林粗壮独立竹类，截断顶端后露天雨天可蓄积墨竹沥。 */
    public static final Block JADE_BAMBOO = register("jade_bamboo",
            com.qingning.aura_recovery.block.custom.JadeBambooBlock::new,
            AbstractBlock.Settings.create().strength(1.2F, 1.5F).sounds(BlockSoundGroup.BAMBOO)
                    .nonOpaque().ticksRandomly());
    /** 万年冰髓：玄霜大型冰锥地物内核，通透微光不融化；普通挖得玄冰晶屑，精准采集得整块。 */
    public static final Block ETERNAL_FROST_CORE = register("eternal_frost_core",
            com.qingning.aura_recovery.block.custom.EternalFrostCoreBlock::new,
            AbstractBlock.Settings.copy(Blocks.BLUE_ICE).slipperiness(0.98F).strength(2.8F, 4.0F)
                    .sounds(BlockSoundGroup.GLASS).luminance(state -> 10).nonOpaque().requiresTool());
    /** 雷击木：苍冥区域树木偶遭天雷整棵化成的焦黑裂纹古木，砍伐得雷击木芯。 */
    public static final Block LIGHTNING_STRUCK_LOG = register("lightning_struck_log",
            com.qingning.aura_recovery.block.custom.LightningStruckLogBlock::new,
            AbstractBlock.Settings.create().instrument(NoteBlockInstrument.BASS).strength(3.0F, 6.0F)
                    .sounds(BlockSoundGroup.WOOD).luminance(state -> 4));
    /** 夜光莲：云梦水面可踩踏发光大莲，入夜绽放可采收夜荷露。 */
    public static final Block NIGHT_GLOW_LOTUS = registerWaterPlant("night_glow_lotus",
            com.qingning.aura_recovery.block.custom.NightGlowLotusBlock::new,
            AbstractBlock.Settings.copy(Blocks.LILY_PAD)
                    .luminance(state -> state.get(com.qingning.aura_recovery.block.custom.NightGlowLotusBlock.BLOOMING) ? 11 : 2)
                    .ticksRandomly());
    /** 夜光莲叶：云梦水面 2×2 / 3×3 宽大可踩踏莲叶，与夜光莲自然共生。 */
    public static final Block NIGHT_LOTUS_PAD = registerWaterPlant("night_lotus_pad",
            com.qingning.aura_recovery.block.custom.NightLotusPadBlock::new,
            AbstractBlock.Settings.copy(Blocks.LILY_PAD));
    /** 天然朱砂矿：丹霞赤岩矿脉中伴生的赤红朱砂原矿。 */
    public static final Block CINNABAR_ORE = register("cinnabar_ore",
            settings -> new ExperienceDroppingBlock(net.minecraft.util.math.intprovider.UniformIntProvider.create(2, 5), settings),
            AbstractBlock.Settings.copy(Blocks.IRON_ORE).strength(3.2F, 3.5F).requiresTool());
    /** 幽灯菇：幽雾古柏林潮湿苔地发光蘑菇，采集得幽灯孢子。 */
    public static final Block GHOST_LAMP_MUSHROOM = register("ghost_lamp_mushroom",
            com.qingning.aura_recovery.block.custom.GhostLampMushroomBlock::new,
            AbstractBlock.Settings.copy(Blocks.BROWN_MUSHROOM).noCollision().breakInstantly()
                    .luminance(state -> 9).nonOpaque());

    // ---- 九州装饰 × 功能特色方块 ----
    /** 丹霞地火气眼：浸水成治愈温泉、干涸踩踏蒸汽轻弹。 */
    public static final Block GEOTHERMAL_VENT = register("geothermal_vent",
            com.qingning.aura_recovery.block.custom.GeothermalVentBlock::new,
            AbstractBlock.Settings.copy(DANXIA_RED_ROCK).strength(2.5F, 4.0F)
                    .luminance(state -> 9).requiresTool());
    /** 玄霜霜纹冰灯：永不融化的冰雕寒灯（亮度 14），右键轻触闻冰磬清音。 */
    public static final Block FROST_ICE_LANTERN = register("frost_ice_lantern",
            com.qingning.aura_recovery.block.custom.FrostIceLanternBlock::new,
            AbstractBlock.Settings.copy(Blocks.BLUE_ICE).strength(1.8F, 3.0F)
                    .sounds(BlockSoundGroup.GLASS).luminance(state -> 14).nonOpaque());
    /** 幽篁竹泉惊鹿：靠水定时倾倒发清脆竹击声，周身 8 格修士清心聚气。 */
    public static final Block BAMBOO_SHISHI_ODOSHI = register("bamboo_shishi_odoshi",
            com.qingning.aura_recovery.block.custom.BambooShishiOdoshiBlock::new,
            AbstractBlock.Settings.create().strength(1.5F, 2.0F).sounds(BlockSoundGroup.BAMBOO).nonOpaque());
    /** 幽雾驱雾幽灯：满亮度 15 古风暗灯，右键获短暂明目破雾（夜视）。 */
    public static final Block MIST_DISPELLING_LANTERN = register("mist_dispelling_lantern",
            com.qingning.aura_recovery.block.custom.MistDispellingLanternBlock::new,
            AbstractBlock.Settings.create().strength(2.0F, 3.0F).sounds(BlockSoundGroup.STONE)
                    .luminance(state -> 15).nonOpaque());
    /** 枯脉涸泉眼：可多次注水或投灵石逐圈扩脉，最高润泽方圆 25×25 干涸旱土为草地。 */
    public static final Block DRIED_SPRING_EYE = register("dried_spring_eye",
            com.qingning.aura_recovery.block.custom.DriedSpringEyeBlock::new,
            AbstractBlock.Settings.copy(WITHERED_VEIN_STONE).strength(2.5F, 4.0F)
                    .luminance(state -> {
                        int lv = state.get(com.qingning.aura_recovery.block.custom.DriedSpringEyeBlock.WATER_LEVEL);
                        return lv > 0 ? Math.min(12, 5 + lv / 2) : 0;
                    })
                    .ticksRandomly().requiresTool());
    /** 古建屋檐风铃：悬挂屋檐下，平日清响、14 格内有敌对妖邪靠近时急鸣示警。 */
    public static final Block EAVE_WIND_CHIME = register("eave_wind_chime",
            com.qingning.aura_recovery.block.custom.EaveWindChimeBlock::new,
            AbstractBlock.Settings.create().strength(0.8F, 1.0F).sounds(BlockSoundGroup.CHAIN)
                    .luminance(state -> state.get(com.qingning.aura_recovery.block.custom.EaveWindChimeBlock.ALERT) ? 10 : 0)
                    .nonOpaque().noCollision());
    /** 百花谷翠鳞果叶：自然结翠鳞鲜果，成熟后可右键采摘。 */
    public static final Block JADE_FRUIT_LEAVES = register("jade_fruit_leaves",
            com.qingning.aura_recovery.block.custom.JadeFruitLeavesBlock::new,
            createLeavesSettings(BlockSoundGroup.GRASS));
    /** 翠鳞果树苗：可种出百花谷东方虬曲翠鳞果树（自带蜂巢与挂果）。 */
    public static final Block JADE_FRUIT_SAPLING = register("jade_fruit_sapling",
            settings -> new SaplingBlock(ModTreeGenerator.JADE_FRUIT_TREE, settings),
            AbstractBlock.Settings.copy(OAK_SAPLING));

    // ---- 宋式 3×3×3 馒头瓷窑多方块 ----
    /** 耐火窑砖：围合 3×3×3 瓷窑体，成窑后化作整体模型与贴合圆拱碰撞箱。 */
    public static final Block KILN_BRICK = register("kiln_brick",
            com.qingning.aura_recovery.kiln.KilnBrickBlock::new,
            AbstractBlock.Settings.copy(Blocks.BRICKS).strength(2.4F, 6.0F)
                    .nonOpaque()
                    .solidBlock((state, world, pos) -> !state.get(com.qingning.aura_recovery.kiln.KilnBrickBlock.FORMED))
                    .suffocates((state, world, pos) -> !state.get(com.qingning.aura_recovery.kiln.KilnBrickBlock.FORMED))
                    .blockVision((state, world, pos) -> !state.get(com.qingning.aura_recovery.kiln.KilnBrickBlock.FORMED))
                    .requiresTool());
    /** 宋式瓷窑窑门：放于 3×3×3 底层正前，右键一键成窑并开窑烧瓷。 */
    public static final Block CERAMIC_KILN = register("ceramic_kiln",
            com.qingning.aura_recovery.kiln.CeramicKilnBlock::new,
            AbstractBlock.Settings.copy(Blocks.BRICKS).strength(2.6F, 6.0F)
                    .luminance(state -> state.get(com.qingning.aura_recovery.kiln.CeramicKilnBlock.LIT) ? 14 : 0)
                    .nonOpaque()
                    .solidBlock((state, world, pos) -> !state.get(com.qingning.aura_recovery.kiln.CeramicKilnBlock.FORMED))
                    .suffocates((state, world, pos) -> !state.get(com.qingning.aura_recovery.kiln.CeramicKilnBlock.FORMED))
                    .blockVision((state, world, pos) -> !state.get(com.qingning.aura_recovery.kiln.CeramicKilnBlock.FORMED))
                    .requiresTool());
    /** 宋式瓷窑成窑整体模型渲染锚点（无独立物品，位于 3×3×3 正中心）。 */
    public static final Block KILN_CORE = registerWithoutItem("kiln_core",
            com.qingning.aura_recovery.kiln.KilnCoreBlock::new,
            AbstractBlock.Settings.copy(Blocks.BRICKS).strength(2.6F, 6.0F)
                    .luminance(state -> state.get(com.qingning.aura_recovery.kiln.KilnCoreBlock.LIT) ? 14 : 0)
                    .nonOpaque()
                    .solidBlock(Blocks::never)
                    .suffocates(Blocks::never)
                    .blockVision(Blocks::never)
                    .dropsNothing().requiresTool());
    /** 宣德篆香炉：打香篆专属宽口矮腹双耳炉，内置 10×10 银白平灰盘。 */
    public static final Block XUANDE_SEAL_BURNER = register("xuande_seal_burner",
            com.qingning.aura_recovery.incense.SealIncenseBurnerBlock::new,
            AbstractBlock.Settings.copy(Blocks.COPPER_BLOCK).strength(2.0F, 4.0F)
                    .luminance(state -> state.get(com.qingning.aura_recovery.incense.SealIncenseBurnerBlock.LIT) ? 9 : 0)
                    .nonOpaque());
    /** 案头点茶盏方块（由成品点茶盏潜行右键放置，实时渲染雪沫与自由手绘茶百戏）。 */
    public static final Block PLACED_TEA_BOWL = registerWithoutItem("placed_tea_bowl",
            com.qingning.aura_recovery.tea.PlacedTeaBowlBlock::new,
            AbstractBlock.Settings.copy(Blocks.TERRACOTTA).strength(0.5F, 1.0F)
                    .nonOpaque().dropsNothing());
    /** 青瓷胆瓶：古窑烧制的清雅青釉花瓶，右键开启独立镜头与右侧宣纸卷轴插花。 */
    public static final Block CELADON_VASE = register("celadon_vase",
            s -> new com.qingning.aura_recovery.vase.FlowerVaseBlock(s, com.qingning.aura_recovery.vase.FlowerVaseStyle.CELADON),
            AbstractBlock.Settings.copy(Blocks.TERRACOTTA).strength(1.2F, 2.5F)
                    .luminance(state -> state.get(com.qingning.aura_recovery.vase.FlowerVaseBlock.LIT) ? 11 : 0)
                    .nonOpaque());
    /** 金缮梅瓶：古窑配沉沙金屑窑变而成的黑釉描金花瓶，插花清供至雅之器。 */
    public static final Block KINTSUGI_VASE = register("kintsugi_vase",
            s -> new com.qingning.aura_recovery.vase.FlowerVaseBlock(s, com.qingning.aura_recovery.vase.FlowerVaseStyle.KINTSUGI),
            AbstractBlock.Settings.copy(Blocks.TERRACOTTA).strength(1.4F, 3.0F)
                    .luminance(state -> state.get(com.qingning.aura_recovery.vase.FlowerVaseBlock.LIT) ? 11 : 0)
                    .nonOpaque());
    /** 玉节竹花筒：以幽篁玉节竹与墨竹沥精制的清雅竹筒花瓶。 */
    public static final Block JADE_BAMBOO_VASE = register("jade_bamboo_vase",
            s -> new com.qingning.aura_recovery.vase.FlowerVaseBlock(s, com.qingning.aura_recovery.vase.FlowerVaseStyle.BAMBOO),
            AbstractBlock.Settings.create().mapColor(MapColor.EMERALD_GREEN).sounds(BlockSoundGroup.BAMBOO_WOOD)
                    .strength(1.0F, 2.0F)
                    .luminance(state -> state.get(com.qingning.aura_recovery.vase.FlowerVaseBlock.LIT) ? 11 : 0)
                    .nonOpaque());
    public static final Block SPIRIT_WILLOW_LOG = register("spirit_willow_log", PillarBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block SPIRIT_WILLOW_WOOD = register("spirit_willow_wood", PillarBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block STRIPPED_SPIRIT_WILLOW_LOG = register("stripped_spirit_willow_log", PillarBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block STRIPPED_SPIRIT_WILLOW_WOOD = register("stripped_spirit_willow_wood", PillarBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block SPIRIT_WILLOW_PLANKS = register("spirit_willow_planks", Block::new,
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block SPIRIT_WILLOW_STAIRS = registerOldStairsBlock("spirit_willow_stairs", SPIRIT_WILLOW_PLANKS);
    public static final Block SPIRIT_WILLOW_SLAB = register("spirit_willow_slab", SlabBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block SPIRIT_WILLOW_BUTTON = register("spirit_willow_button",
            settings -> new ButtonBlock(BlockSetType.OAK, 30, settings), createButtonSettings());
    public static final Block SPIRIT_WILLOW_PRESSURE_PLATE = register("spirit_willow_pressure_plate",
            settings -> new PressurePlateBlock(BlockSetType.OAK, settings), AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).solid().sounds(BlockSoundGroup.WOOD).strength(0.5F).burnable());
    public static final Block SPIRIT_WILLOW_FENCE = register("spirit_willow_fence", FenceBlock::new,
            AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).solid().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block SPIRIT_WILLOW_FENCE_GATE = register("spirit_willow_fence_gate",
            settings -> new FenceGateBlock(WoodType.OAK, settings), AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).solid().instrument(NoteBlockInstrument.BASS).strength(1.2F, 3.0F).burnable());
    public static final Block SPIRIT_WILLOW_DOOR = register("spirit_willow_door",
            settings -> new DoorBlock(BlockSetType.OAK, settings), AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).solid().instrument(NoteBlockInstrument.BASS).nonOpaque().strength(1.2F, 3.0F).burnable());
    public static final Block SPIRIT_WILLOW_TRAPDOOR = register("spirit_willow_trapdoor",
            settings -> new TrapdoorBlock(BlockSetType.OAK, settings), AbstractBlock.Settings.create().mapColor(MapColor.PALE_YELLOW).instrument(NoteBlockInstrument.BASS).strength(3.0F, 3.0F).nonOpaque().allowsSpawning(Blocks::never).burnable());

    
    public static final Block PEACH_PLANKS = register("peach_planks", Block::new, AbstractBlock.Settings.create().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block PEACH_WOOD_STAIRS =  registerOldStairsBlock("peach_wood_stairs", ModBlocks.PEACH_PLANKS);
    public static final Block PEACH_WOOD_SLAB = register("peach_wood_slab", SlabBlock::new, AbstractBlock.Settings.create().mapColor(MapColor.OAK_TAN).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block PEACH_WOOD_BUTTON = register("peach_wood_button",(settings) -> new ButtonBlock(BlockSetType.OAK,30,settings),createButtonSettings());
    public static final Block PEACH_WOOD_PRESSURE_PLATE = register("peach_wood_pressure_plate",settings -> new PressurePlateBlock( BlockSetType.OAK, settings), AbstractBlock.Settings.create().solid().sounds(BlockSoundGroup.WOOD).strength(0.5F).burnable());
    public static final Block PEACH_WOOD_FENCE = register("peach_wood_fence",FenceBlock::new, AbstractBlock.Settings.create().mapColor(PEACH_PLANKS.getDefaultMapColor()).solid().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sounds(BlockSoundGroup.WOOD).burnable());
    public static final Block PEACH_WOOD_GATE = register("peach_wood_gate", (settings) -> new FenceGateBlock(WoodType.OAK, settings), AbstractBlock.Settings.create().mapColor(PEACH_PLANKS.getDefaultMapColor()).solid().instrument(NoteBlockInstrument.BASS).strength(1.2F, 3.0F).burnable());
    public static final Block PEACH_WOOD_DOOR = register("peach_wood_door", (settings) -> new DoorBlock(BlockSetType.OAK, settings), AbstractBlock.Settings.create().mapColor(PEACH_PLANKS.getDefaultMapColor()).solid().instrument(NoteBlockInstrument.BASS).nonOpaque().strength(1.2F, 3.0F).burnable());

//    public static final Block SPIRIT_WOOD_PRESSURE_WALL = register("spirit_wood_pressure_wall", (settings) -> new DoorBlock(BlockSetType.OAK, settings), AbstractBlock.Settings.create().mapColor(SPIRIT_PLANKS.getDefaultMapColor()).solid().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).burnable());

    public static final Block PEACH_WOOD_TRAPDOOR = register("peach_wood_trapdoor", (settings) -> new TrapdoorBlock(BlockSetType.OAK, settings), AbstractBlock.Settings.create().mapColor(PEACH_PLANKS.getDefaultMapColor()).instrument(NoteBlockInstrument.BASS).strength(3.0F, 3.0F).nonOpaque().allowsSpawning(Blocks::never).burnable());

//    public static final Identifier SPIRIT_WOOD_BOATS_ID = Identifier.of(Aura_Recovery.MOD_ID, "spirit_wood");

//    public static final Identifier SPIRIT_WOOD_SIGN_TEXTURE = Identifier.of(Aura_Recovery.MOD_ID, "entity/signs/spirit_wood_sign");
//    public static final Identifier SPIRIT_WOOD_HANGING_SIGN_TEXTURE = Identifier.of(Aura_Recovery.MOD_ID, "entity/signs/hanging/spirit_wood_hanging_sign");
//    public static final Identifier SPIRIT_WOOD_WALL_SIGN_TEXTURE = Identifier.of(Aura_Recovery.MOD_ID, "entity/signs/spirit_wood_wall_sign");
//    public static final Identifier SPIRIT_WOOD_WALL_HANGING_SIGN_TEXTURE = Identifier.of(Aura_Recovery.MOD_ID, "entity/signs/hanging/spirit_wood_wall_hanging_sign");
//
//    public static final Identifier SPIRIT_WOOD_HANGING_SIGN_GUI = Identifier.of(Aura_Recovery.MOD_ID, "spirit_wood_sign_gui");
//
//
//      public static final WoodType spiritWoodWoodType = TerraformSignBlockHelper.registerDefaultWoodType(Identifier.of(Aura_Recovery.MOD_ID, "spirit_wood"));

//    public static final SignBlock SPIRIT_WOOD_SIGN = TerraformSignBlockHelper.registerSignBlock(SPIRIT_WOOD_SIGN, settings -> new SignBlock(, settings), AbstractBlock.Settings.copy(Blocks.OAK_SIGN).sounds(BlockSoundGroup.ANVIL).mapColor(SPIRIT_PLANKS.getDefaultMapColor()));
//
//    public static final WallSignBlock SPIRIT_WOOD_WALL_SIGN = TerraformSignBlockHelper.registerSignBlock(SPIRIT_WOOD_SIGN, settings -> new WallSignBlock(spiritWoodWoodType, settings), AbstractBlock.Settings.copy(Blocks.OAK_WALL_SIGN).sounds(BlockSoundGroup.SAND).lootTable(SPIRIT_WOOD_SIGN.getLootTableKey()).mapColor(SPIRIT_PLANKS.getDefaultMapColor()));
//
//    public static final HangingSignBlock SPIRIT_WOOD_HANGING_SIGN = TerraformSignBlockHelper.registerSignBlock(SPIRIT_WOOD_HANGING_SIGN_TEXTURE, settings -> new HangingSignBlock(spiritWoodWoodType, settings), AbstractBlock.Settings.copy(Blocks.OAK_HANGING_SIGN).sounds(BlockSoundGroup.WOOL).mapColor(SPIRIT_PLANKS.getDefaultMapColor()));
//
//    public static final WallHangingSignBlock SPIRIT_WOOD_WALL_HANGING_SIGN = TerraformSignBlockHelper.registerSignBlock(SPIRIT_WOOD_WALL_HANGING_SIGN_TEXTURE, settings -> new WallHangingSignBlock(spiritWoodWoodType, settings), AbstractBlock.Settings.copy(Blocks.OAK_WALL_HANGING_SIGN).sounds(BlockSoundGroup.SCULK_SENSOR).lootTable(SPIRIT_WOOD_HANGING_SIGN.getLootTableKey()).mapColor(SPIRIT_PLANKS.getDefaultMapColor()));
//

//    public static final SignBlock SPIRIT_WOOD_SIGN = TerraformSignBlockHelper.registerSignBlock(ModSigns.SPIRIT_WOOD_SIGN_ID,sign,);
//    public static final SignBlock SPIRIT_WOOD_SIGN = Registry.register(Registries.ITEM,Identifier.of(Aura_Recovery.MOD_ID, "spirit_wood_sign"),new SignItem(spiritwoodsign, spiritwoodwallSign, new Item.Settings().maxCount(16).registryKey(RegistryKey.of(RegistryKeys.ITEM, SPIRIT_WOOD_SIGN_ID)).useBlockPrefixedTranslationKey()));
//
//    public static final HangingSignBlock SPIRIT_WOOD_HANGING_SIGN =  Registry.register(Registries.BLOCK,Identifier.of(Aura_Recovery.MOD_ID, "spirit_wood_hanging_sign"),new HangingSignItem(spiritwoodhangingSign,spiritwoodwallHangingSign,new Item.Settings().maxCount(16).registryKey(RegistryKey.of(RegistryKeys.ITEM, SPIRIT_WOOD_HANGING_SIGN_ID)).useBlockPrefixedTranslationKey()));



    private static Block registerWithoutItem(String name, Function<AbstractBlock.Settings, Block> factory, AbstractBlock.Settings settings) {
        RegistryKey<Block> key = RegistryKey.of(RegistryKeys.BLOCK, Identifier.of(Aura_Recovery.MOD_ID, name));
        Block block = factory.apply(settings.registryKey(key));
        return Registry.register(Registries.BLOCK, key, block);
    }

    private static Block register(String name, Function<AbstractBlock.Settings, Block> Factory, AbstractBlock.Settings settings) {
        // Create a registry key for the block
        RegistryKey<Block> key = RegistryKey.of(RegistryKeys.BLOCK, Identifier.of(Aura_Recovery.MOD_ID, name));
        // Create the block instance
        Block block = (Block) Factory.apply(settings.registryKey(key));
        registerBlockItems(name, block);
        return Registry.register(Registries.BLOCK, key, block);
    }
        // Sometimes, you may not want to register an item for the block.
        // Eg: if it's a technical block like `minecraft:moving_piston` or `minecraft:end_gateway`

    private static void registerBlockItems(String name, Block block) {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Aura_Recovery.MOD_ID, name));

        BlockItem blockItem = new BlockItem(block,new Item.Settings().registryKey(key).useBlockPrefixedTranslationKey());
        Registry.register(Registries.ITEM,key,blockItem);

    }

    public static Block register(String name, AbstractBlock.Settings settings) {
        return register(name,Block::new,settings);
    }

    private static Block registerGuqin(String name, AbstractBlock.Settings settings) {
        RegistryKey<Block> bKey = RegistryKey.of(RegistryKeys.BLOCK, Identifier.of(Aura_Recovery.MOD_ID, name));
        Block block = Registry.register(Registries.BLOCK, bKey,
                new com.qingning.aura_recovery.block.custom.GuqinBlock(settings.registryKey(bKey)));

        RegistryKey<Item> iKey = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Aura_Recovery.MOD_ID, name));
        Registry.register(Registries.ITEM, iKey, new com.qingning.aura_recovery.item.custom.GuqinItem(
                block, new Item.Settings().maxCount(1).registryKey(iKey).useBlockPrefixedTranslationKey()));
        return block;
    }

    private static Block registerSpiritMineral(String name, Function<AbstractBlock.Settings, Block> factory, AbstractBlock.Settings settings) {
        RegistryKey<Block> bKey = RegistryKey.of(RegistryKeys.BLOCK, Identifier.of(Aura_Recovery.MOD_ID, name));
        Block block = Registry.register(Registries.BLOCK, bKey, factory.apply(settings.registryKey(bKey)));

        RegistryKey<Item> iKey = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Aura_Recovery.MOD_ID, name));
        Registry.register(Registries.ITEM, iKey, new com.qingning.aura_recovery.item.custom.SpiritMineralBlockItem(
                block, new Item.Settings().registryKey(iKey).useBlockPrefixedTranslationKey()));
        return block;
    }

    private static Block registerHerb(String name, HerbYinYang yinYang, HerbProperty property, int luminance) {
        RegistryKey<Block> bKey = RegistryKey.of(RegistryKeys.BLOCK, Identifier.of(Aura_Recovery.MOD_ID, name));
        AbstractBlock.Settings settings = AbstractBlock.Settings.copy(Blocks.POPPY)
                .luminance(state -> luminance)
                .registryKey(bKey);
        Block block = Registry.register(Registries.BLOCK, bKey, new SpiritHerbBlock(settings));

        RegistryKey<Item> iKey = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Aura_Recovery.MOD_ID, name));
        Registry.register(Registries.ITEM, iKey, new SpiritHerbBlockItem(
                block, new Item.Settings().registryKey(iKey).useBlockPrefixedTranslationKey(), yinYang, property));
        return block;
    }

    private static Block registerWaterPlant(String name, Function<AbstractBlock.Settings, Block> factory, AbstractBlock.Settings settings) {
        RegistryKey<Block> bKey = RegistryKey.of(RegistryKeys.BLOCK, Identifier.of(Aura_Recovery.MOD_ID, name));
        Block block = Registry.register(Registries.BLOCK, bKey, factory.apply(settings.registryKey(bKey)));

        RegistryKey<Item> iKey = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Aura_Recovery.MOD_ID, name));
        Registry.register(Registries.ITEM, iKey, new net.minecraft.item.PlaceableOnWaterItem(
                block, new Item.Settings().registryKey(iKey).useBlockPrefixedTranslationKey()));
        return block;
    }

    @Deprecated
    private static Block registerOldStairsBlock(String id, Block base) {
        return register(id, (settings) -> new StairsBlock(base.getDefaultState(), settings), AbstractBlock.Settings.copyShallow(base));
    }



    public static void registerModBlocks() {
        net.fabricmc.fabric.api.registry.StrippableBlockRegistry.register(CRIMSON_MAPLE_LOG, STRIPPED_CRIMSON_MAPLE_LOG);
        net.fabricmc.fabric.api.registry.StrippableBlockRegistry.register(CRIMSON_MAPLE_WOOD, STRIPPED_CRIMSON_MAPLE_WOOD);
        net.fabricmc.fabric.api.registry.StrippableBlockRegistry.register(ANCIENT_CYPRESS_LOG, STRIPPED_ANCIENT_CYPRESS_LOG);
        net.fabricmc.fabric.api.registry.StrippableBlockRegistry.register(ANCIENT_CYPRESS_WOOD, STRIPPED_ANCIENT_CYPRESS_WOOD);
        net.fabricmc.fabric.api.registry.StrippableBlockRegistry.register(SPIRIT_WILLOW_LOG, STRIPPED_SPIRIT_WILLOW_LOG);
        net.fabricmc.fabric.api.registry.StrippableBlockRegistry.register(SPIRIT_WILLOW_WOOD, STRIPPED_SPIRIT_WILLOW_WOOD);
        Aura_Recovery.LOGGER.info("Registering Aura_Recovery Blocks");
    }
}
