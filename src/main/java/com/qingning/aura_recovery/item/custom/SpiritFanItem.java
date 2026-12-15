package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.artifact.ArtifactData;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.item.ModItems;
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
 * 器修御风奇宝【逍遥折扇】：
 * <ul>
 *   <li><b>低头向脚下挥扇（俯角 ≥ 50°）——「扶摇平地起」</b>：类似原版风弹的气流反冲，将自身高高托举冲天跃起并赋予短暂缓降护身，震退贴身群敌；</li>
 *   <li><b>平视向前挥扇（俯角 &lt; 50°）——「万里破妄风」</b>：卷出扇形五行罡风吹飞前方敌人、原路吹反来袭箭矢弹幕，并可联动扇面铭刻的符箓神通！</li>
 * </ul>
 */
public class SpiritFanItem extends Item {

    public static final String VARIANT_DEFAULT = "";
    public static final String VARIANT_CRANE_FEATHER = "crane_feather";
    public static final String VARIANT_TALISMAN_PAPER = "talisman_paper";

    public SpiritFanItem(Settings settings) {
        super(settings);
    }

    public static ArtifactData getData(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.ARTIFACT_DATA, ArtifactData.DEFAULT);
    }

    public static String getMaterialVariant(ItemStack stack) {
        String v = stack.get(ModDataComponents.MATERIAL_VARIANT);
        return v == null ? VARIANT_DEFAULT : v;
    }

    public static ItemStack createStack(ArtifactData data) {
        return createStack(data, VARIANT_DEFAULT);
    }

    public static ItemStack createStack(ArtifactData data, String materialVariant) {
        String variant = materialVariant == null ? VARIANT_DEFAULT : materialVariant;
        ItemStack stack = new ItemStack(ModItems.SPIRIT_FAN, 1);
        stack.set(ModDataComponents.ARTIFACT_DATA, data);
        if (!variant.isEmpty()) {
            stack.set(ModDataComponents.MATERIAL_VARIANT, variant);
        }
        stack.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(
                List.of((float) data.grade().ordinal()),
                List.of(),
                List.of(data.grade().id(), variant),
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

        String variant = getMaterialVariant(stack);
        if (VARIANT_CRANE_FEATHER.equals(variant)) {
            textConsumer.accept(Text.translatable("tooltip.aura_recovery.spirit_fan.material.crane_feather")
                    .withColor(0xFFE6F4F0));
        } else if (VARIANT_TALISMAN_PAPER.equals(variant)) {
            textConsumer.accept(Text.translatable("tooltip.aura_recovery.spirit_fan.material.talisman_paper")
                    .withColor(0xFFF3D58A));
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

        textConsumer.accept(Text.translatable("tooltip.aura_recovery.spirit_fan.skill").withColor(0xFF9EE8D8));
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.spirit_fan.controls").withColor(0xFF9FB0B6));
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        ArtifactData data = getData(stack);
        boolean downwardLeap = user.getPitch() >= 50.0F;

        if (world.isClient()) {
            com.qingning.aura_recovery.artifact.PlayerArtifactPoseManager.updateClientPose(
                    user.getId(), com.qingning.aura_recovery.artifact.ArtifactPoseType.WAVING_FAN, 12);
            return ActionResult.SUCCESS;
        }

        if (world instanceof ServerWorld sw && user instanceof ServerPlayerEntity player) {
            boolean craneFeather = VARIANT_CRANE_FEATHER.equals(getMaterialVariant(stack));
            double qiCost = (downwardLeap ? 5.0 : 7.0) - (craneFeather ? 1.5 : 0.0);
            if (!player.isCreative() && CultivationData.qi(player) < qiCost) {
                player.sendMessage(Text.translatable("artifact.aura_recovery.not_enough_qi"), true);
                return ActionResult.FAIL;
            }
            if (!player.isCreative()) {
                CultivationData.setQi(player, Math.max(0.0, CultivationData.qi(player) - qiCost));
            }

            com.qingning.aura_recovery.artifact.PlayerArtifactPoseManager.broadcastPose(
                    sw, player, com.qingning.aura_recovery.artifact.ArtifactPoseType.WAVING_FAN, 12);

            if (downwardLeap) {
                performWindChargeLeap(sw, player, data, craneFeather);
                player.getItemCooldownManager().set(stack, craneFeather ? 15 : 18);
            } else {
                performForwardGale(sw, player, data, craneFeather);
                if (player.isSneaking() && data.hasInscribedTalisman() && data.inscribedTalismanKind() != null) {
                    TalismanData td = new TalismanData(
                            data.inscribedTalismanKind(),
                            data.talismanElementId(),
                            data.inscribedTalismanGrade(),
                            80,
                            false
                    );
                    TalismanItem.castExternal(sw, player, td);
                }
                player.getItemCooldownManager().set(stack, craneFeather ? 18 : 22);
            }
        }
        return ActionResult.SUCCESS;
    }

    private static void performWindChargeLeap(ServerWorld sw, ServerPlayerEntity player, ArtifactData data, boolean craneFeather) {
        int gradeOrd = data.grade().ordinal();
        double upwardBoost = 0.68 + gradeOrd * 0.06 + (craneFeather ? 0.07 : 0.0);
        Vec3d curVel = player.getVelocity();
        Vec3d horiz = new Vec3d(player.getRotationVec(1.0F).x, 0.0, player.getRotationVec(1.0F).z);
        if (horiz.lengthSquared() > 1e-4) {
            horiz = horiz.normalize().multiply(0.18 + gradeOrd * 0.025);
        }
        player.setVelocity(curVel.x * 0.45 + horiz.x, upwardBoost, curVel.z * 0.45 + horiz.z);
        player.velocityDirty = true;
        player.networkHandler.sendPacket(new net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket(player));
        player.onLanding();
        player.extinguish();

        // 赋予短促轻盈的仙风缓降（约 2.2~3.2 秒），落地干脆不拖沓
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 45 + gradeOrd * 5, 0, false, false, true));

        // 脚下气浪震开贴身敌怪
        Box burstBox = player.getBoundingBox().expand(3.6, 2.0, 3.6);
        for (LivingEntity nearby : sw.getEntitiesByClass(LivingEntity.class, burstBox,
                e -> e != player && e.isAlive() && !(e instanceof PlayerEntity))) {
            nearby.takeKnockback(1.15 + gradeOrd * 0.15, player.getX() - nearby.getX(), player.getZ() - nearby.getZ());
        }

        sw.spawnParticles(ModParticles.SHOCKWAVE_RING,
                player.getX(), player.getY() + 0.15, player.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        sw.spawnParticles(ParticleTypes.GUST,
                player.getX(), player.getY() + 0.2, player.getZ(), 3, 0.35, 0.1, 0.35, 0.0);
        sw.spawnParticles(new SpiritAuraParticleEffect(data.accentColor()),
                player.getX(), player.getY() + 0.3, player.getZ(), 18, 0.45, 0.2, 0.45, 0.05);
        if (craneFeather) {
            sw.spawnParticles(ParticleTypes.CLOUD,
                    player.getX(), player.getY() + 0.35, player.getZ(), 10, 0.45, 0.2, 0.45, 0.03);
        }
        sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_WIND_CHARGE_WIND_BURST.value(), SoundCategory.PLAYERS, 1.0F, craneFeather ? 1.25F : 1.15F);
    }

    private static void performForwardGale(ServerWorld sw, ServerPlayerEntity player, ArtifactData data, boolean craneFeather) {
        float mult = data.grade().potencyMultiplier();
        double range = 9.0 + mult * 1.2 + (craneFeather ? 1.2 : 0.0);
        float dmg = data.swordQiDamage() * 0.78F;
        int color = data.accentColor();

        player.extinguish();
        if (craneFeather) {
            // 白鹤羽扇轻灵拂风：附赠 3 秒清风迅捷
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 60, 0, false, false, true));
        }
        Vec3d origin = player.getEyePos().add(0.0, -0.25, 0.0);
        Vec3d dir = player.getRotationVec(1.0F).normalize();

        for (int i = 1; i <= 12; i++) {
            double dist = range * (i / 12.0);
            double spread = 0.2 + dist * 0.16;
            Vec3d p = origin.add(dir.multiply(dist));
            sw.spawnParticles(new SpiritAuraParticleEffect(color), p.x, p.y, p.z, 3, spread, spread * 0.5, spread, 0.03);
            if (craneFeather && i % 3 == 0) {
                sw.spawnParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 2, spread * 0.5, 0.18, spread * 0.5, 0.02);
            }
            if (i % 4 == 0) {
                sw.spawnParticles(ParticleTypes.GUST, p.x, p.y, p.z, 1, spread * 0.4, 0.1, spread * 0.4, 0.0);
            }
        }

        Box coneBox = player.getBoundingBox().stretch(dir.multiply(range)).expand(2.6, 2.0, 2.6);
        // 1. 扇形罡风吹飞敌群并附加五行风威
        for (LivingEntity target : sw.getEntitiesByClass(LivingEntity.class, coneBox,
                e -> e != player && e.isAlive() && !(e instanceof PlayerEntity))) {
            Vec3d toTarget = target.getBoundingBox().getCenter().subtract(origin);
            double dist = toTarget.length();
            if (dist <= range && dist > 0.01 && toTarget.normalize().dotProduct(dir) >= 0.42) {
                target.damage(sw, sw.getDamageSources().magic(), dmg);
                target.takeKnockback(1.45 + data.grade().ordinal() * 0.22, -dir.x, -dir.z);
                MusicalArtifactItem.applyElementalTouch(sw, player, target, data.element(), mult, dmg);
            }
        }

        // 2. 破妄折矢：原路吹反扇形内来袭投射物！
        for (ProjectileEntity proj : sw.getEntitiesByClass(ProjectileEntity.class, coneBox, ProjectileEntity::isAlive)) {
            if (proj.getOwner() == player) {
                continue;
            }
            Vec3d toProj = proj.getEntityPos().subtract(origin);
            if (toProj.length() <= range && (toProj.lengthSquared() < 1.0 || toProj.normalize().dotProduct(dir) >= 0.35)) {
                double speed = Math.max(1.35, proj.getVelocity().length() * 1.25);
                proj.setVelocity(dir.multiply(speed));
                proj.setOwner(player);
                proj.velocityDirty = true;
            }
        }

        sw.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.ENTITY_WIND_CHARGE_WIND_BURST.value(), SoundCategory.PLAYERS, 0.95F, 0.95F);
        sw.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.85F, 1.2F);
    }
}
