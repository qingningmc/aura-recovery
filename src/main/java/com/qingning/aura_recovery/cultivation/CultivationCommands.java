package com.qingning.aura_recovery.cultivation;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.qingning.aura_recovery.registry.AuraRecoveryAttributes;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.CommandSource;
import net.minecraft.command.DefaultPermissions;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.Optional;

/**
 * 修仙体系的指令（暂时用它来驱动破境/修习，等以后有正经玩法再替换）。
 *
 * <pre>
 * /cultivation info                      查看当前境界、层数、修为、灵气、功法
 * /cultivation breakthrough              破境（炼体→炼气需修为≥100；炼气→筑基需≥9层；其余境界按入口修为）
 * /cultivation set &lt;value&gt;               直接设置修为（需权限 2；会自动按境界夹紧）
 * /cultivation qi get|set &lt;value&gt;        查看/设置灵气（set 需权限 2）
 * /cultivation technique list            查看已修习功法
 * /cultivation technique learn &lt;id&gt;      修习一门功法（暂时没有任何效果）
 * /cultivation practice &lt;id&gt;             运功：按功法加修为
 * /realm ...                             同 /cultivation（别名）
 * </pre>
 */
public final class CultivationCommands {

    private CultivationCommands() {
    }

    private static final SuggestionProvider<ServerCommandSource> TECHNIQUE_SUGGESTIONS =
            (context, builder) -> CommandSource.suggestIdentifiers(
                    CultivationTechniques.all().stream().map(CultivationTechniques.Technique::id), builder);

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            LiteralCommandNode<ServerCommandSource> root = dispatcher.register(
                    CommandManager.literal("cultivation")
                            .then(CommandManager.literal("info")
                                    .executes(CultivationCommands::info))
                            .then(CommandManager.literal("breakthrough")
                                    .executes(CultivationCommands::breakthrough))
                            .then(CommandManager.literal("sea")
                                    .executes(CultivationCommands::sea))
                            .then(CommandManager.literal("set")
                                    .requires(source -> source.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS))
                                    .then(CommandManager.argument("value", DoubleArgumentType.doubleArg(0.0))
                                            .executes(CultivationCommands::setRealm)))
                            .then(CommandManager.literal("stage")
                                    .requires(source -> source.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS))
                                    .then(CommandManager.argument("stage", StringArgumentType.word())
                                            .suggests((ctx, b) -> CommandSource.suggestMatching(
                                                    java.util.Arrays.stream(CultivationStage.values()).map(CultivationStage::id), b))
                                            .executes(CultivationCommands::setStage)))
                            .then(CommandManager.literal("qi")
                                    .then(CommandManager.literal("get")
                                            .executes(CultivationCommands::info))
                                    .then(CommandManager.literal("set")
                                            .requires(source -> source.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS))
                                            .then(CommandManager.argument("value", DoubleArgumentType.doubleArg(0.0))
                                                    .executes(CultivationCommands::setQi))))
                            .then(CommandManager.literal("physique")
                                    .then(CommandManager.literal("set")
                                            .requires(source -> source.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS))
                                            .then(CommandManager.argument("value", DoubleArgumentType.doubleArg(0.0))
                                                    .executes(CultivationCommands::setPhysique))))
                            .then(CommandManager.literal("technique")
                                    .then(CommandManager.literal("list")
                                            .executes(CultivationCommands::listTechniques))
                                    .then(CommandManager.literal("learn")
                                            .requires(source -> source.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS))
                                            .then(CommandManager.argument("id", IdentifierArgumentType.identifier())
                                                    .suggests(TECHNIQUE_SUGGESTIONS)
                                                    .executes(CultivationCommands::learnTechnique))))
                            .then(CommandManager.literal("practice")
                                    .requires(source -> source.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS))
                                    .then(CommandManager.argument("id", IdentifierArgumentType.identifier())
                                            .suggests(TECHNIQUE_SUGGESTIONS)
                                            .executes(CultivationCommands::practice)))
                            .then(CommandManager.literal("root")
                                    .then(CommandManager.literal("get")
                                            .executes(CultivationCommands::getRoots))
                                    .then(CommandManager.literal("reroll")
                                            .requires(source -> source.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS))
                                            .executes(CultivationCommands::rerollRoots))
                                    .then(CommandManager.literal("set")
                                            .requires(source -> source.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS))
                                            .then(CommandManager.argument("mask", IntegerArgumentType.integer(1, SpiritElement.ALL_MASK))
                                                    .executes(CultivationCommands::setRoots)))
                                    .then(CommandManager.literal("grade")
                                            .requires(source -> source.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS))
                                            .then(CommandManager.argument("tier", StringArgumentType.word())
                                                    .suggests((ctx, b) -> CommandSource.suggestMatching(
                                                            List.of("mortal", "spirit", "earth", "heaven", "chaos"), b))
                                                    .executes(CultivationCommands::setRootGrade))))
                            .then(CommandManager.literal("aura")
                                    .then(CommandManager.literal("get")
                                            .executes(CultivationCommands::getAura))
                                    .then(CommandManager.literal("world")
                                            .requires(source -> source.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS))
                                            .then(CommandManager.literal("reset")
                                                    .executes(CultivationCommands::resetWorldAura))
                                            .then(CommandManager.argument("value", DoubleArgumentType.doubleArg(WorldAuraState.MIN_DENSITY, WorldAuraState.MAX_DENSITY))
                                                    .executes(CultivationCommands::setWorldAura))))
                            .then(CommandManager.literal("sword")
                                    .then(CommandManager.literal("info")
                                            .executes(CultivationCommands::swordInfo))
                                    .then(CommandManager.literal("xp")
                                            .requires(source -> source.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS))
                                            .then(CommandManager.argument("value", IntegerArgumentType.integer(0, 10000))
                                                    .executes(CultivationCommands::setSwordXp)))
                                    .then(CommandManager.literal("intent")
                                            .requires(source -> source.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS))
                                            .then(CommandManager.argument("style", StringArgumentType.word())
                                                    .suggests((ctx, b) -> CommandSource.suggestMatching(
                                                            java.util.Arrays.stream(com.qingning.aura_recovery.sword.SwordIntentStyle.values())
                                                                    .map(com.qingning.aura_recovery.sword.SwordIntentStyle::id), b))
                                                    .executes(CultivationCommands::setSwordIntent)))
                                    .then(CommandManager.literal("momentum")
                                            .requires(source -> source.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS))
                                            .then(CommandManager.argument("value", IntegerArgumentType.integer(0, 100))
                                                    .executes(CultivationCommands::setSwordMomentum)))
                                    .then(CommandManager.literal("nurture")
                                            .requires(source -> source.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS))
                                            .then(CommandManager.argument("value", IntegerArgumentType.integer(0, 100))
                                                    .executes(CultivationCommands::setSwordNurture))))
                            .then(CommandManager.literal("body")
                                    .then(CommandManager.literal("info")
                                            .executes(CultivationCommands::bodyInfo))
                                    .then(CommandManager.literal("xp")
                                            .requires(source -> source.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS))
                                            .then(CommandManager.argument("value", IntegerArgumentType.integer(0, 10000))
                                                    .executes(CultivationCommands::setBodyXp)))
                                    .then(CommandManager.literal("bloodqi")
                                            .requires(source -> source.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS))
                                            .then(CommandManager.argument("value", IntegerArgumentType.integer(0, 100))
                                                    .executes(CultivationCommands::setBloodQi)))
                                    .then(CommandManager.literal("afterglow")
                                            .requires(source -> source.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS))
                                            .then(CommandManager.argument("seconds", IntegerArgumentType.integer(0, 600))
                                                    .executes(CultivationCommands::setBathAfterglow)))));
            // 别名
            dispatcher.register(CommandManager.literal("realm").redirect(root));
        });
    }

    // ------------------------------------------------------------------ info
    private static int setStage(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        String raw = StringArgumentType.getString(context, "stage").toLowerCase(java.util.Locale.ROOT);
        CultivationStage target = CultivationStage.byId(raw);
        CultivationData.setStage(player, target);
        CultivationData.setSubRealm(player, SubRealm.EARLY);
        if (target == CultivationStage.MORTAL) {
            CultivationData.setRemnantSoulStage(player, 0);
            CultivationData.setPendantCarrySeconds(player, 0);
            CultivationData.setPendantSoulAbsorbed(player, 0.0);
            CultivationData.setPendantEncounterState(player, 0);
            CultivationData.setLootChestsOpened(player, 0);
            CultivationData.setPendantTargetChest(player, 0);
            CultivationData.setPendantMissingSeconds(player, 0);
            CultivationData.setHKeyPressCount(player, 0);
            CultivationData.setSoulPower(player, 20.0);
            CultivationData.setQi(player, 0.0);
        }
        EntityAttributeInstance realmAttr = player.getAttributeInstance(AuraRecoveryAttributes.REALM);
        if (realmAttr != null) {
            realmAttr.setBaseValue(target.entryValue());
        }
        CultivationStats.apply(player);
        context.getSource().sendFeedback(() -> Text.translatable("cultivation.command.stage_set",
                Text.translatable(target.translationKey())), false);
        return 1;
    }

    private static int info(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        CultivationStage stage = CultivationData.stage(player);
        double realm = CultivationStats.realmOf(player);

        SubRealm sub = CultivationData.subRealm(player);
        double maxQi = CultivationProgression.maxQi(stage, sub, CultivationData.ensureSpiritRoots(player));
        double cap = CultivationProgression.subRealmCap(stage, sub);

        context.getSource().sendFeedback(() -> Text.translatable("cultivation.info.realm",
                stage == CultivationStage.MORTAL
                        ? Text.translatable(stage.translationKey())
                        : Text.translatable("hud.aura_recovery.stage_sub",
                                Text.translatable(stage.translationKey()),
                                Text.translatable(sub.translationKey())),
                format(realm), format(cap)), false);
        context.getSource().sendFeedback(() -> Text.translatable("cultivation.info.physique",
                format(CultivationData.physique(player))), false);
        context.getSource().sendFeedback(() -> Text.literal("游历感悟：" + CultivationData.insight(player)
                + " | 心性：" + CultivationData.mindState(player)
                + " | 神魂：" + format(CultivationData.soulPower(player))
                + "/" + format(CultivationData.maxSoulPower(stage))), false);

        context.getSource().sendFeedback(() -> Text.translatable("cultivation.info.qi",
                format(CultivationData.qi(player)), format(maxQi)), false);
        List<String> learned = CultivationData.techniques(player);
        context.getSource().sendFeedback(() -> Text.translatable("cultivation.info.techniques", learned.size()), false);
        if (learned.isEmpty()) {
            context.getSource().sendFeedback(() -> Text.translatable("cultivation.technique.none"), false);
        } else {
            for (String techniqueId : learned) {
                context.getSource().sendFeedback(
                        () -> Text.translatable("cultivation.technique.entry", techniqueName(techniqueId)), false);
            }
        }
        context.getSource().sendFeedback(() -> Text.translatable("cultivation.info.shenshi",
                format(stage.shenShiRange())), false);
        return 1;
    }

    // ---------------------------------------------------------- breakthrough
    private static int breakthrough(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        return TribulationManager.attemptBreakthrough(player) ? 1 : 0;
    }

    // -------------------------------------------------------------- set 修为
    private static int setRealm(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        double clamped = setRealmValue(player, DoubleArgumentType.getDouble(context, "value"));
        CultivationStats.apply(player);
        context.getSource().sendFeedback(() -> Text.translatable("cultivation.set.done", format(clamped)), true);
        return 1;
    }

    /** 写入修为值（自动按当前境界夹紧：炼体最多到炼气门槛的 133%）。 */
    private static double setRealmValue(ServerPlayerEntity player, double value) {
        EntityAttributeInstance instance = player.getAttributeInstance(AuraRecoveryAttributes.REALM);
        if (instance == null) {
            return 0.0;
        }
        double clamped = CultivationProgression.clampRealmValue(CultivationData.stage(player), value);
        instance.setBaseValue(clamped);
        return clamped;
    }

    // -------------------------------------------------------------- 灵气
    private static int setQi(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        double value = DoubleArgumentType.getDouble(context, "value");
        CultivationData.setQi(player, value);
        context.getSource().sendFeedback(() -> Text.translatable("cultivation.qi.set.done", format(CultivationData.qi(player))), true);
        return 1;
    }

    // -------------------------------------------------------------- 体魄
    private static int setPhysique(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        double value = DoubleArgumentType.getDouble(context, "value");
        CultivationData.setPhysique(player, value);
        CultivationStats.apply(player);
        context.getSource().sendFeedback(() -> Text.translatable("cultivation.physique.set.done",
                format(CultivationData.physique(player))), true);
        return 1;
    }

    // -------------------------------------------------------------- 功法
    private static int listTechniques(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        var learned = CultivationData.techniques(player);
        if (learned.isEmpty()) {
            context.getSource().sendFeedback(() -> Text.translatable("cultivation.technique.none"), false);
            return 1;
        }
        for (String id : learned) {
            context.getSource().sendFeedback(() -> Text.translatable("cultivation.technique.entry", techniqueName(id)), false);
        }
        return 1;
    }

    private static int learnTechnique(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        Identifier id = IdentifierArgumentType.getIdentifier(context, "id");

        Optional<CultivationTechniques.Technique> found = CultivationTechniques.find(id);
        if (found.isEmpty()) {
            context.getSource().sendError(Text.translatable("cultivation.learn.unknown", id.toString()));
            return 0;
        }
        CultivationTechniques.Technique technique = found.get();
        if (CultivationData.stage(player).ordinal() < technique.minStage().ordinal()) {
            context.getSource().sendError(Text.translatable("cultivation.practice.stage_too_low",
                    Text.translatable(technique.minStage().translationKey())));
            return 0;
        }
        if (!CultivationData.learnTechnique(player, id.toString())) {
            context.getSource().sendFeedback(() -> Text.translatable("cultivation.learn.already",
                    Text.translatable(technique.translationKey())), false);
            return 1;
        }
        context.getSource().sendFeedback(() -> Text.translatable("cultivation.learn.done",
                Text.translatable(technique.translationKey())), true);
        return 1;
    }

    private static int practice(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        Identifier id = IdentifierArgumentType.getIdentifier(context, "id");

        Optional<CultivationTechniques.Technique> found = CultivationTechniques.find(id);
        if (found.isEmpty()) {
            context.getSource().sendError(Text.translatable("cultivation.learn.unknown", id.toString()));
            return 0;
        }
        CultivationTechniques.Technique technique = found.get();
        if (!CultivationData.knowsTechnique(player, id.toString())) {
            context.getSource().sendError(Text.translatable("cultivation.practice.not_learned",
                    Text.translatable(technique.translationKey())));
            return 0;
        }
        if (CultivationData.stage(player).ordinal() < technique.minStage().ordinal()) {
            context.getSource().sendError(Text.translatable("cultivation.practice.stage_too_low",
                    Text.translatable(technique.minStage().translationKey())));
            return 0;
        }

        double before = CultivationStats.realmOf(player);
        double after = setRealmValue(player, before + technique.realmPerPractice());
        // 运功不只会涨修为：还按功法给体魄（聚气诀的体魄增益是 0）与灵气
        double physiqueBefore = CultivationData.physique(player);
        CultivationData.setPhysique(player, physiqueBefore + technique.physiquePerPractice());
        double qiBefore = CultivationData.qi(player);
        CultivationData.setQi(player, qiBefore + technique.qiPerPractice());
        CultivationStats.apply(player);
        context.getSource().sendFeedback(() -> Text.translatable("cultivation.practice.done",
                Text.translatable(technique.translationKey()),
                format(after - before),
                format(CultivationData.physique(player) - physiqueBefore),
                format(CultivationData.qi(player) - qiBefore)), true);
        return 1;
    }

    /** 识海：在识海内执行 = 离开，在外面执行 = 进入（需要已开辟识海，即筑基及以上）。 */
    private static int sea(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();

        if (SeaOfConsciousness.isInside(player)) {
            if (SeaOfConsciousness.leave(player)) {
                context.getSource().sendFeedback(() -> Text.translatable("cultivation.sea.left"), true);
                return 1;
            }
            context.getSource().sendError(Text.translatable("cultivation.sea.unavailable"));
            return 0;
        }

        if (!SeaOfConsciousness.isUnlocked(player)) {
            context.getSource().sendError(Text.translatable("cultivation.sea.locked",
                    Text.translatable(CultivationStage.FOUNDATION_ESTABLISHMENT.translationKey())));
            return 0;
        }
        if (!SeaOfConsciousness.enter(player)) {
            context.getSource().sendError(Text.translatable("cultivation.sea.unavailable"));
            return 0;
        }
        context.getSource().sendFeedback(() -> Text.translatable("cultivation.sea.entered",
                format(Math.min(SeaOfConsciousness.MAX_PLATFORM_RADIUS, CultivationData.stage(player).seaRadius()))), true);
        return 1;
    }

    // -------------------------------------------------------------- 五行灵根
    private static int getRoots(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        int mask = CultivationData.ensureSpiritRoots(player);
        SpiritRootGrade grade = CultivationData.spiritRootGrade(player);
        String names = formatRootNames(mask);
        context.getSource().sendFeedback(() -> Text.translatable("cultivation.root.info",
                Text.translatable(grade.translationKey()),
                Text.translatable(SpiritElement.countTranslationKey(mask)),
                names,
                Math.round(SpiritElement.qiCapacityMultiplier(mask) * 100.0),
                Math.round(SpiritElement.breakthroughQiMultiplier(mask) * 100.0),
                Math.round(SpiritElement.stoneQiRootMultiplier(mask) * 100.0)), false);
        return 1;
    }

    private static int rerollRoots(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        int rolled = SpiritElement.rollRandomMask(player.getRandom());
        SpiritRootGrade grade = SpiritRootGrade.rollRandom(player.getRandom());
        CultivationData.setSpiritRoots(player, rolled);
        CultivationData.setSpiritRootGrade(player, grade);
        context.getSource().sendFeedback(() -> Text.translatable("cultivation.root.set.done",
                Text.translatable(grade.translationKey()),
                Text.translatable(SpiritElement.countTranslationKey(rolled)),
                formatRootNames(rolled)), true);
        return 1;
    }

    private static int setRoots(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        int mask = IntegerArgumentType.getInteger(context, "mask");
        CultivationData.setSpiritRoots(player, mask);
        SpiritRootGrade grade = CultivationData.spiritRootGrade(player);
        context.getSource().sendFeedback(() -> Text.translatable("cultivation.root.set.done",
                Text.translatable(grade.translationKey()),
                Text.translatable(SpiritElement.countTranslationKey(mask)),
                formatRootNames(mask)), true);
        return 1;
    }

    private static int setRootGrade(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        String tier = StringArgumentType.getString(context, "tier");
        SpiritRootGrade grade = SpiritRootGrade.byId(tier);
        CultivationData.setSpiritRootGrade(player, grade);
        int mask = CultivationData.ensureSpiritRoots(player);
        context.getSource().sendFeedback(() -> Text.translatable("cultivation.root.set.done",
                Text.translatable(grade.translationKey()),
                Text.translatable(SpiritElement.countTranslationKey(mask)),
                formatRootNames(mask)), true);
        return 1;
    }

    private static String formatRootNames(int mask) {
        StringBuilder sb = new StringBuilder();
        for (SpiritElement el : SpiritElement.fromMask(mask)) {
            if (!sb.isEmpty()) {
                sb.append(" / ");
            }
            sb.append(el.glyph());
        }
        return sb.toString();
    }

    // -------------------------------------------------------------- 世界与区块灵气浓度
    private static int getAura(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        WorldAuraManager.AuraReading reading = WorldAuraManager.sample(player.getEntityWorld(), player.getBlockPos());
        context.getSource().sendFeedback(() -> Text.translatable("cultivation.aura.info",
                format(reading.totalDensity()),
                Text.translatable(reading.tierTranslationKey()),
                format(reading.worldDensity()),
                format(reading.chunkBonus())), false);
        return 1;
    }

    private static int setWorldAura(CommandContext<ServerCommandSource> context) {
        double value = DoubleArgumentType.getDouble(context, "value");
        WorldAuraManager.setWorldDensity(context.getSource().getServer(), value);
        context.getSource().sendFeedback(() -> Text.translatable("cultivation.aura.world.set", format(value)), true);
        return 1;
    }

    private static int resetWorldAura(CommandContext<ServerCommandSource> context) {
        WorldAuraManager.resetWorldDensity(context.getSource().getServer());
        context.getSource().sendFeedback(() -> Text.translatable("cultivation.aura.world.reset",
                format(WorldAuraState.INITIAL_DENSITY)), true);
        return 1;
    }

    // -------------------------------------------------------------- 剑修测试指令
    private static int swordInfo(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        var realm = com.qingning.aura_recovery.sword.SwordData.realm(player);
        var intent = com.qingning.aura_recovery.sword.SwordData.intent(player);
        context.getSource().sendFeedback(() -> Text.translatable("sword.aura_recovery.command.info",
                Text.translatable(realm.translationKey()),
                com.qingning.aura_recovery.sword.SwordData.swordHeartXp(player),
                Text.translatable(intent.translationKey()),
                com.qingning.aura_recovery.sword.SwordData.momentum(player),
                com.qingning.aura_recovery.sword.SwordData.nurture(player)), false);
        return 1;
    }

    private static int setSwordXp(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        int xp = IntegerArgumentType.getInteger(context, "value");
        com.qingning.aura_recovery.sword.SwordData.setSwordHeartXp(player, xp);
        var realm = com.qingning.aura_recovery.sword.SwordData.realm(player);
        context.getSource().sendFeedback(() -> Text.translatable("sword.aura_recovery.command.xp_set",
                xp, Text.translatable(realm.translationKey())), true);
        return 1;
    }

    private static int setSwordIntent(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        String id = StringArgumentType.getString(context, "style");
        var style = com.qingning.aura_recovery.sword.SwordIntentStyle.byId(id);
        com.qingning.aura_recovery.sword.SwordData.setIntent(player, style);
        context.getSource().sendFeedback(() -> Text.translatable("sword.aura_recovery.intent_switched",
                Text.translatable(style.translationKey())), true);
        return 1;
    }

    private static int setSwordMomentum(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        int val = IntegerArgumentType.getInteger(context, "value");
        com.qingning.aura_recovery.sword.SwordData.setMomentum(player, val);
        context.getSource().sendFeedback(() -> Text.literal("Sword momentum -> " + val), true);
        return 1;
    }

    private static int setSwordNurture(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        int val = IntegerArgumentType.getInteger(context, "value");
        com.qingning.aura_recovery.sword.SwordData.setNurture(player, val);
        context.getSource().sendFeedback(() -> Text.literal("Sword nurture -> " + val), true);
        return 1;
    }

    // -------------------------------------------------------------- 体修测试指令
    private static int bodyInfo(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        var realm = com.qingning.aura_recovery.body.BodyData.realm(player);
        context.getSource().sendFeedback(() -> Text.translatable("body.aura_recovery.command.info",
                Text.translatable(realm.translationKey()),
                com.qingning.aura_recovery.body.BodyData.bodyXp(player),
                com.qingning.aura_recovery.body.BodyData.bloodQi(player),
                com.qingning.aura_recovery.body.BodyData.bathAfterglowTicks(player) / 20), false);
        return 1;
    }

    private static int setBodyXp(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        int xp = IntegerArgumentType.getInteger(context, "value");
        com.qingning.aura_recovery.body.BodyData.setBodyXp(player, xp);
        var realm = com.qingning.aura_recovery.body.BodyData.realm(player);
        context.getSource().sendFeedback(() -> Text.translatable("body.aura_recovery.command.xp_set",
                xp, Text.translatable(realm.translationKey())), true);
        return 1;
    }

    private static int setBloodQi(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        int val = IntegerArgumentType.getInteger(context, "value");
        com.qingning.aura_recovery.body.BodyData.setBloodQi(player, val);
        context.getSource().sendFeedback(() -> Text.literal("Blood Qi -> " + val), true);
        return 1;
    }

    private static int setBathAfterglow(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        int sec = IntegerArgumentType.getInteger(context, "seconds");
        com.qingning.aura_recovery.body.BodyData.setBathAfterglowTicks(player, sec * 20);
        context.getSource().sendFeedback(() -> Text.literal("Bath afterglow -> " + sec + "s"), true);
        return 1;
    }

    private static String format(double value) {
        return String.format("%.1f", value);
    }

    private static Text techniqueName(String id) {
        Identifier identifier = Identifier.tryParse(id);
        if (identifier == null) {
            return Text.literal(id);
        }
        return CultivationTechniques.find(identifier)
                .map(technique -> Text.translatable(technique.translationKey()))
                .orElseGet(() -> Text.literal(id));
    }
}
