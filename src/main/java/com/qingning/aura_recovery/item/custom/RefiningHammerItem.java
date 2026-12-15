package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.block.custom.ForgingAnvilBlock;
import net.minecraft.block.BlockState;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.function.Consumer;

/**
 * 炼器灵锤：用于在「锻灵砧」上三段定位敲打「赤热灵胚」（普通右键=轻敲收锋，潜行+右键=重锤拓宽），
 * 以及敲击成阵 3×3×3 地火熔灵大阵。
 */
public class RefiningHammerItem extends Item {

    public RefiningHammerItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity player = context.getPlayer();
        if (player == null || !player.isSneaking()) {
            return ActionResult.PASS;
        }
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        BlockState state = world.getBlockState(pos);
        // 原版潜行手持物品右键会绕过 Block.onUseWithItem，在此专门拦截并触发锻灵砧「重锤拓宽」！
        if (state.getBlock() instanceof ForgingAnvilBlock) {
            return ForgingAnvilBlock.handleHammerStrike(state, world, pos, player, context.getHitPos(), true);
        }
        return ActionResult.PASS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.refining_hammer.line1").withColor(0xFFE8D8A6));
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.refining_hammer.line2").withColor(0xFF8BE0D2));
    }
}
