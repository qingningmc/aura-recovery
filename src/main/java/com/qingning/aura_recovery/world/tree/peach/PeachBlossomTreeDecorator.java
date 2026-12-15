package com.qingning.aura_recovery.world.tree.peach;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.custom.PeachBlossomClusterBlock;
import com.qingning.aura_recovery.registry.AuraRecoveryTreeDecoratorProvider;
import net.minecraft.block.AbstractBlock;
import net.minecraft.util.dynamic.Codecs;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.feature.TreeFeature;
import net.minecraft.world.gen.treedecorator.TreeDecorator;
import net.minecraft.world.gen.treedecorator.TreeDecoratorType;

import java.util.List;

/**
 * 让桃花花簇"跟随桃树生成"，铺在<b>树下的地面</b>上——和原版樱花树林里粉红色花簇的观感一致。
 *
 * 逻辑参照原版 1.21.11 的 {@code PlaceOnGroundTreeDecorator}（{@code minecraft:place_on_ground}）：
 *   1. 用 {@link TreeFeature#getLeafLitterPositions} 取"树冠在地面上的投影"（落木位置）；
 *   2. 以这些位置所在的高度做一个包围盒，按 radius/height 外扩；
 *   3. 在盒内随机取 tries 个点，若该点是实心不透明方块、上面一格可替换、且地表高度不超过上面一格，
 *      就在上面一格放花簇。
 * 比原版多的两点：花簇的 flower_amount(1..4) 与 facing 都是随机的，铺出来不会千篇一律。
 */
public class PeachBlossomTreeDecorator extends TreeDecorator {

    public static final MapCodec<PeachBlossomTreeDecorator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codecs.POSITIVE_INT.fieldOf("tries").orElse(48).forGetter(decorator -> decorator.tries),
            Codecs.NON_NEGATIVE_INT.fieldOf("radius").orElse(3).forGetter(decorator -> decorator.radius),
            Codecs.NON_NEGATIVE_INT.fieldOf("height").orElse(1).forGetter(decorator -> decorator.height),
            Codec.intRange(1, 4).fieldOf("max_amount").orElse(4).forGetter(decorator -> decorator.maxAmount)
    ).apply(instance, PeachBlossomTreeDecorator::new));

    /** 撒点次数：越大花毯越密。 */
    private final int tries;
    /** 以树冠投影为中心的水平外扩半径。 */
    private final int radius;
    /** 垂直外扩高度。 */
    private final int height;
    /** 单簇最多几片花瓣（原版 flower_amount 上限是 4）。 */
    private final int maxAmount;

    public PeachBlossomTreeDecorator(int tries, int radius, int height, int maxAmount) {
        this.tries = tries;
        this.radius = radius;
        this.height = height;
        this.maxAmount = maxAmount;
    }

    @Override
    protected TreeDecoratorType<?> getType() {
        return AuraRecoveryTreeDecoratorProvider.PEACH_BLOSSOM_DECORATOR;
    }

    @Override
    public void generate(TreeDecorator.Generator generator) {
        List<BlockPos> litterPositions = TreeFeature.getLeafLitterPositions(generator);
        if (litterPositions.isEmpty()) {
            return;
        }

        // 与树冠投影同一层的位置，求水平包围盒
        int y = litterPositions.getFirst().getY();
        int minX = litterPositions.getFirst().getX();
        int maxX = minX;
        int minZ = litterPositions.getFirst().getZ();
        int maxZ = minZ;
        for (BlockPos pos : litterPositions) {
            if (pos.getY() != y) {
                continue;
            }
            minX = Math.min(minX, pos.getX());
            maxX = Math.max(maxX, pos.getX());
            minZ = Math.min(minZ, pos.getZ());
            maxZ = Math.max(maxZ, pos.getZ());
        }

        Random random = generator.getRandom();
        BlockBox box = new BlockBox(minX, y, minZ, maxX, y, maxZ).expand(this.radius, this.height, this.radius);
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        for (int i = 0; i < this.tries; i++) {
            mutable.set(
                    random.nextBetween(box.getMinX(), box.getMaxX()),
                    random.nextBetween(box.getMinY(), box.getMaxY()),
                    random.nextBetween(box.getMinZ(), box.getMaxZ()));
            tryPlace(generator, random, mutable);
        }
    }

    private void tryPlace(TreeDecorator.Generator generator, Random random, BlockPos pos) {
        BlockPos above = pos.up();
        boolean canPlaceAbove = generator.getWorld()
                .testBlockState(above, AbstractBlock.AbstractBlockState::isReplaceable);
        boolean validFloor = generator.matches(pos, state ->
                state.isIn(net.minecraft.registry.tag.BlockTags.DIRT)
                        || state.isOf(ModBlocks.PEACH_LEAVES)
                        || state.isOf(ModBlocks.PEACH_BLOSSOM_LEAVES));
        if (!canPlaceAbove
                || !validFloor
                // 地表高度必须不超过上面一格，避免把花簇放进洞口/洞穴里
                || generator.getWorld().getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, pos).getY() > above.getY()) {
            return;
        }
        generator.replace(above, ModBlocks.PEACH_BLOSSOM_CLUSTER.getDefaultState()
                .with(PeachBlossomClusterBlock.FACING, Direction.Type.HORIZONTAL.random(random))
                .with(PeachBlossomClusterBlock.FLOWER_AMOUNT, 1 + random.nextInt(this.maxAmount)));
    }
}
