package com.qingning.aura_recovery.dialogue;

import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationEvents;
import com.qingning.aura_recovery.cultivation.CultivationProgression;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.cultivation.SpiritRootGrade;
import com.qingning.aura_recovery.cultivation.TribulationManager;
import com.qingning.aura_recovery.cultivation.WorldAuraManager;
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
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * 随身古修残魂「青玄子」的交互对话逻辑：
 * <ul>
 *   <li>根据玩家真实的境界、五行灵根、当前世界/区块灵气浓度动态答疑；</li>
 *   <li>支持每日论道、奉上精炼灵石温养残魂以提升信任度；</li>
 *   <li>信任度达到 25 / 55 / 85 时依次赐予《上清聚气诀》《九转玄功》《青莲剑诀》传承玉简。</li>
 * </ul>
 */
public final class RemnantSoulDialogue {

    public static final String SPEAKER_ID = "remnant_soul";
    private static final String SPEAKER_NAME = "青玄残魂";
    private static final String SPEAKER_TITLE = "太古剑宗 · 随身残魂";
    private static final String PORTRAIT_ID = "remnant_soul";

    private static final String REWARD_ENTER_DAO = "remnant_soul:enter_dao";
    private static final String REWARD_QI_GATHERING = "remnant_soul:qi_gathering";
    private static final String REWARD_SHANGQING = "remnant_soul:shangqing_primordial";
    private static final String REWARD_NINE_TURNS = "remnant_soul:nine_turns";
    private static final String REWARD_AZURE_SWORD = "remnant_soul:azure_sword";

    private RemnantSoulDialogue() {
    }

    public static DialogueOpenPayload handle(ServerPlayerEntity player, String choiceId) {
        if (CultivationData.remnantSoulStage(player) < 2) {
            return null;
        }
        if (choiceId == null || "root".equals(choiceId)) {
            return buildNode(player, greetingText(player), mainOptions(player));
        }

        return switch (choiceId) {
            case "enter_dao" -> handleEnterDao(player);
            case "ask_self" -> buildNode(player, analyzeSelf(player), subBackOptions(player));
            case "ask_aura" -> buildNode(player, analyzeAura(player), subBackOptions(player));
            case "ask_cultivation" -> buildNode(player, explainCultivation(player), subBackOptions(player));
            case "daily_dao" -> handleDailyDao(player);
            case "offer_stone" -> handleOfferStone(player);
            case "inheritance_menu" -> buildInheritanceMenu(player);
            case "claim_qi" -> handleClaim(player, REWARD_QI_GATHERING, 25, ModItems.QI_GATHERING_SLIP,
                    "《基础吐纳诀》",
                    "「这阵子相处下来，你也算踏实。这枚《基础吐纳诀》玉简便拿去吧，打坐吐纳时主运这门心法，走周天会顺手不少。」");
            case "claim_shangqing" -> handleClaim(player, REWARD_SHANGQING, 40, ModItems.SHANGQING_PRIMORDIAL_SLIP,
                    "《上清混元功》",
                    "「你既已步入炼气之境，这卷正统心法《上清混元功》便传予你吧。它最善调和杂灵根、扩充气海上限，日后筑基也能稳扎稳打。」");
            case "claim_nine_turns" -> handleClaim(player, REWARD_NINE_TURNS, 55, ModItems.NINE_TURNS_BODY_SLIP,
                    "《九转玄功》",
                    "「小友心性稳当，这门《九转玄功》留在手里也算得其所托。它是体修的路子，练到小成便能使出『玄功震地』，被围住时震退强敌很管用。」（主修后战斗时按 [G] 施放）");
            case "claim_azure_sword" -> handleClaim(player, REWARD_AZURE_SWORD, 85, ModItems.AZURE_SWORD_ART_SLIP,
                    "《青莲剑诀》",
                    "「没想到沉睡这么久，还能亲手把这门剑诀传出去。」青玄残魂轻叹一声，笑意真切，「这便是当年剑宗压箱底的《青莲剑诀》，往后这方天地的路，就看小友自己走了。」");
            default -> buildNode(player, greetingText(player), mainOptions(player));
        };
    }

    private static DialogueOpenPayload buildNode(ServerPlayerEntity player, String body, List<DialogueOption> options) {
        int trust = DialogueData.getTrust(player, SPEAKER_ID);
        return new DialogueOpenPayload(
                SPEAKER_ID,
                SPEAKER_NAME,
                SPEAKER_TITLE,
                PORTRAIT_ID,
                trust,
                DialogueData.MAX_TRUST,
                DialogueData.trustTierLabel(trust),
                body,
                options
        );
    }

    private static String greetingText(ServerPlayerEntity player) {
        int trust = DialogueData.getTrust(player, SPEAKER_ID);
        if (CultivationData.stage(player) == CultivationStage.MORTAL) {
            return "「……过了这么久，我这一缕残魂居然还有幸能再度苏醒？」一缕微弱的青色残魂突兀地出现在空气中，打量着你，「小家伙，看来就是你让我醒来了。你现在还是凡胎肉身，灵台尚未开启，既然我有幸从你身上汲取了神魂，自然也要回馈于你。若想试试修行，我可以引你感应灵气；有什么疑问也不必匆忙，慢慢提问即可。」";
        }
        if (trust >= 85) {
            return "「小友，你来了。」青玄残魂眸中青光温和，周身魂火凝实如玉，「这阵子多亏有你照拂，我这一缕残魂倒真有了几分旧日的光景。今日唤我出来，是修行上遇着什么坎了，还是想随便聊聊？」";
        }
        if (trust >= 55) {
            return "「小友，别来无恙。」残魂虚影自你眉心浮现，拂袖含笑，「我魂近来稳固不少，多亏小友帮助。所以今日唤我出来，是为何事？」";
        }
        if (trust >= 25) {
            return "「嗯？是小友啊。」一缕青色魂火悠悠聚作道人虚影，「看你气息比前几日沉稳了不少。关于灵根、灵脉或是功法有什么拿不准的，尽管说便是。」";
        }
        return "「……过了这么久，我这一缕残魂居然还有幸能再度苏醒？」一缕微弱的青色残魂突兀地出现在空气中，打量着你，「小家伙，看来就是你让我醒来了，既然我有幸从你身上汲取了神魂，自然也要回馈于你，我知道你可能有很多疑问，不必匆忙，慢慢提问即可。」";
    }

    private static List<DialogueOption> mainOptions(ServerPlayerEntity player) {
        long day = player.getEntityWorld().getTimeOfDay() / 24000L;
        boolean canDaily = DialogueData.canDailyChat(player, SPEAKER_ID, day);
        boolean hasStone = findSpiritStoneSlot(player) >= 0;

        List<DialogueOption> opts = new ArrayList<>();
        if (CultivationData.stage(player) == CultivationStage.MORTAL) {
            opts.add(new DialogueOption("enter_dao", "请前辈引我引气入体（踏入炼气前期）", "入道", true));
        }
        opts.add(new DialogueOption("ask_self", "帮我看看灵根和现在的境界吧", "问询", true));
        opts.add(new DialogueOption("ask_aura", "这方世界的灵气到底是怎么回事？", "问询", true));
        opts.add(new DialogueOption("ask_cultivation", "平时该怎么打坐运功、学功法？", "问询", true));
        opts.add(new DialogueOption("daily_dao",
                canDaily ? "和前辈聊聊修行心得（每日一次 · 信任+10）" : "今天已经聊过修行心得了（明日再来）",
                "论道", canDaily));
        opts.add(new DialogueOption("offer_stone",
                hasStone ? "送一枚精炼灵石帮你稳固残魂（信任+15）" : "送精炼灵石稳固残魂（背包暂无精炼灵石）",
                "温养", hasStone));
        opts.add(new DialogueOption("inheritance_menu", "问问前辈手里留着的旧功法", "传承", true));
        opts.add(new DialogueOption("close", "没什么事了，改天再聊", "暂别", true));
        return opts;
    }

    private static List<DialogueOption> subBackOptions(ServerPlayerEntity player) {
        List<DialogueOption> opts = new ArrayList<>();
        opts.add(new DialogueOption("root", "还想问点别的", "返回", true));
        opts.add(new DialogueOption("inheritance_menu", "看看前辈的传承", "传承", true));
        opts.add(new DialogueOption("close", "多谢前辈，先忙去了", "暂别", true));
        return opts;
    }

    private static String analyzeSelf(ServerPlayerEntity player) {
        CultivationStage stage = CultivationData.stage(player);
        int rootMask = CultivationData.ensureSpiritRoots(player);
        List<SpiritElement> roots = new ArrayList<>();
        for (SpiritElement e : SpiritElement.values()) {
            if ((rootMask & e.bit()) != 0) {
                roots.add(e);
            }
        }
        SpiritRootGrade grade = CultivationData.spiritRootGrade(player);
        double realm = player.getAttributeValue(AuraRecoveryAttributes.REALM);
        double cap = stage.maxValue();

        String rootNames = roots.isEmpty()
                ? "未觉醒"
                : roots.stream().map(e -> Text.translatable(e.translationKey()).getString()).collect(Collectors.joining("、"));
        String stageName = Text.translatable(stage.translationKey()).getString();
        String gradeName = Text.translatable(grade.translationKey()).getString();

        StringBuilder sb = new StringBuilder();
        sb.append("「让我瞧瞧……」青玄残魂指尖微动，一缕清光顺着你的经脉轻轻掠过。\n");
        sb.append("「你身负【").append(gradeName).append(" · ").append(rootNames).append("】，");
        if (roots.size() == 1) {
            sb.append("单灵根吐纳最纯，以后挑同属性的灵石来用，炼化起来极快；");
        } else if (roots.size() >= 3) {
            sb.append("多灵根破境要攒的灵气是多些，但气海容量也比常人大得多，越往后越占便宜。");
        } else {
            sb.append("根骨还算周正，攻守都不偏科。");
        }
        sb.append("眼下境界是【").append(stageName).append("】（修为 ")
                .append(String.format(Locale.ROOT, "%.0f/%.0f", realm, cap)).append("）。");

        CultivationStage next = stage.next();
        if (stage == CultivationStage.MORTAL) {
            sb.append("你现在还没引气开窍，选『引气入体』让我帮你推一把，或者自己去荒山古迹找块无字残碑静坐片刻，都能正式踏入炼气前期。」");
        } else if (next == null) {
            sb.append("你居然已经走到了这一界的大乘绝巅，连我也挑不出什么能指点的了。」");
        } else if (TribulationManager.requiresTribulation(next)) {
            sb.append("再往前一步就是【").append(Text.translatable(next.translationKey()).getString())
                    .append("】，到那时天雷会落下来，普通铁甲根本挡不住。千万记得找块空旷地方，把灵气、丹药和护身法阵备齐再安心冲关。」（按 [K] 打开修炼卷轴破境）");
        } else {
            sb.append("下一重【").append(Text.translatable(next.translationKey()).getString())
                    .append("】还不至于引来天雷，等修为和灵气都攒满了，顺势破境就能过去。」（按 [K] 打开修炼卷轴破境）");
        }
        return sb.toString();
    }

    private static String analyzeAura(ServerPlayerEntity player) {
        ServerWorld world = (ServerWorld) player.getEntityWorld();
        WorldAuraManager.AuraReading reading = WorldAuraManager.sample(world, player.getBlockPos());
        double worldD = reading.worldDensity();
        double chunkB = reading.chunkBonus();
        double total = reading.totalDensity();
        String tier = Text.translatable(reading.tierTranslationKey()).getString();

        return "「我刚替你探了探周围，这儿的灵气大概在【" + tier + "】的水准（总浓度 "
                + String.format(Locale.ROOT, "%.2f", total) + "：天地大势 "
                + String.format(Locale.ROOT, "%.2f", worldD) + " + 这一带地脉灵物 +"
                + String.format(Locale.ROOT, "%.2f", chunkB) + "）。\n"
                + "说起来，沉寂这么久的天地不会自己莫名其妙就复苏。整片世界的灵气回暖，多半得靠你去一点点推动，比如寻到被尘封的旧地脉把它们重新打开。至于那些占山为王的强横妖魔，它们自己身上早没什么灵气了，斩杀它们并不会凭空变出灵气，倒像是替这方天地松开一道枷锁，把原本被死死压住的灵气上限解封出来。\n"
                + "平常路过山野里那些露天的晶洞，虽然算不上真正的大灵脉，但也能把所在那一小片地界的灵气垫高不少。另外听闻村里偶有痴迷古物的【考古学家】（摆张古籍案就能招来），有空也可以去看看，兴许能淘到几枚旧玉简。」";
    }

    private static String explainCultivation(ServerPlayerEntity player) {
        return "「倒也没那么玄乎，你记住这三件事就行：\n"
                + "1. 找个清净地方盘腿打坐，可以拿精炼灵石放在一旁助兴，顺着经脉脉动运转周天，合上节拍修为涨得很快。（按 [Z] 打坐，光点入环按 [空格] 运转周天）\n"
                + "2. 捡到【功法玉简】静心参悟便能学会，以后再捡到同款的也别扔，再看一遍照样能涨熟练度。（手持玉简右键参悟）\n"
                + "3. 平日里可以随时调整自己主修的功法。要是主修了《青莲剑诀》或《九转玄功》这类路子，交手时灵气一涌便能使出绝招。」（按 [K] 切换主修功法，战斗中按 [G] 施放神通）";
    }

    private static DialogueOpenPayload handleEnterDao(ServerPlayerEntity player) {
        if (CultivationData.stage(player) != CultivationStage.MORTAL) {
            return buildNode(player, "「小友早就踏进修行门里了，平时安稳打坐吐纳便是。」", subBackOptions(player));
        }
        CultivationEvents.enterBodyRefining(player);
        int trust = DialogueData.addTrust(player, SPEAKER_ID, 10);
        String extra = "";
        if (!DialogueData.hasClaimed(player, REWARD_ENTER_DAO)) {
            DialogueData.markClaimed(player, REWARD_ENTER_DAO);
            ItemStack slip = new ItemStack(ModItems.BASIC_BODY_TEMPERING_SLIP);
            String slipName = slip.getName().getString();
            if (!player.getInventory().insertStack(slip)) {
                player.dropItem(slip, false);
            }
            extra = "\n【已获得：" + slipName + "】";
        }
        return buildNode(player,
                "青玄残魂并指轻点，一缕清凉灵气顺着你周身窍穴缓缓游走了一圈。\n"
                        + "「成了，灵台已经推开，你现在算正式踏进【炼气前期】了。往后随时可以盘腿打坐吐纳，想顺带打熬筋骨也不耽误。"
                        + "这枚《基础炼体术》玉简算是我顺手送的见面礼，有空拿去看看吧。」\n"
                        + "（按 [Z] 盘膝打坐，按 [K] 查看修炼卷轴）"
                        + extra + "\n【已引气入体 · 炼气前期 ｜ 残魂信任度 +10（当前 " + trust + "/100）】",
                subBackOptions(player));
    }

    private static DialogueOpenPayload handleDailyDao(ServerPlayerEntity player) {
        long day = player.getEntityWorld().getTimeOfDay() / 24000L;
        if (!DialogueData.canDailyChat(player, SPEAKER_ID, day)) {
            return buildNode(player, "「今天聊得够多了，修行上的事贪多嚼不烂。小友先回去自己琢磨琢磨，明天再来找我聊吧。」", subBackOptions(player));
        }
        DialogueData.markDailyChat(player, SPEAKER_ID, day);
        int trust = DialogueData.addTrust(player, SPEAKER_ID, 10);
        EntityAttributeInstance realmInst = player.getAttributeInstance(AuraRecoveryAttributes.REALM);
        if (realmInst != null) {
            double next = CultivationProgression.clampRealmValue(CultivationData.stage(player), realmInst.getBaseValue() + 15.0);
            realmInst.setBaseValue(next);
        }
        spawnSpiritFeedback(player);
        return buildNode(player,
                "「嗯，你这想法倒挺有意思，听着让我想起早些年同师兄弟论剑的日子。」\n"
                        + "青玄残魂轻轻点头，一缕清凉灵意悄然落入你的识海。\n"
                        + "【修为 +15 ｜ 残魂信任度 +10（当前 " + trust + "/100）】",
                subBackOptions(player));
    }

    private static DialogueOpenPayload handleOfferStone(ServerPlayerEntity player) {
        int slot = findSpiritStoneSlot(player);
        if (slot < 0) {
            return buildNode(player, "「你身上这会儿并没有精炼灵石，不用刻意去找，日后顺路挖到炼好了再说也不迟。」", subBackOptions(player));
        }
        ItemStack stack = player.getInventory().getStack(slot);
        String stoneName = stack.getName().getString();
        stack.decrement(1);
        int trust = DialogueData.addTrust(player, SPEAKER_ID, 15);
        spawnSpiritFeedback(player);
        return buildNode(player,
                "你取出一枚【" + stoneName + "】，灵石很快化作细碎灵光散入青玄残魂之中，虚影看上去凝实了不少。\n"
                        + "「这灵气够干净的。多谢小友费心，有了它，我这缕残魂又能安稳好一阵子了。」\n"
                        + "【消耗 1 枚精炼灵石 ｜ 残魂信任度 +15（当前 " + trust + "/100）】",
                subBackOptions(player));
    }

    private static DialogueOpenPayload buildInheritanceMenu(ServerPlayerEntity player) {
        int trust = DialogueData.getTrust(player, SPEAKER_ID);
        boolean c1 = DialogueData.hasClaimed(player, REWARD_QI_GATHERING);
        boolean cShangqing = DialogueData.hasClaimed(player, REWARD_SHANGQING);
        boolean c2 = DialogueData.hasClaimed(player, REWARD_NINE_TURNS);
        boolean c3 = DialogueData.hasClaimed(player, REWARD_AZURE_SWORD);
        boolean atLeastQi = CultivationData.stage(player).ordinal() >= CultivationStage.QI_REFINING.ordinal();

        List<DialogueOption> opts = new ArrayList<>();
        opts.add(new DialogueOption("claim_qi",
                c1 ? "《基础吐纳诀》玉简（已得）" : "请教《基础吐纳诀》（需信任度 25）",
                c1 ? "已得" : "传承", !c1 && trust >= 25));
        opts.add(new DialogueOption("claim_shangqing",
                cShangqing ? "《上清混元功》玉简（已得）" : "请教正统心法《上清混元功》（炼气期 · 信任 40）",
                cShangqing ? "已得" : "传承", !cShangqing && atLeastQi && trust >= 40));
        opts.add(new DialogueOption("claim_nine_turns",
                c2 ? "《九转玄功》玉简（已得）" : "请教《九转玄功》（需信任度 55）",
                c2 ? "已得" : "传承", !c2 && trust >= 55));
        opts.add(new DialogueOption("claim_azure_sword",
                c3 ? "《青莲剑歌》玉简（已得）" : "请教《青莲剑歌》（需信任度 85）",
                c3 ? "已得" : "传承", !c3 && trust >= 85));
        opts.add(new DialogueOption("root", "先不看了，返回上一层", "返回", true));

        String body = "「我神魂深处还压着三卷旧法，都不是拿来随便外传的东西，总得等咱们多相处些日子，摸清彼此脾性才放心交给你。\n"
                + "当前信任度：" + trust + " / 100（" + DialogueData.trustTierLabel(trust) + "）。\n"
                + "平日里多来聊聊修行心得，或是顺手用精炼灵石帮我稳稳魂，自然就熟络了。」";
        return buildNode(player, body, opts);
    }

    private static DialogueOpenPayload handleClaim(ServerPlayerEntity player, String rewardKey, int requiredTrust,
                                                   Item slipItem, String techName, String successLine) {
        int trust = DialogueData.getTrust(player, SPEAKER_ID);
        if (DialogueData.hasClaimed(player, rewardKey)) {
            return buildNode(player, "「" + techName + "我不是已经交给你了嘛，自己多练练就好。」", subBackOptions(player));
        }
        if (trust < requiredTrust) {
            return buildNode(player,
                    "「别急，这门" + techName + "火候还没到，等咱们再熟些（信任度达到 " + requiredTrust + "，当前 " + trust + "）我再教给你。」",
                    subBackOptions(player));
        }
        DialogueData.markClaimed(player, rewardKey);
        ItemStack slip = new ItemStack(slipItem);
        String slipName = slip.getName().getString();
        if (!player.getInventory().insertStack(slip)) {
            player.dropItem(slip, false);
        }
        spawnSpiritFeedback(player);
        player.getEntityWorld().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 0.75F, 1.15F);
        return buildNode(player, successLine + "\n【已获得：" + slipName + "】", subBackOptions(player));
    }

    private static int findSpiritStoneSlot(ServerPlayerEntity player) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isEmpty() && s.getItem() instanceof SpiritStoneItem) {
                return i;
            }
        }
        return -1;
    }

    private static void spawnSpiritFeedback(ServerPlayerEntity player) {
        if (player.getEntityWorld() instanceof ServerWorld sw) {
            sw.spawnParticles(new SpiritAuraParticleEffect(0x5AE8D8),
                    player.getX(), player.getY() + 1.2, player.getZ(),
                    14, 0.45, 0.45, 0.45, 0.03);
            sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.7F, 1.25F);
        }
    }
}
