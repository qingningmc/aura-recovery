package com.qingning.aura_recovery.block.custom;

import com.mojang.serialization.MapCodec;
import com.qingning.aura_recovery.block.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;

/**
 * 通用灵石母岩：随时间在六面自动萌发并催生 3 阶段 {@link SpiritCrystalClusterBlock}（幼晶芽 → 中晶簇 → 成熟灵晶簇）。
 */
public class UniversalBuddingSpiritBlock extends Block {

    public static final MapCodec<UniversalBuddingSpiritBlock> CODEC = createCodec(UniversalBuddingSpiritBlock::new);

    public UniversalBuddingSpiritBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (random.nextInt(4) != 0) {
            return;
        }
        Direction dir = Direction.values()[random.nextInt(Direction.values().length)];
        BlockPos targetPos = pos.offset(dir);
        BlockState targetState = world.getBlockState(targetPos);

        if (targetState.isAir()) {
            world.setBlockState(targetPos, ModBlocks.SPIRIT_CRYSTAL_CLUSTER.getDefaultState()
                    .with(SpiritCrystalClusterBlock.FACING, dir)
                    .with(SpiritCrystalClusterBlock.STAGE, 0), Block.NOTIFY_ALL);
            if (world.getBlockEntity(targetPos) instanceof com.qingning.aura_recovery.block.entity.custom.SpiritMineralBlockEntity be) {
                be.initFromChunk(pos);
            }
        } else if (targetState.isOf(ModBlocks.SPIRIT_CRYSTAL_CLUSTER)
                && targetState.get(SpiritCrystalClusterBlock.FACING) == dir) {
            int stage = targetState.get(SpiritCrystalClusterBlock.STAGE);
            if (stage < 2) {
                world.setBlockState(targetPos, targetState.with(SpiritCrystalClusterBlock.STAGE, stage + 1), Block.NOTIFY_ALL);
            }
        }
    }
}
