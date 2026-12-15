package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationTechniques;
import com.qingning.aura_recovery.cultivation.TechniqueMastery;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/**
 * 功法玉简：右键参悟领悟功法；若已学会该功法，再次参悟可提升 +60 熟练度，助力迈向小成/大成/圆满。
 */
public class TechniqueJadeSlipItem extends Item {

    private static final int STUDY_PROFICIENCY_GAIN = 60;

    private final CultivationTechniques.Technique technique;

    public TechniqueJadeSlipItem(Settings settings, CultivationTechniques.Technique technique) {
        super(settings);
        this.technique = technique;
    }

    public CultivationTechniques.Technique technique() {
        return this.technique;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (!(user instanceof ServerPlayerEntity player)) {
            return ActionResult.PASS;
        }

        if (CultivationData.stage(player).ordinal() < this.technique.minStage().ordinal()) {
            player.sendMessage(Text.translatable("cultivation.practice.stage_too_low",
                    Text.translatable(this.technique.minStage().translationKey())), true);
            return ActionResult.FAIL;
        }

        String id = this.technique.id().toString();
        Text techName = Text.translatable(this.technique.translationKey());
        boolean alreadyKnown = CultivationData.knowsTechnique(player, id);
        if (!alreadyKnown && !CultivationData.canLearnNewTechnique(player, id)) {
            player.sendMessage(Text.translatable("cultivation.learn.cap_full",
                    CultivationData.MAX_LEARNED_TECHNIQUES).withColor(0xFFFF8866), true);
            return ActionResult.FAIL;
        }
        boolean newlyLearned = CultivationData.learnTechnique(player, id);
        if (newlyLearned) {
            if (this.technique.category() == CultivationTechniques.Category.INNER_MIND) {
                CultivationData.setActiveTechnique(player, id);
            } else if (this.technique.category() == CultivationTechniques.Category.WEAPON_ART
                    && this.technique.weaponArtType() != null) {
                CultivationData.setActiveWeaponArt(player, this.technique.weaponArtType(), id);
            }
            com.qingning.aura_recovery.cultivation.CultivationStats.apply(player);
            player.sendMessage(Text.translatable("cultivation.learn.done", techName), false);
        } else {
            if (CultivationData.techniqueProficiency(player, id) >= 1000) {
                player.sendMessage(Text.translatable("cultivation.technique.already_max", techName), true);
                return ActionResult.FAIL;
            }
            TechniqueMastery promoted = CultivationData.addTechniqueProficiency(player, id, STUDY_PROFICIENCY_GAIN);
            if (promoted != null) {
                player.sendMessage(Text.translatable("cultivation.technique.mastery_up",
                        techName, Text.translatable(promoted.translationKey())), false);
            } else {
                player.sendMessage(Text.translatable("cultivation.technique.studied",
                        techName, STUDY_PROFICIENCY_GAIN), true);
            }
        }

        stack.decrementUnlessCreative(1, player);

        ServerWorld serverWorld = player.getEntityWorld();
        serverWorld.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.9F, 1.4F);
        serverWorld.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.55F, 1.5F);

        SpiritAuraParticleEffect fx = new SpiritAuraParticleEffect(this.technique.particleColor());
        for (int i = 0; i < 20; i++) {
            double angle = (MathHelper.TAU / 20.0) * i;
            serverWorld.spawnParticles(fx,
                    player.getX() + Math.cos(angle) * 0.85,
                    player.getY() + 0.8 + (i % 4) * 0.25,
                    player.getZ() + Math.sin(angle) * 0.85,
                    1, 0.04, 0.08, 0.04, 0.02);
        }
        return ActionResult.SUCCESS;
    }
}
