package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationProgression;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.registry.AuraRecoveryAttributes;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import com.qingning.aura_recovery.talisman.TalismanData;
import com.qingning.aura_recovery.talisman.TalismanKind;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;
import java.util.function.Consumer;

/**
 * 成品符箓物品：
 * 右键祭出即可燃符显威，支持全部 3 种元素涂鸦符（× 五行）与 4 种古符临摹特效，威力随品阶（凡→先天）大幅提升。
 */
public class TalismanItem extends Item {

    public TalismanItem(Settings settings) {
        super(settings);
    }

    public static TalismanData getData(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.TALISMAN_DATA, TalismanData.DEFAULT);
    }

    public static ItemStack createStack(TalismanKind kind, String elementId, PillGrade grade, int score, boolean blindTraced) {
        ItemStack stack = new ItemStack(ModItems.TALISMAN, 1);
        stack.set(ModDataComponents.TALISMAN_DATA, new TalismanData(kind, elementId, grade, score, blindTraced));
        stack.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(
                List.of((float) grade.ordinal()),
                List.of(),
                List.of(grade.id()),
                List.of()
        ));
        return stack;
    }

    @Override
    public Text getName(ItemStack stack) {
        if (!stack.contains(ModDataComponents.TALISMAN_DATA)) {
            return super.getName(stack);
        }
        return Text.translatable(getData(stack).kind().translationKey());
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return getData(stack).grade().hasGlint() || super.hasGlint(stack);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        TalismanData data = getData(stack);
        PillGrade grade = data.grade();
        textConsumer.accept(Text.translatable(
                "tooltip.aura_recovery.talisman.grade_score",
                Text.translatable(grade.translationKey()),
                data.score()
        ).withColor(grade.color()));

        SpiritElement el = data.element();
        if (el != null) {
            textConsumer.accept(Text.translatable(
                    "tooltip.aura_recovery.talisman.element",
                    Text.translatable(el.translationKey())
            ).withColor(0xFF000000 | el.color()));
        }

        if (data.blindTraced()) {
            textConsumer.accept(Text.translatable("tooltip.aura_recovery.talisman.blind_badge").withColor(0xFFD69BFF));
        }

        textConsumer.accept(Text.translatable(data.kind().descTranslationKey()).withColor(0xFFBCC8CA));
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        TalismanData data = getData(stack);
        if (!world.isClient() && user instanceof ServerPlayerEntity player && world instanceof ServerWorld sw) {
            cast(sw, player, data);
            if (!player.isCreative()) {
                stack.decrement(1);
            }
            player.getItemCooldownManager().set(stack, 14);
        }
        return ActionResult.SUCCESS;
    }

    public static void castExternal(ServerWorld sw, ServerPlayerEntity player, TalismanData data) {
        castInternal(sw, player, data);
    }

    private void cast(ServerWorld sw, ServerPlayerEntity player, TalismanData data) {
        castInternal(sw, player, data);
    }

    private static void castInternal(ServerWorld sw, ServerPlayerEntity player, TalismanData data) {
        PillGrade grade = data.grade();
        float mult = grade.potencyMultiplier();
        SpiritElement el = data.element() != null ? data.element() : SpiritElement.FIRE;
        int fxColor = data.kind().isElemental() ? (el.color() & 0xFFFFFF) : (data.kind().accentColor() & 0xFFFFFF);

        switch (data.kind()) {
            case QI_GATHER_FU -> {
                CultivationStage stage = CultivationData.stage(player);
                if (stage.ordinal() >= CultivationStage.QI_REFINING.ordinal()) {
                    double realmVal = player.getAttributeValue(AuraRecoveryAttributes.REALM);
                    int layer = CultivationProgression.qiLayer(realmVal);
                    double maxQi = CultivationProgression.maxQi(stage, layer, CultivationData.ensureSpiritRoots(player));
                    CultivationData.setQi(player, Math.min(maxQi, CultivationData.qi(player) + 55.0 * mult));
                }
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, Math.round(140 * mult), grade.ordinal() >= 3 ? 1 : 0));
                burstSelf(sw, player, fxColor, 26);
            }
            case SWIFT_STEP_FU -> {
                int speedAmp = Math.min(3, 1 + grade.ordinal() / 2);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, Math.round(280 * mult), speedAmp));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, Math.round(280 * mult), Math.min(2, grade.ordinal() / 2)));
                burstSelf(sw, player, fxColor, 24);
            }
            case BINDING_FU -> {
                com.qingning.aura_recovery.artifact.WeaponCombatManager.spawnTalismanProjectile(
                        sw, player, TalismanKind.BINDING_FU, el, mult, fxColor);
            }
            case HEART_GUARD_FU -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, Math.round(320 * mult), Math.min(4, grade.ordinal() + 1)));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, Math.round(260 * mult), grade.ordinal() >= 2 ? 1 : 0));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, Math.round(320 * mult), 0));
                player.removeStatusEffect(StatusEffects.POISON);
                player.removeStatusEffect(StatusEffects.WITHER);
                player.removeStatusEffect(StatusEffects.WEAKNESS);
                player.removeStatusEffect(StatusEffects.BLINDNESS);
                player.removeStatusEffect(StatusEffects.DARKNESS);
                burstSelf(sw, player, fxColor, 30);
            }
            case ELEMENTAL_STRIKE -> castElementalStrike(sw, player, el, mult, fxColor);
            case ELEMENTAL_SHIELD -> castElementalShield(sw, player, el, grade, mult, fxColor);
            case ELEMENTAL_FIELD -> castElementalField(sw, player, el, mult, fxColor);
        }

        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_EVOKER_CAST_SPELL, SoundCategory.PLAYERS, 0.75F, 1.15F + grade.ordinal() * 0.06F);
        player.sendMessage(Text.translatable("talisman.aura_recovery.cast", createStack(
                data.kind(), data.elementId(), data.grade(), data.score(), data.blindTraced()
        ).getName()).withColor(grade.color()), true);
    }

    private static void castElementalStrike(ServerWorld sw, ServerPlayerEntity player, SpiritElement el, float mult, int color) {
        com.qingning.aura_recovery.artifact.WeaponCombatManager.spawnTalismanProjectile(
                sw, player, TalismanKind.ELEMENTAL_STRIKE, el, mult, color);
    }

    private static void castElementalShield(ServerWorld sw, ServerPlayerEntity player, SpiritElement el, PillGrade grade, float mult, int color) {
        int dur = Math.round(240 * mult);
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, dur, Math.min(3, grade.ordinal())));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, dur, grade.ordinal() >= 3 ? 1 : 0));
        switch (el) {
            case FIRE -> player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, dur, 0));
            case WATER -> player.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, dur, 0));
            case WOOD -> player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, Math.round(120 * mult), 1));
            case GOLD -> player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, dur, 0));
            case DIRT -> player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, dur, Math.min(2, 1 + grade.ordinal() / 2)));
            case WIND -> player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, dur, 1));
            case LIGHTNING -> player.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, dur, 1));
            case ICE -> player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, dur, 1));
        }
        burstSelf(sw, player, color, 28);
    }

    private static void castElementalField(ServerWorld sw, ServerPlayerEntity player, SpiritElement el, float mult, int color) {
        double radius = 4.5 + mult * 1.2;
        Box box = player.getBoundingBox().expand(radius, 3.0, radius);
        List<LivingEntity> nearby = sw.getEntitiesByClass(LivingEntity.class, box, e -> e != player && e.isAlive());

        if (el == SpiritElement.WOOD) {
            player.heal(5.0F * mult);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, Math.round(140 * mult), 1));
        }

        for (LivingEntity e : nearby) {
            if (el == SpiritElement.WOOD && e instanceof PlayerEntity) {
                e.heal(4.0F * mult);
                continue;
            }
            float fieldDmg = 4.5F * mult;
            e.damage(sw, sw.getDamageSources().magic(), fieldDmg);
            com.qingning.aura_recovery.cultivation.ElementalReactionManager.applyElementAndReact(
                    sw, e, player, el, mult, fieldDmg);
        }

        // 环形灵域粒子波
        int pts = 32;
        for (int i = 0; i < pts; i++) {
            double ang = (Math.PI * 2.0 * i) / pts;
            double px = player.getX() + Math.cos(ang) * radius * 0.75;
            double pz = player.getZ() + Math.sin(ang) * radius * 0.75;
            sw.spawnParticles(new SpiritAuraParticleEffect(color), px, player.getY() + 0.4, pz, 2, 0.1, 0.25, 0.1, 0.02);
        }
    }

    private static LivingEntity raycastLiving(ServerWorld sw, ServerPlayerEntity player, double range) {
        Vec3d start = player.getEyePos();
        Vec3d dir = player.getRotationVec(1.0F).normalize();
        Vec3d end = start.add(dir.multiply(range));
        Box searchBox = player.getBoundingBox().stretch(dir.multiply(range)).expand(1.2);
        LivingEntity closest = null;
        double bestDist = range * range;
        for (LivingEntity e : sw.getEntitiesByClass(LivingEntity.class, searchBox, ent -> ent != player && ent.isAlive())) {
            var hit = e.getBoundingBox().expand(0.4).raycast(start, end);
            if (hit.isPresent()) {
                double d = start.squaredDistanceTo(hit.get());
                if (d < bestDist) {
                    bestDist = d;
                    closest = e;
                }
            }
        }
        return closest;
    }

    private static void spawnBeam(ServerWorld sw, Vec3d start, Vec3d end, int color) {
        int steps = 16;
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            Vec3d p = start.lerp(end, t);
            sw.spawnParticles(new SpiritAuraParticleEffect(color), p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.01);
        }
    }

    private static void burstSelf(ServerWorld sw, ServerPlayerEntity player, int color, int count) {
        sw.spawnParticles(new SpiritAuraParticleEffect(color),
                player.getX(), player.getY() + 1.0, player.getZ(), count, 0.55, 0.55, 0.55, 0.04);
    }
}
