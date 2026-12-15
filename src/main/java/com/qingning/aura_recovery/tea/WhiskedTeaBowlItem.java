package com.qingning.aura_recovery.tea;

import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationProgression;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.registry.AuraRecoveryAttributes;
import com.qingning.aura_recovery.item.ModItems;
import net.minecraft.block.BlockState;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.consume.UseAction;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.function.Consumer;

/**
 * 成品【点茶盏】：
 * <ul>
 *   <li>普通右键：品茗畅饮（清减体内丹药药力淤积，赋予对应九州茶韵增益，并返还空建盏）；</li>
 *   <li>潜行 + 右键方块表面：将点茶盏稳稳置于案头或地面，实时呈现雪沫与你亲手绘制的茶百戏！</li>
 * </ul>
 */
public class WhiskedTeaBowlItem extends Item {

    public WhiskedTeaBowlItem(Settings settings) {
        super(settings);
    }

    public static WhiskedTeaData getData(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.WHISKED_TEA_DATA, WhiskedTeaData.DEFAULT);
    }

    public static ItemStack createStack(WhiskedTeaData data) {
        ItemStack stack = new ItemStack(ModItems.WHISKED_TEA_BOWL, 1);
        stack.set(ModDataComponents.WHISKED_TEA_DATA, data);
        return stack;
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        WhiskedTeaData d = getData(stack);
        return d.bowlStyle() == TeaBowlStyle.YOBEN || d.quality() >= 3 || super.hasGlint(stack);
    }

    @Override
    public Text getName(ItemStack stack) {
        WhiskedTeaData data = getData(stack);
        return Text.literal("「" + data.qualityName() + "」" + data.bowlStyle().displayName() + " · " + data.teaVariety().displayName());
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return 26;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.DRINK;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity player = context.getPlayer();
        if (player == null || !player.isSneaking()) {
            return ActionResult.PASS;
        }
        World world = context.getWorld();
        BlockPos target = context.getBlockPos();
        if (!world.getBlockState(target).isReplaceable()) {
            target = target.offset(context.getSide());
        }
        if (!world.getBlockState(target).isReplaceable()) {
            return ActionResult.FAIL;
        }
        BlockPos below = target.down();
        if (world.getBlockState(below).isAir()) {
            return ActionResult.FAIL;
        }

        WhiskedTeaData data = getData(context.getStack());
        Direction facing = player.getHorizontalFacing().getOpposite();
        BlockState placeState = ModBlocks.PLACED_TEA_BOWL.getDefaultState()
                .with(PlacedTeaBowlBlock.FACING, facing)
                .with(PlacedTeaBowlBlock.STYLE, data.bowlStyle());

        if (!world.isClient()) {
            world.setBlockState(target, placeState, 3);
            if (world.getBlockEntity(target) instanceof PlacedTeaBowlBlockEntity be) {
                be.setTeaData(data);
            }
            world.playSound(null, target, SoundEvents.BLOCK_STONE_PLACE, SoundCategory.BLOCKS, 0.7F, 1.35F);
            if (!player.isCreative()) {
                context.getStack().decrement(1);
            }
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (user.isSneaking()) {
            return ActionResult.PASS;
        }
        return ItemUsage.consumeHeldItem(world, user, hand);
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        int elapsed = getMaxUseTime(stack, user) - remainingUseTicks;
        if (elapsed >= 4 && remainingUseTicks % 5 == 0) {
            float pitch = 0.98F + world.random.nextFloat() * 0.14F;
            world.playSound(null, user.getX(), user.getEyeY() - 0.15, user.getZ(),
                    SoundEvents.ENTITY_GENERIC_DRINK.value(), SoundCategory.PLAYERS, 0.5F, pitch);
        }
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        WhiskedTeaData data = getData(stack);
        if (!world.isClient() && world instanceof ServerWorld sw && user instanceof ServerPlayerEntity player) {
            applyTeaDrinkEffects(sw, player, data);
            if (!player.isCreative()) {
                stack.decrement(1);
                ItemStack emptyBowl = new ItemStack(data.bowlStyle().emptyBowlItem());
                if (stack.isEmpty()) {
                    return emptyBowl;
                }
                if (!player.getInventory().insertStack(emptyBowl)) {
                    player.dropItem(emptyBowl, false);
                }
            }
        }
        return stack;
    }

    public static void applyTeaDrinkEffects(ServerWorld world, ServerPlayerEntity player, WhiskedTeaData data) {
        TeaVariety tea = data.teaVariety();
        TeaBowlStyle bowl = data.bowlStyle();
        int quality = data.quality();
        int bowlTier = bowl == TeaBowlStyle.YOBEN ? 2 : (bowl == TeaBowlStyle.HARE_FUR ? 1 : 0);

        // 1. 通用点茶润口：微补饱食度、清减丹药药力淤积、温润涵养道心并回补灵气
        player.getHungerManager().add(3 + quality, 0.55F);
        CultivationData.nourishMindState(player, 2, 60);
        int satBefore = CultivationData.pillSaturation(player);
        int cleanse = 16 + quality * 6 + bowlTier * 4 + (tea == TeaVariety.BAMBOO_DEW ? 12 : 0);
        CultivationData.addPillSaturation(player, -cleanse);
        int satAfter = CultivationData.pillSaturation(player);

        CultivationStage stage = CultivationData.stage(player);
        double maxQi = 0.0;
        double qiGain = 0.0;
        if (stage.ordinal() >= CultivationStage.QI_REFINING.ordinal()) {
            double realmVal = player.getAttributeValue(AuraRecoveryAttributes.REALM);
            int layer = CultivationProgression.qiLayer(realmVal);
            maxQi = CultivationProgression.maxQi(stage, layer, CultivationData.ensureSpiritRoots(player));
            qiGain = Math.max(8.0, maxQi * (0.04 + 0.02 * quality + 0.015 * bowlTier));
            CultivationData.setQi(player, Math.min(maxQi, CultivationData.qi(player) + qiGain));
        }

        int baseDuration = (60 + quality * 40 + bowlTier * 30) * 20;

        // 2. 四味茶末专属九州增益
        switch (tea) {
            case BAMBOO_DEW -> {
                player.removeStatusEffect(StatusEffects.POISON);
                player.removeStatusEffect(StatusEffects.WEAKNESS);
                player.removeStatusEffect(StatusEffects.SLOWNESS);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, baseDuration, quality >= 3 ? 1 : 0, true, false));
            }
            case LOTUS_FOAM -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, baseDuration, 0, true, false));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, (12 + quality * 6) * 20, 0, true, false));
                if (maxQi > 0.0) {
                    CultivationData.setQi(player, Math.min(maxQi, CultivationData.qi(player) + qiGain * 0.65));
                }
            }
            case FLOWER_HONEY -> {
                player.heal(4.0F + quality * 2.0F + bowlTier * 1.5F);
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, (16 + quality * 6) * 20, quality >= 3 ? 1 : 0, true, false));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, baseDuration, bowlTier > 0 ? 1 : 0, true, false));
            }
            case FROST_FRUIT -> {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, baseDuration, quality >= 2 ? 1 : 0, true, false));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, baseDuration, 0, true, false));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, (30 + quality * 15) * 20, 0, true, false));
            }
        }

        world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_BURP, SoundCategory.PLAYERS, 0.35F, 1.35F);
        world.spawnParticles(ParticleTypes.HAPPY_VILLAGER,
                player.getX(), player.getY() + 1.1, player.getZ(),
                8, 0.35, 0.3, 0.35, 0.02);

        String satMsg = satBefore > satAfter ? ("，涤去药力淤积 " + (satBefore - satAfter) + "%") : "";
        player.sendMessage(Text.literal("品茗「" + tea.displayName() + "」，唇齿留香" + satMsg)
                .formatted(Formatting.AQUA), true);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        WhiskedTeaData data = getData(stack);
        textConsumer.accept(Text.literal("建盏：" + data.bowlStyle().displayName() + "（" + data.qualityName() + "）")
                .withColor(0xFFE0C896));
        textConsumer.accept(Text.literal("茶韵：" + data.teaVariety().effectDesc())
                .withColor(0xFF000000 | data.teaVariety().foamTintColor()));
        if (data.hasCustomArt()) {
            textConsumer.accept(Text.literal("✦ 盏面绘有亲笔「茶百戏」")
                    .withColor(0xFFD9AE4E));
        }
        textConsumer.accept(Text.literal("右键品茗（返还空盏） · 潜行右键置于案头展示")
                .withColor(0xFF9AA4AC));
    }
}
