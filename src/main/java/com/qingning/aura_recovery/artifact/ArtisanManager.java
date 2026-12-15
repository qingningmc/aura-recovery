package com.qingning.aura_recovery.artifact;

import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.custom.TabletopOrnamentBlock;
import com.qingning.aura_recovery.block.custom.TabletopOrnamentType;
import com.qingning.aura_recovery.block.entity.custom.ForgingAnvilBlockEntity;
import com.qingning.aura_recovery.block.entity.custom.GuqinBlockEntity;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationProgression;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.cultivation.SpiritStoneData;
import com.qingning.aura_recovery.cultivation.SpiritStoneSize;
import com.qingning.aura_recovery.registry.AuraRecoveryAttributes;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.item.custom.GuqinItem;
import com.qingning.aura_recovery.item.custom.MusicalArtifactItem;
import com.qingning.aura_recovery.item.custom.SpiritFanItem;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import com.qingning.aura_recovery.network.CraftArtisanArtifactPayload;
import com.qingning.aura_recovery.network.InstrumentNoteBroadcastPayload;
import com.qingning.aura_recovery.network.NameArtifactPayload;
import com.qingning.aura_recovery.network.OpenArtifactNamingPayload;
import com.qingning.aura_recovery.network.OpenArtisanDeskPayload;
import com.qingning.aura_recovery.network.PlayInstrumentNotePayload;
import com.qingning.aura_recovery.particle.ModParticles;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * 器修百工手作、仙音专业音程【谐律 / 裂律】演算、演奏动作同步与成器/后期「题铭赐名·恢复原名」服务端总管。
 */
public final class ArtisanManager {

    public static final int PURE_ELEMENT_BIT = 1 << 5;

    private static final int NAME_MODE_NEW_ITEM = 0;
    private static final int NAME_MODE_ANVIL = 1;
    private static final int NAME_MODE_PLACED_GUQIN = 2;

    private static final long NOTE_RATE_WINDOW_MS = 1000L;
    private static final int NOTE_RATE_MAX_PER_WINDOW = 10;

    private static final Map<UUID, Long> LAST_RESONANCE_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, InstrumentHarmonyTheory.GaugeState> SERVER_GAUGES = new ConcurrentHashMap<>();
    private static final Map<UUID, PendingNameToken> PENDING_NAMES = new ConcurrentHashMap<>();
    private static final Map<UUID, NoteRateWindow> NOTE_RATE_WINDOWS = new ConcurrentHashMap<>();

    private static final class NoteRateWindow {
        long windowStartMs;
        int count;

        NoteRateWindow(long windowStartMs) {
            this.windowStartMs = windowStartMs;
            this.count = 0;
        }
    }

    private record PendingNameToken(
            int mode,
            @Nullable Item targetItem,
            @Nullable BlockPos targetPos,
            long expiresAtTick
    ) {
    }

    private ArtisanManager() {
    }

    public static void clear() {
        LAST_RESONANCE_TICK.clear();
        SERVER_GAUGES.clear();
        PENDING_NAMES.clear();
        NOTE_RATE_WINDOWS.clear();
    }

    /** 当重要法宝（炼器四兵或百工三雅器）初次炼成时，弹出可选赐名轻界面。 */
    public static void promptArtifactNaming(ServerPlayerEntity player, ItemStack stack, ArtifactData data) {
        long now = player.getEntityWorld().getServer().getTicks();
        PENDING_NAMES.put(player.getUuid(),
                new PendingNameToken(NAME_MODE_NEW_ITEM, stack.getItem(), null, now + 2400L));
        String itemId = Registries.ITEM.getId(stack.getItem()).toString();
        ServerPlayNetworking.send(player, new OpenArtifactNamingPayload(
                itemId, data.grade().ordinal(), data.accentColor(), "", false));
    }

    /** 后期在锻灵砧上用灵笔/笔砚点触已成器法宝：支持补题名号、改名或抹去名号恢复朴素原名。 */
    public static void promptRenameOnAnvil(ServerPlayerEntity player, BlockPos anvilPos, ItemStack stackOnAnvil) {
        long now = player.getEntityWorld().getServer().getTicks();
        ArtifactData data = stackOnAnvil.getOrDefault(ModDataComponents.ARTIFACT_DATA, ArtifactData.DEFAULT);
        boolean hasCustom = stackOnAnvil.contains(DataComponentTypes.CUSTOM_NAME);
        String curName = hasCustom ? stackOnAnvil.getName().getString() : "";
        PENDING_NAMES.put(player.getUuid(),
                new PendingNameToken(NAME_MODE_ANVIL, stackOnAnvil.getItem(), anvilPos.toImmutable(), now + 2400L));
        String itemId = Registries.ITEM.getId(stackOnAnvil.getItem()).toString();
        ServerPlayNetworking.send(player, new OpenArtifactNamingPayload(
                itemId, data.grade().ordinal(), data.accentColor(), curName, hasCustom));
    }

    /** 后期对摆在桌案上的 1×2 古琴用灵笔/笔砚点触：支持重题琴铭或洗去名号。 */
    public static void promptRenamePlacedGuqin(ServerPlayerEntity player, BlockPos headPos, GuqinBlockEntity gbe) {
        long now = player.getEntityWorld().getServer().getTicks();
        ArtifactData data = gbe.getArtifactData();
        String curName = gbe.getCustomName() == null ? "" : gbe.getCustomName().trim();
        PENDING_NAMES.put(player.getUuid(),
                new PendingNameToken(NAME_MODE_PLACED_GUQIN, ModBlocks.GUQIN.asItem(), headPos.toImmutable(), now + 2400L));
        String itemId = Registries.ITEM.getId(ModBlocks.GUQIN.asItem()).toString();
        ServerPlayNetworking.send(player, new OpenArtifactNamingPayload(
                itemId, data.grade().ordinal(), data.accentColor(), curName, !curName.isEmpty()));
    }

    /** 处理玩家在「题铭赐名」弹窗提交的自定义名字或「抹去名号」恢复原名请求。 */
    public static void handleArtifactRename(ServerPlayerEntity player, NameArtifactPayload payload) {
        PendingNameToken token = PENDING_NAMES.remove(player.getUuid());
        if (token == null) {
            return;
        }
        ServerWorld sw = player.getEntityWorld();
        if (sw.getServer().getTicks() > token.expiresAtTick()) {
            return;
        }

        boolean clear = payload.clearName();
        String clean = payload.customName() == null ? "" : payload.customName().replace("§", "").trim();
        if (!clear && clean.isEmpty()) {
            return;
        }
        if (clean.length() > 18) {
            clean = clean.substring(0, 18);
        }

        // 1. 锻灵砧上重题或抹名
        if (token.mode() == NAME_MODE_ANVIL && token.targetPos() != null) {
            if (!token.targetPos().isWithinDistance(player.getBlockPos(), 7.0)) {
                return;
            }
            if (sw.getBlockEntity(token.targetPos()) instanceof ForgingAnvilBlockEntity anvil) {
                ItemStack s = anvil.getHeldItem();
                if (!s.isEmpty() && !s.isOf(ModItems.HOT_SPIRIT_BLANK)) {
                    if (clear) {
                        s.remove(DataComponentTypes.CUSTOM_NAME);
                        anvil.sync();
                        sw.playSound(null, token.targetPos(), SoundEvents.ITEM_BRUSH_BRUSHING_GENERIC, SoundCategory.BLOCKS, 0.85F, 1.15F);
                        player.sendMessage(Text.translatable("artifact.aura_recovery.name_cleared", s.getName()).withColor(0xFFD6E8E2), true);
                    } else {
                        s.set(DataComponentTypes.CUSTOM_NAME, Text.literal(clean).setStyle(Style.EMPTY.withItalic(false)));
                        anvil.sync();
                        sw.playSound(null, token.targetPos(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundCategory.BLOCKS, 0.85F, 1.15F);
                        player.sendMessage(Text.translatable("artifact.aura_recovery.named_ok", clean).withColor(0xFFF5E2A8), true);
                    }
                }
            }
            return;
        }

        // 2. 案上已摆放古琴重题或抹名
        if (token.mode() == NAME_MODE_PLACED_GUQIN && token.targetPos() != null) {
            if (!token.targetPos().isWithinDistance(player.getBlockPos(), 7.0)) {
                return;
            }
            if (sw.getBlockEntity(token.targetPos()) instanceof GuqinBlockEntity gbe) {
                gbe.setFromItem(gbe.getArtifactData(), clear ? "" : clean);
                if (clear) {
                    sw.playSound(null, token.targetPos(), SoundEvents.ITEM_BRUSH_BRUSHING_GENERIC, SoundCategory.BLOCKS, 0.85F, 1.15F);
                    player.sendMessage(Text.translatable("artifact.aura_recovery.name_cleared",
                            ModBlocks.GUQIN.getName()).withColor(0xFFD6E8E2), true);
                } else {
                    sw.playSound(null, token.targetPos(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundCategory.BLOCKS, 0.85F, 1.15F);
                    player.sendMessage(Text.translatable("artifact.aura_recovery.named_ok", clean).withColor(0xFFF5E2A8), true);
                }
            }
            return;
        }

        // 3. 刚炼成入包或浮在灵池水面的新器赐名
        if (clear || token.targetItem() == null) {
            return;
        }
        Text customText = Text.literal(clean).setStyle(Style.EMPTY.withItalic(false));
        PlayerInventory inv = player.getInventory();
        for (int i = inv.size() - 1; i >= 0; i--) {
            ItemStack s = inv.getStack(i);
            if (s.isOf(token.targetItem()) && !s.contains(DataComponentTypes.CUSTOM_NAME)) {
                s.set(DataComponentTypes.CUSTOM_NAME, customText);
                sw.playSound(null, player.getBlockPos(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundCategory.PLAYERS, 0.8F, 1.15F);
                player.sendMessage(Text.translatable("artifact.aura_recovery.named_ok", clean).withColor(0xFFF5E2A8), true);
                return;
            }
        }
        Box near = player.getBoundingBox().expand(6.0, 4.0, 6.0);
        for (ItemEntity ie : sw.getEntitiesByClass(ItemEntity.class, near, ItemEntity::isAlive)) {
            ItemStack s = ie.getStack();
            if (s.isOf(token.targetItem()) && !s.contains(DataComponentTypes.CUSTOM_NAME)) {
                s.set(DataComponentTypes.CUSTOM_NAME, customText);
                ie.setStack(s);
                sw.playSound(null, player.getBlockPos(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundCategory.PLAYERS, 0.8F, 1.15F);
                player.sendMessage(Text.translatable("artifact.aura_recovery.named_ok", clean).withColor(0xFFF5E2A8), true);
                return;
            }
        }
    }

    /** 供潜行右键施放主动音杀神通时提取并倾泻当前积攒的【谐律, 裂律】余韵值。 */
    public static int[] consumeAcousticGauges(ServerPlayerEntity player) {
        InstrumentHarmonyTheory.GaugeState st = SERVER_GAUGES.get(player.getUuid());
        if (st == null) {
            return new int[]{0, 0};
        }
        st.decayIfIdle(Util.getMeasuringTimeMs());
        int h = st.harmony;
        int d = st.dissonance;
        st.clearGaugesKeepPitch();
        return new int[]{h, d};
    }

    public static void openDesk(ServerPlayerEntity player) {
        int craftableMask;
        int elementMask;
        int maxGrade;

        if (player.isCreative()) {
            craftableMask = 0b111;
            elementMask = 0b111111;
            maxGrade = PillGrade.INNATE.ordinal();
        } else {
            PlayerInventory inv = player.getInventory();
            elementMask = scanStoneElements(inv);
            boolean hasStone = elementMask != 0;
            craftableMask = 0;
            if (hasStone && countMatching(inv, ArtisanManager::isPlankMaterial) >= 2
                    && countMatching(inv, s -> s.isOf(Items.STRING)) >= 3) {
                craftableMask |= 1;
            }
            if (hasStone && (countMatching(inv, s -> s.isOf(Items.BAMBOO)) >= 2
                    || countMatching(inv, ArtisanManager::isPlankMaterial) >= 2)) {
                craftableMask |= 2;
            }
            if (hasStone && countMatching(inv, ArtisanManager::isFanSurfaceMaterial) >= 2
                    && countMatching(inv, ArtisanManager::isFanRibMaterial) >= 2) {
                craftableMask |= 4;
            }
            maxGrade = PillGrade.capForStage(CultivationData.stage(player)).ordinal();
        }

        ServerPlayNetworking.send(player, new OpenArtisanDeskPayload(craftableMask, elementMask, maxGrade));
    }

    public static void handleCraft(ServerPlayerEntity player, CraftArtisanArtifactPayload payload) {
        if (!player.isAlive() || player.isSpectator() || !isNearArtisanDesk(player)) {
            return;
        }
        ArtisanRecipeType recipe = ArtisanRecipeType.byId(payload.recipeId());
        int score = Math.clamp(payload.score(), 0, 100);
        String reqEl = payload.elementId() == null ? "" : payload.elementId();

        PillGrade stoneGrade = PillGrade.MORTAL;
        int materialTier = 2;
        String finalElId = reqEl;
        String fanMaterialVariant = SpiritFanItem.VARIANT_DEFAULT;

        if (!player.isCreative()) {
            PlayerInventory inv = player.getInventory();
            boolean matsOk = switch (recipe) {
                case GUQIN -> countMatching(inv, ArtisanManager::isPlankMaterial) >= 2
                        && countMatching(inv, s -> s.isOf(Items.STRING)) >= 3;
                case JADE_FLUTE -> countMatching(inv, s -> s.isOf(Items.BAMBOO)) >= 2
                        || countMatching(inv, ArtisanManager::isPlankMaterial) >= 2;
                case SPIRIT_FAN -> countMatching(inv, ArtisanManager::isFanSurfaceMaterial) >= 2
                        && countMatching(inv, ArtisanManager::isFanRibMaterial) >= 2;
            };
            ItemStack matchedStone = findMatchingStone(inv, reqEl);
            if (!matsOk || matchedStone.isEmpty()) {
                player.sendMessage(Text.translatable("artifact.aura_recovery.artisan_missing_materials"), true);
                return;
            }

            SpiritStoneData sData = SpiritStoneItem.getData(matchedStone);
            stoneGrade = sData.grade();
            SpiritElement dom = sData.dominantElement();
            finalElId = dom != null ? dom.id() : "";
            materialTier = sData.size() == SpiritStoneSize.PRISM ? 3 : 2;
            matchedStone.decrement(1);

            switch (recipe) {
                case GUQIN -> {
                    if (consumePreferring(inv, ArtisanManager::isSpiritWoodMaterial, ArtisanManager::isPlankMaterial, 2)) {
                        materialTier = Math.min(4, materialTier + 1);
                    }
                    consumeMatching(inv, s -> s.isOf(Items.STRING), 3);
                }
                case JADE_FLUTE -> {
                    if (countMatching(inv, ArtisanManager::isSpiritWoodMaterial) >= 2) {
                        consumeMatching(inv, ArtisanManager::isSpiritWoodMaterial, 2);
                        materialTier = Math.min(4, materialTier + 1);
                    } else if (countMatching(inv, s -> s.isOf(Items.BAMBOO)) >= 2) {
                        consumeMatching(inv, s -> s.isOf(Items.BAMBOO), 2);
                    } else {
                        consumeMatching(inv, ArtisanManager::isPlankMaterial, 2);
                    }
                }
                case SPIRIT_FAN -> {
                    if (countMatching(inv, s -> s.isOf(ModItems.CRANE_FEATHER)) >= 2) {
                        consumeMatching(inv, s -> s.isOf(ModItems.CRANE_FEATHER), 2);
                        materialTier = Math.min(4, materialTier + 1);
                        fanMaterialVariant = SpiritFanItem.VARIANT_CRANE_FEATHER;
                    } else if (countMatching(inv, s -> s.isOf(ModItems.YELLOW_TALISMAN_PAPER)) >= 2) {
                        consumeMatching(inv, s -> s.isOf(ModItems.YELLOW_TALISMAN_PAPER), 2);
                        materialTier = Math.min(4, materialTier + 1);
                        fanMaterialVariant = SpiritFanItem.VARIANT_TALISMAN_PAPER;
                    } else {
                        consumeMatching(inv, ArtisanManager::isFanSurfaceMaterial, 2);
                    }
                    consumeMatching(inv, ArtisanManager::isFanRibMaterial, 2);
                }
            }
        } else {
            stoneGrade = PillGrade.HEAVEN;
            materialTier = 4;
            if (recipe == ArtisanRecipeType.SPIRIT_FAN) {
                PlayerInventory inv = player.getInventory();
                if (countMatching(inv, s -> s.isOf(ModItems.CRANE_FEATHER)) >= 1) {
                    fanMaterialVariant = SpiritFanItem.VARIANT_CRANE_FEATHER;
                } else if (countMatching(inv, s -> s.isOf(ModItems.YELLOW_TALISMAN_PAPER)) >= 1) {
                    fanMaterialVariant = SpiritFanItem.VARIANT_TALISMAN_PAPER;
                }
            }
        }

        int maxGradeOrd = player.isCreative()
                ? PillGrade.INNATE.ordinal()
                : PillGrade.capForStage(CultivationData.stage(player)).ordinal();

        int weighted = score + stoneGrade.ordinal() * 7 + (materialTier >= 3 ? 5 : 0);
        PillGrade rolledGrade = weighted >= 92 ? PillGrade.INNATE
                : (weighted >= 75 ? PillGrade.HEAVEN
                : (weighted >= 56 ? PillGrade.EARTH
                : (weighted >= 36 ? PillGrade.SPIRIT : PillGrade.MORTAL)));
        PillGrade finalGrade = PillGrade.values()[Math.min(maxGradeOrd, rolledGrade.ordinal())];

        ArtifactData artData = new ArtifactData(finalGrade, finalElId, score, materialTier, "", "", 0);
        ItemStack result = switch (recipe) {
            case GUQIN -> GuqinItem.createStack(artData);
            case JADE_FLUTE -> MusicalArtifactItem.createStack(ModItems.JADE_FLUTE, artData);
            case SPIRIT_FAN -> SpiritFanItem.createStack(artData, fanMaterialVariant);
        };
        ItemStack resultSnapshot = result.copy();

        if (!player.getInventory().insertStack(result)) {
            ItemScatterer.spawn(player.getEntityWorld(), player.getX(), player.getY() + 0.5, player.getZ(), result);
        }

        ServerWorld sw = player.getEntityWorld();
        sw.spawnParticles(new SpiritAuraParticleEffect(artData.accentColor()),
                player.getX(), player.getY() + 1.1, player.getZ(), 24, 0.35, 0.35, 0.35, 0.04);
        sw.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.9F, 1.3F);
        player.sendMessage(Text.translatable("artifact.aura_recovery.artisan_crafted",
                Text.translatable(finalGrade.translationKey()),
                resultSnapshot.getName()).withColor(finalGrade.color()), true);

        promptArtifactNaming(player, resultSnapshot, artData);
    }

    public static void handlePlayNote(ServerPlayerEntity player, PlayInstrumentNotePayload payload) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        if (!allowPlayNotePacket(player.getUuid(), Util.getMeasuringTimeMs())) {
            return;
        }
        ServerWorld sw = player.getEntityWorld();
        if (payload.action() == 4) {
            PlayerArtifactPoseManager.broadcastPose(sw, player, ArtifactPoseType.NONE, 0);
            InstrumentNoteBroadcastPayload stopPacket = new InstrumentNoteBroadcastPayload(
                    player.getUuid(), player.getX(), player.getY() + 1.1, player.getZ(), 4, 6);
            for (ServerPlayerEntity listener : sw.getPlayers()) {
                if (!listener.getUuid().equals(player.getUuid())
                        && listener.squaredDistanceTo(player) <= 36.0 * 36.0) {
                    ServerPlayNetworking.send(listener, stopPacket);
                }
            }
            return;
        }

        boolean isFlute = false;
        ArtifactData data = ArtifactData.DEFAULT;
        double sx = player.getX();
        double sy = player.getY() + 1.15;
        double sz = player.getZ();

        BlockPos placedPos = payload.placedPos();
        if (placedPos != null && placedPos.isWithinDistance(player.getBlockPos(), 6.5)
                && sw.getBlockState(placedPos).isOf(ModBlocks.GUQIN)) {
            if (sw.getBlockEntity(placedPos) instanceof GuqinBlockEntity gbe) {
                data = gbe.getArtifactData();
            }
            sx = placedPos.getX() + 0.5;
            sy = placedPos.getY() + 0.35;
            sz = placedPos.getZ() + 0.5;
        } else {
            ItemStack held = player.getMainHandStack();
            if (!(held.getItem() instanceof MusicalArtifactItem) && !(held.getItem() instanceof GuqinItem)) {
                held = player.getOffHandStack();
            }
            if (held.getItem() instanceof MusicalArtifactItem m) {
                isFlute = m.isFlute();
                data = MusicalArtifactItem.getData(held);
            } else if (held.getItem() instanceof GuqinItem) {
                isFlute = false;
                data = GuqinItem.getData(held);
            } else {
                return;
            }
        }

        int semi = MathHelper.clamp(payload.semitoneOffset(), -12, 36);
        int broadcastAction = payload.action() == 3 ? 3 : (isFlute ? 1 : 0);

        // 仅向周围其他听众广播（演奏者本机已在按键帧零延迟直响）
        InstrumentNoteBroadcastPayload broadcast = new InstrumentNoteBroadcastPayload(
                player.getUuid(), sx, sy, sz, broadcastAction, semi);
        for (ServerPlayerEntity listener : sw.getPlayers()) {
            if (!listener.getUuid().equals(player.getUuid())
                    && listener.squaredDistanceTo(sx, sy, sz) <= 36.0 * 36.0) {
                ServerPlayNetworking.send(listener, broadcast);
            }
        }

        // 同步演奏手臂姿态（供第三人称与后续动作系统读取）
        if (broadcastAction == 3) {
            PlayerArtifactPoseManager.broadcastPose(sw, player, ArtifactPoseType.PLAYING_JADE_FLUTE, 10);
            return;
        }
        PlayerArtifactPoseManager.broadcastPose(sw, player,
                isFlute ? ArtifactPoseType.PLAYING_JADE_FLUTE : ArtifactPoseType.PLAYING_GUQIN,
                isFlute ? 60 : 40);

        // 权威演算专业音程【谐律 / 裂律】
        InstrumentHarmonyTheory.GaugeState gauge = SERVER_GAUGES.computeIfAbsent(
                player.getUuid(), k -> new InstrumentHarmonyTheory.GaugeState());
        long nowMs = Util.getMeasuringTimeMs();
        // 兼容网络同刻合批送达的快速琶音（异音快弹补偿至少 42ms 步长，不误伤轮指流水）
        if (semi != gauge.lastSemitone && nowMs - gauge.lastNoteMs < 42L) {
            nowMs = Math.min(Util.getMeasuringTimeMs() + 180L, gauge.lastNoteMs + 42L);
        }
        InstrumentHarmonyTheory.StepResult step = InstrumentHarmonyTheory.evaluateAndAdvance(gauge, semi, nowMs);

        double noteColor = ((semi + 12) % 25) / 24.0;
        int auraCol = (step.dissonanceGain() > 0) ? 0xFF5C8A : data.accentColor();
        sw.spawnParticles(ParticleTypes.NOTE,
                sx + (sw.random.nextDouble() - 0.5) * 0.7,
                sy + 0.55,
                sz + (sw.random.nextDouble() - 0.5) * 0.7,
                0, noteColor, 0.0, 0.0, 1.0);
        sw.spawnParticles(new SpiritAuraParticleEffect(auraCol),
                sx, sy + 0.15, sz, 3, 0.3, 0.18, 0.3, 0.02);

        if (step.triggeredResonance() != InstrumentHarmonyTheory.RESONANCE_NONE) {
            long nowTick = sw.getServer().getTicks();
            long last = LAST_RESONANCE_TICK.getOrDefault(player.getUuid(), -200L);
            if (nowTick - last >= 50L) {
                LAST_RESONANCE_TICK.put(player.getUuid(), nowTick);
                float deskMult = placedPos != null ? 1.25F : 1.0F;
                triggerProfessionalResonance(sw, player, data, isFlute, deskMult, step.triggeredResonance());
            }
        }
    }

    private static void triggerProfessionalResonance(ServerWorld sw, ServerPlayerEntity player,
                                                     ArtifactData data, boolean flute,
                                                     float deskMult, int resonanceType) {
        float mult = data.grade().potencyMultiplier() * deskMult;

        if (resonanceType == InstrumentHarmonyTheory.RESONANCE_HARMONY) {
            // 【太和清音】：回气 + 疗伤回春 + 涤除负面杂症 + 护体/轻身
            restorePlayerQi(player, 18.0 * mult);
            Box auraBox = player.getBoundingBox().expand(11.0, 4.5, 11.0);
            for (PlayerEntity ally : sw.getEntitiesByClass(PlayerEntity.class, auraBox, PlayerEntity::isAlive)) {
                ally.heal(3.0F * mult);
                cleanseNegativeEffects(ally);
                ally.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, Math.round(140 * mult), 1));
                if (flute) {
                    ally.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, Math.round(180 * mult), 1));
                } else {
                    ally.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, Math.round(160 * mult), 0));
                }
            }
            sw.spawnParticles(new SpiritAuraParticleEffect(0x74F2C8),
                    player.getX(), player.getY() + 1.1, player.getZ(), 30, 0.85, 0.45, 0.85, 0.04);
            sw.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.0F, 1.25F);
            player.sendMessage(Text.translatable("artifact.aura_recovery.resonance_harmony").withColor(0xFF8EF5CA), true);

        } else if (resonanceType == InstrumentHarmonyTheory.RESONANCE_DISSONANCE) {
            // 【变徵破阵】：赤紫杀伐音波斩击敌群 + 震碎来袭弹幕 + 破隐迟缓虚弱
            float slashDmg = data.swordQiDamage() * 1.15F * deskMult;
            double radius = 9.5 + data.grade().ordinal() * 0.8;
            Box killBox = player.getBoundingBox().expand(radius, 3.8, radius);

            for (HostileEntity mob : sw.getEntitiesByClass(HostileEntity.class, killBox, HostileEntity::isAlive)) {
                mob.damage(sw, sw.getDamageSources().magic(), slashDmg);
                mob.takeKnockback(0.85 + data.grade().ordinal() * 0.12,
                        player.getX() - mob.getX(), player.getZ() - mob.getZ());
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, Math.round(110 * mult), 1));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, Math.round(90 * mult), 1));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 120, 0));
                MusicalArtifactItem.applyElementalTouch(sw, player, mob, data.element(), mult, slashDmg);
            }
            for (ProjectileEntity proj : sw.getEntitiesByClass(ProjectileEntity.class, killBox, ProjectileEntity::isAlive)) {
                if (proj.getOwner() != player) {
                    sw.spawnParticles(ParticleTypes.CRIT, proj.getX(), proj.getY(), proj.getZ(), 5, 0.1, 0.1, 0.1, 0.05);
                    proj.discard();
                }
            }
            sw.spawnParticles(ModParticles.SHOCKWAVE_RING,
                    player.getX(), player.getY() + 0.25, player.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
            sw.spawnParticles(new SpiritAuraParticleEffect(0xFF4D7E),
                    player.getX(), player.getY() + 1.0, player.getZ(), 34, 1.1, 0.4, 1.1, 0.06);
            sw.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, SoundCategory.PLAYERS, 1.1F, 0.72F);
            player.sendMessage(Text.translatable("artifact.aura_recovery.resonance_dissonance").withColor(0xFFFF7A98), true);

        } else {
            // 【宫移羽换·刚柔并济】：清音护佑与破阵杀伐同刻并起！
            restorePlayerQi(player, 14.0 * mult);
            Box auraBox = player.getBoundingBox().expand(10.0, 4.0, 10.0);
            for (PlayerEntity ally : sw.getEntitiesByClass(PlayerEntity.class, auraBox, PlayerEntity::isAlive)) {
                ally.heal(2.5F * mult);
                cleanseNegativeEffects(ally);
                ally.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, Math.round(180 * mult), 1));
                ally.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, Math.round(140 * mult), 0));
            }
            float slashDmg = data.swordQiDamage() * 0.95F * deskMult;
            for (HostileEntity mob : sw.getEntitiesByClass(HostileEntity.class, auraBox, HostileEntity::isAlive)) {
                mob.damage(sw, sw.getDamageSources().magic(), slashDmg);
                mob.takeKnockback(1.05, player.getX() - mob.getX(), player.getZ() - mob.getZ());
                MusicalArtifactItem.applyElementalTouch(sw, player, mob, data.element(), mult, slashDmg);
            }
            sw.spawnParticles(ModParticles.SHOCKWAVE_RING,
                    player.getX(), player.getY() + 0.25, player.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
            sw.spawnParticles(new SpiritAuraParticleEffect(0xF6D365),
                    player.getX(), player.getY() + 1.1, player.getZ(), 22, 0.9, 0.4, 0.9, 0.05);
            sw.spawnParticles(new SpiritAuraParticleEffect(0xD86BFF),
                    player.getX(), player.getY() + 1.1, player.getZ(), 22, 0.9, 0.4, 0.9, 0.05);
            sw.playSound(null, player.getBlockPos(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 0.55F, 1.35F);
            player.sendMessage(Text.translatable("artifact.aura_recovery.resonance_dual").withColor(0xFFFFE28A), true);
        }
    }

    public static void restorePlayerQi(ServerPlayerEntity player, double amount) {
        CultivationStage stage = CultivationData.stage(player);
        if (stage.ordinal() >= CultivationStage.QI_REFINING.ordinal()) {
            double realmVal = player.getAttributeValue(AuraRecoveryAttributes.REALM);
            int layer = CultivationProgression.qiLayer(realmVal);
            double maxQi = CultivationProgression.maxQi(stage, layer, CultivationData.ensureSpiritRoots(player));
            CultivationData.setQi(player, Math.min(maxQi, CultivationData.qi(player) + amount));
        }
    }

    public static void cleanseNegativeEffects(LivingEntity entity) {
        entity.removeStatusEffect(StatusEffects.POISON);
        entity.removeStatusEffect(StatusEffects.WITHER);
        entity.removeStatusEffect(StatusEffects.SLOWNESS);
        entity.removeStatusEffect(StatusEffects.WEAKNESS);
        entity.removeStatusEffect(StatusEffects.NAUSEA);
        entity.removeStatusEffect(StatusEffects.DARKNESS);
    }

    private static boolean allowPlayNotePacket(UUID playerId, long nowMs) {
        NoteRateWindow window = NOTE_RATE_WINDOWS.computeIfAbsent(playerId, k -> new NoteRateWindow(nowMs));
        if (nowMs - window.windowStartMs >= NOTE_RATE_WINDOW_MS) {
            window.windowStartMs = nowMs;
            window.count = 1;
            return true;
        }
        if (window.count >= NOTE_RATE_MAX_PER_WINDOW) {
            return false;
        }
        window.count++;
        return true;
    }

    private static boolean isNearArtisanDesk(ServerPlayerEntity player) {
        ServerWorld world = player.getEntityWorld();
        BlockPos center = player.getBlockPos();
        for (int dx = -8; dx <= 8; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -8; dz <= 8; dz++) {
                    if (dx * dx + dy * dy + dz * dz > 64) {
                        continue;
                    }
                    net.minecraft.block.BlockState st = world.getBlockState(center.add(dx, dy, dz));
                    if (st.isOf(ModBlocks.TABLETOP_ORNAMENTS)
                            && TabletopOrnamentBlock.hasOrnament(st, TabletopOrnamentType.CARVING_KIT)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean isSpiritWoodMaterial(ItemStack s) {
        return s.isOf(ModBlocks.SPIRIT_PLANKS.asItem()) || s.isOf(ModBlocks.PEACH_PLANKS.asItem());
    }

    private static boolean isPlankMaterial(ItemStack s) {
        return isSpiritWoodMaterial(s) || s.isIn(ItemTags.PLANKS);
    }

    private static boolean isFanSurfaceMaterial(ItemStack s) {
        return s.isOf(ModItems.CRANE_FEATHER)
                || s.isOf(ModItems.YELLOW_TALISMAN_PAPER)
                || s.isOf(Items.FEATHER)
                || s.isOf(Items.PAPER);
    }

    private static boolean isFanRibMaterial(ItemStack s) {
        return s.isOf(Items.BAMBOO) || s.isOf(Items.STICK);
    }

    private static int scanStoneElements(PlayerInventory inv) {
        int mask = 0;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (s.getItem() instanceof SpiritStoneItem) {
                SpiritStoneData d = SpiritStoneItem.getData(s);
                SpiritElement dom = d.dominantElement();
                if (dom == null) {
                    mask |= PURE_ELEMENT_BIT;
                } else {
                    mask |= dom.bit();
                }
            }
        }
        return mask;
    }

    private static ItemStack findMatchingStone(PlayerInventory inv, String reqEl) {
        ItemStack fallback = ItemStack.EMPTY;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (!(s.getItem() instanceof SpiritStoneItem)) {
                continue;
            }
            if (fallback.isEmpty()) {
                fallback = s;
            }
            SpiritStoneData d = SpiritStoneItem.getData(s);
            SpiritElement dom = d.dominantElement();
            String domId = dom == null ? "" : dom.id();
            if (domId.equals(reqEl)) {
                return s;
            }
        }
        return fallback;
    }

    private static int countMatching(PlayerInventory inv, Predicate<ItemStack> pred) {
        int total = 0;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (!s.isEmpty() && pred.test(s)) {
                total += s.getCount();
            }
        }
        return total;
    }

    private static boolean consumePreferring(PlayerInventory inv, Predicate<ItemStack> preferred,
                                             Predicate<ItemStack> general, int count) {
        if (countMatching(inv, preferred) >= count) {
            consumeMatching(inv, preferred, count);
            return true;
        }
        consumeMatching(inv, general, count);
        return false;
    }

    private static void consumeMatching(PlayerInventory inv, Predicate<ItemStack> pred, int count) {
        int left = count;
        for (int i = 0; i < inv.size() && left > 0; i++) {
            ItemStack s = inv.getStack(i);
            if (!s.isEmpty() && pred.test(s)) {
                int take = Math.min(left, s.getCount());
                s.decrement(take);
                left -= take;
            }
        }
    }
}
