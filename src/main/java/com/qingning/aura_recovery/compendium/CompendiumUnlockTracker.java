package com.qingning.aura_recovery.compendium;

import com.qingning.aura_recovery.alchemy.HerbTrait;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.body.BodyData;
import com.qingning.aura_recovery.body.BodyRealm;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.cultivation.SeaOfConsciousness;
import com.qingning.aura_recovery.cultivation.SubRealm;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.item.custom.CultivationPillItem;
import com.qingning.aura_recovery.item.custom.FlyingSwordItem;
import com.qingning.aura_recovery.item.custom.MusicalArtifactItem;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import com.qingning.aura_recovery.item.custom.TalismanItem;
import com.qingning.aura_recovery.item.custom.TechniqueJadeSlipItem;
import com.qingning.aura_recovery.sword.SwordData;
import com.qingning.aura_recovery.sword.SwordHeartRealm;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * 双书渐进探索追踪器：
 * 初入世界自动赠书，并随玩家修行历练、境界突破与背包新获器物/九州风物自动点亮对应星图篇章。
 */
public final class CompendiumUnlockTracker {

    private CompendiumUnlockTracker() {
    }

    public static void ensureStarterBooks(ServerPlayerEntity player) {
        if (CompendiumData.starterBooksGranted(player)) {
            return;
        }
        CompendiumData.setStarterBooksGranted(player, true);
        giveIfMissing(player, ModItems.SEEKING_IMMORTALITY_TOME);
        giveIfMissing(player, ModItems.IMMORTAL_CRAFTS_COMPENDIUM);
    }

    private static void giveIfMissing(ServerPlayerEntity player, Item bookItem) {
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            if (inv.getStack(i).isOf(bookItem)) {
                return;
            }
        }
        if (player.getOffHandStack().isOf(bookItem)) {
            return;
        }
        ItemStack stack = new ItemStack(bookItem, 1);
        if (!inv.insertStack(stack)) {
            player.dropItem(stack, false);
        }
    }

    public static void checkMilestones(ServerPlayerEntity player) {
        ensureStarterBooks(player);

        CultivationStage stage = CultivationData.stage(player);
        int soulStage = CultivationData.remnantSoulStage(player);

        // ==================== 《寻仙复道》书内阶段性探索任务 ====================
        // 1. 【凡尘初醒】去任意山峰/丘陵类群系逛逛，亲身确认山间的舒坦感
        if (!CompendiumData.isQuestCompleted(player, "seek_mortal_dust") && isInMountainBiome(player)) {
            CompendiumData.completeQuest(player, "seek_mortal_dust");
            CompendiumData.unlockNode(player, "seek_dao_stele", true);
        }

        // ==================== 《寻仙复道》修行里程碑 ====================
        if (soulStage >= 1) {
            CompendiumData.unlockNode(player, "seek_jade_pendant", false);
        }
        if (soulStage >= 2) {
            CompendiumData.unlockNode(player, "seek_jade_pendant", true);
            CompendiumData.completeQuest(player, "seek_jade_pendant");
            CompendiumData.unlockNode(player, "seek_remnant_soul", false);
        }
        if (stage.ordinal() >= CultivationStage.QI_REFINING.ordinal()) {
            CompendiumData.completeQuest(player, "seek_mortal_dust");
            CompendiumData.unlockNode(player, "seek_dao_stele", true);
            CompendiumData.completeQuest(player, "seek_dao_stele");
            CompendiumData.unlockNode(player, "seek_spirit_roots", false);
            CompendiumData.unlockNode(player, "seek_realm_body", false);
            CompendiumData.unlockNode(player, "seek_meditation", false);
            CompendiumData.unlockNode(player, "seek_realm_qi", false);
            CompendiumData.unlockNode(player, "seek_active_skill", false);
            CompendiumData.unlockNode(player, "seek_elemental_reactions", false);
            CompendiumData.unlockNode(player, "seek_shen_shi", false);
            CompendiumData.unlockNode(player, "seek_freecam", false);
            CompendiumData.unlockNode(player, "seek_sword_flight", false);
        }
        if (stage.ordinal() > CultivationStage.QI_REFINING.ordinal()
                || (stage == CultivationStage.QI_REFINING
                && CultivationData.subRealm(player).ordinal() >= SubRealm.MIDDLE.ordinal())) {
            CompendiumData.completeQuest(player, "seek_realm_qi");
            CompendiumData.completeQuest(player, "seek_shen_shi");
        }
        if (stage.ordinal() >= CultivationStage.FOUNDATION_ESTABLISHMENT.ordinal()) {
            CompendiumData.unlockNode(player, "seek_realm_foundation", false);
            CompendiumData.completeQuest(player, "seek_realm_foundation");
            CompendiumData.unlockNode(player, "seek_tribulation", false);
            CompendiumData.unlockNode(player, "seek_sea_dimension", false);
        }
        if (SeaOfConsciousness.isInside(player)) {
            CompendiumData.unlockNode(player, "seek_sea_dimension", false);
            CompendiumData.completeQuest(player, "seek_shen_shi");
            CompendiumData.completeQuest(player, "seek_sea_dimension");
        }
        if (!CultivationData.techniques(player).isEmpty()) {
            CompendiumData.unlockNode(player, "seek_jade_slips", false);
            CompendiumData.completeQuest(player, "seek_jade_slips");
            CompendiumData.unlockNode(player, "seek_mastery", false);
        }

        // 剑道与体道
        SwordHeartRealm swordRealm = SwordData.realm(player);
        if (swordRealm.ordinal() >= SwordHeartRealm.GLIMPSE.ordinal() || SwordData.swordHeartXp(player) > 0) {
            CompendiumData.completeQuest(player, "seek_sword_way");
            CompendiumData.unlockNode(player, "seek_sword_heart", false);
            CompendiumData.unlockNode(player, "seek_sword_nurture", false);
        }
        if (SwordData.unlockedIntents(player).size() > 1) {
            CompendiumData.unlockNode(player, "seek_sword_stele", false);
            CompendiumData.completeQuest(player, "seek_sword_stele");
            CompendiumData.unlockNode(player, "seek_sword_intents", false);
        }
        if (swordRealm.ordinal() >= SwordHeartRealm.IMMACULATE.ordinal()) {
            CompendiumData.unlockNode(player, "seek_myriad_swords", false);
        }

        BodyRealm bodyRealm = BodyData.realm(player);
        if (bodyRealm.ordinal() >= BodyRealm.IRON_SKIN.ordinal() || BodyData.bodyXp(player) > 0) {
            CompendiumData.unlockNode(player, "seek_body_temper", false);
            CompendiumData.completeQuest(player, "seek_body_temper");
        }
        if (bodyRealm.ordinal() >= BodyRealm.IRON_SKIN.ordinal()) {
            CompendiumData.completeQuest(player, "seek_bath_tub");
        }
        if (bodyRealm.ordinal() >= BodyRealm.BONE_RESONANCE.ordinal()) {
            CompendiumData.unlockNode(player, "seek_body_fist", false);
            CompendiumData.unlockNode(player, "seek_body_quake", false);
        }

        // ==================== 背包器物触发双书点亮与探索任务完成 ====================
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (s.isEmpty()) continue;
            Item item = s.getItem();

            // 《寻仙复道》丹符阵器与遗迹
            if (item == ModItems.CRACKED_JADE_PENDANT) {
                CompendiumData.unlockNode(player, "seek_jade_pendant", false);
            } else if (item instanceof TechniqueJadeSlipItem) {
                CompendiumData.unlockNode(player, "seek_jade_slips", false);
            } else if (item == ModBlocks.MEDITATION_CUSHION.asItem()) {
                CompendiumData.unlockNode(player, "seek_cushion", false);
            } else if (item == ModBlocks.MEDICINAL_BATH_TUB.asItem()) {
                CompendiumData.completeQuest(player, "seek_bath_tub");
            } else if (item == ModItems.VEIN_COMPASS) {
                CompendiumData.completeQuest(player, "seek_jiuzhou_map");
                CompendiumData.unlockNode(player, "seek_azure_cliff_boss", false);
            } else if (item == ModItems.AZURE_CLIFF_SWORD_TOKEN) {
                CompendiumData.completeQuest(player, "seek_jiuzhou_map");
                CompendiumData.unlockNode(player, "seek_azure_cliff_boss", false);
                CompendiumData.completeQuest(player, "seek_azure_cliff_boss");
            } else if (HerbTrait.isHerb(s)) {
                CompendiumData.completeQuest(player, "seek_herbs_yinyang");
                CompendiumData.unlockNode(player, "seek_spirit_soil", false);
            } else if (item == ModBlocks.SPIRIT_SOIL.asItem()) {
                CompendiumData.unlockNode(player, "seek_spirit_soil", false);
            } else if (item == ModBlocks.ALCHEMY_FURNACE.asItem()) {
                CompendiumData.completeQuest(player, "seek_alchemy_furnace");
            } else if (item instanceof CultivationPillItem) {
                CompendiumData.completeQuest(player, "seek_alchemy_furnace");
                CompendiumData.unlockNode(player, "seek_six_pills", false);
                CompendiumData.unlockNode(player, "seek_pill_digestion", false);
            } else if (item == ModItems.MEDICINAL_DREGS) {
                CompendiumData.unlockNode(player, "seek_six_pills", false);
                CompendiumData.unlockNode(player, "seek_pill_digestion", false);
            } else if (item == ModItems.YELLOW_TALISMAN_PAPER || item == ModItems.CINNABAR_INK || item == ModItems.BRUSH_INKSTONE) {
                CompendiumData.completeQuest(player, "seek_talisman_prep");
                CompendiumData.unlockNode(player, "seek_talisman_draw", false);
            } else if (item instanceof TalismanItem) {
                CompendiumData.completeQuest(player, "seek_talisman_prep");
                CompendiumData.unlockNode(player, "seek_talisman_draw", false);
                CompendiumData.completeQuest(player, "seek_talisman_draw");
                CompendiumData.unlockNode(player, "seek_talisman_kinds", false);
                CompendiumData.unlockNode(player, "seek_talisman_inscribe", false);
            } else if (item == ModBlocks.ARRAY_CORE.asItem() || item == ModItems.SPIRIT_BRUSH) {
                CompendiumData.completeQuest(player, "seek_array_brush");
                CompendiumData.unlockNode(player, "seek_array_types", false);
            } else if (item == ModBlocks.FORGING_ANVIL.asItem() || item == ModItems.REFINING_HAMMER) {
                CompendiumData.unlockNode(player, "seek_anvil_hammer", false);
            } else if (item == ModItems.HOT_SPIRIT_BLANK) {
                CompendiumData.completeQuest(player, "seek_refinery_multiblock");
                CompendiumData.unlockNode(player, "seek_anvil_hammer", false);
            } else if (item instanceof FlyingSwordItem) {
                CompendiumData.completeQuest(player, "seek_refinery_multiblock");
                CompendiumData.unlockNode(player, "seek_anvil_hammer", false);
                CompendiumData.unlockNode(player, "seek_forging_weapons", false);
                CompendiumData.completeQuest(player, "seek_forging_weapons");
                CompendiumData.unlockNode(player, "seek_sword_flight", false);
            } else if (item instanceof SpiritStoneItem || item == ModItems.SPIRIT_STONE_POUCH) {
                CompendiumData.unlockNode(player, "seek_spirit_stones", false);
                if (stage != CultivationStage.MORTAL) {
                    CompendiumData.completeQuest(player, "seek_spirit_roots");
                }
            }

            // 《仙工开物》风物、窑火、合香、点茶、插花、雅乐与营造
            if (item == ModItems.CRIMSON_MAPLE_RESIN || item == ModItems.FROST_CRYSTAL_DUST
                    || item == ModItems.CANGMING_IRON_SAND || item == ModItems.INK_BAMBOO_SAP
                    || item == ModItems.NIGHT_LOTUS_DEW || item == ModItems.SUNKEN_GOLD_DUST
                    || item == ModItems.GHOST_LAMP_SPORE || item == ModItems.HUNDRED_FLOWER_HONEY
                    || item == ModItems.JADE_SCALE_FRUIT || item == ModItems.NATURAL_CINNABAR
                    || item == ModItems.LIGHTNING_WOOD_CORE) {
                CompendiumData.completeQuest(player, "craft_jiuzhou_specialties");
            }

            if (item == ModItems.HUNDRED_FLOWER_HONEY || item == ModItems.JADE_SCALE_FRUIT) {
                CompendiumData.unlockNode(player, "craft_jiuzhou_honey_fruit", false);
            } else if (item == ModItems.SUNKEN_GOLD_DUST || item == ModItems.CANGMING_IRON_SAND
                    || item == ModItems.NATURAL_CINNABAR || item == ModItems.LIGHTNING_WOOD_CORE) {
                CompendiumData.unlockNode(player, "craft_jiuzhou_minerals", false);
            } else if (item == ModItems.UNFIRED_JIANZHAN) {
                CompendiumData.unlockNode(player, "craft_kiln_jianzhan", false);
            } else if (item == ModItems.JIANZHAN_BLACK || item == ModItems.JIANZHAN_HARE_FUR || item == ModItems.JIANZHAN_YOBEN) {
                CompendiumData.completeQuest(player, "craft_kiln_build");
                CompendiumData.unlockNode(player, "craft_kiln_jianzhan", false);
                CompendiumData.completeQuest(player, "craft_kiln_jianzhan");
            } else if (item == ModItems.UNFIRED_SEAL_BURNER) {
                CompendiumData.unlockNode(player, "craft_kiln_burner", false);
            } else if (item == ModBlocks.XUANDE_SEAL_BURNER.asItem()) {
                CompendiumData.completeQuest(player, "craft_kiln_build");
                CompendiumData.unlockNode(player, "craft_kiln_burner", false);
            } else if (item == ModItems.UNFIRED_VASE) {
                CompendiumData.unlockNode(player, "craft_kiln_vase", false);
            } else if (item == ModBlocks.CELADON_VASE.asItem() || item == ModBlocks.KINTSUGI_VASE.asItem()) {
                CompendiumData.completeQuest(player, "craft_kiln_build");
                CompendiumData.unlockNode(player, "craft_kiln_vase", false);
                CompendiumData.completeQuest(player, "craft_kiln_vase");
                CompendiumData.completeQuest(player, "craft_flower_vase");
            } else if (item == ModItems.CYPRESS_INCENSE_POWDER || item == ModItems.MAPLE_INCENSE_POWDER
                    || item == ModItems.LOTUS_INCENSE_POWDER || item == ModItems.GHOST_INCENSE_POWDER) {
                CompendiumData.completeQuest(player, "craft_incense_blend");
                CompendiumData.unlockNode(player, "craft_incense_seal", false);
            } else if (item == ModItems.INCENSE_SEAL_MOLD) {
                CompendiumData.unlockNode(player, "craft_incense_seal", false);
            } else if (item == ModItems.SEAL_INCENSE) {
                CompendiumData.unlockNode(player, "craft_incense_seal", false);
                CompendiumData.completeQuest(player, "craft_incense_seal");
            } else if (item == ModItems.BAMBOO_TEA_POWDER || item == ModItems.LOTUS_TEA_POWDER
                    || item == ModItems.HONEY_TEA_POWDER || item == ModItems.FROST_TEA_POWDER) {
                CompendiumData.completeQuest(player, "craft_tea_powders");
            } else if (item == ModItems.BAMBOO_TEA_WHISK) {
                CompendiumData.unlockNode(player, "craft_tea_display", false);
            } else if (item == ModItems.WHISKED_TEA_BOWL) {
                CompendiumData.completeQuest(player, "craft_tea_whisk");
                CompendiumData.unlockNode(player, "craft_tea_display", false);
            } else if (item == ModBlocks.JADE_BAMBOO_VASE.asItem()) {
                CompendiumData.completeQuest(player, "craft_flower_vase");
                CompendiumData.unlockNode(player, "craft_vase_luminous", false);
            } else if (item == ModBlocks.NIGHT_GLOW_LOTUS.asItem() || item == ModBlocks.GHOST_LAMP_MUSHROOM.asItem()) {
                CompendiumData.unlockNode(player, "craft_vase_luminous", false);
            } else if (item == ModBlocks.BAMBOO_SHISHI_ODOSHI.asItem() || item == ModBlocks.FROST_ICE_LANTERN.asItem()
                    || item == ModBlocks.MIST_DISPELLING_LANTERN.asItem() || item == ModBlocks.EAVE_WIND_CHIME.asItem()) {
                CompendiumData.unlockNode(player, "craft_jiuzhou_scenic", false);
            } else if (item == ModItems.SPIRIT_WINE_GOURD || item == ModBlocks.BREWING_JAR.asItem()) {
                CompendiumData.completeQuest(player, "craft_brewing_jar");
                CompendiumData.unlockNode(player, "craft_wine_gourd", false);
            } else if (item instanceof MusicalArtifactItem || item == ModBlocks.GUQIN.asItem() || item == ModItems.SPIRIT_FAN) {
                CompendiumData.unlockNode(player, "craft_artisan_instruments", false);
                CompendiumData.completeQuest(player, "craft_artisan_instruments");
            } else if (item == ModBlocks.WOODEN_TABLE.asItem() || item == ModItems.DESK_INCENSE
                    || item == ModItems.TEA_CUP || item == ModItems.SCROLL_STACK || item == ModItems.CARVING_KIT) {
                CompendiumData.completeQuest(player, "craft_table_ornaments");
            } else if (item == ModBlocks.CYAN_ROOF_TILES.asItem() || item == ModBlocks.JADE_GLAZED_TILES.asItem()
                    || item == ModBlocks.GOLD_GLAZED_TILES.asItem() || item == ModBlocks.CYAN_ROOF_TILE_SHEET.asItem()
                    || item == ModBlocks.JADE_GLAZED_TILE_SHEET.asItem() || item == ModBlocks.GOLD_GLAZED_TILE_SHEET.asItem()
                    || item == ModBlocks.CYAN_SLOPED_ROOF_TILE.asItem() || item == ModBlocks.JADE_SLOPED_ROOF_TILE.asItem()
                    || item == ModBlocks.GOLD_SLOPED_ROOF_TILE.asItem() || item == ModBlocks.CYAN_FLYING_EAVE.asItem()
                    || item == ModBlocks.JADE_FLYING_EAVE.asItem() || item == ModBlocks.GOLD_FLYING_EAVE.asItem()
                    || item == ModBlocks.CYAN_ROOF_RIDGE.asItem() || item == ModBlocks.JADE_ROOF_RIDGE.asItem()
                    || item == ModBlocks.GOLD_ROOF_RIDGE.asItem() || item == ModBlocks.CYAN_ROOF_FINIAL.asItem()
                    || item == ModBlocks.JADE_ROOF_FINIAL.asItem() || item == ModBlocks.GOLD_ROOF_FINIAL.asItem()) {
                CompendiumData.completeQuest(player, "craft_roof_tiles");
            }
        }
    }

    /** 检索当前是否身处任意山地/峰峦/丘陵群系（含原版山类标签与九州各山地群系）。 */
    private static boolean isInMountainBiome(ServerPlayerEntity player) {
        var biomeEntry = player.getEntityWorld().getBiome(player.getBlockPos());
        if (biomeEntry.isIn(net.minecraft.registry.tag.BiomeTags.IS_MOUNTAIN)
                || biomeEntry.isIn(net.minecraft.registry.tag.BiomeTags.IS_HILL)) {
            return true;
        }
        return biomeEntry.getKey().map(key -> {
            String path = key.getValue().getPath();
            return path.contains("peak")
                    || path.contains("mountain")
                    || path.contains("hill")
                    || path.contains("cliff")
                    || path.contains("slope")
                    || path.contains("grove")
                    || path.contains("meadow")
                    || path.contains("danxia")
                    || path.contains("cangming")
                    || path.contains("tao_yuan");
        }).orElse(false);
    }
}
