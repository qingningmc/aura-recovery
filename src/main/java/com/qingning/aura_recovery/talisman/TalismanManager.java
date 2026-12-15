package com.qingning.aura_recovery.talisman;

import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.cultivation.SpiritRootGrade;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import com.qingning.aura_recovery.item.custom.TalismanItem;
import com.qingning.aura_recovery.network.CraftTalismanPayload;
import com.qingning.aura_recovery.network.OpenTalismanScreenPayload;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/**
 * 符修服务端总管：负责画符前校验、打开画符界面、以及落笔成符的耗材扣除与发符。
 */
public final class TalismanManager {

    private TalismanManager() {
    }

    public static void tryOpenDrawing(ServerPlayerEntity player, boolean onDesk) {
        boolean creative = player.isCreative();
        if (onDesk && !creative && !hasItem(player.getInventory(), ModItems.SPIRIT_BRUSH)) {
            player.sendMessage(Text.translatable("talisman.aura_recovery.need_brush"), true);
            return;
        }
        if (!creative && (!hasItem(player.getInventory(), ModItems.YELLOW_TALISMAN_PAPER)
                || !hasItem(player.getInventory(), ModItems.CINNABAR_INK))) {
            player.sendMessage(Text.translatable("talisman.aura_recovery.need_supplies"), true);
            return;
        }
        int elementMask = creative ? SpiritElement.ALL_MASK : computeElementMask(player.getInventory());
        CultivationData.ensureSpiritRoots(player);
        PillGrade maxGrade = maxAllowedGrade(CultivationData.stage(player), CultivationData.spiritRootGrade(player), 100);
        ServerPlayNetworking.send(player, new OpenTalismanScreenPayload(onDesk, elementMask, maxGrade.ordinal()));
    }

    public static void handleCraft(ServerPlayerEntity player, CraftTalismanPayload payload) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        boolean creative = player.isCreative();
        PlayerInventory inv = player.getInventory();
        boolean verifiedDesk = payload.onDesk() && isNearTalismanDesk(player);

        boolean hasBrush = player.getMainHandStack().isOf(ModItems.SPIRIT_BRUSH)
                || player.getOffHandStack().isOf(ModItems.SPIRIT_BRUSH)
                || (verifiedDesk && hasItem(inv, ModItems.SPIRIT_BRUSH));
        if (!creative && !hasBrush) {
            player.sendMessage(Text.translatable("talisman.aura_recovery.need_brush"), true);
            return;
        }

        if (!creative && (!hasItem(inv, ModItems.YELLOW_TALISMAN_PAPER) || !hasItem(inv, ModItems.CINNABAR_INK))) {
            player.sendMessage(Text.translatable("talisman.aura_recovery.need_supplies"), true);
            return;
        }

        TalismanKind kind = payload.kind();
        String elementId = "";
        SpiritElement chosenElement = null;
        if (kind.isElemental()) {
            chosenElement = parseElement(payload.elementId());
            if (chosenElement == null) {
                chosenElement = SpiritElement.FIRE;
            }
            if (!creative && !hasSpiritStone(inv, chosenElement)) {
                player.sendMessage(Text.translatable("talisman.aura_recovery.need_element_stone",
                        Text.translatable(chosenElement.translationKey())), true);
                return;
            }
            elementId = chosenElement.id();
        }

        // 服务端二次校验静案加持距离，并结合【修为境界 + 灵根天赋】结算最终评分与品阶上限
        int rawScore = Math.clamp(payload.score(), 10, 100);
        if (payload.onDesk() && !verifiedDesk) {
            rawScore = Math.max(10, rawScore - 6);
        }

        CultivationStage stage = CultivationData.stage(player);
        CultivationData.ensureSpiritRoots(player);
        SpiritRootGrade rootGrade = CultivationData.spiritRootGrade(player);
        int finalScore = Math.clamp(rawScore + talentScoreBonus(rootGrade), 10, 100);

        PillGrade scoreGrade = TalismanData.gradeFromScore(finalScore);
        PillGrade capGrade = maxAllowedGrade(stage, rootGrade, finalScore);
        PillGrade grade = scoreGrade.ordinal() > capGrade.ordinal() ? capGrade : scoreGrade;
        boolean wasCapped = scoreGrade.ordinal() > capGrade.ordinal();

        if (!creative) {
            consumeOne(inv, ModItems.YELLOW_TALISMAN_PAPER);
            consumeOne(inv, ModItems.CINNABAR_INK);
            if (chosenElement != null) {
                consumeSpiritStone(inv, chosenElement);
            }
        }

        ItemStack result = TalismanItem.createStack(kind, elementId, grade, finalScore, payload.blindTraced());
        Text craftedName = result.getName();
        if (!inv.insertStack(result)) {
            player.dropItem(result, false);
        }

        if (player.getEntityWorld() instanceof ServerWorld sw) {
            int color = chosenElement != null ? chosenElement.color() : kind.accentColor();
            sw.spawnParticles(new SpiritAuraParticleEffect(color & 0xFFFFFF),
                    player.getX(), player.getY() + 1.15, player.getZ(),
                    16 + grade.ordinal() * 5, 0.35, 0.35, 0.35, 0.04);
            sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS,
                    0.75F, 1.15F + grade.ordinal() * 0.08F);
            if (grade.ordinal() >= PillGrade.HEAVEN.ordinal()) {
                sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 0.45F, 1.35F);
            }
        }

        if (wasCapped) {
            player.sendMessage(Text.translatable(
                    "talisman.aura_recovery.crafted_capped",
                    craftedName,
                    finalScore,
                    Text.translatable(capGrade.translationKey())
            ).withColor(grade.color()), true);
        } else {
            player.sendMessage(Text.translatable(
                    "talisman.aura_recovery.crafted",
                    craftedName,
                    finalScore
            ).withColor(grade.color()), true);
        }
    }

    /**
     * 修为境界决定成符品阶硬上限：
     * 炼体→凡品、炼气→灵品、筑基→地品、金丹→天品、元婴及以上→先天。
     * 天品/先天灵根在炼气及以上且画技极佳（>= 93 分）时可破例越一小阶成符。
     */
    public static PillGrade maxAllowedGrade(CultivationStage stage, SpiritRootGrade rootGrade, int score) {
        int baseCap = switch (stage) {
            case MORTAL -> PillGrade.MORTAL.ordinal();
            case QI_REFINING -> PillGrade.SPIRIT.ordinal();
            case FOUNDATION_ESTABLISHMENT -> PillGrade.EARTH.ordinal();
            case GOLDEN_CORE -> PillGrade.HEAVEN.ordinal();
            default -> PillGrade.INNATE.ordinal();
        };
        if (stage.ordinal() >= CultivationStage.QI_REFINING.ordinal()
                && rootGrade.ordinal() >= SpiritRootGrade.HEAVEN.ordinal()
                && score >= 93) {
            baseCap = Math.min(PillGrade.INNATE.ordinal(), baseCap + 1);
        }
        return PillGrade.values()[baseCap];
    }

    private static int talentScoreBonus(SpiritRootGrade rootGrade) {
        return switch (rootGrade) {
            case MORTAL -> -5;
            case SPIRIT -> 0;
            case EARTH -> 4;
            case HEAVEN -> 8;
            case CHAOS -> 12;
        };
    }

    private static boolean isNearTalismanDesk(ServerPlayerEntity player) {
        BlockPos center = player.getBlockPos();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    net.minecraft.block.BlockState st = player.getEntityWorld().getBlockState(center.add(dx, dy, dz));
                    if (st.isOf(ModBlocks.TABLETOP_ORNAMENTS)
                            && com.qingning.aura_recovery.block.custom.TabletopOrnamentBlock.hasOrnament(
                            st, com.qingning.aura_recovery.block.custom.TabletopOrnamentType.BRUSH_INKSTONE)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static int computeElementMask(PlayerInventory inv) {
        int mask = 0;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (!s.isEmpty() && s.getItem() instanceof SpiritStoneItem) {
                mask |= SpiritStoneItem.getData(s).elementMask();
            }
        }
        return mask;
    }

    private static boolean hasItem(PlayerInventory inv, Item item) {
        for (int i = 0; i < inv.size(); i++) {
            if (inv.getStack(i).isOf(item)) {
                return true;
            }
        }
        return false;
    }

    private static void consumeOne(PlayerInventory inv, Item item) {
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (s.isOf(item)) {
                s.decrement(1);
                return;
            }
        }
    }

    private static boolean hasSpiritStone(PlayerInventory inv, SpiritElement element) {
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (!s.isEmpty() && s.getItem() instanceof SpiritStoneItem
                    && (SpiritStoneItem.getData(s).elementMask() & element.bit()) != 0) {
                return true;
            }
        }
        return false;
    }

    private static void consumeSpiritStone(PlayerInventory inv, SpiritElement element) {
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (!s.isEmpty() && s.getItem() instanceof SpiritStoneItem
                    && (SpiritStoneItem.getData(s).elementMask() & element.bit()) != 0) {
                s.decrement(1);
                return;
            }
        }
    }

    private static SpiritElement parseElement(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        for (SpiritElement el : SpiritElement.values()) {
            if (el.id().equals(id)) {
                return el;
            }
        }
        return null;
    }
}
