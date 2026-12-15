package com.qingning.aura_recovery.vase;

import com.qingning.aura_recovery.block.ModBlocks;
import net.minecraft.block.AbstractPlantPartBlock;
import net.minecraft.block.AzaleaBlock;
import net.minecraft.block.BambooBlock;
import net.minecraft.block.Block;
import net.minecraft.block.CactusBlock;
import net.minecraft.block.HangingRootsBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.SporeBlossomBlock;
import net.minecraft.block.SugarCaneBlock;
import net.minecraft.block.VineBlock;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;

/**
 * 插花植物校验器：仅允许花木、枝叶、灵草、竹枝、莲荷、菌菇、藤蔓等植物类物品插入花瓶。
 */
public final class FlowerVasePlantValidator {

    private FlowerVasePlantValidator() {
    }

    public static boolean isValidPlant(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (stack.isIn(ItemTags.FLOWERS)
                || stack.isIn(ItemTags.SAPLINGS)
                || stack.isIn(ItemTags.LEAVES)) {
            return true;
        }
        Item item = stack.getItem();
        if (item == Items.BAMBOO
                || item == Items.SUGAR_CANE
                || item == Items.WHEAT
                || item == Items.KELP
                || item == Items.SWEET_BERRIES
                || item == Items.GLOW_BERRIES
                || item == Items.MOSS_CARPET
                || item == Items.BIG_DRIPLEAF
                || item == Items.SMALL_DRIPLEAF
                || item == Items.GLOW_LICHEN
                || item == Items.SEAGRASS
                || item == Items.FERN
                || item == Items.LARGE_FERN
                || item == Items.DEAD_BUSH) {
            return true;
        }
        if (item instanceof BlockItem bi) {
            Block b = bi.getBlock();
            if (b instanceof PlantBlock
                    || b instanceof LeavesBlock
                    || b instanceof VineBlock
                    || b instanceof BambooBlock
                    || b instanceof CactusBlock
                    || b instanceof SugarCaneBlock
                    || b instanceof AzaleaBlock
                    || b instanceof HangingRootsBlock
                    || b instanceof SporeBlossomBlock
                    || b instanceof AbstractPlantPartBlock) {
                return true;
            }
            return b == ModBlocks.JADE_BAMBOO
                    || b == ModBlocks.SPIRIT_WILLOW_VINES
                    || b == ModBlocks.NIGHT_LOTUS_PAD
                    || b == ModBlocks.NIGHT_GLOW_LOTUS
                    || b == ModBlocks.GHOST_LAMP_MUSHROOM
                    || b == ModBlocks.PEACH_BLOSSOM_CLUSTER
                    || b == ModBlocks.SPIRIT_LOTUS
                    || b == ModBlocks.SPIRIT_GATHERING_GRASS
                    || b == ModBlocks.BLOOD_CLOT_HERB
                    || b == ModBlocks.CLEAR_HEART_ORCHID
                    || b == ModBlocks.MYSTIC_LICORICE
                    || b == ModBlocks.SNOW_LOTUS
                    || b == ModBlocks.CRIMSON_LINGZHI;
        }
        return false;
    }

    /** 判断该植物是否自带微光（入瓶后可让花瓶点亮一室清辉）。 */
    public static boolean isLuminousPlant(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        if (item == Items.GLOW_BERRIES || item == Items.GLOW_LICHEN || item == Items.TORCHFLOWER
                || item == Items.SPORE_BLOSSOM) {
            return true;
        }
        if (item instanceof BlockItem bi) {
            Block b = bi.getBlock();
            return b == ModBlocks.NIGHT_GLOW_LOTUS
                    || b == ModBlocks.GHOST_LAMP_MUSHROOM
                    || b == ModBlocks.SNOW_LOTUS
                    || b == ModBlocks.SPIRIT_LOTUS;
        }
        return false;
    }
}
