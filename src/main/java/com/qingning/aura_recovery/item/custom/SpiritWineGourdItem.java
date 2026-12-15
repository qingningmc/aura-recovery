package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.body.BodyData;
import com.qingning.aura_recovery.body.BodyManager;
import com.qingning.aura_recovery.body.BodyRealm;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationProgression;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.registry.AuraRecoveryAttributes;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import com.qingning.aura_recovery.planting.SpiritWineData;
import com.qingning.aura_recovery.planting.SpiritWineType;
import com.qingning.aura_recovery.sword.SwordData;
import com.qingning.aura_recovery.sword.SwordHeartRealm;
import com.qingning.aura_recovery.sword.SwordManager;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.consume.UseAction;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * 器修 × 灵酿联动法宝【灵酒葫芦】：
 * <ul>
 *   <li>对准成酒的【灵酿酒坛】右键可一键灌满 8 口灵酒；</li>
 *   <li>随时仰头畅饮一口触发对应酒效（剑修酒剑仙立涨剑势、体修虎骨酒立涨血气、琼浆增修为）；</li>
 *   <li>短时间连饮 4 口以上触发「醉步微醺」（短暂眩晕但爆发醉仙护体吸收与抗性！）。</li>
 * </ul>
 */
public class SpiritWineGourdItem extends Item {

    private static final Map<UUID, DrinkState> DRINK_STATES = new ConcurrentHashMap<>();

    private record DrinkState(long lastDrinkTick, int streak) {
    }

    public SpiritWineGourdItem(Settings settings) {
        super(settings);
    }

    public static SpiritWineData getData(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.SPIRIT_WINE_DATA, SpiritWineData.EMPTY);
    }

    public static void setData(ItemStack stack, SpiritWineData data) {
        stack.set(ModDataComponents.SPIRIT_WINE_DATA, data);
    }

    public static ItemStack createStack(SpiritWineType type, PillGrade grade, int sips) {
        ItemStack stack = new ItemStack(ModItems.SPIRIT_WINE_GOURD, 1);
        setData(stack, new SpiritWineData(type, grade, sips));
        return stack;
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        SpiritWineData data = getData(stack);
        return (!data.isEmpty() && data.grade().hasGlint()) || super.hasGlint(stack);
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return 24;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.DRINK;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (getData(stack).isEmpty()) {
            if (!world.isClient()) {
                user.sendMessage(Text.translatable("planting.aura_recovery.gourd_empty_use"), true);
            }
            return ActionResult.FAIL;
        }
        return ItemUsage.consumeHeldItem(world, user, hand);
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        int elapsed = getMaxUseTime(stack, user) - remainingUseTicks;
        if (elapsed >= 4 && remainingUseTicks % 4 == 0) {
            float pitch = 0.92F + world.random.nextFloat() * 0.16F;
            world.playSound(null, user.getX(), user.getEyeY() - 0.15, user.getZ(),
                    SoundEvents.ENTITY_GENERIC_DRINK.value(), SoundCategory.PLAYERS, 0.55F, pitch);
        }
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        SpiritWineData data = getData(stack);
        if (!world.isClient() && world instanceof ServerWorld sw && user instanceof ServerPlayerEntity player && !data.isEmpty()) {
            applyWineEffect(sw, player, data.wineType(), data.grade());
            if (!player.isCreative()) {
                setData(stack, data.withSips(data.sips() - 1));
            }
            sw.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_GENERIC_DRINK.value(), SoundCategory.PLAYERS, 0.9F, 1.05F);
            player.getItemCooldownManager().set(stack, 20);
        }
        return stack;
    }

    public static void applyWineEffect(ServerWorld sw, ServerPlayerEntity player, SpiritWineType type, PillGrade grade) {
        float mult = grade.potencyMultiplier();
        int dur = Math.round(300 * mult);

        switch (type) {
            case PEACH_BLOSSOM -> {
                player.heal(4.0F * mult);
                addQi(player, 24.0 * mult);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, dur, 1));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, Math.round(120 * mult), 0));
            }
            case AZURE_SWORD -> {
                // 酒剑仙联动：豪饮剑酒瞬间暴涨剑势并精进剑心！
                int nextMom = Math.min(100, SwordData.momentum(player) + Math.round(50 * mult));
                SwordData.setMomentum(player, nextMom);
                SwordHeartRealm promoted = SwordData.addSwordHeartXp(player, Math.round(10 * mult));
                if (promoted != null) {
                    SwordManager.announceSwordHeartBreakthrough(player, promoted);
                }
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, dur, 0));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, dur, 0));
            }
            case BLAZING_TIGER -> {
                // 体修联动：烈酒入喉沸腾战意血气并锻炼筋骨！
                int nextBlood = Math.min(100, BodyData.bloodQi(player) + Math.round(55 * mult));
                BodyData.setBloodQi(player, nextBlood);
                BodyRealm promoted = BodyData.addBodyXp(player, Math.round(12 * mult));
                if (promoted != null) {
                    BodyManager.announceBreakthrough(player, promoted);
                }
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, dur, grade.ordinal() >= 2 ? 1 : 0));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, dur, 0));
            }
            case CLEAR_HEART -> {
                player.removeStatusEffect(StatusEffects.POISON);
                player.removeStatusEffect(StatusEffects.WITHER);
                player.removeStatusEffect(StatusEffects.SLOWNESS);
                player.removeStatusEffect(StatusEffects.WEAKNESS);
                player.removeStatusEffect(StatusEffects.BLINDNESS);
                addQi(player, 36.0 * mult);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, Math.round(400 * mult), 0));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, Math.round(140 * mult), 0));
            }
            case IMMORTAL_NECTAR -> {
                addQi(player, 65.0 * mult);
                addRealm(player, 50.0 * mult);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, dur, Math.min(3, grade.ordinal())));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, Math.round(160 * mult), 1));
            }
        }

        sw.spawnParticles(new SpiritAuraParticleEffect(type.rgb()),
                player.getX(), player.getY() + 1.15, player.getZ(), 20, 0.4, 0.4, 0.4, 0.04);

        // 连饮微醺彩蛋判定（25 秒内连喝 4 口触发「醉仙微醺」）
        long now = sw.getServer().getTicks();
        DrinkState prev = DRINK_STATES.get(player.getUuid());
        int streak = (prev != null && now - prev.lastDrinkTick() <= 500L) ? prev.streak() + 1 : 1;
        DRINK_STATES.put(player.getUuid(), new DrinkState(now, streak));

        if (streak >= 4) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 120, 0));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 200, 1));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 200, 1));
            player.sendMessage(Text.translatable("planting.aura_recovery.wine_tipsy").withColor(0xFFFFD878), true);
        } else {
            player.sendMessage(Text.translatable("planting.aura_recovery.wine_drank",
                    Text.translatable(grade.translationKey()),
                    Text.translatable(type.translationKey())).withColor(type.color()), true);
        }
    }

    private static void addQi(ServerPlayerEntity player, double delta) {
        CultivationStage stage = CultivationData.stage(player);
        if (stage.ordinal() >= CultivationStage.QI_REFINING.ordinal()) {
            double realmVal = player.getAttributeValue(AuraRecoveryAttributes.REALM);
            int layer = CultivationProgression.qiLayer(realmVal);
            double maxQi = CultivationProgression.maxQi(stage, layer, CultivationData.ensureSpiritRoots(player));
            CultivationData.setQi(player, Math.min(maxQi, CultivationData.qi(player) + delta));
        }
    }

    private static void addRealm(ServerPlayerEntity player, double delta) {
        CultivationStage stage = CultivationData.stage(player);
        EntityAttributeInstance realmInst = player.getAttributeInstance(AuraRecoveryAttributes.REALM);
        if (realmInst != null) {
            double next = CultivationProgression.clampRealmValue(stage, realmInst.getBaseValue() + delta);
            realmInst.setBaseValue(next);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        SpiritWineData data = getData(stack);
        if (data.isEmpty()) {
            textConsumer.accept(Text.translatable("tooltip.aura_recovery.gourd.empty").withColor(0xFF9AA8AE));
            return;
        }
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.gourd.wine",
                        Text.translatable(data.grade().translationKey()),
                        Text.translatable(data.wineType().translationKey()),
                        data.sips(), SpiritWineData.MAX_SIPS)
                .withColor(data.wineType().color()));
        textConsumer.accept(Text.translatable(data.wineType().descKey()).withColor(0xFFB8C8CE));
    }
}
