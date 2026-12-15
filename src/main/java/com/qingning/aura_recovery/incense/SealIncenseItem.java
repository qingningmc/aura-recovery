package com.qingning.aura_recovery.incense;

import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.item.ModItems;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;

import java.util.function.Consumer;

/**
 * 成品【篆香】：记录香篆纹样、香型与打篆品相，可放入青铜三足香炉点燃慢燃。
 */
public class SealIncenseItem extends Item {

    public SealIncenseItem(Settings settings) {
        super(settings);
    }

    public static SealIncenseData getData(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.SEAL_INCENSE_DATA, SealIncenseData.DEFAULT);
    }

    public static ItemStack createStack(IncensePattern pattern, IncenseScent scent, int quality) {
        ItemStack stack = new ItemStack(ModItems.SEAL_INCENSE, 1);
        stack.set(ModDataComponents.SEAL_INCENSE_DATA, new SealIncenseData(pattern.id(), scent.id(), Math.clamp(quality, 1, 3)));
        return stack;
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return getData(stack).quality() >= 3 || super.hasGlint(stack);
    }

    @Override
    public Text getName(ItemStack stack) {
        SealIncenseData data = getData(stack);
        return Text.literal("「" + data.qualityLabel() + "」" + data.scent().displayName() + " · " + data.pattern().displayName() + "篆香");
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        SealIncenseData data = getData(stack);
        IncenseScent scent = data.scent();
        IncensePattern pattern = data.pattern();
        textConsumer.accept(Text.literal("香纹：" + pattern.displayName() + "（" + pattern.subtitle() + "）")
                .withColor(0xFFD8C6A0));
        textConsumer.accept(Text.literal("香韵：" + scent.effectDesc())
                .withColor(0xFF000000 | scent.powderColor()));
        textConsumer.accept(Text.literal("右键置入【宣德篆香炉】，点燃后随香纹缓燃生烟")
                .withColor(0xFF9EA8B0));
    }
}
