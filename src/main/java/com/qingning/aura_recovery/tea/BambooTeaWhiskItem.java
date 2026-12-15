package com.qingning.aura_recovery.tea;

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
 * 【青竹茶筅】：玉节竹丝精削而成的点茶竹筅。
 * 右键开启沉浸式「点茶与茶百戏」界面：注汤、击拂、自由手绘茶画，成盏后既可品茗亦可置于案头观赏。
 */
public class BambooTeaWhiskItem extends Item {

    public BambooTeaWhiskItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient()) {
            TeaClientBridge.open();
        }
        return ActionResult.SUCCESS;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        textConsumer.accept(Text.literal("右键开启「点茶」茶案：注汤调膏 → 击拂起沫 → 自由手绘茶百戏")
                .withColor(0xFF9CD18E));
        textConsumer.accept(Text.literal("需于行囊中备妥建盏（乌金 / 兔毫 / 曜变）与九州茶末")
                .withColor(0xFFD2C4A8));
    }
}
