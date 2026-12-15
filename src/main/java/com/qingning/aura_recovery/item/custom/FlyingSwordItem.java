package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.artifact.ArtifactData;
import com.qingning.aura_recovery.artifact.ArtifactPoseType;
import com.qingning.aura_recovery.artifact.ForgingWeaponType;
import com.qingning.aura_recovery.artifact.PlayerArtifactPoseManager;
import com.qingning.aura_recovery.artifact.WeaponCombatManager;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.cultivation.ElementalReactionManager;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.talisman.TalismanData;
import com.qingning.aura_recovery.talisman.TalismanKind;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

import java.util.List;
import java.util.function.Consumer;

/**
 * 器修四型本命法宝（本命飞剑 / 灵刀 / 灵枪 / 灵锤）：
 * <ul>
 *   <li><b>左键三段基础连段（1→2→3式）</b>：微垫步、真弧光横扫/枪尖甜区/重锤碎控，凡人与炼体期皆可凭武艺施展；</li>
 *   <li><b>独立招架键（默认 B）</b>：横兵架招，前 0.30s 触发「精准弹反 · 见招拆招」无伤破招/反矢；</li>
 *   <li><b>右键主动战技（炼气期及以上消耗灵气）</b>：斩空剑气（逐刻飞行月牙波）/ 烈风踏斩（踏步裂地刀浪）/ 游龙破阵突（持枪冲锋穿阵）/ 撼岳崩山击（三重扩散震地波）；</li>
 *   <li><b>潜行右键</b>：若在锻灵砧上铭刻了符箓，则消耗灵气激发铭纹槽中的符箓神通！</li>
 * </ul>
 */
public class FlyingSwordItem extends Item {

    private final ForgingWeaponType weaponType;

    public FlyingSwordItem(Settings settings) {
        this(settings, ForgingWeaponType.FLYING_SWORD);
    }

    public FlyingSwordItem(Settings settings, ForgingWeaponType weaponType) {
        super(settings);
        this.weaponType = weaponType;
    }

    public ForgingWeaponType getWeaponType() {
        return weaponType;
    }

    public static Item itemFor(ForgingWeaponType type) {
        if (type == null) {
            return ModItems.FLYING_SWORD;
        }
        return switch (type) {
            case FLYING_SWORD -> ModItems.FLYING_SWORD;
            case SPIRIT_SABER -> ModItems.SPIRIT_SABER;
            case SPIRIT_SPEAR -> ModItems.SPIRIT_SPEAR;
            case SPIRIT_HAMMER -> ModItems.SPIRIT_HAMMER;
        };
    }

    public static ArtifactData getData(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.ARTIFACT_DATA, ArtifactData.DEFAULT);
    }

    public static ItemStack createStack(ArtifactData data) {
        return createStack(ForgingWeaponType.FLYING_SWORD, data);
    }

    private static final Identifier REACH_MODIFIER_ID = Identifier.of(Aura_Recovery.MOD_ID, "artifact_attack_reach");

    /**
     * 按器型、品阶、主材阶位与纯度构建原版属性修饰组件（攻击伤害、攻击速度、攻击距离）。
     */
    public static AttributeModifiersComponent buildAttributeModifiers(ForgingWeaponType type, ArtifactData data) {
        ForgingWeaponType t = type != null ? type : ForgingWeaponType.FLYING_SWORD;
        ArtifactData d = data != null ? data : ArtifactData.DEFAULT;

        double baseDmg = switch (t) {
            case FLYING_SWORD -> 5.0;
            case SPIRIT_SABER -> 6.5;
            case SPIRIT_SPEAR -> 5.5;
            case SPIRIT_HAMMER -> 8.5;
        };
        double attackSpeed = switch (t) {
            case FLYING_SWORD -> -2.2;  // 1.8 攻速（轻灵迅捷）
            case SPIRIT_SABER -> -2.5;  // 1.5 攻速（厚重横斩）
            case SPIRIT_SPEAR -> -2.4;  // 1.6 攻速（长距突刺）
            case SPIRIT_HAMMER -> -3.0; // 1.0 攻速（重锤破甲）
        };
        double reachBonus = switch (t) {
            case FLYING_SWORD -> 0.35;
            case SPIRIT_SABER -> 0.50;
            case SPIRIT_SPEAR -> 1.65;  // 灵枪显著加长枪尖触及距离
            case SPIRIT_HAMMER -> 0.15;
        };

        double gradeBonus = d.grade().ordinal() * 1.5;
        double tierBonus = (d.materialTier() - 1) * 0.75;
        double purityBonus = d.purity() >= 90 ? 1.0 : (d.purity() >= 75 ? 0.5 : 0.0);
        double totalDmg = baseDmg + gradeBonus + tierBonus + purityBonus;

        AttributeModifiersComponent.Builder builder = AttributeModifiersComponent.builder()
                .add(EntityAttributes.ATTACK_DAMAGE,
                        new EntityAttributeModifier(Item.BASE_ATTACK_DAMAGE_MODIFIER_ID, totalDmg, EntityAttributeModifier.Operation.ADD_VALUE),
                        AttributeModifierSlot.MAINHAND)
                .add(EntityAttributes.ATTACK_SPEED,
                        new EntityAttributeModifier(Item.BASE_ATTACK_SPEED_MODIFIER_ID, attackSpeed, EntityAttributeModifier.Operation.ADD_VALUE),
                        AttributeModifierSlot.MAINHAND);
        if (reachBonus > 0.0) {
            builder.add(EntityAttributes.ENTITY_INTERACTION_RANGE,
                    new EntityAttributeModifier(REACH_MODIFIER_ID, reachBonus, EntityAttributeModifier.Operation.ADD_VALUE),
                    AttributeModifierSlot.MAINHAND);
        }
        return builder.build();
    }

    public static ItemStack createStack(ForgingWeaponType type, ArtifactData data) {
        ItemStack stack = new ItemStack(itemFor(type), 1);
        stack.set(ModDataComponents.ARTIFACT_DATA, data);
        stack.set(DataComponentTypes.ATTRIBUTE_MODIFIERS, buildAttributeModifiers(type, data));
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
        Text catalystTip = com.qingning.aura_recovery.cultivation.ElementCatalystHelper.buildCatalystTooltip(stack);
        if (catalystTip != null) {
            textConsumer.accept(catalystTip);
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

        textConsumer.accept(Text.translatable("tooltip.aura_recovery.artifact.combo." + weaponType.id()).withColor(0xFFE8D8A0));
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.artifact.skill." + weaponType.id()).withColor(0xFF9EE8D8));
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.flying_sword.controls",
                Text.keybind("key.aura_recovery.weapon_parry")).withColor(0xFF9FB0B6));
    }

    @Override
    public void postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.getEntityWorld().isClient() && attacker.getEntityWorld() instanceof ServerWorld sw) {
            if (attacker instanceof ServerPlayerEntity sp) {
                WeaponCombatManager.onPrimaryMeleeHit(sp, target, stack, this);
            } else {
                ArtifactData data = getData(stack);
                float bonus = data.swordQiDamage() * 0.25F;
                target.damage(sw, sw.getDamageSources().magic(), bonus);
                ElementalReactionManager.applyElementAndReact(sw, target, attacker,
                        data.element(), data.grade().potencyMultiplier(), bonus);
            }
        }
        super.postHit(stack, target, attacker);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        ArtifactData data = getData(stack);

        double qiCost = (user.isSneaking() && data.hasInscribedTalisman()) ? 18.0 : switch (weaponType) {
            case FLYING_SWORD -> 8.0;
            case SPIRIT_SABER, SPIRIT_SPEAR -> 10.0;
            case SPIRIT_HAMMER -> 12.0;
        };

        if (world.isClient()) {
            if (user.isCreative()
                    || (CultivationData.stage(user).ordinal() >= CultivationStage.QI_REFINING.ordinal()
                    && CultivationData.qi(user) >= qiCost)) {
                ArtifactPoseType clip = ArtifactPoseType.skillClipFor(weaponType);
                int ticks = Math.max(9, Math.round(clip.durationSeconds() * 20.0F));
                PlayerArtifactPoseManager.updateClientPose(user.getId(), clip, ticks);
            }
            return ActionResult.SUCCESS;
        }

        if (world instanceof ServerWorld sw && user instanceof ServerPlayerEntity player) {
            if (!player.isCreative() && CultivationData.stage(player).ordinal() < CultivationStage.QI_REFINING.ordinal()) {
                player.sendMessage(Text.translatable("artifact.aura_recovery.need_qi_realm"), true);
                return ActionResult.FAIL;
            }

            // 潜行右键：激发铭纹槽中的符箓神通（消耗灵气，不消耗符箓！）
            if (player.isSneaking() && data.hasInscribedTalisman()) {
                TalismanKind kind = data.inscribedTalismanKind();
                if (kind != null) {
                    if (!consumeQiOrCreative(player, 18.0)) {
                        player.sendMessage(Text.translatable("artifact.aura_recovery.need_qi"), true);
                        return ActionResult.FAIL;
                    }
                    TalismanData tData = new TalismanData(kind, data.talismanElementId(), data.inscribedTalismanGrade(), 80, false);
                    TalismanItem.castExternal(sw, player, tData);
                    player.getItemCooldownManager().set(stack, 50);
                    return ActionResult.SUCCESS;
                }
            }

            // 普通右键：按器型施展真实行进/身法战技
            if (!consumeQiOrCreative(player, qiCost)) {
                player.sendMessage(Text.translatable("artifact.aura_recovery.need_qi"), true);
                return ActionResult.FAIL;
            }
            int cooldown = switch (weaponType) {
                case FLYING_SWORD -> {
                    WeaponCombatManager.castSwordQiWave(sw, player, data);
                    yield 14;
                }
                case SPIRIT_SABER -> {
                    WeaponCombatManager.castSaberGroundCleave(sw, player, data);
                    yield 20;
                }
                case SPIRIT_SPEAR -> {
                    WeaponCombatManager.castSpearDragonDash(sw, player, data);
                    yield 22;
                }
                case SPIRIT_HAMMER -> {
                    WeaponCombatManager.castHammerShockwaveSlam(sw, player, data);
                    yield 28;
                }
            };
            player.getItemCooldownManager().set(stack, cooldown);
        }
        return ActionResult.SUCCESS;
    }

    private static boolean consumeQiOrCreative(ServerPlayerEntity player, double cost) {
        if (player.isCreative()) {
            return true;
        }
        if (CultivationData.stage(player).ordinal() < CultivationStage.QI_REFINING.ordinal()) {
            return false;
        }
        double cur = CultivationData.qi(player);
        if (cur < cost) {
            return false;
        }
        CultivationData.setQi(player, cur - cost);
        return true;
    }
}
