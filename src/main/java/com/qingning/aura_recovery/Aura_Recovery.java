package com.qingning.aura_recovery;

import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.cultivation.*;
import com.qingning.aura_recovery.dialogue.DialogueManager;
import com.qingning.aura_recovery.entity.ModEntities;
import com.qingning.aura_recovery.datagen.AuraRecoveryAttributes;
import com.qingning.aura_recovery.datagen.AuraRecoveryBlockTypes;
import com.qingning.aura_recovery.datagen.AuraRecoveryTrunkProvider;
import com.qingning.aura_recovery.datagen.AuraRecoveryTreeDecoratorProvider;
import com.qingning.aura_recovery.item.ModItemGroups;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.network.AuraDensitySyncPayload;
import com.qingning.aura_recovery.network.BreakthroughRequestPayload;
import com.qingning.aura_recovery.network.CastTechniquePayload;
import com.qingning.aura_recovery.network.CraftTalismanPayload;
import com.qingning.aura_recovery.network.DialogueChoicePayload;
import com.qingning.aura_recovery.network.DialogueOpenPayload;
import com.qingning.aura_recovery.network.DialogueRequestPayload;
import com.qingning.aura_recovery.network.MeditationOpenPayload;
import com.qingning.aura_recovery.network.MeditationPulsePayload;
import com.qingning.aura_recovery.network.OpenTalismanScreenPayload;
import com.qingning.aura_recovery.network.SeaTogglePayload;
import com.qingning.aura_recovery.network.SelectSwordIntentPayload;
import com.qingning.aura_recovery.network.SelectTechniquePayload;
import com.qingning.aura_recovery.particle.ModParticles;
import com.qingning.aura_recovery.screen.ModScreenHandlers;
import com.qingning.aura_recovery.village.ModVillagers;
import com.qingning.aura_recovery.world.ModWorldGeneration;
import com.qingning.aura_recovery.world.structure.ModStructures;
import net.fabricmc.api.ModInitializer;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.fabricmc.fabric.api.registry.StrippableBlockRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class Aura_Recovery implements ModInitializer {
	public static final String MOD_ID = "aura_recovery";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.
		ModDataComponents.register();
		SpiritStoneUpgradeRecipe.register();
		com.qingning.aura_recovery.fauna.FoxFurLiningSmithingRecipe.register();
		ModEntities.register();
		ModItems.initialize();
		ModBlocks.registerModBlocks();
//		ModWoodBlocks.initialize();
		ModItemGroups.registerModItemGroups();
		ModBlockEntities.registerBlockEntities();
		ModScreenHandlers.registerScreenHandlers();
		ModParticles.register();
		AuraRecoveryTrunkProvider.register();
		// 自定义方块类必须把 codec 注册进 BLOCK_TYPE，否则方块状态在数据包里无法序列化/解析
		AuraRecoveryBlockTypes.register();
		AuraRecoveryTreeDecoratorProvider.register();
		// 自定义属性：必须在这里碰一下这个类，否则注册会晚于注册表冻结（详见 AuraRecoveryAttributes#register 的注释）
		AuraRecoveryAttributes.register();

		// 修仙体系：玩家数据（附加数据）+ 每刻逻辑（吸纳灵气/刷新体质）+ 指令
		CultivationData.register();
		com.qingning.aura_recovery.sword.SwordData.register();
		com.qingning.aura_recovery.body.BodyData.register();
		com.qingning.aura_recovery.compendium.CompendiumData.register();
		com.qingning.aura_recovery.world.origin.JiuzhouOriginData.register();
		com.qingning.aura_recovery.commission.CommissionManager.registerAll();
		DialogueManager.register();
		com.qingning.aura_recovery.npc.ArtisanDialogue.registerAll();
		// 识海（自定义维度）的附加数据同样要在 init 阶段注册
		SeaOfConsciousness.register();
		CultivationEvents.register();
		CultivationCommands.register();
		com.qingning.aura_recovery.npc.ArtisanCommands.register();
		ModStructures.register();
		com.qingning.aura_recovery.world.biome.JiuzhouBiomeSource.register();
		ModVillagers.register();
		TechniqueLootInjector.register();
		ModWorldGeneration.registerWorldGenerations();
		PayloadTypeRegistry.playC2S().register(SeaTogglePayload.ID, SeaTogglePayload.CODEC);
		PayloadTypeRegistry.playC2S().register(BreakthroughRequestPayload.ID, BreakthroughRequestPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(MeditationOpenPayload.ID, MeditationOpenPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(MeditationPulsePayload.ID, MeditationPulsePayload.CODEC);
		PayloadTypeRegistry.playC2S().register(SelectTechniquePayload.ID, SelectTechniquePayload.CODEC);
		PayloadTypeRegistry.playC2S().register(SelectSwordIntentPayload.ID, SelectSwordIntentPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(CastTechniquePayload.ID, CastTechniquePayload.CODEC);
		PayloadTypeRegistry.playC2S().register(com.qingning.aura_recovery.network.CastSkillPayload.ID, com.qingning.aura_recovery.network.CastSkillPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(com.qingning.aura_recovery.network.UnleashUltimatePayload.ID, com.qingning.aura_recovery.network.UnleashUltimatePayload.CODEC);
		PayloadTypeRegistry.playC2S().register(com.qingning.aura_recovery.network.ForgetTechniquePayload.ID, com.qingning.aura_recovery.network.ForgetTechniquePayload.CODEC);
		PayloadTypeRegistry.playC2S().register(DialogueRequestPayload.ID, DialogueRequestPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(DialogueChoicePayload.ID, DialogueChoicePayload.CODEC);
		PayloadTypeRegistry.playC2S().register(CraftTalismanPayload.ID, CraftTalismanPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(com.qingning.aura_recovery.network.CraftArtisanArtifactPayload.ID, com.qingning.aura_recovery.network.CraftArtisanArtifactPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(com.qingning.aura_recovery.network.PlayInstrumentNotePayload.ID, com.qingning.aura_recovery.network.PlayInstrumentNotePayload.CODEC);
		PayloadTypeRegistry.playC2S().register(com.qingning.aura_recovery.network.NameArtifactPayload.ID, com.qingning.aura_recovery.network.NameArtifactPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(com.qingning.aura_recovery.network.WeaponCombatPayload.ID, com.qingning.aura_recovery.network.WeaponCombatPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(com.qingning.aura_recovery.network.ChooseOriginRegionPayload.ID, com.qingning.aura_recovery.network.ChooseOriginRegionPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(com.qingning.aura_recovery.network.ToggleSwordFlightPayload.ID, com.qingning.aura_recovery.network.ToggleSwordFlightPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(com.qingning.aura_recovery.network.CraftSealIncensePayload.ID, com.qingning.aura_recovery.network.CraftSealIncensePayload.CODEC);
		PayloadTypeRegistry.playC2S().register(com.qingning.aura_recovery.network.CraftWhiskedTeaPayload.ID, com.qingning.aura_recovery.network.CraftWhiskedTeaPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(com.qingning.aura_recovery.network.ToggleCompendiumBookmarkPayload.ID, com.qingning.aura_recovery.network.ToggleCompendiumBookmarkPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(com.qingning.aura_recovery.network.CultivationInstinctPayload.ID, com.qingning.aura_recovery.network.CultivationInstinctPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(AuraDensitySyncPayload.ID, AuraDensitySyncPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(DialogueOpenPayload.ID, DialogueOpenPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(OpenTalismanScreenPayload.ID, OpenTalismanScreenPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(com.qingning.aura_recovery.network.OpenArtisanDeskPayload.ID, com.qingning.aura_recovery.network.OpenArtisanDeskPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(com.qingning.aura_recovery.network.OpenArtifactNamingPayload.ID, com.qingning.aura_recovery.network.OpenArtifactNamingPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(com.qingning.aura_recovery.network.InstrumentNoteBroadcastPayload.ID, com.qingning.aura_recovery.network.InstrumentNoteBroadcastPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(com.qingning.aura_recovery.network.ArtifactPoseSyncPayload.ID, com.qingning.aura_recovery.network.ArtifactPoseSyncPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(com.qingning.aura_recovery.network.XianxiaBannerPayload.ID, com.qingning.aura_recovery.network.XianxiaBannerPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(com.qingning.aura_recovery.network.OpenOriginScreenPayload.ID, com.qingning.aura_recovery.network.OpenOriginScreenPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(com.qingning.aura_recovery.network.SwordFlightSyncPayload.ID, com.qingning.aura_recovery.network.SwordFlightSyncPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(com.qingning.aura_recovery.network.SpawnVfxPayload.ID, com.qingning.aura_recovery.network.SpawnVfxPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(com.qingning.aura_recovery.network.SkillCooldownSyncPayload.ID, com.qingning.aura_recovery.network.SkillCooldownSyncPayload.CODEC);
		CultivationNetwork.registerServerReceivers();
		RealmInstinctManager.register();
		com.qingning.aura_recovery.artifact.SwordFlightManager.register();
		com.qingning.aura_recovery.world.origin.JiuzhouOriginManager.register();
		com.qingning.aura_recovery.incense.IncenseNetwork.registerServerReceivers();
		com.qingning.aura_recovery.tea.TeaNetwork.registerServerReceivers();
		com.qingning.aura_recovery.compendium.CompendiumNetwork.registerServerReceivers();


		StrippableBlockRegistry.register(ModBlocks.SPIRIT_LOG,ModBlocks.STRIPPED_SPIRIT_LOG);
		StrippableBlockRegistry.register(ModBlocks.SPIRIT_WOOD,ModBlocks.STRIPPED_SPIRIT_WOOD);
		StrippableBlockRegistry.register(ModBlocks.PEACH_LOG,ModBlocks.STRIPPED_PEACH_LOG);
		StrippableBlockRegistry.register(ModBlocks.PEACH_WOOD,ModBlocks.STRIPPED_PEACH_WOOD);

		FlammableBlockRegistry.getDefaultInstance().add(ModBlocks.SPIRIT_LOG,5,5);
		FlammableBlockRegistry.getDefaultInstance().add(ModBlocks.SPIRIT_WOOD,5,5);
		FlammableBlockRegistry.getDefaultInstance().add(ModBlocks.STRIPPED_SPIRIT_WOOD,5,10);
		FlammableBlockRegistry.getDefaultInstance().add(ModBlocks.STRIPPED_SPIRIT_LOG,5,10);
		FlammableBlockRegistry.getDefaultInstance().add(ModBlocks.SPIRIT_LEAVES,30,60);
		FlammableBlockRegistry.getDefaultInstance().add(ModBlocks.SPIRIT_PLANKS,5,20);

		FlammableBlockRegistry.getDefaultInstance().add(ModBlocks.PEACH_LOG,5,5);
		FlammableBlockRegistry.getDefaultInstance().add(ModBlocks.PEACH_WOOD,5,5);
		FlammableBlockRegistry.getDefaultInstance().add(ModBlocks.STRIPPED_PEACH_WOOD,5,10);
		FlammableBlockRegistry.getDefaultInstance().add(ModBlocks.STRIPPED_PEACH_LOG,5,10);
		FlammableBlockRegistry.getDefaultInstance().add(ModBlocks.PEACH_LEAVES,30,60);
		FlammableBlockRegistry.getDefaultInstance().add(ModBlocks.PEACH_BLOSSOM_LEAVES,30,60);
		FlammableBlockRegistry.getDefaultInstance().add(ModBlocks.PEACH_PLANKS,5,20);


		LOGGER.info("Hello Fabric world!");
	}
}