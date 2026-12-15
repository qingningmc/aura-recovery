package com.qingning.aura_recovery.world.tree.willow;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.custom.SpiritWillowVinesBlock;
import com.qingning.aura_recovery.registry.AuraRecoveryTreeDecoratorProvider;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.gen.treedecorator.TreeDecorator;
import net.minecraft.world.gen.treedecorator.TreeDecoratorType;

import java.util.HashSet;
import java.util.Set;

/**
 * 云梦灵柳「万条绿丝垂水」装饰器：
 * <ul>
 *   <li>靠近树干的树冠保持正常的饱满灵柳叶，最外缘底部则向下垂挂 {@code minLength..maxLength} 格
 *       可自由穿过且不触发攀爬的 {@link ModBlocks#SPIRIT_WILLOW_VINES}；</li>
 *   <li>中段自动使用连贯柳丝（{@code tip=false}），最底端自动切换为轻盈收尖末梢（{@code tip=true}）。</li>
 * </ul>
 */
public class WillowStrandTreeDecorator extends TreeDecorator {

    public static final MapCodec<WillowStrandTreeDecorator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.floatRange(0.0F, 1.0F).fieldOf("probability").orElse(0.50F).forGetter(d -> d.probability),
            Codec.intRange(1, 8).fieldOf("min_length").orElse(2).forGetter(d -> d.minLength),
            Codec.intRange(1, 10).fieldOf("max_length").orElse(5).forGetter(d -> d.maxLength)
    ).apply(instance, WillowStrandTreeDecorator::new));

    private final float probability;
    private final int minLength;
    private final int maxLength;

    public WillowStrandTreeDecorator(float probability, int minLength, int maxLength) {
        this.probability = probability;
        this.minLength = minLength;
        this.maxLength = Math.max(minLength, maxLength);
    }

    @Override
    protected TreeDecoratorType<?> getType() {
        return AuraRecoveryTreeDecoratorProvider.WILLOW_STRAND_DECORATOR;
    }

    @Override
    public void generate(Generator generator) {
        Random random = generator.getRandom();
        Set<BlockPos> leafSet = new HashSet<>(generator.getLeavesPositions());
        if (leafSet.isEmpty()) {
            return;
        }

        double avgX = 0.0;
        double avgZ = 0.0;
        for (BlockPos p : leafSet) {
            avgX += p.getX();
            avgZ += p.getZ();
        }
        avgX /= leafSet.size();
        avgZ /= leafSet.size();

        BlockState bodyState = ModBlocks.SPIRIT_WILLOW_VINES.getDefaultState()
                .with(SpiritWillowVinesBlock.TIP, false);
        BlockState tipState = ModBlocks.SPIRIT_WILLOW_VINES.getDefaultState()
                .with(SpiritWillowVinesBlock.TIP, true);

        for (BlockPos leafPos : generator.getLeavesPositions()) {
            BlockPos below = leafPos.down();
            if (leafSet.contains(below) || !generator.isAir(below)) {
                continue;
            }
            double distFromCenter = Math.hypot(leafPos.getX() - avgX, leafPos.getZ() - avgZ);
            if (distFromCenter < 1.55) {
                continue;
            }
            if (random.nextFloat() >= this.probability) {
                continue;
            }
            int len = random.nextBetween(this.minLength, this.maxLength);
            BlockPos.Mutable cursor = below.mutableCopy();
            for (int step = 0; step < len; step++) {
                if (!generator.isAir(cursor)) {
                    break;
                }
                boolean isLast = (step == len - 1) || !generator.isAir(cursor.down());
                generator.replace(cursor.toImmutable(), isLast ? tipState : bodyState);
                cursor.move(0, -1, 0);
            }
        }
    }
}
