package com.qingning.aura_recovery.world.tree.oriental;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.custom.LightningStruckLogBlock;
import com.qingning.aura_recovery.registry.AuraRecoveryTreeDecoratorProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.gen.treedecorator.TreeDecorator;
import net.minecraft.world.gen.treedecorator.TreeDecoratorType;

/**
 * 苍冥「天雷劈木」整树转化装饰器：
 * 沧溟松涛区域内的树木有概率整棵自然转化为焦黑裂纹的「雷击木」，同时焦枯绝大部分枝叶，
 * 呈现出苍凉雷劫古松的奇观。
 */
public class LightningStruckTreeDecorator extends TreeDecorator {

    public static final MapCodec<LightningStruckTreeDecorator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.floatRange(0.0F, 1.0F).fieldOf("probability").orElse(0.14F).forGetter(d -> d.probability)
    ).apply(instance, LightningStruckTreeDecorator::new));

    private final float probability;

    public LightningStruckTreeDecorator(float probability) {
        this.probability = probability;
    }

    @Override
    protected TreeDecoratorType<?> getType() {
        return AuraRecoveryTreeDecoratorProvider.LIGHTNING_STRUCK_DECORATOR;
    }

    @Override
    public void generate(Generator generator) {
        Random random = generator.getRandom();
        if (random.nextFloat() >= this.probability) {
            return;
        }
        BlockState struckLog = ModBlocks.LIGHTNING_STRUCK_LOG.getDefaultState()
                .with(LightningStruckLogBlock.AXIS, Direction.Axis.Y);
        for (BlockPos logPos : generator.getLogPositions()) {
            generator.replace(logPos, struckLog);
        }
        // 雷劈焦枯绝大多数树叶，仅保留极少数残叶增加苍凉层次
        for (BlockPos leafPos : generator.getLeavesPositions()) {
            if (random.nextFloat() < 0.88F) {
                generator.replace(leafPos, Blocks.AIR.getDefaultState());
            }
        }
    }
}
