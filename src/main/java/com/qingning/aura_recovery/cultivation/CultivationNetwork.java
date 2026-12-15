package com.qingning.aura_recovery.cultivation;

import com.qingning.aura_recovery.dialogue.DialogueManager;
import com.qingning.aura_recovery.network.BreakthroughRequestPayload;
import com.qingning.aura_recovery.network.CastTechniquePayload;
import com.qingning.aura_recovery.network.CraftTalismanPayload;
import com.qingning.aura_recovery.network.DialogueChoicePayload;
import com.qingning.aura_recovery.network.DialogueRequestPayload;
import com.qingning.aura_recovery.network.MeditationOpenPayload;
import com.qingning.aura_recovery.network.MeditationPulsePayload;
import com.qingning.aura_recovery.network.SeaTogglePayload;
import com.qingning.aura_recovery.network.SelectSwordIntentPayload;
import com.qingning.aura_recovery.network.SelectTechniquePayload;
import com.qingning.aura_recovery.sword.SwordData;
import com.qingning.aura_recovery.sword.SwordIntentStyle;
import com.qingning.aura_recovery.talisman.TalismanManager;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class CultivationNetwork {

    private CultivationNetwork() {
    }

    public static void registerServerReceivers() {
        ServerPlayNetworking.registerGlobalReceiver(BreakthroughRequestPayload.ID, (payload, context) ->
                TribulationManager.attemptBreakthrough(context.player()));

        ServerPlayNetworking.registerGlobalReceiver(MeditationOpenPayload.ID, (payload, context) ->
                MeditationManager.openMeditation(context.player()));

        ServerPlayNetworking.registerGlobalReceiver(MeditationPulsePayload.ID, (payload, context) ->
                MeditationManager.handlePulse(context.player(), payload.quality()));

        ServerPlayNetworking.registerGlobalReceiver(SelectTechniquePayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            if (CultivationData.knowsTechnique(player, payload.techniqueId())) {
                CultivationTechniques.findByString(payload.techniqueId()).ifPresent(tech -> {
                    if (tech.category() == CultivationTechniques.Category.INNER_MIND) {
                        CultivationData.setActiveTechnique(player, payload.techniqueId());
                        CultivationStats.apply(player);
                    } else if (tech.category() == CultivationTechniques.Category.WEAPON_ART
                            && tech.weaponArtType() != null) {
                        CultivationData.setActiveWeaponArt(player, tech.weaponArtType(), payload.techniqueId());
                    }
                });
            }
        });

        ServerPlayNetworking.registerGlobalReceiver(com.qingning.aura_recovery.network.ForgetTechniquePayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            if (CultivationData.forgetTechnique(player, payload.techniqueId())) {
                CultivationStats.apply(player);
                Text name = CultivationTechniques.findByString(payload.techniqueId())
                        .map(t -> (Text) Text.translatable(t.translationKey()))
                        .orElse(Text.literal(payload.techniqueId()));
                player.sendMessage(Text.translatable("cultivation.technique.forgotten", name).withColor(0xFFE0B070), true);
            }
        });

        ServerPlayNetworking.registerGlobalReceiver(com.qingning.aura_recovery.network.CastSkillPayload.ID, (payload, context) ->
                CultivationSkillManager.castSkill(context.player(), payload.skillId()));

        ServerPlayNetworking.registerGlobalReceiver(com.qingning.aura_recovery.network.UnleashUltimatePayload.ID, (payload, context) ->
                CultivationSkillManager.unleashUltimate(context.player()));

        ServerPlayNetworking.registerGlobalReceiver(SelectSwordIntentPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            SwordIntentStyle next;
            if (payload.intentId() == null || payload.intentId().isEmpty()) {
                next = SwordData.cycleIntent(player);
            } else {
                SwordIntentStyle requested = SwordIntentStyle.byId(payload.intentId());
                if (SwordData.isIntentUnlocked(player, requested)) {
                    SwordData.setIntent(player, requested);
                    next = requested;
                } else {
                    return;
                }
            }
            player.sendMessage(Text.translatable("sword.aura_recovery.intent_switched",
                    Text.translatable(next.translationKey())).withColor(next.accentColor()), true);
        });

        ServerPlayNetworking.registerGlobalReceiver(CastTechniquePayload.ID, (payload, context) ->
                MeditationManager.castActiveSkill(context.player()));

        ServerPlayNetworking.registerGlobalReceiver(DialogueRequestPayload.ID, (payload, context) ->
                DialogueManager.open(context.player(), payload.speakerId()));

        ServerPlayNetworking.registerGlobalReceiver(DialogueChoicePayload.ID, (payload, context) ->
                DialogueManager.choose(context.player(), payload.speakerId(), payload.choiceId()));

        ServerPlayNetworking.registerGlobalReceiver(CraftTalismanPayload.ID, (payload, context) ->
                TalismanManager.handleCraft(context.player(), payload));

        ServerPlayNetworking.registerGlobalReceiver(com.qingning.aura_recovery.network.CraftArtisanArtifactPayload.ID, (payload, context) ->
                com.qingning.aura_recovery.artifact.ArtisanManager.handleCraft(context.player(), payload));

        ServerPlayNetworking.registerGlobalReceiver(com.qingning.aura_recovery.network.PlayInstrumentNotePayload.ID, (payload, context) ->
                com.qingning.aura_recovery.artifact.ArtisanManager.handlePlayNote(context.player(), payload));

        ServerPlayNetworking.registerGlobalReceiver(com.qingning.aura_recovery.network.NameArtifactPayload.ID, (payload, context) ->
                com.qingning.aura_recovery.artifact.ArtisanManager.handleArtifactRename(context.player(), payload));

        ServerPlayNetworking.registerGlobalReceiver(com.qingning.aura_recovery.network.WeaponCombatPayload.ID, (payload, context) ->
                com.qingning.aura_recovery.artifact.WeaponCombatManager.handlePayload(context.player(), payload));

        ServerPlayNetworking.registerGlobalReceiver(SeaTogglePayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();

            // 服务端必须自己重新判断，客户端说什么都不算
            if (SeaOfConsciousness.isInside(player)) {
                if (SeaOfConsciousness.leave(player)) {
                    player.sendMessage(Text.translatable("cultivation.sea.left"), true);
                }
                return;
            }
            if (!SeaOfConsciousness.isUnlocked(player)) {
                player.sendMessage(Text.translatable("cultivation.sea.locked",
                        Text.translatable(CultivationStage.FOUNDATION_ESTABLISHMENT.translationKey())), false);
                return;
            }
            if (!SeaOfConsciousness.enter(player)) {
                player.sendMessage(Text.translatable("cultivation.sea.unavailable"), false);
                return;
            }
            com.qingning.aura_recovery.compendium.CompendiumData.completeQuest(player, "seek_shen_shi");
            com.qingning.aura_recovery.compendium.CompendiumData.completeQuest(player, "seek_sea_dimension");
            player.sendMessage(Text.translatable("cultivation.sea.entered",
                    (int) Math.min(SeaOfConsciousness.MAX_PLATFORM_RADIUS,
                            CultivationData.stage(player).seaRadius())), true);
        });
    }
}
