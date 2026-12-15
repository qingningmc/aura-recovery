package com.qingning.aura_recovery.item.custom;

import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.entity.custom.SpiritMineralBlockEntity;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.cultivation.SpiritStoneData;
import com.qingning.aura_recovery.cultivation.SpiritStoneSize;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * 灵石块与灵石晶簇共用的带属性方块物品：
 * <ul>
 *   <li>物品名称始终保持纯净基础名（如「灵石块」「灵石晶簇」）；</li>
 *   <li>品阶与五行元素配比收纳于提示框，并驱动物品栏动态染色与高阶流光；</li>
 *   <li>放置时自动将 {@link SpiritStoneData} 写入目标 {@link SpiritMineralBlockEntity}。</li>
 * </ul>
 */
public class SpiritMineralBlockItem extends BlockItem {

    public SpiritMineralBlockItem(Block block, Settings settings) {
        super(block, settings);
    }

    public static SpiritStoneData getData(ItemStack stack) {
        SpiritStoneData stored = stack.get(ModDataComponents.SPIRIT_STONE_DATA);
        return stored != null ? stored : SpiritStoneData.PURE_DEFAULT;
    }

    public static ItemStack createStack(Block block, SpiritStoneData rawData, int count) {
        SpiritStoneData data = new SpiritStoneData(
                SpiritStoneSize.STANDARD,
                rawData.grade(),
                rawData.gold(),
                rawData.wood(),
                rawData.water(),
                rawData.fire(),
                rawData.dirt()
        );
        ItemStack stack = new ItemStack(block, count);
        stack.set(ModDataComponents.SPIRIT_STONE_DATA, data);
        stack.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(
                List.of((float) data.grade().ordinal()),
                List.of(),
                List.of(data.grade().id()),
                List.of(data.blendColor())
        ));
        return stack;
    }

    @Override
    public boolean hasGlint(ItemStack stack) {
        return getData(stack).grade().hasGlint() || super.hasGlint(stack);
    }

    @Override
    protected boolean postPlacement(BlockPos pos, World world, @Nullable PlayerEntity player, ItemStack stack, BlockState state) {
        boolean result = super.postPlacement(pos, world, player, stack, state);
        if (world.getBlockEntity(pos) instanceof SpiritMineralBlockEntity be) {
            SpiritStoneData itemData = getData(stack);
            if (world.isClient()) {
                be.setStoneDataImmediate(itemData);
                world.updateListeners(pos, state, state, Block.NOTIFY_LISTENERS | Block.REDRAW_ON_MAIN_THREAD);
            } else {
                be.setStoneData(itemData);
            }
        }
        return result;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> textConsumer, TooltipType type) {
        // 未带特定灵脉数据的默认晶簇（如创造栏空模板）若是灵石块仍展示默认品阶与纯净灵韵
        if (this.getBlock() == ModBlocks.SPIRIT_CRYSTAL_CLUSTER && !stack.contains(ModDataComponents.SPIRIT_STONE_DATA)) {
            textConsumer.accept(Text.translatable("tooltip.aura_recovery.spirit_stone.pure_desc").withColor(0xFFC8F0EA));
            return;
        }
        SpiritStoneData data = getData(stack);
        String multStr = String.format(Locale.ROOT, "%.1f", data.grade().potencyMultiplier()).replaceAll("\\.0$", "");
        textConsumer.accept(Text.translatable(
                "tooltip.aura_recovery.pill.grade",
                Text.translatable(data.grade().translationKey()),
                multStr
        ).withColor(data.grade().color()));

        if (data.isPure()) {
            textConsumer.accept(Text.translatable("tooltip.aura_recovery.spirit_stone.pure_desc")
                    .withColor(0xFFC8F0EA));
        } else {
            MutableText line = Text.translatable("tooltip.aura_recovery.spirit_stone.elements_prefix")
                    .withColor(0xFFB5C4C8);
            boolean first = true;
            for (SpiritElement el : SpiritElement.values()) {
                int amt = data.amountOf(el);
                if (amt > 0) {
                    if (!first) {
                        line.append(Text.literal(" · ").withColor(0xFF7B8A90));
                    }
                    line.append(Text.literal(el.glyph() + " " + amt).withColor(0xFF000000 | el.color()));
                    first = false;
                }
            }
            textConsumer.accept(line);
        }
    }
}
