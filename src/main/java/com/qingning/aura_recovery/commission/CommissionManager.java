package com.qingning.aura_recovery.commission;

import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.dialogue.DialogueData;
import com.qingning.aura_recovery.item.ModItems;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 九州委托与悬赏总管：
 * 目前已为 6 位九州匠人配置好每日轮换手艺委托，未来新增宗门或州府悬赏榜时只需调用 {@link #register(CommissionDefinition)} 即可接入！
 */
public final class CommissionManager {

    private static final Map<String, CommissionDefinition> BY_ID = new LinkedHashMap<>();
    private static final Map<String, List<CommissionDefinition>> BY_ISSUER = new LinkedHashMap<>();

    private CommissionManager() {
    }

    public static void registerAll() {
        CommissionData.register();
        BY_ID.clear();
        BY_ISSUER.clear();

        // 1. 柴砚（丹霞赤峰 · 窑火瓷艺）
        register(new CommissionDefinition(
                "chai_yan_clay", "artisan:chai_yan", "jiuzhou_artisans",
                "挑一担细黏土",
                "窑里新坯正缺细腻黏土，小友若顺路挖到 12 块黏土球，替老柴捎过来！",
                () -> Items.CLAY_BALL, 12, () -> ModBlocks.KILN_BRICK.asItem(), 6, 12, 8));
        register(new CommissionDefinition(
                "chai_yan_scale", "artisan:chai_yan", "jiuzhou_artisans",
                "寻两片岩蜥蜕鳞",
                "丹霞赤峰那些晒石头的岩蜥蜕下的鳞片最耐火，拿来垫窑口再好不过。寻 2 片来，老柴给你好东西！",
                () -> ModItems.ROCK_LIZARD_SCALE, 2, () -> Items.EMERALD, 4, 15, 12));

        // 2. 苏晚晴（幽雾古柏林 · 合香篆烟）
        register(new CommissionDefinition(
                "su_wanqing_orchid", "artisan:su_wanqing", "jiuzhou_artisans",
                "采几株清心兰",
                "近日雾气重，新合的一炉静心香缺 3 株新鲜清心兰调气，烦请代采一趟。",
                () -> ModBlocks.CLEAR_HEART_ORCHID.asItem(), 3, () -> Items.EMERALD, 3, 12, 10));
        register(new CommissionDefinition(
                "su_wanqing_charcoal", "artisan:su_wanqing", "jiuzhou_artisans",
                "备一篓细木炭",
                "压香篆讲究无烟好炭，劳烦小友带 8 块木炭来，我用精炼灵石相谢。",
                () -> Items.CHARCOAL, 8, () -> ModItems.SPIRIT_STONE, 2, 12, 8));

        // 3. 谢行舟（幽篁古林 · 烹茶百戏）
        register(new CommissionDefinition(
                "xie_xingzhou_bamboo", "artisan:xie_xingzhou", "jiuzhou_artisans",
                "斩一捆老青竹",
                "旧茶筅磨秃了，正好缺 10 根竹子削新筅，顺道请你喝盏雪沫乳花。",
                () -> Items.BAMBOO, 10, () -> Items.EMERALD, 3, 12, 8));
        register(new CommissionDefinition(
                "xie_xingzhou_feather", "artisan:xie_xingzhou", "jiuzhou_artisans",
                "拾两根白鹤羽",
                "水畔白鹤褪下的长羽做拂尘和扇茶炉风最雅致，若拾到 2 根鹤羽，定有厚谢。",
                () -> ModItems.CRANE_FEATHER, 2, () -> ModItems.SPIRIT_STONE, 3, 15, 12));

        // 4. 林疏影（桃源 · 雅室插花）
        register(new CommissionDefinition(
                "lin_shuying_peach", "artisan:lin_shuying", "jiuzhou_artisans",
                "摘几颗鲜山桃",
                "院里忙着修剪瓶花腾不开手，小友顺路帮老婆子摘 6 颗山桃吧，管够甜！",
                () -> ModItems.PEACH, 6, () -> Items.EMERALD, 3, 12, 8));
        register(new CommissionDefinition(
                "lin_shuying_antler", "artisan:lin_shuying", "jiuzhou_artisans",
                "讨一枝梅花鹿角",
                "林子里梅花鹿自然褪下的鹿角拿来当瓶插枯枝衬景极妙，记得用刷子轻刷、莫伤着它呀！",
                () -> ModItems.DEER_ANTLER, 1, () -> ModBlocks.CELADON_VASE.asItem(), 1, 16, 12));

        // 5. 段长风（沧溟松涛 · 酿造酒作）
        register(new CommissionDefinition(
                "duan_changfeng_wheat", "artisan:duan_changfeng", "jiuzhou_artisans",
                "扛一袋新麦穗",
                "新曲刚下缸，正差 16 把小麦凑足一坛好曲，帮老段扛来，少不了你的酒钱！",
                () -> Items.WHEAT, 16, () -> Items.EMERALD, 3, 12, 8));
        register(new CommissionDefinition(
                "duan_changfeng_fur", "artisan:duan_changfeng", "jiuzhou_artisans",
                "捎两团山狐软绒",
                "沧溟松涛夜里风硬得割脸，拿 2 团山狐软绒衬酒坛暖套正合适（拿刷子顺毛梳，别吓跑小狐狸）。",
                () -> ModItems.FOX_PELT_TUFT, 2, () -> ModItems.SPIRIT_STONE, 3, 15, 12));

        // 6. 沈拙（云梦烟泽 · 雅乐营造）
        register(new CommissionDefinition(
                "shen_zhuo_string", "artisan:shen_zhuo", "jiuzhou_artisans",
                "备几缕细蚕丝",
                "水泽潮气大，老琴弦容易松，烦请帮我寻 6 根丝线重绞琴弦。",
                () -> Items.STRING, 6, () -> Items.EMERALD, 3, 12, 8));
        register(new CommissionDefinition(
                "shen_zhuo_clay", "artisan:shen_zhuo", "jiuzhou_artisans",
                "捎几块青铜料",
                "正琢磨造一架水榭檐角风铃，差 6 块铜锭。若小友方便，劳烦带一趟。",
                () -> Items.COPPER_INGOT, 6, () -> ModBlocks.EAVE_WIND_CHIME.asItem(), 2, 14, 10));
    }

    public static void register(CommissionDefinition def) {
        BY_ID.put(def.id(), def);
        BY_ISSUER.computeIfAbsent(def.issuerId(), k -> new ArrayList<>()).add(def);
    }

    public static CommissionDefinition getById(String id) {
        return BY_ID.get(id);
    }

    /** 根据当前游戏日与玩家 UUID 为指定发布者稳定选出今日委托。 */
    public static CommissionDefinition dailyOfferFor(ServerPlayerEntity player, String issuerId, long day) {
        List<CommissionDefinition> pool = BY_ISSUER.get(issuerId);
        if (pool == null || pool.isEmpty()) {
            return null;
        }
        int hash = Math.abs((int) (day * 31L + issuerId.hashCode() + player.getUuid().hashCode()));
        return pool.get(hash % pool.size());
    }

    public static CommissionDefinition activeCommission(ServerPlayerEntity player, String issuerId) {
        String raw = CommissionData.activeEntry(player, issuerId);
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        int bar = raw.indexOf('|');
        String id = bar >= 0 ? raw.substring(0, bar) : raw;
        return BY_ID.get(id);
    }

    public static int countRequiredInInventory(ServerPlayerEntity player, Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isEmpty() && s.isOf(item)) {
                total += s.getCount();
            }
        }
        return total;
    }

    /** 尝试交付当前委托；材料足够则扣除、发奖、提升信任与感悟并返回 true。 */
    public static boolean tryComplete(ServerPlayerEntity player, String issuerId, long today) {
        CommissionDefinition def = activeCommission(player, issuerId);
        if (def == null) {
            return false;
        }
        Item req = def.requiredItem().get();
        if (countRequiredInInventory(player, req) < def.requiredCount()) {
            return false;
        }
        int left = def.requiredCount();
        for (int i = 0; i < player.getInventory().size() && left > 0; i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isEmpty() && s.isOf(req)) {
                int take = Math.min(left, s.getCount());
                s.decrement(take);
                left -= take;
            }
        }

        ItemStack reward = new ItemStack(def.rewardItem().get(), def.rewardCount());
        if (!player.getInventory().insertStack(reward)) {
            player.dropItem(reward, false);
        }
        DialogueData.addTrust(player, issuerId, def.trustReward());
        CultivationData.addInsight(player, def.insightReward());
        CommissionData.markCompleted(player, issuerId, today);

        player.getEntityWorld().playSound(null, player.getBlockPos(),
                SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.85F, 1.2F);
        return true;
    }
}
