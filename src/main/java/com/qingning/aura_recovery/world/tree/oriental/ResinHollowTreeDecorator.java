package com.qingning.aura_recovery.world.tree.oriental;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.custom.ResinMapleLogBlock;
import com.qingning.aura_recovery.registry.AuraRecoveryTreeDecoratorProvider;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.gen.treedecorator.TreeDecorator;
import net.minecraft.world.gen.treedecorator.TreeDecoratorType;

import java.util.ArrayList;
import java.util.List;

/**
 * 青崖红枫「低层泌脂树洞」装饰器：
 * 在红枫低层主干上按概率生成 1~2 处带树脂洞的 {@link ModBlocks#RESIN_CRIMSON_MAPLE_LOG}，
 * 随时间向外渗出琥珀树脂，可用剪刀剪取「赤枫脂」。
 */
public class ResinHollowTreeDecorator extends TreeDecorator {

    public static final MapCodec<ResinHollowTreeDecorator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.floatRange(0.0F, 1.0F).fieldOf("probability").orElse(0.60F).forGetter(d -> d.probability)
    ).apply(instance, ResinHollowTreeDecorator::new));

    private final float probability;

    public ResinHollowTreeDecorator(float probability) {
        this.probability = probability;
    }

    @Override
    protected TreeDecoratorType<?> getType() {
        return AuraRecoveryTreeDecoratorProvider.RESIN_HOLLOW_DECORATOR;
    }

    @Override
    public void generate(Generator generator) {
        Random random = generator.getRandom();
        if (random.nextFloat() >= this.probability) {
            return;
        }
        List<BlockPos> logs = generator.getLogPositions();
        if (logs.isEmpty()) {
            return;
        }
        int minY = Integer.MAX_VALUE;
        for (BlockPos pos : logs) {
            if (pos.getY() < minY) {
                minY = pos.getY();
            }
        }
        List<BlockPos> lowerLogs = new ArrayList<>();
        for (BlockPos pos : logs) {
            if (pos.getY() >= minY + 1 && pos.getY() <= minY + 3) {
                lowerLogs.add(pos);
            }
        }
        if (lowerLogs.isEmpty()) {
            return;
        }
        int count = random.nextFloat() < 0.35F ? 2 : 1;
        for (int i = 0; i < count && !lowerLogs.isEmpty(); i++) {
            BlockPos chosen = lowerLogs.remove(random.nextInt(lowerLogs.size()));
            int initialStage = random.nextBetween(1, 3);
            BlockState state = ModBlocks.RESIN_CRIMSON_MAPLE_LOG.getDefaultState()
                    .with(ResinMapleLogBlock.AXIS, Direction.Axis.Y)
                    .with(ResinMapleLogBlock.RESIN_STAGE, initialStage);
            generator.replace(chosen, state);
        }
    }
}
