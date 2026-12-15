package com.qingning.aura_recovery.incense;

import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

import java.util.function.Consumer;

/**
 * 【香篆压印模】：右键开启宋代「打香篆」雅玩界面（平灰 → 填粉压实 → 轻提起篆）。
 */
public class IncenseSealMoldItem extends Item {

    public IncenseSealMoldItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient()) {
            IncenseClientBridge.openScreen();
        }
        return ActionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        textConsumer.accept(Text.literal("黄铜精铸香篆模，右键开启「打香篆」").withColor(0xFFD8BA82));
        textConsumer.accept(Text.literal("备好任一香粉后，依序平灰、填粉压实、起篆成香").withColor(0xFFA0AAB2));
    }
}
