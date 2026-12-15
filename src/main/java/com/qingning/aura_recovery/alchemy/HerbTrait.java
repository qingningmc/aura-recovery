package com.qingning.aura_recovery.alchemy;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * 药材双维度特性（阴阳 + 主药性）及全局查询表。
 */
public record HerbTrait(HerbYinYang yinYang, HerbProperty property) {

    private static final Map<Item, HerbTrait> REGISTRY = new IdentityHashMap<>();

    public static void register(Item item, HerbYinYang yinYang, HerbProperty property) {
        REGISTRY.put(item, new HerbTrait(yinYang, property));
    }

    public static @Nullable HerbTrait get(Item item) {
        return REGISTRY.get(item);
    }

    public static @Nullable HerbTrait get(ItemStack stack) {
        return stack.isEmpty() ? null : REGISTRY.get(stack.getItem());
    }

    public static boolean isHerb(ItemStack stack) {
        return get(stack) != null;
    }
}
