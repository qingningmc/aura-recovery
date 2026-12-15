package com.qingning.aura_recovery.dialogue;

import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationProgression;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.cultivation.SpiritStoneData;
import com.qingning.aura_recovery.cultivation.SpiritStoneSize;
import com.qingning.aura_recovery.registry.AuraRecoveryAttributes;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import com.qingning.aura_recovery.network.DialogueOpenPayload;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/**
 * 第一位修仙 NPC「清风道人」（青云宗外门接引修士）的完整对话逻辑：
 * 支持【交友论道 / 赠桃结缘】、【灵石易物交易】、【拜入青云宗外门】与【每日师门指点】。
 */
public final class WanderingCultivatorDialogue {

    public static final String SPEAKER_ID = "wandering_cultivator";
    private static final String SPEAKER_NAME = "清风道人";
    private static final String SPEAKER_TITLE = "青云宗 · 外门接引修士";
    private static final String PORTRAIT_ID = "wandering_cultivator";

    private static final String DAILY_GUIDANCE_KEY = "wandering_cultivator_guidance";
    private static final String DISCIPLE_GIFT_KEY = "wandering_cultivator:disciple_gift";
    private static final int APPRENTICE_REQUIRED_TRUST = 40;

    private WanderingCultivatorDialogue() {
    }

    private static final String MET_KEY = "met:" + SPEAKER_ID;

    public static DialogueOpenPayload handle(ServerPlayerEntity player, String choiceId) {
        if (choiceId == null || "root".equals(choiceId)) {
            if (!DialogueData.hasClaimed(player, MET_KEY) && !isDisciple(player) && DialogueData.getTrust(player, SPEAKER_ID) == 0) {
                return buildNode(player,
                        "「哎？前面那位，也是顺着山路逛过来的？」清风道人随手搭起拂尘，笑着朝你点点头，「瞧着挺面生，怎么称呼？」",
                        List.of(
                                new DialogueOption("intro_self", "自我介绍", "相识", true),
                                new DialogueOption("close", "只是路过，告辞", "暂别", true)
                        ));
            }
            return buildNode(player, greetingText(player), mainOptions(player));
        }
        return switch (choiceId) {
            case "intro_self" -> {
                if (!DialogueData.hasClaimed(player, MET_KEY)) {
                    DialogueData.markClaimed(player, MET_KEY);
                    DialogueData.addTrust(player, SPEAKER_ID, 5);
                }
                yield buildNode(player,
                        "「原来如此，幸会幸会。贫道清风，平日里替青云宗在外面四处云游，顺带瞧瞧有没有合眼缘的后辈。难得在荒野里撞见，是想随便聊聊，还是看看我随身带的物件？」",
                        mainOptions(player));
            }
            case "daily_chat" -> handleDailyChat(player);
            case "gift_peach" -> handleGiftPeach(player);
            case "trade_menu" -> buildTradeMenu(player);
            case "trade_peaches" -> handleTradeSpiritForItem(player, 2, new ItemStack(ModItems.PEACH, 4),
                    "「这四颗鲜桃是路上顺手摘的，清甜得很，拿去垫垫肚子吧。」");
            case "trade_refine" -> handleRefineRawStones(player);
            case "trade_body_slip" -> handleTradeSpiritForItem(player, 6, new ItemStack(ModItems.BASIC_BODY_TEMPERING_SLIP, 1),
                    "「《基础炼体术》虽说是最基础的路子，但打底子最管用，有空多看两遍准没错。」");
            case "trade_spirit_wood" -> handleTradeSpiritWoodPack(player);
            case "apprentice_menu" -> buildApprenticeMenu(player);
            case "join_sect" -> handleJoinSect(player);
            case "master_guidance" -> handleMasterGuidance(player);
            default -> buildNode(player, greetingText(player), mainOptions(player));
        };
    }

    private static boolean isDisciple(ServerPlayerEntity player) {
        return SPEAKER_ID.equals(DialogueData.getMasterId(player));
    }

    private static DialogueOpenPayload buildNode(ServerPlayerEntity player, String body, List<DialogueOption> options) {
        int trust = DialogueData.getTrust(player, SPEAKER_ID);
        String tier = isDisciple(player) ? "青云弟子" : DialogueData.trustTierLabel(trust);
        return new DialogueOpenPayload(
                SPEAKER_ID,
                SPEAKER_NAME,
                SPEAKER_TITLE,
                PORTRAIT_ID,
                trust,
                DialogueData.MAX_TRUST,
                tier,
                body,
                options
        );
    }

    private static String greetingText(ServerPlayerEntity player) {
        if (isDisciple(player)) {
            return "「徒儿来啦，这两天功课没偷懒吧？」清风道人晃了晃手里的拂尘，笑眯眯的，「青云宗眼下虽然还没重开山门，但有为师在外面照应着，遇上啥难处随时来找我就行。」";
        }
        int trust = DialogueData.getTrust(player, SPEAKER_ID);
        if (trust >= APPRENTICE_REQUIRED_TRUST) {
            return "「小友，又碰上了！」清风道人朗声一笑，「这阵子聊下来，我觉得你性子挺踏实，要是真有心思拜进青云宗外门，我随时可以领你入门。」";
        }
        if (trust >= 15) {
            return "「哦，是小友啊。」清风道人抬手打了声招呼，「今天是路过歇脚，还是来换点东西、聊聊修行？」";
        }
        return "「小友又见面了。」清风道人笑着摆了摆拂尘，「在外面跑图总免不了缺东少西，要聊聊天还是换点物件，随便看。」";
    }

    private static List<DialogueOption> mainOptions(ServerPlayerEntity player) {
        long day = player.getEntityWorld().getTimeOfDay() / 24000L;
        boolean canChat = DialogueData.canDailyChat(player, SPEAKER_ID, day);
        boolean hasPeach = countItem(player, ModItems.PEACH) > 0;
        boolean disciple = isDisciple(player);

        List<DialogueOption> opts = new ArrayList<>();
        if (disciple) {
            boolean canGuide = DialogueData.canDailyChat(player, DAILY_GUIDANCE_KEY, day);
            opts.add(new DialogueOption("master_guidance",
                    canGuide ? "请师父指点一下今天的修行（修为+35 · 灵气+25）" : "今天已经请教过师父了（明日再来）",
                    "拜师", canGuide));
        } else {
            opts.add(new DialogueOption("apprentice_menu", "打听一下拜师和青云宗的事", "拜师", true));
        }
        opts.add(new DialogueOption("trade_menu", "看看能用灵石换些什么", "交易", true));
        opts.add(new DialogueOption("daily_chat",
                canChat ? "坐下来喝口茶、聊聊修行（每日一次 · 好感+10）" : "今天已经聊过了（明日再来）",
                "交友", canChat));
        opts.add(new DialogueOption("gift_peach",
                hasPeach ? "送一颗鲜桃结个善缘（好感+12）" : "送颗鲜桃（背包暂无桃子）",
                "交友", hasPeach));
        opts.add(new DialogueOption("close", "没事了，改天再聊", "暂别", true));
        return opts;
    }

    private static List<DialogueOption> backOptions() {
        return List.of(
                new DialogueOption("root", "再聊点别的", "返回", true),
                new DialogueOption("close", "多谢道人，先走了", "暂别", true)
        );
    }

    private static DialogueOpenPayload handleDailyChat(ServerPlayerEntity player) {
        long day = player.getEntityWorld().getTimeOfDay() / 24000L;
        if (!DialogueData.canDailyChat(player, SPEAKER_ID, day)) {
            return buildNode(player, "「今天茶都喝完一壶了，小友先忙自己的去，明天再接着聊。」", backOptions());
        }
        DialogueData.markDailyChat(player, SPEAKER_ID, day);
        int trust = DialogueData.addTrust(player, SPEAKER_ID, 10);
        addRealm(player, 10.0);
        playAuraEffect(player);
        return buildNode(player,
                "两人找块青石坐下，有一搭没一搭聊了会儿各地山水和打坐心得，听完心里敞亮了不少。\n"
                        + "「跟你聊天挺痛快的！在外面逛这么久，难得碰上说得来的人。」\n"
                        + "【修为 +10 ｜ 清风道人好感度 +10（当前 " + trust + "/100）】",
                backOptions());
    }

    private static DialogueOpenPayload handleGiftPeach(ServerPlayerEntity player) {
        if (!consumeItem(player, ModItems.PEACH, 1)) {
            return buildNode(player, "「你包里这会儿没带桃子吧，心意我领了，不用特意去找。」", backOptions());
        }
        int trust = DialogueData.addTrust(player, SPEAKER_ID, 12);
        playAuraEffect(player);
        return buildNode(player,
                "清风道人接过鲜桃闻了闻，眼睛一下亮了：\n"
                        + "「嚯，这桃子真香！闻着倒让我想起早些年去过的那片十里桃林了，多谢小友！」\n"
                        + "【消耗 1 枚桃 ｜ 清风道人好感度 +12（当前 " + trust + "/100）】",
                backOptions());
    }

    private static DialogueOpenPayload buildTradeMenu(ServerPlayerEntity player) {
        int refined = countRefinedSpiritStones(player);
        int raw = countRawSpiritStones(player);
        List<DialogueOption> opts = new ArrayList<>();
        opts.add(new DialogueOption("trade_peaches",
                "2 精炼灵石 → 4 鲜桃（当前拥有 " + refined + " 精炼灵石）", "交易", refined >= 2));
        opts.add(new DialogueOption("trade_refine",
                "4 灵石碎晶 → 2 灵品水系灵石（代为凝炼 · 拥有 " + raw + " 灵石碎晶）", "交易", raw >= 4));
        opts.add(new DialogueOption("trade_body_slip",
                "6 精炼灵石 → 《基础炼体术》玉简", "交易", refined >= 6));
        opts.add(new DialogueOption("trade_spirit_wood",
                "10 精炼灵石 → 16 浸灵木木板 + 1 浸灵树苗", "交易", refined >= 10));
        opts.add(new DialogueOption("root", "先不换了，返回上一层", "返回", true));
        return buildNode(player,
                "「出门在外嘛，互相换点缺的东西很正常。看上哪样直接拿灵石换就行。」",
                opts);
    }

    private static DialogueOpenPayload handleTradeSpiritForItem(ServerPlayerEntity player, int cost, ItemStack reward, String quote) {
        if (!consumeRefinedSpiritStones(player, cost)) {
            return buildNode(player, "「身上的精炼灵石还不够 " + cost + " 枚，不急，凑齐了随时来换。」", backOptions());
        }
        giveOrDrop(player, reward);
        DialogueData.addTrust(player, SPEAKER_ID, 3);
        playTradeSound(player);
        return buildNode(player,
                quote + "\n【消耗 " + cost + " 枚精炼灵石 ｜ 获得 " + reward.getCount() + " × " + reward.getName().getString() + " ｜ 好感 +3】",
                List.of(
                        new DialogueOption("trade_menu", "再看看别的", "交易", true),
                        new DialogueOption("root", "返回上一层", "返回", true)
                ));
    }

    private static DialogueOpenPayload handleRefineRawStones(ServerPlayerEntity player) {
        if (!consumeRawSpiritStones(player, 4)) {
            return buildNode(player, "「灵石碎晶凑不够 4 枚，没法替你凝炼，下次攒够了再来。」", backOptions());
        }
        giveOrDrop(player, SpiritStoneItem.createStack(
                SpiritStoneData.singleElement(SpiritStoneSize.STANDARD, PillGrade.SPIRIT, SpiritElement.WATER, 100), 2));
        DialogueData.addTrust(player, SPEAKER_ID, 3);
        playTradeSound(player);
        return buildNode(player,
                "清风道人袖子一拂，掌心闪过一簇淡淡青火，四块灵石碎晶转眼便凝成了两枚莹润的灵品灵石。\n"
                        + "「给，趁还温热收好。」\n"
                        + "【消耗 4 枚灵石碎晶 ｜ 获得 2 × 灵品水系灵石 ｜ 好感 +3】",
                List.of(
                        new DialogueOption("trade_menu", "再看看别的", "交易", true),
                        new DialogueOption("root", "返回上一层", "返回", true)
                ));
    }

    private static DialogueOpenPayload handleTradeSpiritWoodPack(ServerPlayerEntity player) {
        if (!consumeRefinedSpiritStones(player, 10)) {
            return buildNode(player, "「精炼灵石还差些，需要 10 枚才能换这批木料。」", backOptions());
        }
        giveOrDrop(player, new ItemStack(ModBlocks.SPIRIT_PLANKS, 16));
        giveOrDrop(player, new ItemStack(ModBlocks.SPIRIT_SAPLING, 1));
        DialogueData.addTrust(player, SPEAKER_ID, 5);
        playTradeSound(player);
        return buildNode(player,
                "「浸灵木种在屋子周围能慢慢把这一带的灵气聚高一点，这批木板和树苗你拿去盖房子正合适。」\n"
                        + "【消耗 10 枚精炼灵石 ｜ 获得 16 × 浸灵木木板 + 1 × 浸灵树苗 ｜ 好感 +5】",
                List.of(
                        new DialogueOption("trade_menu", "再看看别的", "交易", true),
                        new DialogueOption("root", "返回上一层", "返回", true)
                ));
    }

    private static DialogueOpenPayload buildApprenticeMenu(ServerPlayerEntity player) {
        int trust = DialogueData.getTrust(player, SPEAKER_ID);
        boolean ready = trust >= APPRENTICE_REQUIRED_TRUST;
        List<DialogueOption> opts = new ArrayList<>();
        opts.add(new DialogueOption("join_sect",
                ready ? "行拜师礼，拜清风道人为师（入青云宗外门）"
                        : "行拜师礼（需清风道人好感度达到 " + APPRENTICE_REQUIRED_TRUST + "，当前 " + trust + "）",
                "拜师", ready));
        opts.add(new DialogueOption("root", "我再考虑考虑", "返回", true));
        return buildNode(player,
                "「青云宗规矩不复杂，主要是人得靠得住。想拜进我门下的话，先多来往熟络熟络（好感度 ≥ "
                        + APPRENTICE_REQUIRED_TRUST + "）。入门后不光有份拜师见面礼，每天还能找我点拨一下修行。」",
                opts);
    }

    private static DialogueOpenPayload handleJoinSect(ServerPlayerEntity player) {
        int trust = DialogueData.getTrust(player, SPEAKER_ID);
        if (trust < APPRENTICE_REQUIRED_TRUST) {
            return buildNode(player, "「咱们这才刚熟起来，别急着拜师，等好感度满 " + APPRENTICE_REQUIRED_TRUST + " 再说也不晚。」", backOptions());
        }
        DialogueData.setMasterId(player, SPEAKER_ID);
        DialogueData.addTrust(player, SPEAKER_ID, 15);
        String giftNote = "";
        if (!DialogueData.hasClaimed(player, DISCIPLE_GIFT_KEY)) {
            DialogueData.markClaimed(player, DISCIPLE_GIFT_KEY);
            giveOrDrop(player, SpiritStoneItem.createStack(
                    SpiritStoneData.singleElement(SpiritStoneSize.STANDARD, PillGrade.SPIRIT, SpiritElement.WATER, 100), 8));
            giveOrDrop(player, new ItemStack(ModItems.NINE_TURNS_BODY_SLIP, 1));
            giftNote = "\n【拜师见面礼：灵品水系灵石 ×8 + 《九转玄功》玉简 ×1】";
        }
        playAuraEffect(player);
        player.getEntityWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 0.8F, 1.1F);
        return buildNode(player,
                "你端了杯茶规规矩矩行了个拜师礼，清风道人笑着把你扶了起来：\n"
                        + "「好嘞，从今往后你就算是我青云宗外门弟子了！别太拘束，平时踏踏实实练功就行。」" + giftNote,
                backOptions());
    }

    private static DialogueOpenPayload handleMasterGuidance(ServerPlayerEntity player) {
        long day = player.getEntityWorld().getTimeOfDay() / 24000L;
        if (!DialogueData.canDailyChat(player, DAILY_GUIDANCE_KEY, day)) {
            return buildNode(player, "「今天该讲的都讲完了，先回去自己打坐练熟，明天再来找我。」", backOptions());
        }
        DialogueData.markDailyChat(player, DAILY_GUIDANCE_KEY, day);
        addRealm(player, 35.0);
        CultivationStage stage = CultivationData.stage(player);
        if (stage.ordinal() >= CultivationStage.QI_REFINING.ordinal()) {
            double realmVal = player.getAttributeValue(AuraRecoveryAttributes.REALM);
            int layer = CultivationProgression.qiLayer(realmVal);
            double maxQi = CultivationProgression.maxQi(stage, layer, CultivationData.ensureSpiritRoots(player));
            CultivationData.setQi(player, Math.min(maxQi, CultivationData.qi(player) + 25.0));
        }
        DialogueData.addTrust(player, SPEAKER_ID, 5);
        playAuraEffect(player);
        return buildNode(player,
                "清风道人顺手帮你点通了几处滞涩的经脉，一缕清凉灵气顺势沉进了丹田。\n"
                        + "「不错不错，比昨天稳当多了，回去自己再巩固一下。」\n"
                        + "【师门指点：修为 +35 ｜ 灵气 +25 ｜ 好感 +5】",
                backOptions());
    }

    // ---- 背包与反馈工具 ----
    private static void addRealm(ServerPlayerEntity player, double delta) {
        EntityAttributeInstance inst = player.getAttributeInstance(AuraRecoveryAttributes.REALM);
        if (inst != null) {
            double next = CultivationProgression.clampRealmValue(CultivationData.stage(player), inst.getBaseValue() + delta);
            inst.setBaseValue(next);
        }
    }

    private static int countItem(ServerPlayerEntity player, Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (s.isOf(item)) {
                total += s.getCount();
            }
        }
        return total;
    }

    private static boolean consumeItem(ServerPlayerEntity player, Item item, int count) {
        if (countItem(player, item) < count) {
            return false;
        }
        int left = count;
        for (int i = 0; i < player.getInventory().size() && left > 0; i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (s.isOf(item)) {
                int take = Math.min(left, s.getCount());
                s.decrement(take);
                left -= take;
            }
        }
        return true;
    }

    private static int countRefinedSpiritStones(ServerPlayerEntity player) {
        int total = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isEmpty() && s.getItem() instanceof SpiritStoneItem) {
                total += s.getCount();
            }
        }
        return total;
    }

    private static boolean consumeRefinedSpiritStones(ServerPlayerEntity player, int count) {
        if (countRefinedSpiritStones(player) < count) {
            return false;
        }
        int left = count;
        for (int i = 0; i < player.getInventory().size() && left > 0; i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isEmpty() && s.getItem() instanceof SpiritStoneItem) {
                int take = Math.min(left, s.getCount());
                s.decrement(take);
                left -= take;
            }
        }
        return true;
    }

    private static boolean isRawSpiritStone(ItemStack s) {
        return s.getItem() instanceof SpiritStoneItem
                && SpiritStoneItem.getData(s).size() == SpiritStoneSize.SHARD;
    }

    private static int countRawSpiritStones(ServerPlayerEntity player) {
        int total = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isEmpty() && isRawSpiritStone(s)) {
                total += s.getCount();
            }
        }
        return total;
    }

    private static boolean consumeRawSpiritStones(ServerPlayerEntity player, int count) {
        if (countRawSpiritStones(player) < count) {
            return false;
        }
        int left = count;
        for (int i = 0; i < player.getInventory().size() && left > 0; i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isEmpty() && isRawSpiritStone(s)) {
                int take = Math.min(left, s.getCount());
                s.decrement(take);
                left -= take;
            }
        }
        return true;
    }

    private static void giveOrDrop(ServerPlayerEntity player, ItemStack stack) {
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
    }

    private static void playAuraEffect(ServerPlayerEntity player) {
        if (player.getEntityWorld() instanceof ServerWorld sw) {
            sw.spawnParticles(new SpiritAuraParticleEffect(0x5AE8D8),
                    player.getX(), player.getY() + 1.2, player.getZ(),
                    14, 0.45, 0.45, 0.45, 0.03);
            sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.7F, 1.2F);
        }
    }

    private static void playTradeSound(ServerPlayerEntity player) {
        player.getEntityWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.7F, 1.15F);
    }
}
