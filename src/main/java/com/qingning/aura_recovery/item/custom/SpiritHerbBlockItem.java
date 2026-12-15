package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.alchemy.HerbProperty;
import com.qingning.aura_recovery.alchemy.HerbTrait;
import com.qingning.aura_recovery.alchemy.HerbYinYang;
import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.custom.SpiritSoilBlock;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.particle.SpiritAuraParticleEffect;
import com.qingning.aura_recovery.planting.HerbAge;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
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
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * 灵草方块物品：展示【年份】、【阴阳】与【药性】三大维度，移栽至蕴灵沃土时自动保留原有年份！
 */
public class SpiritHerbBlockItem extends BlockItem {

    private final HerbYinYang yinYang;
    private final HerbProperty property;

    public SpiritHerbBlockItem(Block block, Settings settings, HerbYinYang yinYang, HerbProperty property) {
        super(block, settings);
        this.yinYang = yinYang;
        this.property = property;
        HerbTrait.register(this, yinYang, property);
    }

    public HerbYinYang yinYang() {
        return this.yinYang;
    }

    public HerbProperty property() {
        return this.property;
    }

    public static HerbAge getAge(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.HERB_AGE, HerbAge.WILD);
    }

    public static ItemStack createAgedStack(Item herbItem, int count, HerbAge age) {
        ItemStack stack = new ItemStack(herbItem, count);
        if (age != null && age != HerbAge.WILD) {
            stack.set(ModDataComponents.HERB_AGE, age);
        }
        return stack;
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return getAge(stack) == HerbAge.THOUSAND_YEAR || super.hasGlint(stack);
    }

    @Override
    protected boolean postPlacement(BlockPos pos, World world, @Nullable PlayerEntity player, ItemStack stack, BlockState state) {
        boolean res = super.postPlacement(pos, world, player, stack, state);
        if (!world.isClient()) {
            HerbAge age = getAge(stack);
            BlockPos belowPos = pos.down();
            BlockState below = world.getBlockState(belowPos);
            if (below.isOf(ModBlocks.SPIRIT_SOIL)) {
                world.setBlockState(belowPos,
                        below.with(SpiritSoilBlock.NURTURE, SpiritSoilBlock.nurtureForAge(age)),
                        Block.NOTIFY_ALL);
            }
        }
        return res;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (this.property != HerbProperty.SOUL_NOURISH) {
            return super.use(world, user, hand);
        }
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient() && world instanceof ServerWorld sw && user instanceof ServerPlayerEntity player) {
            HerbAge age = getAge(stack);
            double restore = 8.0 * age.potencyMultiplier();
            double before = CultivationData.soulPower(player);
            double maxSoul = CultivationData.maxSoulPower(CultivationData.stage(player));
            CultivationData.setSoulPower(player, Math.min(maxSoul, before + restore));
            player.removeStatusEffect(StatusEffects.NAUSEA);
            player.removeStatusEffect(StatusEffects.WEAKNESS);
            if (!player.isCreative()) {
                stack.decrement(1);
            }
            sw.playSound(null, player.getX(), player.getEyeY(), player.getZ(),
                    SoundEvents.ENTITY_GENERIC_EAT.value(), SoundCategory.PLAYERS, 0.85F, 1.15F);
            sw.spawnParticles(new SpiritAuraParticleEffect(0x7CF5E0),
                    player.getX(), player.getY() + 1.25, player.getZ(),
                    10, 0.35, 0.35, 0.35, 0.03);
            player.sendMessage(Text.translatable("action.aura_recovery.herb.chew_soul",
                    String.format("%.1f", restore)).withColor(0xFF7CF5E0), true);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        HerbAge age = getAge(stack);
        if (age != HerbAge.WILD) {
            textConsumer.accept(Text.translatable("tooltip.aura_recovery.herb.age",
                            Text.translatable(age.translationKey()), age.alchemyScoreBonus())
                    .withColor(age.color()));
        }
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.herb.yinyang",
                        Text.translatable(this.yinYang.translationKey()),
                        this.yinYang.signedString())
                .withColor(this.yinYang.color()));
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.herb.property",
                        Text.translatable(this.property.translationKey()))
                .withColor(this.property.color()));
        if (this.property == HerbProperty.SOUL_NOURISH) {
            textConsumer.accept(Text.translatable("tooltip.aura_recovery.herb.chew_soul")
                    .withColor(0xFF7CF5E0));
        }
    }
}
