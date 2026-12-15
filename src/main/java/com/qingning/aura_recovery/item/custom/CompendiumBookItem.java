package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.compendium.CompendiumClientBridge;
import com.qingning.aura_recovery.compendium.CompendiumType;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

import java.util.function.Consumer;

/**
 * 双书并立典籍物品（《寻仙复道》与《仙工开物》）：
 * 右键翻阅对应《神秘时代》式星图节点卷轴与交互式多方块逐层图解。
 */
public class CompendiumBookItem extends Item {

    private final CompendiumType compendiumType;

    public CompendiumBookItem(Settings settings, CompendiumType compendiumType) {
        super(settings);
        this.compendiumType = compendiumType;
    }

    public CompendiumType getCompendiumType() {
        return this.compendiumType;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        String prefix = this.compendiumType == CompendiumType.SEEKING_IMMORTALITY
                ? "tooltip.aura_recovery.seeking_tome"
                : "tooltip.aura_recovery.crafts_compendium";
        textConsumer.accept(Text.translatable(prefix + ".line1").withColor(this.compendiumType.accentColor()));
        textConsumer.accept(Text.translatable(prefix + ".line2").withColor(0xFFA8B8BE));
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient()) {
            CompendiumClientBridge.open(this.compendiumType);
        } else {
            world.playSound(null, user.getX(), user.getY(), user.getZ(),
                    SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 0.85F, 1.05F);
        }
        return ActionResult.SUCCESS;
    }
}
