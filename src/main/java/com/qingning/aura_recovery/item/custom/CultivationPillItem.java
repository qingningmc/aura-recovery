package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.alchemy.HerbProperty;
import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.alchemy.PillData;
import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.alchemy.PillType;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationProgression;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.registry.AuraRecoveryAttributes;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.world.World;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * 模块化修仙丹药基类：
 * <ul>
 *   <li>基础丹型（{@link PillType}）决定核心功效与底图（layer0）；</li>
 *   <li>品阶（{@link PillGrade}）决定药效倍率、名称配色、丹纹叠层（layer1）与附魔光泽；</li>
 *   <li>副药性词条（{@link PillData#bonusProperties()}）在服用时叠加附加效果。</li>
 * </ul>
 */
public class CultivationPillItem extends Item {

    private final PillType pillType;

    public CultivationPillItem(Settings settings, PillType pillType) {
        super(settings);
        this.pillType = pillType;
    }

    public PillType getPillType() {
        return this.pillType;
    }

    public static PillData getPillData(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.PILL_DATA, PillData.DEFAULT);
    }

    /**
     * 构造带品阶、副药性词条与自定义丹纹模型数据的丹药堆叠。
     */
    public static ItemStack createStack(Item pillItem, int count, PillGrade grade,
                                        List<HerbProperty> bonusProperties, int yinYangOffset) {
        ItemStack stack = new ItemStack(pillItem, count);
        PillData data = new PillData(grade, bonusProperties, yinYangOffset);
        stack.set(ModDataComponents.PILL_DATA, data);
        stack.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(
                List.of((float) grade.ordinal()),
                List.of(),
                List.of(grade.id()),
                List.of()
        ));
        return stack;
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return getPillData(stack).grade().hasGlint() || super.hasGlint(stack);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        PillData data = getPillData(stack);
        PillGrade grade = data.grade();
        String multStr = String.format(Locale.ROOT, "%.2f", grade.potencyMultiplier())
                .replaceAll("0+$", "").replaceAll("\\.$", "");
        textConsumer.accept(Text.translatable(
                "tooltip.aura_recovery.pill.grade",
                Text.translatable(grade.translationKey()),
                multStr
        ).withColor(grade.color()));

        if (data.isPerfectBalance() && grade.ordinal() >= PillGrade.SPIRIT.ordinal()) {
            textConsumer.accept(Text.translatable("tooltip.aura_recovery.pill.perfect_balance")
                    .withColor(0xFFF5DA7B));
        }

        for (HerbProperty bonus : data.bonusProperties()) {
            textConsumer.accept(Text.translatable(
                    "tooltip.aura_recovery.pill.bonus_prefix",
                    Text.translatable(bonus.bonusTranslationKey())
            ).withColor(bonus.color()));
        }
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        PillData data = getPillData(stack);
        ItemStack result = super.finishUsing(stack, world, user);

        if (!world.isClient() && user instanceof ServerPlayerEntity player) {
            PillGrade grade = data.grade();
            float mult = grade.potencyMultiplier();

            int satBefore = CultivationData.pillSaturation(player);
            boolean isRealmPill = this.pillType == PillType.QI_GATHERING
                    || this.pillType == PillType.BODY_TEMPERING
                    || this.pillType == PillType.FOUNDATION;
            double digestMult = (player.isCreative() || !isRealmPill)
                    ? 1.0
                    : CultivationData.pillDigestionMultiplier(satBefore);

            applyMainEffect(player, grade, mult, digestMult);
            for (HerbProperty bonus : data.bonusProperties()) {
                applyBonusEffect(player, bonus, mult, digestMult);
            }

            if (!player.isCreative() && isRealmPill) {
                int addedSat = switch (this.pillType) {
                    case BODY_TEMPERING -> 26;
                    case QI_GATHERING -> 30;
                    case FOUNDATION -> 38;
                    default -> 0;
                };
                CultivationData.addPillSaturation(player, addedSat);
            }

            if (world instanceof ServerWorld sw) {
                int burst = 14 + grade.ordinal() * 6;
                sw.spawnParticles(new SpiritAuraParticleEffect(this.pillType.particleColor()),
                        player.getX(), player.getY() + 1.0, player.getZ(),
                        burst, 0.45, 0.48, 0.45, 0.04);
                if (grade.ordinal() >= PillGrade.EARTH.ordinal()) {
                    sw.spawnParticles(new SpiritAuraParticleEffect(grade.color() & 0xFFFFFF),
                            player.getX(), player.getY() + 1.15, player.getZ(),
                            burst / 2, 0.55, 0.5, 0.55, 0.05);
                }
                float pitch = 1.15F + grade.ordinal() * 0.08F;
                sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.75F, pitch);
            }

            if (isRealmPill && digestMult < 0.99) {
                player.sendMessage(Text.translatable(
                        "pill.aura_recovery.saturation_warn",
                        Math.round(digestMult * 100)
                ).withColor(0xFFF0C674), true);
            } else {
                player.sendMessage(Text.translatable(
                        this.pillType.usedMessageKey(),
                        Text.translatable(grade.translationKey())
                ).withColor(grade.color()), true);
            }
        }
        return result;
    }

    private void applyMainEffect(ServerPlayerEntity player, PillGrade grade, float mult, double digestMult) {
        int durScale = Math.round(mult);
        switch (this.pillType) {
            case QI_GATHERING -> {
                addRealm(player, 36.0 * mult * digestMult);
                addQi(player, 35.0 * mult);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, Math.round(70 * mult), grade.ordinal() >= 3 ? 1 : 0));
            }
            case REJUVENATION -> {
                player.heal(6.0F * mult);
                int regenAmp = grade.ordinal() >= PillGrade.EARTH.ordinal() ? 2 : 1;
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, Math.round(130 * mult), regenAmp));
                if (grade.ordinal() >= PillGrade.SPIRIT.ordinal()) {
                    clearCommonAfflictions(player);
                }
            }
            case BODY_TEMPERING -> {
                addRealm(player, 16.0 * mult * digestMult);
                int absAmp = Math.min(3, grade.ordinal());
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, Math.round(280 * mult), absAmp));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, Math.round(220 * mult), grade.ordinal() >= PillGrade.HEAVEN.ordinal() ? 1 : 0));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, Math.round(220 * mult), grade.ordinal() >= PillGrade.EARTH.ordinal() ? 1 : 0));
            }
            case SOUL_NOURISHING -> {
                addQi(player, 45.0 * mult);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, Math.round(400 * mult), 0));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, Math.round(240 * mult), grade.ordinal() >= PillGrade.HEAVEN.ordinal() ? 1 : 0));
                player.removeStatusEffect(StatusEffects.BLINDNESS);
                player.removeStatusEffect(StatusEffects.DARKNESS);
                player.removeStatusEffect(StatusEffects.NAUSEA);
            }
            case HARMONY -> {
                clearAllNegativeEffects(player);
                int clearSat = grade.ordinal() >= PillGrade.SPIRIT.ordinal() ? 60 : 45;
                CultivationData.addPillSaturation(player, -clearSat);
                player.heal(4.0F * mult);
                addQi(player, 26.0 * mult);
                addRealm(player, 20.0 * mult);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, Math.round(90 * mult), Math.min(1, durScale - 1)));
            }
            case FOUNDATION -> {
                addRealm(player, 85.0 * mult * digestMult);
                addQi(player, 60.0 * mult);
                int absAmp = Math.min(3, grade.ordinal() + 1);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, Math.round(320 * mult), absAmp));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, Math.round(240 * mult), grade.ordinal() >= PillGrade.EARTH.ordinal() ? 1 : 0));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, Math.round(120 * mult), 1));
            }
        }
    }

    private void applyBonusEffect(ServerPlayerEntity player, HerbProperty bonus, float mult, double digestMult) {
        switch (bonus) {
            case QI_GATHER -> {
                addQi(player, 15.0 * mult);
                addRealm(player, 10.0 * mult * digestMult);
            }
            case HEALING -> {
                player.heal(3.0F * mult);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 80, 0));
            }
            case BODY_TEMPER -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 180, 0));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 160, 0));
            }
            case SOUL_NOURISH -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 300, 0));
                player.removeStatusEffect(StatusEffects.BLINDNESS);
                player.removeStatusEffect(StatusEffects.NAUSEA);
            }
            case HARMONY -> {
                clearCommonAfflictions(player);
                player.heal(2.0F);
            }
        }
    }

    private static void addRealm(ServerPlayerEntity player, double delta) {
        CultivationStage stage = CultivationData.stage(player);
        com.qingning.aura_recovery.cultivation.SubRealm sub = CultivationData.subRealm(player);
        EntityAttributeInstance realmInst = player.getAttributeInstance(AuraRecoveryAttributes.REALM);
        if (realmInst != null) {
            double next = CultivationProgression.clampRealmValue(stage, sub, realmInst.getBaseValue() + delta);
            realmInst.setBaseValue(next);
        }
    }

    private static void addQi(ServerPlayerEntity player, double delta) {
        CultivationStage stage = CultivationData.stage(player);
        if (stage.ordinal() >= CultivationStage.QI_REFINING.ordinal()) {
            double maxQi = CultivationProgression.maxQi(stage, CultivationData.subRealm(player), CultivationData.ensureSpiritRoots(player));
            CultivationData.setQi(player, Math.min(maxQi, CultivationData.qi(player) + delta));
        }
    }

    private static void clearCommonAfflictions(ServerPlayerEntity player) {
        player.removeStatusEffect(StatusEffects.POISON);
        player.removeStatusEffect(StatusEffects.WITHER);
        player.removeStatusEffect(StatusEffects.WEAKNESS);
    }

    private static void clearAllNegativeEffects(ServerPlayerEntity player) {
        clearCommonAfflictions(player);
        player.removeStatusEffect(StatusEffects.SLOWNESS);
        player.removeStatusEffect(StatusEffects.MINING_FATIGUE);
        player.removeStatusEffect(StatusEffects.BLINDNESS);
        player.removeStatusEffect(StatusEffects.DARKNESS);
        player.removeStatusEffect(StatusEffects.NAUSEA);
        player.removeStatusEffect(StatusEffects.HUNGER);
    }
}
