package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.compendium.CompendiumUnlockTracker;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import com.qingning.aura_recovery.sword.SwordData;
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
import net.minecraft.world.World;

/**
 * 青崖残剑令：击败守脉剑傀 · 陆青崖后所获的宗主遗物，蕴藏一缕青崖古宗纯正剑意。
 * 右键参悟消耗此令，获得丰厚修为与剑心感悟。
 */
public class AzureCliffSwordTokenItem extends Item {

    public AzureCliffSwordTokenItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (!(world instanceof ServerWorld sw) || !(user instanceof ServerPlayerEntity sp)) {
            return ActionResult.PASS;
        }

        ItemStack stack = sp.getStackInHand(hand);
        CultivationData.setQi(sp, CultivationData.qi(sp) + 180.0);
        SwordData.addSwordHeartXp(sp, 80);
        com.qingning.aura_recovery.compendium.CompendiumData.unlockNode(sp, "azure_cliff_guardian", false);

        sp.sendMessage(Text.translatable("item.aura_recovery.azure_cliff_sword_token.used")
                .withColor(0xFFFFE082), false);
        sw.playSound(null, sp.getX(), sp.getY(), sp.getZ(),
                SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.8F, 1.15F);
        sw.spawnParticles(new SpiritAuraParticleEffect(SpiritElement.GOLD.color()),
                sp.getX(), sp.getY() + 1.0, sp.getZ(),
                26, 0.65, 0.8, 0.65, 0.03);

        if (!sp.isCreative()) {
            stack.decrement(1);
        }
        return ActionResult.SUCCESS;
    }
}
