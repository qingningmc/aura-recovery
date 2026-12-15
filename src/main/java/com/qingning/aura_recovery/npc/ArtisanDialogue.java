package com.qingning.aura_recovery.npc;

import com.qingning.aura_recovery.commission.CommissionData;
import com.qingning.aura_recovery.commission.CommissionDefinition;
import com.qingning.aura_recovery.commission.CommissionManager;
import com.qingning.aura_recovery.compendium.CompendiumData;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.cultivation.WorldAuraEpoch;
import com.qingning.aura_recovery.cultivation.WorldAuraManager;
import com.qingning.aura_recovery.dialogue.DialogueData;
import com.qingning.aura_recovery.dialogue.DialogueManager;
import com.qingning.aura_recovery.dialogue.DialogueOption;
import com.qingning.aura_recovery.network.DialogueOpenPayload;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * 九州六位匠人的四维情境动态对话系统：
 * <ol>
 *   <li><b>玩家进度维度</b>：凡人 / 炼气 / 筑基+、好感度阶段差异；</li>
 *   <li><b>世界变化维度</b>：随天地灵潮纪元（末法枯寂 → 灵潮初醒 → 灵气复苏 → 万法大兴）发出不同感慨；</li>
 *   <li><b>实时环境维度</b>：晴天 / 雨雪 / 雷暴、清晨 / 午后 / 深夜动态换台词；</li>
 *   <li><b>所在州域维度</b>：身处故地工坊 vs 暂居他乡的细腻反应，并无缝挂接通用委托悬赏！</li>
 * </ol>
 */
public final class ArtisanDialogue {

    private ArtisanDialogue() {
    }

    public static void registerAll() {
        for (ArtisanProfile profile : ArtisanProfile.values()) {
            DialogueManager.registerSpeaker(profile.speakerId(), (player, choiceId) -> handle(profile, player, choiceId));
        }
    }

    private static DialogueOpenPayload handle(ArtisanProfile p, ServerPlayerEntity player, String choiceId) {
        String metKey = "met:" + p.speakerId();
        if (choiceId == null || "root".equals(choiceId)) {
            if (!DialogueData.hasClaimed(player, metKey)) {
                return buildNode(p, player, buildFirstMeetingPrompt(p), firstMeetingOptions());
            }
            return buildNode(p, player, buildDynamicGreeting(p, player), mainOptions(p, player));
        }
        return switch (choiceId) {
            case "intro_self" -> handleFirstIntro(p, player, metKey);
            case "chat_world" -> buildNode(p, player, buildWorldAndProgressChat(p, player), backOptions());
            case "ask_craft" -> handleAskCraft(p, player);
            case "commission_menu" -> buildCommissionNode(p, player);
            case "commission_accept" -> handleAcceptCommission(p, player);
            case "commission_turnin" -> handleCompleteCommission(p, player);
            case "trade_signature" -> handleSignatureTrade(p, player);
            default -> buildNode(p, player, buildDynamicGreeting(p, player), mainOptions(p, player));
        };
    }

    private static List<DialogueOption> firstMeetingOptions() {
        return List.of(
                new DialogueOption("intro_self", "自我介绍", "相识", true),
                new DialogueOption("close", "不好意思，我只是路过看看", "暂别", true)
        );
    }

    private static DialogueOpenPayload handleFirstIntro(ArtisanProfile p, ServerPlayerEntity player, String metKey) {
        if (!DialogueData.hasClaimed(player, metKey)) {
            DialogueData.markClaimed(player, metKey);
            DialogueData.addTrust(player, p.speakerId(), 5);
        }
        return buildNode(p, player, buildFirstMeetingWelcome(p), mainOptions(p, player));
    }

    private static String buildFirstMeetingPrompt(ArtisanProfile p) {
        return switch (p) {
            case CHAI_YAN -> "「呦，你是？」";
            case SU_WANQING -> "「嗯？这位面生得很，不知怎么称呼？」苏晚晴放下手里的香匙，温和地望向你。";
            case XIE_XINGZHOU -> "「咦，院子里来了位生面孔。阁下是路过此地的行客？」谢行舟停下手中的竹筅，微笑着打招呼。";
            case LIN_SHUYING -> "「哎哟，门外站着哪家的小客人呀？看着眼生，快别在门槛外头拘着了。」花婆婆手里还抱着半篮鲜枝。";
            case DUAN_CHANGFENG -> "「哈哈，哪儿来的生面孔？闻着酒香摸到我这儿来的？」段长风抱起手臂，上下打量了你两眼。";
            case SHEN_ZHUO -> "「……有事？」沈拙停下手里的木刨，抬头看了你一眼，眼神倒不冷淡，只是天生话少。";
        };
    }

    private static String buildFirstMeetingWelcome(ArtisanProfile p) {
        return switch (p) {
            case CHAI_YAN -> "「原来是远道而来的朋友，你来这里是有什么想要的吗？要不要看看我烧的瓷器？」";
            case SU_WANQING -> "「原来是远道而来的客人，我叫苏晚晴，平日里守着这间小香铺打打香篆。你今天过来，是想挑些香料，还是随便坐坐？」";
            case XIE_XINGZHOU -> "「幸会幸会，我姓谢，叫我行舟就行。既然难得撞见，要不要尝尝我刚点的茶，或者聊聊手艺上的事？」";
            case LIN_SHUYING -> "「原来是四处游历的年轻人呀，街坊都叫我林婆婆。进来瞧瞧吧，花瓶鲜枝都有，看上什么尽管开口。」";
            case DUAN_CHANGFENG -> "「痛快！我叫段长风，大伙儿爱喊我段半坛。既然进了门就是客，说说看，今儿想讨杯酒喝，还是有别的活计？」";
            case SHEN_ZHUO -> "「……沈拙，做木工和琴笛的。」他点点头，把一旁的小木凳挪近了些，「你要看东西，还是问手艺？」";
        };
    }

    private static DialogueOpenPayload buildNode(ArtisanProfile p, ServerPlayerEntity player, String body, List<DialogueOption> options) {
        int trust = DialogueData.getTrust(player, p.speakerId());
        return new DialogueOpenPayload(
                p.speakerId(),
                p.realName(),
                p.title(),
                p.id(),
                trust,
                DialogueData.MAX_TRUST,
                DialogueData.trustTierLabel(trust),
                body,
                options
        );
    }

    private static List<DialogueOption> mainOptions(ArtisanProfile p, ServerPlayerEntity player) {
        ServerWorld sw = (ServerWorld) player.getEntityWorld();
        long today = sw.getTimeOfDay() / 24000L;
        boolean doneToday = CommissionData.completedToday(player, p.speakerId(), today);
        CommissionDefinition active = CommissionManager.activeCommission(player, p.speakerId());

        String commLabel;
        if (doneToday) {
            commLabel = "今日手艺委托（已完成 · 明日再来）";
        } else if (active != null) {
            int have = CommissionManager.countRequiredInInventory(player, active.requiredItem().get());
            commLabel = "交付委托：" + active.title() + "（" + Math.min(have, active.requiredCount()) + "/" + active.requiredCount() + "）";
        } else {
            commLabel = "看看今日有没有需要搭手的委托";
        }

        String costName = new ItemStack(p.tradeCostItem()).getName().getString();
        String giveName = new ItemStack(p.tradeGiveItem()).getName().getString();

        List<DialogueOption> opts = new ArrayList<>();
        opts.add(new DialogueOption("chat_world", "闲聊近况与这方天地的变化", "闲谈", true));
        opts.add(new DialogueOption("ask_craft", "请教「" + p.craftName() + "」门道", "请教", true));
        opts.add(new DialogueOption("commission_menu", commLabel, "委托", true));
        opts.add(new DialogueOption("trade_signature",
                "以 " + p.tradeCostCount() + "×" + costName + " 换取 " + p.tradeGiveCount() + "×" + giveName,
                "易物", true));
        opts.add(new DialogueOption("close", "告辞，改日再来讨茶喝", "暂别", true));
        return opts;
    }

    private static List<DialogueOption> backOptions() {
        return List.of(
                new DialogueOption("root", "再聊点别的", "返回", true),
                new DialogueOption("close", "多谢指点，先告辞了", "暂别", true)
        );
    }

    /** 维度 1（天气/昼夜）+ 维度 2（所在州域）+ 维度 3（玩家境界/好感）动态开场白。 */
    private static String buildDynamicGreeting(ArtisanProfile p, ServerPlayerEntity player) {
        ServerWorld sw = (ServerWorld) player.getEntityWorld();
        long tod = sw.getTimeOfDay() % 24000L;
        boolean raining = sw.isRaining();
        boolean thundering = sw.isThundering();
        boolean night = tod >= 13000L && tod < 23000L;
        boolean dawn = tod >= 23000L || tod < 2000L;
        boolean atHome = sw.getBiome(player.getBlockPos()).getKey().map(k -> k.equals(p.homeBiome())).orElse(false);

        int trust = DialogueData.getTrust(player, p.speakerId());
        CultivationStage stage = CultivationData.stage(player);
        String caller = trust >= 50 ? "老朋友" : (stage == CultivationStage.MORTAL ? "小兄弟" : "道友");

        String envLine = switch (p) {
            case CHAI_YAN -> {
                if (thundering || raining) {
                    yield "「啧，这鬼雨下得不是时候！刚劈好的干柴得赶紧捂上，湿柴进窑准压火，烧出一炉裂瓷可就白忙活了。」柴砚抹了把额头上的水珠，朝你扬扬下巴。";
                }
                if (night) {
                    yield "「大半夜还不歇着，" + caller + "？看窑火可比看星星实在，火苗转青白的时候，比啥都好看。」";
                }
                yield "「嚯，" + caller + "来得正好！这天儿干爽透亮，最适合垒窑封门，怎么样，要不要买点瓷器？」";
            }
            case SU_WANQING -> {
                if (raining) {
                    yield "「外头雨声敲着瓦，湿气把烟气也锁住了，正好适合点一篆沉水香。」苏晚晴擦了擦手里的青铜香印，笑着看你，「" + caller + "衣角都打湿了，先坐下烤烤暖气吧。」";
                }
                if (night) {
                    yield "「夜深露重，我刚试着调了点安神香粉，味儿清淡不冲人。" + caller + "要是赶路累了，坐着歇一会儿再走。」";
                }
                yield "「" + caller + "来啦。趁着" + (dawn ? "晨雾还没散" : "太阳正暖和") + "，研香粉最不飞尘。要不要看看刚晒好的香末？」";
            }
            case XIE_XINGZHOU -> {
                if (raining) {
                    yield "「听着雨打竹叶，手里顺便点一盏茶，这日子倒也清净。」谢行舟轻轻转着竹筅，笑道，「" + caller + "来得正好，茶汤刚起沫呢。」";
                }
                if (night) {
                    yield "「大晚上的水烧得慢，不着急。」谢行舟抬手示意你坐，「" + caller + "别嫌夜茶清淡，喝一口正好解解乏。」";
                }
                yield "「竹林里风凉快，" + caller + "快请坐。今天是想讨盏茶喝，还是来看看新收的茶末？」";
            }
            case LIN_SHUYING -> {
                if (raining) {
                    yield "「哎呀呀，这雨点子打得花瓣直晃，刚剪下来的嫩枝得赶紧搬檐下躲躲。」花婆婆麻利地收起竹篮，抬头笑眯了眼，「" + caller + "快进来避避雨！」";
                }
                if (dawn) {
                    yield "「剪花就得趁晨露还没干，" + caller + "今天起得倒早！这时候插进青瓷瓶里，能精神好几天呢。」";
                }
                yield "「" + caller + "来院子里转转啦？快瞧瞧我今儿新插的那瓶花，摆在桌角看着就心里亮堂。」";
            }
            case DUAN_CHANGFENG -> {
                if (raining || night) {
                    yield "「外头又冷又湿的，正该来半碗暖身酒！哈哈，" + caller + "别站风口里，快进屋烤烤火。」段长风随手拍开泥封，酒香顿时飘了出来。";
                }
                yield "「哈哈哈，是" + caller + "啊！我这儿刚开了坛陈酿，虽说大伙儿总叫我段半坛，待客可从来不小气！」";
            }
            case SHEN_ZHUO -> {
                if (raining) {
                    yield "「……下雨天弦容易受潮，声音发闷，弹不了快曲子。」沈拙低头拨了半声散音，抬眼看向你，「" + caller + "先坐着歇歇，等雨小点再走吧。」";
                }
                if (night) {
                    yield "「夜里静，风声水声都听得清楚。」沈拙把木屑扫进筐里，「" + caller + "这么晚了还没睡？」";
                }
                yield "「……嗯，" + caller + "来了。」沈拙手里还捏着半截木楔，话不多却看着挺实诚，「木料刚好干透，今天正适合合榫。」";
            }
        };

        String pronoun = (p == ArtisanProfile.SU_WANQING || p == ArtisanProfile.LIN_SHUYING) ? "她" : "他";
        String placeNote = atHome
                ? ""
                : "\n（" + pronoun + "打量了一下周围，笑道：「虽说眼下不在" + p.homeProvinceName() + "的老院子，但手艺跟着人走，在哪儿都能开张。」）";

        String stageNote = switch (stage) {
            case MORTAL -> "";
            case QI_REFINING -> "\n「哎？" + caller + "最近气色精神了不少啊，真摸到古书里说的那股『气』了？了不得，往后可别把咱们这些寻常手艺忘了。」";
            default -> "\n「好家伙，" + caller + "如今看着气质沉稳多了，怕是早就筑基有成了吧？难为你还常来小院里坐坐！」";
        };
        return envLine + placeNote + stageNote;
    }

    /** 维度 4：天地灵气复苏纪元 + 个人观感。 */
    private static String buildWorldAndProgressChat(ArtisanProfile p, ServerPlayerEntity player) {
        WorldAuraEpoch epoch = WorldAuraManager.currentEpoch(player.getEntityWorld().getServer());
        String epochName = Text.translatable(epoch.titleTranslationKey()).getString();
        String reaction = switch (epoch) {
            case DEPLETED -> "「这几年外头干巴巴的，连山里的老泉眼都细了不少。不过日子总归得过，烧窑煮茶种花，该干啥还得踏实干啥。」";
            case FIRST_TIDE -> "「说来也怪，最近大伙儿都觉着风里头清爽了不少，地里的新苗长得格外精神，难不成老辈儿传下来的『灵气复苏』真要来了？」";
            case RECOVERY -> "「这阵子山里水里的灵气越来越明显，连咱们做手艺的都沾了光。瓷釉更润、花草更香、酒也越酿越醇，真是个好时候。」";
            case GOLDEN_AGE -> "「现在到处都能瞧见御剑飞过去的修士，山野里奇花异木也多起来了。外头越是热闹，咱们这些守着炉火茶烟的手艺人，越得把这份安稳手艺传下去。」";
        };
        int doneTotal = CommissionData.totalCompleted(player);
        return "【当前天地灵潮：" + epochName + "】\n" + p.realName() + "想了想，开口道：\n" + reaction
                + "\n\n（你在九州各处已经帮着完成了 " + doneTotal + " 件委托，等往后大城和宗门悬赏榜建起来，这份人情肯定用得上。）";
    }

    private static DialogueOpenPayload handleAskCraft(ArtisanProfile p, ServerPlayerEntity player) {
        boolean newlyUnlocked = CompendiumData.unlockNode(player, p.compendiumNodeId(), true);
        String tip = switch (p) {
            case CHAI_YAN -> "「记好了，烧瓷得先拿二十四块耐火窑砖垒出 3×3×3 的空心馒头窑，底层正前放上古窑窑门，右键窑门就能合为一体。添足炭火、调好风门火候，泥坯放进去耐心等着就行。开窑偶尔裂一两件别心疼，火候和运气各占一半，这就是玩窑的乐趣！」";
            case SU_WANQING -> "「合香得先备好宽口宣德香炉和香灰，拿黄铜香篆把纹路压匀，引火点着慢慢烧，香气才稳。不同草木配出来的味儿不一样，别一股脑全混一块儿。」";
            case XIE_XINGZHOU -> "「点茶最讲究击拂那一下。建盏先温热，茶末调成膏，注水到合适水位后用竹筅快打起沫，最后还能拿茶膏在雪沫上随手画几笔，画完了摆在桌上看着也很舒服。」";
            case LIN_SHUYING -> "「插花讲究主客错落。挑只顺眼的瓷瓶或竹瓶，主枝立起来，客枝斜着衬一下，瓶口留点空隙，整间屋子的精气神就活起来了。」";
            case DUAN_CHANGFENG -> "「好酒急不得！酒坛灌满清水、丢进灵桃灵草，把红绸泥封拍严实，搬去阴凉地窖里让它自己慢慢酵透。成了酒直接拿酒葫芦一灌，出门走南闯北随时都能来一口。」";
            case SHEN_ZHUO -> "「……做琴也好，雕东西也罢，手不能急。先摆上刻刀架静下心一点点修，木纹顺了、音校准了，做出来的家伙才能陪你用很久。」";
        };
        String unlockNote = newlyUnlocked ? "\n\n✦ 【《仙工开物》已收录「" + p.craftName() + "」相关图录！】" : "";
        return buildNode(p, player, tip + unlockNote, backOptions());
    }

    private static DialogueOpenPayload buildCommissionNode(ArtisanProfile p, ServerPlayerEntity player) {
        ServerWorld sw = (ServerWorld) player.getEntityWorld();
        long today = sw.getTimeOfDay() / 24000L;

        if (CommissionData.completedToday(player, p.speakerId(), today)) {
            return buildNode(p, player,
                    "「今日的活计你都帮大忙了，歇歇脚吧！明日若有新缺的材料，我再请你搭把手。」",
                    backOptions());
        }

        CommissionDefinition active = CommissionManager.activeCommission(player, p.speakerId());
        if (active != null) {
            int have = CommissionManager.countRequiredInInventory(player, active.requiredItem().get());
            boolean ready = have >= active.requiredCount();
            String reqName = new ItemStack(active.requiredItem().get()).getName().getString();
            String rewName = new ItemStack(active.rewardItem().get()).getName().getString();
            String body = "【当前委托 · " + active.title() + "】\n"
                    + "「" + active.briefing() + "」\n\n"
                    + "需要：" + active.requiredCount() + " × " + reqName + "（当前持有 " + have + "）\n"
                    + "谢礼：" + active.rewardCount() + " × " + rewName
                    + " ｜ 信任 +" + active.trustReward() + " ｜ 游历感悟 +" + active.insightReward();
            List<DialogueOption> opts = new ArrayList<>();
            opts.add(new DialogueOption("commission_turnin",
                    ready ? "交付材料并领取谢礼" : "材料尚未备齐（还差 " + (active.requiredCount() - have) + " 个）",
                    "交付", ready));
            opts.add(new DialogueOption("root", "稍后再来", "返回", true));
            return buildNode(p, player, body, opts);
        }

        CommissionDefinition offer = CommissionManager.dailyOfferFor(player, p.speakerId(), today);
        if (offer == null) {
            return buildNode(p, player, "「今日手头倒是不缺东西，改天再来转转吧。」", backOptions());
        }
        String reqName = new ItemStack(offer.requiredItem().get()).getName().getString();
        String rewName = new ItemStack(offer.rewardItem().get()).getName().getString();
        String body = "【今日委托 · " + offer.title() + "】\n"
                + "「" + offer.briefing() + "」\n\n"
                + "需要：" + offer.requiredCount() + " × " + reqName + "\n"
                + "谢礼：" + offer.rewardCount() + " × " + rewName
                + " ｜ 信任 +" + offer.trustReward() + " ｜ 游历感悟 +" + offer.insightReward();
        List<DialogueOption> opts = List.of(
                new DialogueOption("commission_accept", "接下这桩委托", "接取", true),
                new DialogueOption("root", "先考虑一下", "返回", true)
        );
        return buildNode(p, player, body, opts);
    }

    private static DialogueOpenPayload handleAcceptCommission(ArtisanProfile p, ServerPlayerEntity player) {
        long today = player.getEntityWorld().getTimeOfDay() / 24000L;
        CommissionDefinition offer = CommissionManager.dailyOfferFor(player, p.speakerId(), today);
        if (offer == null) {
            return buildNode(p, player, "「今日并无空缺委托。」", backOptions());
        }
        CommissionData.setActive(player, p.speakerId(), offer.id(), today);
        player.getEntityWorld().playSound(null, player.getBlockPos(),
                SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 0.8F, 1.1F);
        return buildNode(p, player,
                "「好嘞，那就拜托你了！东西凑齐了随时拿回来找我。」\n\n✦ 【已接取委托：" + offer.title() + "】",
                backOptions());
    }

    private static DialogueOpenPayload handleCompleteCommission(ArtisanProfile p, ServerPlayerEntity player) {
        long today = player.getEntityWorld().getTimeOfDay() / 24000L;
        CommissionDefinition active = CommissionManager.activeCommission(player, p.speakerId());
        if (active == null || !CommissionManager.tryComplete(player, p.speakerId(), today)) {
            return buildNode(p, player, "「东西好像还差点儿，别急，凑齐了再拿过来就行。」", backOptions());
        }
        int trust = DialogueData.getTrust(player, p.speakerId());
        String rewName = new ItemStack(active.rewardItem().get()).getName().getString();
        return buildNode(p, player,
                "「太及时了！真是帮了大忙，这点薄礼请务必收下！」\n\n"
                        + "✦ 【委托完成：" + active.title() + "】\n"
                        + "获得：" + active.rewardCount() + " × " + rewName
                        + " ｜ 信任度 +" + active.trustReward() + "（当前 " + trust + "/100）｜ 游历感悟 +" + active.insightReward(),
                backOptions());
    }

    private static DialogueOpenPayload handleSignatureTrade(ArtisanProfile p, ServerPlayerEntity player) {
        int have = CommissionManager.countRequiredInInventory(player, p.tradeCostItem());
        String costName = new ItemStack(p.tradeCostItem()).getName().getString();
        String giveName = new ItemStack(p.tradeGiveItem()).getName().getString();
        if (have < p.tradeCostCount()) {
            return buildNode(p, player,
                    "「行囊里的" + costName + "还不太够（需要 " + p.tradeCostCount() + " 个，当前 " + have + " 个）。不急，攒够了随时来换。」",
                    backOptions());
        }
        int left = p.tradeCostCount();
        for (int i = 0; i < player.getInventory().size() && left > 0; i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isEmpty() && s.isOf(p.tradeCostItem())) {
                int take = Math.min(left, s.getCount());
                s.decrement(take);
                left -= take;
            }
        }
        ItemStack out = new ItemStack(p.tradeGiveItem(), p.tradeGiveCount());
        if (!player.getInventory().insertStack(out)) {
            player.dropItem(out, false);
        }
        DialogueData.addTrust(player, p.speakerId(), 3);
        player.getEntityWorld().playSound(null, player.getBlockPos(),
                SoundEvents.ENTITY_VILLAGER_TRADE, SoundCategory.PLAYERS, 0.8F, 1.05F);
        return buildNode(p, player,
                "「拿好拿好，这批" + giveName + "都是精挑细选的，拿回去放心用！」\n\n✦ 【已换得："
                        + p.tradeGiveCount() + " × " + giveName + "】",
                backOptions());
    }
}
