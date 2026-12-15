package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.artifact.ArtifactData;
import com.qingning.aura_recovery.artifact.ArtifactPoseType;
import com.qingning.aura_recovery.artifact.ArtisanManager;
import com.qingning.aura_recovery.artifact.InstrumentClientBridge;
import com.qingning.aura_recovery.artifact.PlayerArtifactPoseManager;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.particle.ModParticles;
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
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.ParticleTypes;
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
 * 器修风雅音律法宝（【古琴】与【玉笛】）：
 * <ul>
 *   <li>普通右键：展开无遮挡底栏演奏台，按专业音程积攒【谐律】与【裂律】；</li>
 *   <li>潜行右键：瞬发音杀神通，并自动倾泻当前积攒的【谐律 / 裂律】余韵动态增幅护盾疗愈与破阵杀伤！</li>
 * </ul>
 */
public class MusicalArtifactItem extends Item {

    private final boolean flute;

    public MusicalArtifactItem(Settings settings, boolean flute) {
        super(settings);
        this.flute = flute;
    }

    public boolean isFlute() {
        return this.flute;
    }

    public static ArtifactData getData(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.ARTIFACT_DATA, ArtifactData.DEFAULT);
    }

    public static ItemStack createStack(Item item, ArtifactData data) {
        ItemStack stack = new ItemStack(item, 1);
        stack.set(ModDataComponents.ARTIFACT_DATA, data);
        stack.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(
                List.of((float) data.grade().ordinal()),
                List.of(),
                List.of(data.grade().id()),
                List.of(data.accentColor())
        ));
        return stack;
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return getData(stack).grade().hasGlint() || super.hasGlint(stack);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        ArtifactData data = getData(stack);
        PillGrade grade = data.grade();
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.flying_sword.grade_purity",
                Text.translatable(grade.translationKey()), data.purity()).withColor(grade.color()));

        SpiritElement el = data.element();
        if (el != null) {
            textConsumer.accept(Text.translatable("tooltip.aura_recovery.flying_sword.element",
                    Text.translatable(el.translationKey())).withColor(0xFF000000 | el.color()));
        }

        if (data.hasInscribedTalisman()) {
            TalismanKind k = data.inscribedTalismanKind();
            if (k != null) {
                textConsumer.accept(Text.translatable("tooltip.aura_recovery.flying_sword.inscribed",
                        Text.translatable(data.inscribedTalismanGrade().translationKey()),
                        Text.translatable(k.translationKey())).withColor(0xFFD69BFF));
            }
        } else {
            textConsumer.accept(Text.translatable("tooltip.aura_recovery.flying_sword.slot_empty").withColor(0xFF8A989E));
        }

        textConsumer.accept(Text.translatable(this.flute
                ? "tooltip.aura_recovery.instrument.skill_flute"
                : "tooltip.aura_recovery.instrument.skill_guqin").withColor(0xFF9EE8D8));
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.instrument.controls").withColor(0xFF9FB0B6));
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        ArtifactData data = getData(stack);

        if (!user.isSneaking()) {
            if (world.isClient()) {
                InstrumentClientBridge.openInstrumentScreen(this.flute, data);
            }
            return ActionResult.SUCCESS;
        }

        if (world.isClient()) {
            InstrumentClientBridge.notifySkillConsumedGauges();
            return ActionResult.SUCCESS;
        }

        if (world instanceof ServerWorld sw && user instanceof ServerPlayerEntity player) {
            double qiCost = 10.0;
            if (!player.isCreative() && CultivationData.qi(player) < qiCost) {
                player.sendMessage(Text.translatable("artifact.aura_recovery.not_enough_qi"), true);
                return ActionResult.FAIL;
            }
            if (!player.isCreative()) {
                CultivationData.setQi(player, Math.max(0.0, CultivationData.qi(player) - qiCost));
            }

            PlayerArtifactPoseManager.broadcastPose(sw, player,
                    this.flute ? ArtifactPoseType.PLAYING_JADE_FLUTE : ArtifactPoseType.PLAYING_GUQIN, 16);

            int[] gauges = ArtisanManager.consumeAcousticGauges(player);
            int harmony = gauges[0];
            int dissonance = gauges[1];

            // 谐律 >= 40 时返还 40% 消耗灵气！
            if (!player.isCreative() && harmony >= 40) {
                ArtisanManager.restorePlayerQi(player, qiCost * 0.4);
            }

            if (this.flute) {
                castFluteSonicBeam(sw, player, data, harmony, dissonance);
            } else {
                castGuqinShockwave(sw, player, data, harmony, dissonance);
            }

            if (data.hasInscribedTalisman() && data.inscribedTalismanKind() != null) {
                TalismanData td = new TalismanData(
                        data.inscribedTalismanKind(),
                        data.talismanElementId(),
                        data.inscribedTalismanGrade(),
                        80,
                        false
                );
                TalismanItem.castExternal(sw, player, td);
            }

            player.getItemCooldownManager().set(stack, 36);
        }
        return ActionResult.SUCCESS;
    }

    public static void castGuqinShockwavePublic(ServerWorld sw, ServerPlayerEntity player, ArtifactData data) {
        PlayerArtifactPoseManager.broadcastPose(sw, player, ArtifactPoseType.PLAYING_GUQIN, 16);
        int[] gauges = ArtisanManager.consumeAcousticGauges(player);
        if (!player.isCreative() && gauges[0] >= 40) {
            ArtisanManager.restorePlayerQi(player, 4.0);
        }
        castGuqinShockwave(sw, player, data, gauges[0], gauges[1]);
    }

    private static void castGuqinShockwave(ServerWorld sw, ServerPlayerEntity player,
                                           ArtifactData data, int harmony, int dissonance) {
        float mult = data.grade().potencyMultiplier();
        float hBonus = harmony / 100.0F;      // 0.0 ~ 1.0：增幅疗伤、净厄、护盾
        float dBonus = dissonance / 100.0F;   // 0.0 ~ 1.0：增幅音波真伤、震波半径、碎弹幕

        double radius = 6.5 + mult * 1.2 + dBonus * 3.5;
        float dmg = data.swordQiDamage() * 0.9F * (1.0F + dBonus * 0.85F);
        int color = dissonance > harmony + 15 ? 0xFF5A8A : (harmony > dissonance + 15 ? 0x74F2C8 : data.accentColor());

        sw.spawnParticles(ModParticles.SHOCKWAVE_RING,
                player.getX(), player.getY() + 0.25, player.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        for (int i = 0; i < 28; i++) {
            double ang = (Math.PI * 2.0 * i) / 28.0;
            double px = player.getX() + Math.cos(ang) * (radius * 0.72);
            double pz = player.getZ() + Math.sin(ang) * (radius * 0.72);
            sw.spawnParticles(new SpiritAuraParticleEffect(color), px, player.getY() + 0.5, pz, 2, 0.12, 0.2, 0.12, 0.02);
            if (i % 4 == 0) {
                sw.spawnParticles(ParticleTypes.NOTE, px, player.getY() + 1.2, pz, 0, (i / 28.0), 0.0, 0.0, 1.0);
            }
        }

        Box box = player.getBoundingBox().expand(radius, 3.2, radius);
        if (harmony >= 40) {
            ArtisanManager.cleanseNegativeEffects(player);
        }
        for (LivingEntity target : sw.getEntitiesByClass(LivingEntity.class, box, e -> e != player && e.isAlive())) {
            if (target instanceof PlayerEntity ally) {
                ally.heal(2.5F * mult * (1.0F + hBonus));
                if (harmony >= 40) {
                    ArtisanManager.cleanseNegativeEffects(ally);
                }
                ally.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION,
                        Math.round(120 * mult * (1.0F + hBonus * 0.8F)), harmony >= 60 ? 1 : 0));
                continue;
            }
            target.damage(sw, sw.getDamageSources().magic(), dmg);
            target.takeKnockback(0.95 + data.grade().ordinal() * 0.15 + dBonus * 0.55,
                    player.getX() - target.getX(), player.getZ() - target.getZ());
            if (dissonance >= 40) {
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 70, 1));
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 80, 1));
            }
            applyElementalTouch(sw, player, target, data.element(), mult, dmg);
        }

        if (dissonance >= 40) {
            for (ProjectileEntity proj : sw.getEntitiesByClass(ProjectileEntity.class, box, ProjectileEntity::isAlive)) {
                if (proj.getOwner() != player) {
                    sw.spawnParticles(ParticleTypes.CRIT, proj.getX(), proj.getY(), proj.getZ(), 4, 0.1, 0.1, 0.1, 0.04);
                    proj.discard();
                }
            }
        }

        int absAmp = Math.min(3, data.grade().ordinal() / 2 + (harmony >= 50 ? 1 : 0));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION,
                Math.round(160 * mult * (1.0F + hBonus * 0.8F)), absAmp));

        if (harmony >= 12 || dissonance >= 12) {
            player.sendMessage(Text.translatable("artifact.aura_recovery.sonic_cast_boosted",
                    Math.round(hBonus * 100), Math.round(dBonus * 85)).withColor(0xFFF2DE96), true);
        }

        sw.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.BLOCK_NOTE_BLOCK_HARP.value(), SoundCategory.PLAYERS, 1.2F, 1.0F);
        sw.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, SoundCategory.PLAYERS, 1.0F, 1.15F);
    }

    private static void castFluteSonicBeam(ServerWorld sw, ServerPlayerEntity player,
                                           ArtifactData data, int harmony, int dissonance) {
        float mult = data.grade().potencyMultiplier();
        float hBonus = harmony / 100.0F;
        float dBonus = dissonance / 100.0F;

        double range = 16.0 + mult * 1.5 + dBonus * 8.0;
        double beamExpand = 0.75 + dBonus * 0.65;
        float dmg = data.swordQiDamage() * 0.95F * (1.0F + dBonus * 0.85F);
        int color = dissonance > harmony + 15 ? 0xFF5A8A : (harmony > dissonance + 15 ? 0x74F2C8 : data.accentColor());

        Vec3d start = player.getEyePos().add(0.0, -0.15, 0.0);
        Vec3d dir = player.getRotationVec(1.0F).normalize();
        for (int step = 1; step <= 22; step++) {
            Vec3d p = start.add(dir.multiply(range * (step / 22.0)));
            sw.spawnParticles(new SpiritAuraParticleEffect(color), p.x, p.y, p.z, 2, 0.08, 0.08, 0.08, 0.01);
            if (step % 5 == 0) {
                sw.spawnParticles(ParticleTypes.NOTE, p.x, p.y + 0.2, p.z, 0, (step / 22.0), 0.0, 0.0, 1.0);
            }
        }

        if (harmony >= 40) {
            ArtisanManager.cleanseNegativeEffects(player);
            player.heal(2.0F * mult * (1.0F + hBonus * 0.5F));
        }

        Vec3d end = start.add(dir.multiply(range));
        Box search = player.getBoundingBox().stretch(dir.multiply(range)).expand(1.5 + dBonus * 0.6);
        for (LivingEntity target : sw.getEntitiesByClass(LivingEntity.class, search,
                e -> e != player && e.isAlive() && !(e instanceof PlayerEntity))) {
            if (target.getBoundingBox().expand(beamExpand).raycast(start, end).isPresent()) {
                target.damage(sw, sw.getDamageSources().magic(), dmg);
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,
                        Math.round(90 * mult * (1.0F + dBonus * 0.5F)), dissonance >= 45 ? 2 : 1));
                target.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS,
                        Math.round(90 * mult), dissonance >= 45 ? 1 : 0));
                applyElementalTouch(sw, player, target, data.element(), mult, dmg);
            }
        }
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED,
                Math.round(140 * mult * (1.0F + hBonus * 0.85F)), harmony >= 50 ? 2 : 1));

        if (harmony >= 12 || dissonance >= 12) {
            player.sendMessage(Text.translatable("artifact.aura_recovery.sonic_cast_boosted",
                    Math.round(hBonus * 100), Math.round(dBonus * 85)).withColor(0xFF9EE8D8), true);
        }

        sw.playSound(null, player.getX(), player.getY() + 1.2, player.getZ(),
                SoundEvents.BLOCK_NOTE_BLOCK_FLUTE.value(), SoundCategory.PLAYERS, 1.2F, 1.25F);
        sw.playSound(null, player.getX(), player.getY() + 1.2, player.getZ(),
                SoundEvents.BLOCK_NOTE_BLOCK_FLUTE.value(), SoundCategory.PLAYERS, 0.9F, 1.5F);
    }

    public static void applyElementalTouch(ServerWorld sw, LivingEntity attacker, LivingEntity target,
                                           SpiritElement el, float mult, float baseDmg) {
        if (el == null) {
            return;
        }
        com.qingning.aura_recovery.cultivation.ElementalReactionManager.applyElementAndReact(
                sw, target, attacker, el, mult, baseDmg);
    }
}
