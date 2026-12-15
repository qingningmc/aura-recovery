package com.qingning.aura_recovery.npc;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.world.biome.ModBiomes;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;
import net.minecraft.world.biome.Biome;

import java.util.function.Supplier;

/**
 * 九州六大常驻匠人档案（真名、外号、专攻百艺、归属州域、YSM 规范 `.geo.json` 路径与特色交换物）。
 */
public enum ArtisanProfile {
    CHAI_YAN(
            "chai_yan",
            "柴砚",
            "柴窑头 · 丹霞瓷匠",
            "老柴",
            ModBiomes.DANXIA_CRIMSON_PEAKS,
            "丹霞赤峰",
            "窑火瓷艺",
            "craft_kiln_build",
            () -> Items.EMERALD, 3,
            () -> ModBlocks.KILN_BRICK.asItem(), 8,
            0xFFB8543A, 0xFF3E2D28
    ),
    SU_WANQING(
            "su_wanqing",
            "苏晚晴",
            "苏香娘 · 幽雾合香师",
            "苏香娘",
            ModBiomes.YOUWU_MIST_CYPRESS,
            "幽雾古柏林",
            "合香篆烟",
            "craft_incense_art",
            () -> Items.EMERALD, 4,
            () -> ModBlocks.XUANDE_SEAL_BURNER.asItem(), 1,
            0xFF6B5386, 0xFFE6DCC8
    ),
    XIE_XINGZHOU(
            "xie_xingzhou",
            "谢行舟",
            "竹下客 · 幽篁点茶师",
            "竹下客",
            ModBiomes.MISTY_BAMBOO_WOODS,
            "幽篁古林",
            "烹茶百戏",
            "craft_tea_art",
            () -> Items.EMERALD, 3,
            () -> ModItems.BAMBOO_TEA_WHISK, 1,
            0xFF3E7A5E, 0xFFE8E4D4
    ),
    LIN_SHUYING(
            "lin_shuying",
            "林疏影",
            "花婆婆 · 桃源花艺师",
            "花婆婆",
            ModBiomes.TAO_YUAN,
            "桃源",
            "雅室插花",
            "craft_flower_art",
            () -> Items.EMERALD, 4,
            () -> ModBlocks.CELADON_VASE.asItem(), 1,
            0xFFD47B92, 0xFF5A7860
    ),
    DUAN_CHANGFENG(
            "duan_changfeng",
            "段长风",
            "段半坛 · 沧溟酿酒师",
            "段半坛",
            ModBiomes.CANGMING_PINE_SEA,
            "沧溟松涛",
            "酿造酒作",
            "craft_brewing",
            () -> Items.EMERALD, 5,
            () -> ModItems.SPIRIT_WINE_GOURD, 1,
            0xFFA86A32, 0xFF2F4252
    ),
    SHEN_ZHUO(
            "shen_zhuo",
            "沈拙",
            "沈木头 · 云梦琴木匠",
            "沈木头",
            ModBiomes.YUNMENG_MIST_MARSH,
            "云梦烟泽",
            "雅乐营造",
            "craft_music_art",
            () -> Items.EMERALD, 6,
            () -> ModBlocks.GUQIN.asItem(), 1,
            0xFF426A7E, 0xFF5D4634
    );

    private final String id;
    private final String realName;
    private final String title;
    private final String nickname;
    private final RegistryKey<Biome> homeBiome;
    private final String homeProvinceName;
    private final String craftName;
    private final String compendiumNodeId;
    private final Supplier<Item> tradeCostItem;
    private final int tradeCostCount;
    private final Supplier<Item> tradeGiveItem;
    private final int tradeGiveCount;
    private final int primaryColor;
    private final int secondaryColor;

    ArtisanProfile(String id, String realName, String title, String nickname,
                   RegistryKey<Biome> homeBiome, String homeProvinceName,
                   String craftName, String compendiumNodeId,
                   Supplier<Item> tradeCostItem, int tradeCostCount,
                   Supplier<Item> tradeGiveItem, int tradeGiveCount,
                   int primaryColor, int secondaryColor) {
        this.id = id;
        this.realName = realName;
        this.title = title;
        this.nickname = nickname;
        this.homeBiome = homeBiome;
        this.homeProvinceName = homeProvinceName;
        this.craftName = craftName;
        this.compendiumNodeId = compendiumNodeId;
        this.tradeCostItem = tradeCostItem;
        this.tradeCostCount = tradeCostCount;
        this.tradeGiveItem = tradeGiveItem;
        this.tradeGiveCount = tradeGiveCount;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
    }

    public String id() {
        return this.id;
    }

    public String speakerId() {
        return "artisan:" + this.id;
    }

    public String realName() {
        return this.realName;
    }

    public String title() {
        return this.title;
    }

    public String nickname() {
        return this.nickname;
    }

    public RegistryKey<Biome> homeBiome() {
        return this.homeBiome;
    }

    public String homeProvinceName() {
        return this.homeProvinceName;
    }

    public String craftName() {
        return this.craftName;
    }

    public String compendiumNodeId() {
        return this.compendiumNodeId;
    }

    public Item tradeCostItem() {
        return this.tradeCostItem.get();
    }

    public int tradeCostCount() {
        return this.tradeCostCount;
    }

    public Item tradeGiveItem() {
        return this.tradeGiveItem.get();
    }

    public int tradeGiveCount() {
        return this.tradeGiveCount;
    }

    public int primaryColor() {
        return this.primaryColor;
    }

    public int secondaryColor() {
        return this.secondaryColor;
    }

    public Identifier geometryId() {
        return Identifier.of(Aura_Recovery.MOD_ID, "models/entity/artisan/" + this.id + ".geo.json");
    }

    public Identifier textureId() {
        return Identifier.of(Aura_Recovery.MOD_ID, "textures/entity/artisan/" + this.id + ".png");
    }

    public static ArtisanProfile byId(String id) {
        if (id != null) {
            for (ArtisanProfile p : values()) {
                if (p.id.equalsIgnoreCase(id)) {
                    return p;
                }
            }
        }
        return CHAI_YAN;
    }
}
