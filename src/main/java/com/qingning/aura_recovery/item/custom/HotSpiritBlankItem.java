package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.artifact.HotBlankData;
import com.qingning.aura_recovery.item.ModItems;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;

import java.util.function.Consumer;

/**
 * 赤热灵胚：由熔灵炉熔炼而出，需经锻灵砧灵锤敲打 5 次后投入淬灵池定型成飞剑！
 */
public class HotSpiritBlankItem extends Item {

    public HotSpiritBlankItem(Settings settings) {
        super(settings);
    }

    public static HotBlankData getData(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.HOT_BLANK_DATA, HotBlankData.DEFAULT);
    }

    public static ItemStack createStack(HotBlankData data) {
        ItemStack stack = new ItemStack(ModItems.HOT_SPIRIT_BLANK, 1);
        stack.set(ModDataComponents.HOT_BLANK_DATA, data);
        return stack;
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return getData(stack).isReadyToQuench() || super.hasGlint(stack);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        HotBlankData data = getData(stack);
        textConsumer.accept(Text.translatable("tooltip.aura_recovery.hot_blank.progress",
                data.hits(), HotBlankData.REQUIRED_HITS, data.purity()).withColor(0xFFFFB85C));
        textConsumer.accept(Text.translatable(data.isReadyToQuench()
                        ? "tooltip.aura_recovery.hot_blank.ready"
                        : "tooltip.aura_recovery.hot_blank.need_hammer")
                .withColor(data.isReadyToQuench() ? 0xFF7BE8C8 : 0xFFBCC8CA));
    }
}
