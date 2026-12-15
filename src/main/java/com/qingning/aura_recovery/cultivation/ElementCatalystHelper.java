package com.qingning.aura_recovery.cultivation;

import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.artifact.ArtifactData;
import com.qingning.aura_recovery.item.ModItems;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * 元素触媒系统：
 * <ul>
 *   <li>玩家拥有对应先天灵根 → 无需触媒直接施法，并获 +15% 本命灵根共鸣加成；</li>
 *   <li>无该灵根时，检查主手或副手器物的 {@link ArtifactData#effectiveCatalystMask()} 或天然属性奇宝（如折扇→风）。</li>
 * </ul>
 */
public final class ElementCatalystHelper {

    public static final float INNATE_RESONANCE_BONUS = 1.15F;

    private ElementCatalystHelper() {
    }

    /** 提取单个物品所提供的元素触媒位掩码。 */
    public static int catalystMaskOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        int mask = 0;
        ArtifactData data = stack.get(ModDataComponents.ARTIFACT_DATA);
        if (data != null) {
            mask |= data.effectiveCatalystMask();
        }
        if (stack.isOf(ModItems.SPIRIT_FAN)) {
            mask |= SpiritElement.WIND.bit();
        }
        return mask & SpiritElement.ALL_MASK;
    }

    /** 检查玩家主手或副手是否持握可引动 {@code required} 元素的触媒器物。 */
    public static boolean hasCatalyst(PlayerEntity player, @Nullable SpiritElement required) {
        if (required == null) {
            return true;
        }
        int bit = required.bit();
        return (catalystMaskOf(player.getMainHandStack()) & bit) != 0
                || (catalystMaskOf(player.getOffHandStack()) & bit) != 0;
    }

    /** 玩家是否拥有该元素的先天本命灵根（享有 +15% 术法共鸣加成）。 */
    public static boolean hasInnateRoot(PlayerEntity player, @Nullable SpiritElement required) {
        if (required == null) {
            return false;
        }
        return SpiritElement.hasRoot(CultivationData.spiritRoots(player), required);
    }

    /** 玩家当前是否满足施放该元素术法的条件（先天灵根或后天触媒）。 */
    public static boolean canCastElement(PlayerEntity player, @Nullable SpiritElement required) {
        if (required == null) {
            return true;
        }
        return hasInnateRoot(player, required) || hasCatalyst(player, required);
    }

    /** 术法威力灵根共鸣倍率（本命灵根 1.15F，否则 1.0F）。 */
    public static float resonanceMultiplier(PlayerEntity player, @Nullable SpiritElement required) {
        return hasInnateRoot(player, required) ? INNATE_RESONANCE_BONUS : 1.0F;
    }

    /** 生成武器/法宝 Tooltip 中的元素触媒行（无触媒时返回 null）。 */
    public static @Nullable Text buildCatalystTooltip(ItemStack stack) {
        int mask = catalystMaskOf(stack);
        if (mask == 0) {
            return null;
        }
        List<SpiritElement> elements = SpiritElement.fromMask(mask);
        MutableText badges = Text.empty();
        for (SpiritElement el : elements) {
            badges.append(Text.literal("【" + el.glyph() + "】").withColor(0xFF000000 | el.color()));
        }
        return Text.translatable("tooltip.aura_recovery.element_catalyst", badges).withColor(0xFFDCEEF2);
    }
}
