package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.cultivation.SpiritStoneData;
import com.qingning.aura_recovery.cultivation.SpiritStoneSize;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;

/**
 * 通用灵石矿（使用玩家手绘白晶矿脉贴图）：
 * 挖掘后根据所在区块灵脉倾向随机掉落量化后的通用灵石（碎晶 / 灵石 / 稀有棱灵石）。
 */
public class UniversalSpiritOreBlock extends Block {

    public static final MapCodec<UniversalSpiritOreBlock> CODEC = createCodec(UniversalSpiritOreBlock::new);

    public UniversalSpiritOreBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void onStacksDropped(BlockState state, ServerWorld world, BlockPos pos, ItemStack tool, boolean dropExperience) {
        super.onStacksDropped(state, world, pos, tool, dropExperience);
        Random random = world.getRandom();
        int roll = random.nextInt(100);
        SpiritStoneSize size = roll < 50 ? SpiritStoneSize.SHARD
                : (roll < 88 ? SpiritStoneSize.STANDARD : SpiritStoneSize.PRISM);
        int count = size == SpiritStoneSize.SHARD ? (1 + random.nextInt(2)) : 1;
        SpiritStoneData data = SpiritStoneData.rollRandom(world, pos, random, size);
        dropStack(world, pos, SpiritStoneItem.createStack(data, count));
        if (dropExperience) {
            dropExperience(world, pos, 2 + random.nextInt(4));
        }
    }
}
