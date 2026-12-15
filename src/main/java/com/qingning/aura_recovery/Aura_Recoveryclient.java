package com.qingning.aura_recovery;

import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.cultivation.SpiritStoneData;
import com.qingning.aura_recovery.cultivation.client.ClientAuraState;
import com.qingning.aura_recovery.cultivation.client.CultivationScrollKeybind;
import com.qingning.aura_recovery.cultivation.client.MeditationKeybinds;
import com.qingning.aura_recovery.cultivation.client.SeaKeybind;
import com.qingning.aura_recovery.cultivation.client.ShenShiRenderer;
import com.qingning.aura_recovery.dialogue.client.DialogueKeybind;
import com.qingning.aura_recovery.dialogue.client.DialogueScreen;
import com.qingning.aura_recovery.entity.ModBoats;
import com.qingning.aura_recovery.entity.ModEntities;
import com.qingning.aura_recovery.entity.client.WanderingCultivatorRenderer;
import com.qingning.aura_recovery.artifact.client.ForgingAnvilBlockEntityRenderer;
import com.qingning.aura_recovery.artifact.client.ForgingAnvilHudRenderer;
import com.qingning.aura_recovery.artifact.client.QuenchingPoolBlockEntityRenderer;
import com.qingning.aura_recovery.formation.client.ArrayInkBlockEntityRenderer;
import com.qingning.aura_recovery.network.AuraDensitySyncPayload;
import com.qingning.aura_recovery.network.DialogueOpenPayload;
import com.qingning.aura_recovery.network.OpenTalismanScreenPayload;
import com.qingning.aura_recovery.talisman.client.TalismanDrawingScreen;
import com.qingning.aura_recovery.particle.ModParticles;
import com.qingning.aura_recovery.particle.client.ShockwaveRingParticle;
import com.qingning.aura_recovery.particle.client.SpiritAuraParticle;
import com.qingning.aura_recovery.particle.client.SwordSlashParticle;
import com.qingning.aura_recovery.screen.AccumulateSpiritTableScreen;
import com.qingning.aura_recovery.screen.AlchemyFurnaceScreen;
import com.qingning.aura_recovery.screen.MeditationScreen;
import com.qingning.aura_recovery.screen.ModScreenHandlers;
import com.terraformersmc.terraform.boat.api.client.TerraformBoatClientHelper;
import com.terraformersmc.terraform.sign.api.block.TerraformSignBlockHelper;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.color.world.BiomeColors;
import net.minecraft.world.biome.GrassColors;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;

public class Aura_Recoveryclient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        HandledScreens.register(ModScreenHandlers.ACCUMULATE_SPIRIT_TABLE_SCREEN_HANDLER, AccumulateSpiritTableScreen::new);
        HandledScreens.register(ModScreenHandlers.MEDITATION_SCREEN_HANDLER, MeditationScreen::new);
        HandledScreens.register(ModScreenHandlers.ALCHEMY_FURNACE_SCREEN_HANDLER, AlchemyFurnaceScreen::new);
        HandledScreens.register(ModScreenHandlers.CERAMIC_KILN_SCREEN_HANDLER,
                com.qingning.aura_recovery.kiln.client.CeramicKilnScreen::new);
        HandledScreens.register(ModScreenHandlers.FLOWER_VASE_SCREEN_HANDLER,
                com.qingning.aura_recovery.vase.client.FlowerVaseScreen::new);

        BlockRenderLayerMap.putBlock(ModBlocks.SPIRIT_WOOD_DOOR, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.SPIRIT_WOOD_TRAPDOOR, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.SPIRIT_SAPLING, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.PEACH_WOOD_DOOR, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.PEACH_WOOD_TRAPDOOR, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.PEACH_SAPLING, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.PEACH_LATTICE_WINDOW, BlockRenderLayer.CUTOUT);

        // 花瓣 / 树叶的贴图带透明像素，而渲染层默认是 solid：
        // 不注册成 CUTOUT，透明部分会被渲染成黑色。
        BlockRenderLayerMap.putBlock(ModBlocks.PEACH_BLOSSOM_CLUSTER, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.PEACH_BLOSSOM_LEAVES, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.CRIMSON_MAPLE_LEAVES, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.CRIMSON_MAPLE_SAPLING, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.CRIMSON_MAPLE_DOOR, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.CRIMSON_MAPLE_TRAPDOOR, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.ANCIENT_CYPRESS_LEAVES, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.SPIRIT_WILLOW_LEAVES, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.SPIRIT_WILLOW_VINES, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.SPIRIT_WILLOW_SAPLING, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.SPIRIT_WILLOW_DOOR, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.SPIRIT_WILLOW_TRAPDOOR, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.JADE_BAMBOO, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.NIGHT_GLOW_LOTUS, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.NIGHT_LOTUS_PAD, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.GHOST_LAMP_MUSHROOM, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.ETERNAL_FROST_CORE, BlockRenderLayer.TRANSLUCENT);
        BlockRenderLayerMap.putBlock(ModBlocks.FROST_ICE_LANTERN, BlockRenderLayer.TRANSLUCENT);
        BlockRenderLayerMap.putBlock(ModBlocks.BAMBOO_SHISHI_ODOSHI, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.MIST_DISPELLING_LANTERN, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.EAVE_WIND_CHIME, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.JADE_FRUIT_LEAVES, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.JADE_FRUIT_SAPLING, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.ANCIENT_CYPRESS_SAPLING, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.ANCIENT_CYPRESS_DOOR, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.ANCIENT_CYPRESS_TRAPDOOR, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.AZURE_CLIFF_STELE, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.PEACH_LEAVES, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.SPIRIT_LEAVES, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.SPIRIT_GATHERING_GRASS, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.BLOOD_CLOT_HERB, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.CLEAR_HEART_ORCHID, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.MYSTIC_LICORICE, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.SNOW_LOTUS, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.CRIMSON_LINGZHI, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.SPIRIT_CRYSTAL_CLUSTER, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.SPIRIT_LOTUS, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.FROST_CRYSTAL_BLOCK, BlockRenderLayer.TRANSLUCENT);
        BlockRenderLayerMap.putBlock(ModBlocks.GUQIN, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.TABLETOP_ORNAMENTS, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.KILN_BRICK, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.CERAMIC_KILN, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.KILN_CORE, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.PLACED_TEA_BOWL, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.CELADON_VASE, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.KINTSUGI_VASE, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(ModBlocks.JADE_BAMBOO_VASE, BlockRenderLayer.CUTOUT);

        ColorProviderRegistry.BLOCK.register((state, world, pos, tintIndex) -> {
            if (world != null && pos != null
                    && world.getBlockEntity(pos) instanceof com.qingning.aura_recovery.block.entity.custom.SpiritMineralBlockEntity be) {
                return be.getTintColor();
            }
            return SpiritStoneData.PURE_COLOR;
        }, ModBlocks.SPIRIT_CRYSTAL_CLUSTER, ModBlocks.SPIRIT_STONE_BLOCK);

        // 原版武器经锻灵砧洗炼赋灵后，保持原名并在提示框中展示法宝品阶与属性
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, tooltipContext, tooltipType, lines) -> {
            if (!(stack.getItem() instanceof com.qingning.aura_recovery.item.custom.FlyingSwordItem)
                    && stack.contains(com.qingning.aura_recovery.alchemy.ModDataComponents.ARTIFACT_DATA)) {
                com.qingning.aura_recovery.artifact.ArtifactData data =
                        stack.get(com.qingning.aura_recovery.alchemy.ModDataComponents.ARTIFACT_DATA);
                if (data != null) {
                    lines.add(net.minecraft.text.Text.translatable("tooltip.aura_recovery.flying_sword.grade_purity",
                            net.minecraft.text.Text.translatable(data.grade().translationKey()), data.purity())
                            .withColor(data.grade().color()));
                    if (data.element() != null) {
                        lines.add(net.minecraft.text.Text.translatable("tooltip.aura_recovery.flying_sword.element",
                                net.minecraft.text.Text.translatable(data.element().translationKey()))
                                .withColor(0xFF000000 | data.element().color()));
                    }
                }
            }
            if (!(stack.getItem() instanceof com.qingning.aura_recovery.item.custom.FlyingSwordItem)) {
                net.minecraft.text.Text catalystTip = com.qingning.aura_recovery.cultivation.ElementCatalystHelper.buildCatalystTooltip(stack);
                if (catalystTip != null) {
                    lines.add(catalystTip);
                }
            }
            if (stack.getOrDefault(com.qingning.aura_recovery.alchemy.ModDataComponents.FOX_FUR_LINED, false)) {
                lines.add(net.minecraft.text.Text.translatable("tooltip.aura_recovery.fox_fur_lined")
                        .withColor(0xFFF3D7A8));
            }
            if (stack.isOf(com.qingning.aura_recovery.item.ModItems.FOX_PELT_TUFT)) {
                lines.add(net.minecraft.text.Text.translatable("tooltip.aura_recovery.fox_pelt_tuft")
                        .withColor(0xFFD9C7AC));
            }
            if (stack.isOf(com.qingning.aura_recovery.item.ModItems.CRANE_FEATHER)) {
                lines.add(net.minecraft.text.Text.translatable("tooltip.aura_recovery.crane_feather")
                        .withColor(0xFFCCE7E2));
            }
        });

        ColorProviderRegistry.BLOCK.register((state, world, pos, tintIndex) -> {
            if (tintIndex != 0) {
                return world != null && pos != null ? BiomeColors.getGrassColor(world, pos) : GrassColors.getDefaultColor();
            }
            return -1;
        }, ModBlocks.PEACH_BLOSSOM_CLUSTER);
        TerraformBoatClientHelper.registerModelLayers(ModBoats.SPIRIT_WOOD_BOATS_ID);
        TerraformBoatClientHelper.registerModelLayers(ModBoats.SPIRIT_WOOD_CHEST_BOATS_ID);
        com.qingning.aura_recovery.client.bedrock.BedrockModelRegistry.register();
        EntityRendererRegistry.register(ModEntities.WANDERING_CULTIVATOR, WanderingCultivatorRenderer::new);
        EntityRendererRegistry.register(ModEntities.MEDITATION_SEAT, net.minecraft.client.render.entity.EmptyEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.SLASH_ARC, com.qingning.aura_recovery.entity.client.SlashArcEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.SWORD_VEIN_GUARDIAN,
                com.qingning.aura_recovery.entity.client.SwordVeinGuardianRenderer::new);
        EntityRendererRegistry.register(ModEntities.WHITE_CRANE, com.qingning.aura_recovery.fauna.client.WhiteCraneRenderer::new);
        EntityRendererRegistry.register(ModEntities.SIKA_DEER, com.qingning.aura_recovery.fauna.client.SikaDeerRenderer::new);
        EntityRendererRegistry.register(ModEntities.KOI_FISH, com.qingning.aura_recovery.fauna.client.KoiFishRenderer::new);
        EntityRendererRegistry.register(ModEntities.ROCK_LIZARD, com.qingning.aura_recovery.fauna.client.RockLizardRenderer::new);
        EntityRendererRegistry.register(ModEntities.ARTISAN_NPC, com.qingning.aura_recovery.npc.client.ArtisanNpcRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.ARRAY_INK, ArrayInkBlockEntityRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.QUENCHING_POOL, QuenchingPoolBlockEntityRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.FORGING_ANVIL, ForgingAnvilBlockEntityRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.TABLETOP_ORNAMENTS,
                com.qingning.aura_recovery.artifact.client.TabletopOrnamentBlockEntityRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.MEDICINAL_BATH_TUB,
                com.qingning.aura_recovery.body.client.MedicinalBathTubBlockEntityRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.SEAL_INCENSE_BURNER,
                com.qingning.aura_recovery.incense.client.SealIncenseBurnerBlockEntityRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.PLACED_TEA_BOWL,
                com.qingning.aura_recovery.tea.client.PlacedTeaBowlBlockEntityRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.FLOWER_VASE,
                com.qingning.aura_recovery.vase.client.FlowerVaseBlockEntityRenderer::new);
        ForgingAnvilHudRenderer.register();
        com.qingning.aura_recovery.client.ui.XianxiaBannerHudRenderer.register();
        com.qingning.aura_recovery.cultivation.client.CultivationHudRenderer.register();
        com.qingning.aura_recovery.cultivation.client.SkillBarHudRenderer.register();
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment()) {
            com.qingning.aura_recovery.animation.AnimationClientCommands.register();
        }

        // 神识感知：本地画描边（敌对红 / 友善蓝 / 中立白），只有本机玩家能看见
        ShenShiRenderer.register();
        // 进出识海：按键只负责发包，真正的传送在服务端（CultivationNetwork）
        SeaKeybind.register();
        // 修炼卷轴：按 K 打开境界/修为/气血/功法总览
        CultivationScrollKeybind.register();
        // 打坐运功（Z）与施放功法神通（G）
        MeditationKeybinds.register();
        // 灵兵动作连段预测与独立招架弹反键（默认 B）
        com.qingning.aura_recovery.artifact.client.WeaponCombatClient.register();
        // 御剑飞行（默认 X）与脚下 3D 流光飞剑渲染
        com.qingning.aura_recovery.artifact.client.SwordFlightClient.register();
        // 修仙四大境界本能客户端输入感知（踏气二段提纵 / 踏水无痕 / 凭虚御风缓降）
        com.qingning.aura_recovery.cultivation.client.CultivationInstinctClient.register();
        // 神念传音 · 唤出随身残魂对话框（H）
        DialogueKeybind.register();
        // 灵气粒子与功法专属粒子（刃光剑弧 / 玄功波环 / 六大东方意境粒子）
        ParticleFactoryRegistry.getInstance().register(ModParticles.SPIRIT_AURA, SpiritAuraParticle.Factory::new);
        ParticleFactoryRegistry.getInstance().register(ModParticles.SWORD_SLASH, SwordSlashParticle.Factory::new);
        ParticleFactoryRegistry.getInstance().register(ModParticles.SHOCKWAVE_RING, ShockwaveRingParticle.Factory::new);
        ParticleFactoryRegistry.getInstance().register(ModParticles.INK_WISP, com.qingning.aura_recovery.particle.client.OrientalVfxParticles.InkWispParticle.Factory::new);
        ParticleFactoryRegistry.getInstance().register(ModParticles.EMBER_SPARK, com.qingning.aura_recovery.particle.client.OrientalVfxParticles.EmberSparkParticle.Factory::new);
        ParticleFactoryRegistry.getInstance().register(ModParticles.FROST_FLAKE, com.qingning.aura_recovery.particle.client.OrientalVfxParticles.FrostFlakeParticle.Factory::new);
        ParticleFactoryRegistry.getInstance().register(ModParticles.PETAL_LEAF, com.qingning.aura_recovery.particle.client.OrientalVfxParticles.PetalLeafParticle.Factory::new);
        ParticleFactoryRegistry.getInstance().register(ModParticles.RUNE_GLYPH, com.qingning.aura_recovery.particle.client.OrientalVfxParticles.RuneGlyphParticle.Factory::new);
        ParticleFactoryRegistry.getInstance().register(ModParticles.SWORD_GLINT, com.qingning.aura_recovery.particle.client.OrientalVfxParticles.SwordGlintParticle.Factory::new);
        // 五大程序化 3D 仙侠特效渲染基建库
        com.qingning.aura_recovery.client.vfx.ClientVfxManager.register();
        // 接收服务端同步的当前世界/区块灵气浓度与天地灵潮纪元
        ClientPlayNetworking.registerGlobalReceiver(AuraDensitySyncPayload.ID, (payload, context) ->
                ClientAuraState.update(payload.worldDensity(), payload.chunkBonus(), payload.totalDensity(), payload.epochOrdinal()));
        ClientPlayNetworking.registerGlobalReceiver(com.qingning.aura_recovery.network.SkillCooldownSyncPayload.ID, (payload, context) ->
                com.qingning.aura_recovery.cultivation.client.SkillBarHudRenderer.onCooldownSync(payload));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            com.qingning.aura_recovery.cultivation.client.SkillBarHudRenderer.clearClientState();
            ClientAuraState.reset();
            com.qingning.aura_recovery.artifact.PlayerArtifactPoseManager.clearClient();
        });
        // 接收服务端下发的顶部非遮挡水墨横幅通知
        ClientPlayNetworking.registerGlobalReceiver(com.qingning.aura_recovery.network.XianxiaBannerPayload.ID, (payload, context) ->
                com.qingning.aura_recovery.client.ui.XianxiaBannerHudRenderer.push(payload));
        // 接收服务端下发的《九州舆图 · 入世择州》开局古卷界面指令
        ClientPlayNetworking.registerGlobalReceiver(com.qingning.aura_recovery.network.OpenOriginScreenPayload.ID, (payload, context) ->
                context.client().execute(() -> context.client().setScreen(
                        new com.qingning.aura_recovery.world.origin.client.JiuzhouOriginScreen(payload.firstJoin()))));
        // 接收服务端下发的古风对话框节点
        ClientPlayNetworking.registerGlobalReceiver(DialogueOpenPayload.ID, (payload, context) ->
                DialogueScreen.openOrUpdate(payload));
        // 接收服务端下发的画符界面指令
        ClientPlayNetworking.registerGlobalReceiver(OpenTalismanScreenPayload.ID, (payload, context) ->
                TalismanDrawingScreen.open(payload));
        // 刻刀架百工手作界面、成器可选赐名弹窗、高保真声学广播与无遮挡演奏栏桥接
        ClientPlayNetworking.registerGlobalReceiver(com.qingning.aura_recovery.network.OpenArtisanDeskPayload.ID, (payload, context) ->
                com.qingning.aura_recovery.artifact.client.ArtisanCarvingScreen.open(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.qingning.aura_recovery.network.OpenArtifactNamingPayload.ID, (payload, context) ->
                com.qingning.aura_recovery.artifact.client.ArtifactNamingScreen.open(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.qingning.aura_recovery.network.InstrumentNoteBroadcastPayload.ID, (payload, context) ->
                com.qingning.aura_recovery.artifact.client.AcousticInstrumentSoundPlayer.handleBroadcast(payload));
        ClientPlayNetworking.registerGlobalReceiver(com.qingning.aura_recovery.network.ArtifactPoseSyncPayload.ID, (payload, context) ->
                com.qingning.aura_recovery.artifact.PlayerArtifactPoseManager.updateClientPose(
                        payload.entityId(),
                        com.qingning.aura_recovery.artifact.ArtifactPoseType.byOrdinal(payload.poseOrdinal()),
                        payload.durationTicks()));
        com.qingning.aura_recovery.artifact.InstrumentClientBridge.registerOpener(
                com.qingning.aura_recovery.artifact.client.InstrumentPlayScreen::open);
        com.qingning.aura_recovery.artifact.InstrumentClientBridge.registerGaugeClearer(
                com.qingning.aura_recovery.artifact.client.InstrumentPlayScreen::onActiveSkillConsumedGauges);
        com.qingning.aura_recovery.compendium.CompendiumClientBridge.registerOpener(
                com.qingning.aura_recovery.compendium.client.CompendiumScreen::open);
        com.qingning.aura_recovery.compendium.client.MultiblockHologramController.register();
        com.qingning.aura_recovery.incense.IncenseClientBridge.registerOpener(
                com.qingning.aura_recovery.incense.client.IncensePressScreen::open);
        com.qingning.aura_recovery.tea.TeaClientBridge.registerOpener(
                com.qingning.aura_recovery.tea.client.TeaWhiskScreen::open);

    }

}
