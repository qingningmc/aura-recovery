package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.block.entity.custom.SpiritMineralBlockEntity;
import com.qingning.aura_recovery.cultivation.SpiritStoneData;
import com.qingning.aura_recovery.item.custom.SpiritMineralBlockItem;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootWorldContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * 通用灵石块（由 9 颗常规灵石浓缩合炼，亦可无损拆回 9 颗灵石）：
 * <ul>
 *   <li>完整保留灵石品阶与五行元素配比，方块与物品随元素实时染色；</li>
 *   <li>放置于洞府或聚灵阵周边可稳定提供区块灵气浓度加成（每块 +6 灵韵点，20 块即 +1.0 浓度）。</li>
 * </ul>
 */
public class SpiritStoneBlock extends Block implements BlockEntityProvider {

    public static final MapCodec<SpiritStoneBlock> CODEC = createCodec(SpiritStoneBlock::new);

    public SpiritStoneBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new SpiritMineralBlockEntity(pos, state);
    }

    @Override
    protected ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state, boolean includeData) {
        if (world.getBlockEntity(pos) instanceof SpiritMineralBlockEntity be) {
            return SpiritMineralBlockItem.createStack(this, be.getEffectiveData(), 1);
        }
        return SpiritMineralBlockItem.createStack(this, SpiritStoneData.PURE_DEFAULT, 1);
    }

    @Override
    protected List<ItemStack> getDroppedStacks(BlockState state, LootWorldContext.Builder builder) {
        BlockEntity be = builder.getOptional(LootContextParameters.BLOCK_ENTITY);
        SpiritStoneData data = (be instanceof SpiritMineralBlockEntity mineral)
                ? mineral.getEffectiveData()
                : SpiritStoneData.PURE_DEFAULT;
        return List.of(SpiritMineralBlockItem.createStack(this, data, 1));
    }
}
