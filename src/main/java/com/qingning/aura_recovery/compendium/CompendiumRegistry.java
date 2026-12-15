package com.qingning.aura_recovery.compendium;

import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.artifact.ArtifactData;
import com.qingning.aura_recovery.artifact.ForgingWeaponType;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.incense.IncensePattern;
import com.qingning.aura_recovery.incense.IncenseScent;
import com.qingning.aura_recovery.incense.SealIncenseItem;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.item.custom.CultivationPillItem;
import com.qingning.aura_recovery.item.custom.FlyingSwordItem;
import com.qingning.aura_recovery.item.custom.GuqinItem;
import com.qingning.aura_recovery.item.custom.SpiritWineGourdItem;
import com.qingning.aura_recovery.item.custom.TalismanItem;
import com.qingning.aura_recovery.planting.SpiritWineType;
import com.qingning.aura_recovery.talisman.TalismanKind;
import com.qingning.aura_recovery.tea.WhiskedTeaBowlItem;
import com.qingning.aura_recovery.tea.WhiskedTeaData;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static com.qingning.aura_recovery.compendium.CompendiumRecipeCard.crafting;
import static com.qingning.aura_recovery.compendium.CompendiumRecipeCard.empty;
import static com.qingning.aura_recovery.compendium.CompendiumRecipeCard.kiln;
import static com.qingning.aura_recovery.compendium.CompendiumRecipeCard.of;
import static com.qingning.aura_recovery.compendium.CompendiumRecipeCard.showcase;

/**
 * 双书全星图章节、关联索引、可视化配方卡与多方块图解总注册表：
 * <ul>
 *   <li><b>《寻仙复道》（11 卷）</b>：以第一人称「我」的亲历手记贯穿全部修真大道（破凡、境界、功法、剑、体、魂、丹、符、阵、器、九州山海与生灵）；</li>
 *   <li><b>《仙工开物》（8 卷）</b>：收录九州风物与百工匠人笔札（窑火瓷艺、合香篆烟、烹茶百戏、雅室插花、雅乐清供、酿造营造及未来百工遗珍），并预留匠人出处供后续 NPC 对话解锁。</li>
 * </ul>
 */
public final class CompendiumRegistry {

    public enum NodeShape {
        ROOT_OCTAGON,
        CORE_ROUNDED,
        LEAF_SQUARE
    }

    public record CompendiumTab(
            String id,
            CompendiumType book,
            String titleKey,
            Supplier<ItemStack> iconSupplier,
            int themeColor
    ) {
    }

    public record CompendiumNode(
            String id,
            CompendiumType book,
            String tabId,
            int gridX,
            int gridY,
            NodeShape shape,
            Supplier<ItemStack> iconSupplier,
            List<String> parentIds,
            boolean defaultUnlocked,
            boolean futureTeaser,
            boolean hasQuest,
            String titleKey,
            String hintKey,
            String authorKey,
            String guideKey,
            String questKey,
            String afterPageKey,
            List<String> pageKeys,
            List<String> relatedNodeIds,
            @Nullable CompendiumRecipeCard recipeCard,
            @Nullable MultiblockDiagram diagram
    ) {
    }

    private static final List<CompendiumTab> TABS = new ArrayList<>();
    private static final Map<String, CompendiumNode> NODES = new LinkedHashMap<>();
    private static boolean initialized = false;

    private CompendiumRegistry() {
    }

    public static synchronized void ensureInitialized() {
        if (initialized) {
            return;
        }
        initialized = true;
        registerSeekingImmortality();
        registerImmortalCrafts();
    }

    public static List<CompendiumTab> tabsFor(CompendiumType book) {
        ensureInitialized();
        return TABS.stream().filter(t -> t.book() == book).toList();
    }

    public static List<CompendiumNode> nodesForTab(String tabId) {
        ensureInitialized();
        return NODES.values().stream().filter(n -> n.tabId().equals(tabId)).toList();
    }

    public static List<CompendiumNode> nodesForBook(CompendiumType book) {
        ensureInitialized();
        return NODES.values().stream().filter(n -> n.book() == book).toList();
    }

    public static List<CompendiumNode> allNodes() {
        ensureInitialized();
        return List.copyOf(NODES.values());
    }

    public static @Nullable CompendiumNode getNode(String id) {
        ensureInitialized();
        return NODES.get(id);
    }

    public static boolean isDefaultUnlocked(String nodeId) {
        CompendiumNode node = getNode(nodeId);
        return node != null && node.defaultUnlocked();
    }

    private static void addTab(String id, CompendiumType book, int color, Supplier<ItemStack> icon) {
        TABS.add(new CompendiumTab(id, book, "compendium.tab.aura_recovery." + id, icon, color));
    }

    private static void addNode(String id, CompendiumType book, String tabId, int gx, int gy,
                                NodeShape shape, Supplier<ItemStack> icon, List<String> parents,
                                boolean defaultUnlocked, boolean futureTeaser, boolean hasQuest,
                                String authorKey, int pageCount, List<String> relatedNodeIds,
                                @Nullable CompendiumRecipeCard recipeCard,
                                @Nullable MultiblockDiagram diagram) {
        List<String> pages = new ArrayList<>(pageCount);
        for (int i = 1; i <= pageCount; i++) {
            pages.add("compendium.node." + id + ".p" + i);
        }
        NODES.put(id, new CompendiumNode(
                id, book, tabId, gx, gy, shape, icon,
                List.copyOf(parents), defaultUnlocked, futureTeaser, hasQuest,
                "compendium.node." + id + ".title",
                "compendium.node." + id + ".hint",
                authorKey,
                "compendium.node." + id + ".guide",
                "compendium.node." + id + ".quest",
                "compendium.node." + id + ".after",
                Collections.unmodifiableList(pages),
                List.copyOf(relatedNodeIds),
                recipeCard,
                diagram
        ));
    }

    private static void seekNode(String id, String tabId, int gx, int gy, NodeShape shape,
                                 Supplier<ItemStack> icon, List<String> parents,
                                 boolean defaultUnlocked, int pageCount,
                                 List<String> related, @Nullable CompendiumRecipeCard card,
                                 @Nullable MultiblockDiagram diagram) {
        addNode(id, CompendiumType.SEEKING_IMMORTALITY, tabId, gx, gy, shape, icon, parents,
                defaultUnlocked, false, false, "", pageCount, related, card, diagram);
    }

    private static void seekQuestNode(String id, String tabId, int gx, int gy, NodeShape shape,
                                      Supplier<ItemStack> icon, List<String> parents,
                                      boolean defaultUnlocked, int pageCount,
                                      List<String> related, @Nullable CompendiumRecipeCard card,
                                      @Nullable MultiblockDiagram diagram) {
        addNode(id, CompendiumType.SEEKING_IMMORTALITY, tabId, gx, gy, shape, icon, parents,
                defaultUnlocked, false, true, "", pageCount, related, card, diagram);
    }

    private static void seekFuture(String id, String tabId, int gx, int gy,
                                   Supplier<ItemStack> icon, List<String> parents, List<String> related) {
        addNode(id, CompendiumType.SEEKING_IMMORTALITY, tabId, gx, gy, NodeShape.LEAF_SQUARE, icon, parents,
                true, true, false, "", 1, related, null, null);
    }

    private static void craftNode(String id, String tabId, int gx, int gy, NodeShape shape,
                                  Supplier<ItemStack> icon, List<String> parents,
                                  boolean defaultUnlocked, String authorKey, int pageCount,
                                  List<String> related, @Nullable CompendiumRecipeCard card,
                                  @Nullable MultiblockDiagram diagram) {
        addNode(id, CompendiumType.IMMORTAL_CRAFTS, tabId, gx, gy, shape, icon, parents,
                defaultUnlocked, false, false, authorKey, pageCount, related, card, diagram);
    }

    private static void craftQuestNode(String id, String tabId, int gx, int gy, NodeShape shape,
                                       Supplier<ItemStack> icon, List<String> parents,
                                       boolean defaultUnlocked, String authorKey, int pageCount,
                                       List<String> related, @Nullable CompendiumRecipeCard card,
                                       @Nullable MultiblockDiagram diagram) {
        addNode(id, CompendiumType.IMMORTAL_CRAFTS, tabId, gx, gy, shape, icon, parents,
                defaultUnlocked, false, true, authorKey, pageCount, related, card, diagram);
    }

    private static void craftFuture(String id, String tabId, int gx, int gy,
                                    Supplier<ItemStack> icon, List<String> parents, String authorKey) {
        addNode(id, CompendiumType.IMMORTAL_CRAFTS, tabId, gx, gy, NodeShape.LEAF_SQUARE, icon, parents,
                true, true, false, authorKey, 1, List.of(), null, null);
    }

    // =========================================================================
    // 《寻仙复道》 · 十一卷修真大道（严格第一人称「我」的历练手记）
    // =========================================================================
    private static void registerSeekingImmortality() {
        // 卷一 · 破凡入道（接入神秘时代风格书内探索任务 + 后续续写手记）
        addTab("seek_awakening", CompendiumType.SEEKING_IMMORTALITY, 0xFF66DFC8,
                () -> new ItemStack(ModItems.CRACKED_JADE_PENDANT));
        seekQuestNode("seek_mortal_dust", "seek_awakening", 0, 0, NodeShape.ROOT_OCTAGON,
                () -> new ItemStack(ModItems.SEEKING_IMMORTALITY_TOME), List.of(), true, 2,
                List.of("seek_dao_stele", "seek_jade_pendant"), null, null);
        seekQuestNode("seek_jade_pendant", "seek_awakening", -2, 1, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModItems.CRACKED_JADE_PENDANT), List.of("seek_mortal_dust"), false, 2,
                List.of("seek_remnant_soul"),
                showcase("随身带着的旧玉佩", List.of(of(ModItems.CRACKED_JADE_PENDANT)), "放在背包或副手里四处走走"), null);
        seekNode("seek_remnant_soul", "seek_awakening", -2, 3, NodeShape.LEAF_SQUARE,
                () -> new ItemStack(Items.ENDER_EYE), List.of("seek_jade_pendant"), false, 2,
                List.of("seek_dao_stele", "seek_realm_overview"), null, null);
        seekQuestNode("seek_dao_stele", "seek_awakening", 2, 1, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModBlocks.ANCIENT_DAO_STELE), List.of("seek_mortal_dust"), false, 2,
                List.of("seek_spirit_roots", "seek_cushion"), null, null);
        seekQuestNode("seek_spirit_roots", "seek_awakening", 0, 3, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModItems.SPIRIT_STONE), List.of("seek_dao_stele", "seek_remnant_soul"), false, 2,
                List.of("seek_spirit_stones", "seek_meditation"),
                showcase("灵石与灵根", List.of(of(ModItems.SPIRIT_STONE), of(ModBlocks.SPIRIT_STONE_BLOCK.asItem())), "按 [K] 看看自己的灵根"), null);

        // 卷二 · 境界天劫
        addTab("seek_realms", CompendiumType.SEEKING_IMMORTALITY, 0xFFE8C266,
                () -> CultivationPillItem.createStack(ModItems.FOUNDATION_PILL, 1, PillGrade.EARTH, List.of(), 0));
        seekNode("seek_realm_overview", "seek_realms", 0, 0, NodeShape.ROOT_OCTAGON,
                () -> new ItemStack(ModItems.SPIRIT_STONE), List.of(), true, 2,
                List.of("seek_spirit_roots", "seek_meditation"), null, null);
        seekNode("seek_realm_body", "seek_realms", -2, 1, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(Items.IRON_CHESTPLATE), List.of("seek_realm_overview"), false, 2,
                List.of("seek_body_way", "seek_bath_tub"), null, null);
        seekQuestNode("seek_realm_qi", "seek_realms", 0, 2, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModItems.QI_GATHERING_SLIP), List.of("seek_realm_body"), false, 2,
                List.of("seek_active_skill", "seek_alchemy_furnace", "seek_talisman_draw"), null, null);
        seekQuestNode("seek_realm_foundation", "seek_realms", 2, 1, NodeShape.CORE_ROUNDED,
                () -> CultivationPillItem.createStack(ModItems.FOUNDATION_PILL, 1, PillGrade.EARTH, List.of(), 0),
                List.of("seek_realm_qi"), false, 2,
                List.of("seek_sea_dimension", "seek_tribulation", "seek_six_pills"), null, null);
        seekNode("seek_tribulation", "seek_realms", 2, 3, NodeShape.LEAF_SQUARE,
                () -> new ItemStack(Items.LIGHTNING_ROD), List.of("seek_realm_foundation"), false, 2,
                List.of("seek_array_types", "seek_talisman_kinds"), null, null);
        seekFuture("seek_realm_high", "seek_realms", 0, 4,
                () -> new ItemStack(Items.NETHER_STAR), List.of("seek_realm_foundation", "seek_tribulation"),
                List.of("seek_sea_future"));

        // 卷三 · 功法周天
        addTab("seek_techniques", CompendiumType.SEEKING_IMMORTALITY, 0xFF72C4F0,
                () -> new ItemStack(ModItems.QI_GATHERING_SLIP));
        seekQuestNode("seek_meditation", "seek_techniques", 0, 0, NodeShape.ROOT_OCTAGON,
                () -> new ItemStack(ModBlocks.MEDITATION_CUSHION), List.of(), true, 2,
                List.of("seek_cushion", "seek_pill_digestion"), null, null);
        seekNode("seek_cushion", "seek_techniques", -2, 1, NodeShape.LEAF_SQUARE,
                () -> new ItemStack(ModBlocks.MEDITATION_CUSHION), List.of("seek_meditation"), false, 1,
                List.of("craft_incense_seal"),
                showcase("静室清修器物", List.of(of(ModBlocks.MEDITATION_CUSHION.asItem()), of(ModBlocks.BRONZE_INCENSE_BURNER.asItem())), "落座蒲团再按 [Z] 入定 +20% 吐纳效率"), null);
        seekQuestNode("seek_jade_slips", "seek_techniques", 2, 1, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModItems.AZURE_SWORD_ART_SLIP), List.of("seek_meditation"), false, 2,
                List.of("seek_mastery", "seek_active_skill"),
                showcase("四部基础功法玉简", List.of(
                        of(ModItems.BASIC_BODY_TEMPERING_SLIP),
                        of(ModItems.QI_GATHERING_SLIP),
                        of(ModItems.NINE_TURNS_BODY_SLIP),
                        of(ModItems.AZURE_SWORD_ART_SLIP)), "右键参悟，重得玉简可增熟练度"), null);
        seekNode("seek_mastery", "seek_techniques", 2, 3, NodeShape.LEAF_SQUARE,
                () -> new ItemStack(ModItems.NINE_TURNS_BODY_SLIP), List.of("seek_jade_slips"), false, 2,
                List.of("seek_active_skill"), null, null);
        seekQuestNode("seek_active_skill", "seek_techniques", 0, 2, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(Items.BLAZE_POWDER), List.of("seek_meditation", "seek_jade_slips"), false, 2,
                List.of("seek_elemental_reactions", "seek_sword_intents", "seek_body_quake"), null, null);
        seekNode("seek_elemental_reactions", "seek_techniques", -2, 3, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModItems.SPIRIT_STONE), List.of("seek_active_skill"), false, 2,
                List.of("seek_forging_weapons", "seek_talisman_kinds"), null, null);

        // 卷四 · 剑修大道
        addTab("seek_sword", CompendiumType.SEEKING_IMMORTALITY, 0xFF7BE8FF,
                () -> FlyingSwordItem.createStack(ForgingWeaponType.FLYING_SWORD,
                        new ArtifactData(PillGrade.HEAVEN, "water", 92, 3, "", "", 0)));
        seekQuestNode("seek_sword_way", "seek_sword", 0, 0, NodeShape.ROOT_OCTAGON,
                () -> new ItemStack(Items.IRON_SWORD), List.of(), true, 2,
                List.of("seek_forging_weapons", "seek_sword_heart"), null, null);
        seekNode("seek_sword_heart", "seek_sword", -2, 1, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModItems.AZURE_SWORD_ART_SLIP), List.of("seek_sword_way"), false, 2,
                List.of("seek_sword_nurture", "seek_myriad_swords"), null, null);
        seekNode("seek_sword_nurture", "seek_sword", -2, 3, NodeShape.LEAF_SQUARE,
                () -> new ItemStack(Items.DIAMOND_SWORD), List.of("seek_sword_heart"), false, 2,
                List.of("seek_azure_cliff_boss"), null, null);
        seekQuestNode("seek_sword_stele", "seek_sword", 2, 1, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModBlocks.ANCIENT_SWORD_STELE), List.of("seek_sword_way"), false, 2,
                List.of("seek_sword_intents"), null, null);
        seekNode("seek_sword_intents", "seek_sword", 2, 3, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(Items.AMETHYST_SHARD), List.of("seek_sword_stele"), false, 2,
                List.of("craft_brewing_jar"), null, null);
        seekNode("seek_sword_flight", "seek_sword", 0, 2, NodeShape.CORE_ROUNDED,
                () -> FlyingSwordItem.createStack(ForgingWeaponType.FLYING_SWORD,
                        new ArtifactData(PillGrade.SPIRIT, "wood", 86, 3, "", "", 0)),
                List.of("seek_sword_way"), false, 2,
                List.of("seek_realm_qi", "seek_forging_weapons"), null, null);
        seekNode("seek_myriad_swords", "seek_sword", 0, 4, NodeShape.CORE_ROUNDED,
                () -> FlyingSwordItem.createStack(ForgingWeaponType.FLYING_SWORD,
                        new ArtifactData(PillGrade.INNATE, "gold", 99, 4, "", "", 0)),
                List.of("seek_sword_heart", "seek_sword_intents"), false, 2,
                List.of("seek_talisman_inscribe"), null, null);

        // 卷五 · 体修大道
        addTab("seek_body", CompendiumType.SEEKING_IMMORTALITY, 0xFFE8864A,
                () -> new ItemStack(ModBlocks.MEDICINAL_BATH_TUB));
        seekNode("seek_body_way", "seek_body", 0, 0, NodeShape.ROOT_OCTAGON,
                () -> new ItemStack(ModItems.BASIC_BODY_TEMPERING_SLIP), List.of(), true, 2,
                List.of("seek_bath_tub", "seek_realm_body"), null, null);
        seekQuestNode("seek_bath_tub", "seek_body", -2, 1, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModBlocks.MEDICINAL_BATH_TUB), List.of("seek_body_way"), true, 2,
                List.of("seek_herbs_yinyang", "seek_six_pills"), null, MultiblockDiagram.MEDICINAL_BATH_TUB_2X2X3);
        seekQuestNode("seek_body_temper", "seek_body", 2, 1, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModItems.NINE_TURNS_BODY_SLIP), List.of("seek_body_way"), false, 2,
                List.of("craft_brewing_jar"), null, null);
        seekNode("seek_body_fist", "seek_body", 0, 2, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(Items.NETHERITE_PICKAXE), List.of("seek_bath_tub", "seek_body_temper"), false, 2,
                List.of("seek_body_quake"), null, null);
        seekNode("seek_body_quake", "seek_body", 0, 4, NodeShape.LEAF_SQUARE,
                () -> FlyingSwordItem.createStack(ForgingWeaponType.SPIRIT_HAMMER,
                        new ArtifactData(PillGrade.HEAVEN, "dirt", 90, 4, "", "", 0)),
                List.of("seek_body_fist"), false, 2,
                List.of("seek_forging_weapons"), null, null);

        // 卷六 · 魂修识海
        addTab("seek_soul_sea", CompendiumType.SEEKING_IMMORTALITY, 0xFFC28CFF,
                () -> new ItemStack(Items.ENDER_PEARL));
        seekQuestNode("seek_shen_shi", "seek_soul_sea", 0, 0, NodeShape.ROOT_OCTAGON,
                () -> new ItemStack(Items.SPYGLASS), List.of(), true, 2,
                List.of("seek_realm_qi", "seek_freecam"), null, null);
        seekNode("seek_freecam", "seek_soul_sea", -2, 1, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(Items.PHANTOM_MEMBRANE), List.of("seek_shen_shi"), false, 2,
                List.of("seek_sea_dimension"), null, null);
        seekQuestNode("seek_sea_dimension", "seek_soul_sea", 2, 1, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(Items.END_CRYSTAL), List.of("seek_shen_shi"), false, 2,
                List.of("seek_realm_foundation", "seek_sea_future"), null, null);
        seekFuture("seek_sea_future", "seek_soul_sea", 0, 3,
                () -> new ItemStack(Items.ECHO_SHARD), List.of("seek_freecam", "seek_sea_dimension"),
                List.of("seek_realm_high"));

        // 卷七 · 丹道本草（由原《仙工开物》归入修真大道）
        addTab("seek_alchemy", CompendiumType.SEEKING_IMMORTALITY, 0xFF6AE6A8,
                () -> new ItemStack(ModBlocks.ALCHEMY_FURNACE));
        seekQuestNode("seek_herbs_yinyang", "seek_alchemy", 0, 0, NodeShape.ROOT_OCTAGON,
                () -> new ItemStack(ModBlocks.CLEAR_HEART_ORCHID), List.of(), true, 2,
                List.of("seek_spirit_soil", "seek_alchemy_furnace"),
                showcase("六大灵草", List.of(
                        of(ModBlocks.SPIRIT_GATHERING_GRASS.asItem()),
                        of(ModBlocks.BLOOD_CLOT_HERB.asItem()),
                        of(ModBlocks.CLEAR_HEART_ORCHID.asItem()),
                        of(ModBlocks.MYSTIC_LICORICE.asItem()),
                        of(ModBlocks.SNOW_LOTUS.asItem()),
                        of(ModBlocks.CRIMSON_LINGZHI.asItem())), "阴阳调和方能出高品丹药"), null);
        seekNode("seek_spirit_soil", "seek_alchemy", -2, 1, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModBlocks.SPIRIT_SOIL), List.of("seek_herbs_yinyang"), false, 2,
                List.of("seek_array_types", "craft_jiuzhou_specialties"), null, null);
        seekQuestNode("seek_alchemy_furnace", "seek_alchemy", 2, 1, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModBlocks.ALCHEMY_FURNACE), List.of("seek_herbs_yinyang"), true, 2,
                List.of("seek_six_pills", "seek_spirit_stones"), null, MultiblockDiagram.ALCHEMY_FURNACE_3X3X3);
        seekNode("seek_six_pills", "seek_alchemy", 0, 2, NodeShape.CORE_ROUNDED,
                () -> CultivationPillItem.createStack(ModItems.QI_GATHERING_PILL, 1, PillGrade.SPIRIT, List.of(), 0),
                List.of("seek_alchemy_furnace"), false, 2,
                List.of("seek_pill_digestion", "seek_realm_foundation"),
                showcase("六大基础灵丹", List.of(
                        of(ModItems.QI_GATHERING_PILL),
                        of(ModItems.REJUVENATION_PILL),
                        of(ModItems.BODY_TEMPERING_PILL),
                        of(ModItems.SOUL_NOURISHING_PILL),
                        of(ModItems.HARMONY_PILL),
                        of(ModItems.FOUNDATION_PILL)), "境界决定可炼制的最高丹品"), null);
        seekNode("seek_pill_digestion", "seek_alchemy", 0, 4, NodeShape.LEAF_SQUARE,
                () -> new ItemStack(ModItems.MEDICINAL_DREGS), List.of("seek_six_pills"), false, 2,
                List.of("seek_meditation", "seek_bath_tub", "craft_tea_whisk"), null, null);

        // 卷八 · 符箓真解
        addTab("seek_talisman", CompendiumType.SEEKING_IMMORTALITY, 0xFFFFB84D,
                () -> TalismanItem.createStack(TalismanKind.ELEMENTAL_STRIKE, "fire", PillGrade.EARTH, 90, false));
        seekQuestNode("seek_talisman_prep", "seek_talisman", 0, 0, NodeShape.ROOT_OCTAGON,
                () -> new ItemStack(ModItems.YELLOW_TALISMAN_PAPER), List.of(), true, 2,
                List.of("seek_talisman_draw", "craft_jiuzhou_specialties"),
                showcase("制符文房三宝", List.of(
                        of(ModItems.YELLOW_TALISMAN_PAPER),
                        of(ModItems.CINNABAR_INK),
                        of(ModItems.BRUSH_INKSTONE)), "天然朱砂晶亦可入墨提纯"), null);
        seekQuestNode("seek_talisman_draw", "seek_talisman", 0, 2, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModItems.CINNABAR_INK), List.of("seek_talisman_prep"), false, 2,
                List.of("seek_talisman_kinds", "seek_talisman_inscribe"), null, null);
        seekNode("seek_talisman_kinds", "seek_talisman", -2, 3, NodeShape.CORE_ROUNDED,
                () -> TalismanItem.createStack(TalismanKind.HEART_GUARD_FU, "", PillGrade.HEAVEN, 95, true),
                List.of("seek_talisman_draw"), false, 2,
                List.of("seek_elemental_reactions"), null, null);
        seekNode("seek_talisman_inscribe", "seek_talisman", 2, 3, NodeShape.LEAF_SQUARE,
                () -> TalismanItem.createStack(TalismanKind.SWIFT_STEP_FU, "", PillGrade.HEAVEN, 95, false),
                List.of("seek_talisman_draw"), false, 2,
                List.of("seek_forging_weapons"), null, null);

        // 卷九 · 阵法玄枢
        addTab("seek_formation", CompendiumType.SEEKING_IMMORTALITY, 0xFF5EE8D8,
                () -> new ItemStack(ModBlocks.ARRAY_CORE));
        seekQuestNode("seek_array_brush", "seek_formation", 0, 0, NodeShape.ROOT_OCTAGON,
                () -> new ItemStack(ModItems.SPIRIT_BRUSH), List.of(), true, 2,
                List.of("seek_array_core", "seek_spirit_stones"), null, null);
        seekQuestNode("seek_array_core", "seek_formation", 0, 2, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModBlocks.ARRAY_CORE), List.of("seek_array_brush"), true, 2,
                List.of("seek_array_types"), null, MultiblockDiagram.FORMATION_RING_5X5);
        seekNode("seek_array_types", "seek_formation", -2, 3, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModItems.SPIRIT_STONE), List.of("seek_array_core"), false, 2,
                List.of("seek_spirit_soil", "seek_tribulation"), null, null);
        seekFuture("seek_array_sect", "seek_formation", 2, 3,
                () -> new ItemStack(Items.BEACON), List.of("seek_array_core"),
                List.of("seek_tribulation"));

        // 卷十 · 器道锻兵（含器修重制预留）
        addTab("seek_forging", CompendiumType.SEEKING_IMMORTALITY, 0xFFFF7A4A,
                () -> new ItemStack(ModBlocks.FORGING_ANVIL));
        seekNode("seek_spirit_stones", "seek_forging", -2, 0, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModItems.SPIRIT_STONE), List.of(), true, 2,
                List.of("seek_spirit_roots", "seek_refinery_multiblock"),
                showcase("灵石与灵石袋", List.of(of(ModItems.SPIRIT_STONE), of(ModItems.SPIRIT_STONE_POUCH)), "丹符阵器皆以灵石为引"), null);
        seekQuestNode("seek_refinery_multiblock", "seek_forging", 0, 0, NodeShape.ROOT_OCTAGON,
                () -> new ItemStack(ModBlocks.SPIRIT_SMELTER), List.of(), true, 2,
                List.of("seek_anvil_hammer", "seek_spirit_stones"), null, MultiblockDiagram.SPIRIT_REFINERY_3X3X3);
        seekNode("seek_anvil_hammer", "seek_forging", 0, 2, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModBlocks.FORGING_ANVIL), List.of("seek_refinery_multiblock"), false, 2,
                List.of("seek_forging_weapons"), null, null);
        seekQuestNode("seek_forging_weapons", "seek_forging", -2, 3, NodeShape.CORE_ROUNDED,
                () -> FlyingSwordItem.createStack(ForgingWeaponType.SPIRIT_SABER,
                        new ArtifactData(PillGrade.EARTH, "fire", 88, 3, "", "", 0)),
                List.of("seek_anvil_hammer"), false, 2,
                List.of("seek_sword_way", "seek_talisman_inscribe", "seek_elemental_reactions"),
                showcase("四类灵兵", List.of(
                        of(ModItems.FLYING_SWORD),
                        of(ModItems.SPIRIT_SABER),
                        of(ModItems.SPIRIT_SPEAR),
                        of(ModItems.SPIRIT_HAMMER)), "左键三段连招 · B 键精准弹反"), null);
        seekFuture("seek_artifact_rework", "seek_forging", 2, 3,
                () -> new ItemStack(ModItems.LIGHTNING_WOOD_CORE), List.of("seek_anvil_hammer"),
                List.of("craft_jiuzhou_specialties"));

        // 卷十一 · 九州山海与生灵（含生灵系统未来预留）
        addTab("seek_jiuzhou", CompendiumType.SEEKING_IMMORTALITY, 0xFF8CD68C,
                () -> new ItemStack(ModItems.VEIN_COMPASS));
        seekQuestNode("seek_jiuzhou_map", "seek_jiuzhou", 0, 0, NodeShape.ROOT_OCTAGON,
                () -> new ItemStack(ModItems.VEIN_COMPASS), List.of(), true, 2,
                List.of("seek_azure_cliff_boss", "craft_jiuzhou_specialties"), null, null);
        seekQuestNode("seek_azure_cliff_boss", "seek_jiuzhou", -2, 2, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModItems.AZURE_CLIFF_SWORD_TOKEN), List.of("seek_jiuzhou_map"), false, 2,
                List.of("seek_sword_nurture", "seek_sword_stele"),
                showcase("青崖剑冢遗物", List.of(of(ModItems.VEIN_COMPASS), of(ModItems.AZURE_CLIFF_SWORD_TOKEN)), "循罗盘赴九锁封脉古洞，破阵迎战陆青崖"), null);
        seekFuture("seek_jiuzhou_creatures", "seek_jiuzhou", 2, 2,
                () -> new ItemStack(Items.FEATHER), List.of("seek_jiuzhou_map"),
                List.of("craft_jiuzhou_specialties"));
    }

    // =========================================================================
    // 《仙工开物》 · 八卷九州百艺与雅玩（匠人斜体原话 + 白话实操，预留 NPC 笔札出处）
    // =========================================================================
    private static void registerImmortalCrafts() {
        // 卷一 · 九州风物
        addTab("craft_jiuzhou", CompendiumType.IMMORTAL_CRAFTS, 0xFF72C88E,
                () -> new ItemStack(ModItems.INK_BAMBOO_SAP));
        craftQuestNode("craft_jiuzhou_specialties", "craft_jiuzhou", 0, 0, NodeShape.ROOT_OCTAGON,
                () -> new ItemStack(ModItems.NIGHT_LOTUS_DEW), List.of(), true,
                "compendium.author.wandering_collector", 3,
                List.of("craft_incense_blend", "craft_tea_powders", "craft_kiln_jianzhan", "craft_flower_vase"),
                showcase("九州地域风物", List.of(
                        of(ModItems.CRIMSON_MAPLE_RESIN),
                        of(ModItems.FROST_CRYSTAL_DUST),
                        of(ModItems.CANGMING_IRON_SAND),
                        of(ModItems.INK_BAMBOO_SAP),
                        of(ModItems.NIGHT_LOTUS_DEW),
                        of(ModItems.SUNKEN_GOLD_DUST),
                        of(ModItems.GHOST_LAMP_SPORE),
                        of(ModItems.HUNDRED_FLOWER_HONEY),
                        of(ModItems.JADE_SCALE_FRUIT)), "各州地貌独产，合香点茶窑变皆赖于此"), null);
        craftNode("craft_jiuzhou_honey_fruit", "craft_jiuzhou", -2, 2, NodeShape.LEAF_SQUARE,
                () -> new ItemStack(ModItems.HUNDRED_FLOWER_HONEY), List.of("craft_jiuzhou_specialties"), false,
                "compendium.author.valley_beekeeper", 2,
                List.of("craft_tea_powders", "seek_spirit_soil"),
                showcase("百花谷风物", List.of(of(ModItems.HUNDRED_FLOWER_HONEY), of(ModItems.JADE_SCALE_FRUIT)), "百花蜜可食亦可作强效花肥催熟作物"), null);
        craftNode("craft_jiuzhou_minerals", "craft_jiuzhou", 2, 2, NodeShape.LEAF_SQUARE,
                () -> new ItemStack(ModItems.SUNKEN_GOLD_DUST), List.of("craft_jiuzhou_specialties"), false,
                "compendium.author.desert_panhandler", 2,
                List.of("craft_kiln_jianzhan", "craft_kiln_vase", "seek_artifact_rework"),
                showcase("金石奇材", List.of(
                        of(ModItems.CANGMING_IRON_SAND),
                        of(ModItems.SUNKEN_GOLD_DUST),
                        of(ModItems.NATURAL_CINNABAR),
                        of(ModItems.LIGHTNING_WOOD_CORE)), "沉沙金屑与玄铁砂乃窑变珍釉"), null);

        // 卷二 · 窑火瓷艺
        addTab("craft_kiln", CompendiumType.IMMORTAL_CRAFTS, 0xFFE68A48,
                () -> new ItemStack(ModBlocks.CERAMIC_KILN));
        craftQuestNode("craft_kiln_build", "craft_kiln", 0, 0, NodeShape.ROOT_OCTAGON,
                () -> new ItemStack(ModBlocks.CERAMIC_KILN), List.of(), true,
                "compendium.author.old_kiln_master", 2,
                List.of("craft_kiln_jianzhan", "craft_kiln_burner", "craft_kiln_vase", "craft_roof_tiles"),
                null, MultiblockDiagram.CERAMIC_KILN_3X3X3);
        craftQuestNode("craft_kiln_jianzhan", "craft_kiln", -2, 2, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModItems.JIANZHAN_YOBEN), List.of("craft_kiln_build"), false,
                "compendium.author.old_kiln_master", 2,
                List.of("craft_tea_whisk", "craft_jiuzhou_minerals"),
                kiln("曜变金毫盏窑变配方", of(ModItems.UNFIRED_JIANZHAN), of(ModItems.SUNKEN_GOLD_DUST),
                        "武火 ≥1100°C", of(ModItems.JIANZHAN_YOBEN), 1), null);
        craftNode("craft_kiln_burner", "craft_kiln", 0, 2, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModBlocks.XUANDE_SEAL_BURNER), List.of("craft_kiln_build"), false,
                "compendium.author.bronze_caster", 2,
                List.of("craft_incense_seal"),
                kiln("宣德篆香炉烧造配方", of(ModItems.UNFIRED_SEAL_BURNER), null,
                        "中火 ≥850°C", of(ModBlocks.XUANDE_SEAL_BURNER.asItem()), 1), null);
        craftQuestNode("craft_kiln_vase", "craft_kiln", 2, 2, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModBlocks.KINTSUGI_VASE), List.of("craft_kiln_build"), false,
                "compendium.author.celadon_potter", 2,
                List.of("craft_flower_vase", "craft_jiuzhou_minerals"),
                kiln("金缮梅瓶窑变配方", of(ModItems.UNFIRED_VASE), of(ModItems.SUNKEN_GOLD_DUST),
                        "中/武火 ≥1040°C", of(ModBlocks.KINTSUGI_VASE.asItem()), 1), null);

        // 卷三 · 合香篆烟
        addTab("craft_incense", CompendiumType.IMMORTAL_CRAFTS, 0xFFD99E52,
                () -> new ItemStack(ModItems.INCENSE_SEAL_MOLD));
        craftQuestNode("craft_incense_blend", "craft_incense", 0, 0, NodeShape.ROOT_OCTAGON,
                () -> new ItemStack(ModItems.CYPRESS_INCENSE_POWDER), List.of(), true,
                "compendium.author.incense_blending_lady", 2,
                List.of("craft_incense_seal", "craft_jiuzhou_specialties"),
                showcase("四色合香粉", List.of(
                        of(ModItems.CYPRESS_INCENSE_POWDER),
                        of(ModItems.MAPLE_INCENSE_POWDER),
                        of(ModItems.LOTUS_INCENSE_POWDER),
                        of(ModItems.GHOST_INCENSE_POWDER)), "熏柏木、熏枫脂配九州露孢研细成粉"), null);
        craftQuestNode("craft_incense_seal", "craft_incense", -2, 2, NodeShape.CORE_ROUNDED,
                () -> SealIncenseItem.createStack(IncensePattern.LOTUS, IncenseScent.LOTUS, 3),
                List.of("craft_incense_blend"), false,
                "compendium.author.incense_blending_lady", 2,
                List.of("craft_kiln_burner"),
                crafting("香篆压印模", List.of(
                        empty(), of(Items.GOLD_INGOT), empty(),
                        of(Items.GOLD_INGOT), of(Items.COPPER_INGOT), of(Items.GOLD_INGOT),
                        empty(), of(Items.GOLD_INGOT), empty()
                ), of(ModItems.INCENSE_SEAL_MOLD), 1), null);
        craftNode("craft_bronze_burner", "craft_incense", 2, 2, NodeShape.LEAF_SQUARE,
                () -> new ItemStack(ModBlocks.BRONZE_INCENSE_BURNER), List.of("craft_incense_blend"), true,
                "compendium.author.bronze_caster", 1,
                List.of("seek_cushion"),
                showcase("青铜三足香炉", List.of(of(ModBlocks.BRONZE_INCENSE_BURNER.asItem()), of(ModItems.DESK_INCENSE)), "传统三炷长线香清供"), null);

        // 卷四 · 烹茶百戏
        addTab("craft_tea", CompendiumType.IMMORTAL_CRAFTS, 0xFF8AD478,
                () -> new ItemStack(ModItems.BAMBOO_TEA_WHISK));
        craftQuestNode("craft_tea_powders", "craft_tea", 0, 0, NodeShape.ROOT_OCTAGON,
                () -> new ItemStack(ModItems.BAMBOO_TEA_POWDER), List.of(), true,
                "compendium.author.bamboo_tea_scholar", 2,
                List.of("craft_tea_whisk", "craft_jiuzhou_specialties"),
                showcase("四味九州茶末", List.of(
                        of(ModItems.BAMBOO_TEA_POWDER),
                        of(ModItems.LOTUS_TEA_POWDER),
                        of(ModItems.HONEY_TEA_POWDER),
                        of(ModItems.FROST_TEA_POWDER)), "墨竹沥、夜荷露、百花蜜与玄冰晶屑研茶"), null);
        craftQuestNode("craft_tea_whisk", "craft_tea", 0, 2, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModItems.BAMBOO_TEA_WHISK), List.of("craft_tea_powders"), true,
                "compendium.author.bamboo_tea_scholar", 2,
                List.of("craft_kiln_jianzhan", "craft_tea_display", "seek_pill_digestion"),
                crafting("青竹茶筅", List.of(
                        empty(), of(ModBlocks.JADE_BAMBOO.asItem()), empty(),
                        of(ModBlocks.JADE_BAMBOO.asItem()), of(Items.STRING), of(ModBlocks.JADE_BAMBOO.asItem()),
                        empty(), of(ModItems.INK_BAMBOO_SAP), empty()
                ), of(ModItems.BAMBOO_TEA_WHISK), 1), null);
        craftNode("craft_tea_display", "craft_tea", 2, 2, NodeShape.LEAF_SQUARE,
                () -> WhiskedTeaBowlItem.createStack(new WhiskedTeaData("yoben", "bamboo_dew", 3, WhiskedTeaData.BLANK_ART)),
                List.of("craft_tea_whisk"), false,
                "compendium.author.bamboo_tea_scholar", 2,
                List.of("craft_table_ornaments"), null, null);

        // 卷五 · 雅室插花
        addTab("craft_vase", CompendiumType.IMMORTAL_CRAFTS, 0xFF7AD2C2,
                () -> new ItemStack(ModBlocks.CELADON_VASE));
        craftQuestNode("craft_flower_vase", "craft_vase", 0, 0, NodeShape.ROOT_OCTAGON,
                () -> new ItemStack(ModBlocks.CELADON_VASE), List.of(), true,
                "compendium.author.florist_aunt", 2,
                List.of("craft_kiln_vase", "craft_vase_luminous", "craft_jiuzhou_specialties"),
                crafting("玉节竹花筒", List.of(
                        of(ModBlocks.JADE_BAMBOO.asItem()), empty(), of(ModBlocks.JADE_BAMBOO.asItem()),
                        of(ModBlocks.JADE_BAMBOO.asItem()), of(ModItems.INK_BAMBOO_SAP), of(ModBlocks.JADE_BAMBOO.asItem()),
                        empty(), of(ModBlocks.JADE_BAMBOO.asItem()), empty()
                ), of(ModBlocks.JADE_BAMBOO_VASE.asItem()), 1), null);
        craftNode("craft_vase_luminous", "craft_vase", 0, 2, NodeShape.LEAF_SQUARE,
                () -> new ItemStack(ModBlocks.NIGHT_GLOW_LOTUS), List.of("craft_flower_vase"), false,
                "compendium.author.florist_aunt", 1,
                List.of("craft_jiuzhou_specialties"),
                showcase("微光清供花草", List.of(
                        of(ModBlocks.NIGHT_GLOW_LOTUS.asItem()),
                        of(ModBlocks.GHOST_LAMP_MUSHROOM.asItem()),
                        of(ModBlocks.SNOW_LOTUS.asItem()),
                        of(ModBlocks.SPIRIT_LOTUS.asItem())), "入瓶即可化作案头清辉柔灯"), null);

        // 卷六 · 雅乐清供
        addTab("craft_music_decor", CompendiumType.IMMORTAL_CRAFTS, 0xFFE6A870,
                () -> GuqinItem.createStack(new ArtifactData(PillGrade.HEAVEN, "wood", 92, 4, "", "", 0)));
        craftQuestNode("craft_artisan_instruments", "craft_music_decor", 0, 0, NodeShape.ROOT_OCTAGON,
                () -> GuqinItem.createStack(new ArtifactData(PillGrade.SPIRIT, "wood", 88, 3, "", "", 0)),
                List.of(), true, "compendium.author.luthier_master", 2,
                List.of("craft_table_ornaments"),
                showcase("雅乐三器", List.of(
                        of(ModBlocks.GUQIN.asItem()),
                        of(ModItems.JADE_FLUTE),
                        of(ModItems.SPIRIT_FAN)), "刻刀架百工手制，抚奏可生仙音"), null);
        craftQuestNode("craft_table_ornaments", "craft_music_decor", -2, 2, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModBlocks.WOODEN_TABLE), List.of("craft_artisan_instruments"), true,
                "compendium.author.woodworker", 2,
                List.of("craft_tea_display", "craft_flower_vase"),
                showcase("文房四象限摆件", List.of(
                        of(ModBlocks.WOODEN_TABLE.asItem()),
                        of(ModItems.DESK_INCENSE),
                        of(ModItems.TEA_CUP),
                        of(ModItems.SCROLL_STACK),
                        of(ModItems.BRUSH_INKSTONE),
                        of(ModItems.CARVING_KIT)), "同一张木案可自由摆四件雅物并旋向"), null);
        craftNode("craft_jiuzhou_scenic", "craft_music_decor", 2, 2, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModBlocks.BAMBOO_SHISHI_ODOSHI), List.of("craft_artisan_instruments"), false,
                "compendium.author.garden_artisan", 2,
                List.of("craft_jiuzhou_specialties"),
                showcase("九州庭院风物小景", List.of(
                        of(ModBlocks.BAMBOO_SHISHI_ODOSHI.asItem()),
                        of(ModBlocks.FROST_ICE_LANTERN.asItem()),
                        of(ModBlocks.MIST_DISPELLING_LANTERN.asItem()),
                        of(ModBlocks.EAVE_WIND_CHIME.asItem())), "兼顾雅观与实用庭院妙趣"), null);

        // 卷七 · 酿造营造
        addTab("craft_brew_build", CompendiumType.IMMORTAL_CRAFTS, 0xFF7CB8E0,
                () -> new ItemStack(ModBlocks.CYAN_FLYING_EAVE));
        craftQuestNode("craft_brewing_jar", "craft_brew_build", -2, 0, NodeShape.CORE_ROUNDED,
                () -> new ItemStack(ModBlocks.BREWING_JAR), List.of(), true,
                "compendium.author.old_brewer", 2,
                List.of("craft_wine_gourd", "craft_kiln_build", "seek_sword_intents", "seek_body_temper"),
                kiln("灵酿酒坛窑烧配方", of(Items.CLAY), of(ModItems.CANGMING_IRON_SAND),
                        "中火 ≥850°C", of(ModBlocks.BREWING_JAR.asItem()), 1), null);
        craftNode("craft_wine_gourd", "craft_brew_build", -2, 2, NodeShape.LEAF_SQUARE,
                () -> SpiritWineGourdItem.createStack(SpiritWineType.PEACH_BLOSSOM, PillGrade.SPIRIT, 8),
                List.of("craft_brewing_jar"), false,
                "compendium.author.old_brewer", 2,
                List.of("craft_brewing_jar"), null, null);
        craftQuestNode("craft_roof_tiles", "craft_brew_build", 2, 0, NodeShape.ROOT_OCTAGON,
                () -> new ItemStack(ModBlocks.JADE_FLYING_EAVE), List.of(), true,
                "compendium.author.master_architect", 2,
                List.of("craft_kiln_build"),
                showcase("古建真瓦与构件", List.of(
                        of(ModBlocks.CYAN_ROOF_TILES.asItem()),
                        of(ModBlocks.JADE_GLAZED_TILES.asItem()),
                        of(ModBlocks.GOLD_GLAZED_TILES.asItem()),
                        of(ModBlocks.CYAN_FLYING_EAVE.asItem()),
                        of(ModBlocks.GOLD_ROOF_FINIAL.asItem()),
                        of(ModBlocks.ANTIQUE_SCREEN.asItem())), "入古窑可批量高产青瓦与琉璃瓦"), null);

        // 卷八 · 百工遗珍（未来匠作扩展预留卷！）
        addTab("craft_future_arts", CompendiumType.IMMORTAL_CRAFTS, 0xFFB89AE8,
                () -> new ItemStack(Items.PAINTING));
        craftFuture("craft_future_painting", "craft_future_arts", -2, 0,
                () -> new ItemStack(Items.PAINTING), List.of(), "compendium.author.unmet_artisan");
        craftFuture("craft_future_tailoring", "craft_future_arts", 2, 0,
                () -> new ItemStack(Items.LOOM), List.of(), "compendium.author.unmet_artisan");
        craftFuture("craft_future_cuisine", "craft_future_arts", -2, 2,
                () -> new ItemStack(Items.BOWL), List.of(), "compendium.author.unmet_artisan");
        craftFuture("craft_future_garden_mech", "craft_future_arts", 2, 2,
                () -> new ItemStack(Items.WATER_BUCKET), List.of(), "compendium.author.unmet_artisan");
    }
}
