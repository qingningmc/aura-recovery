package com.qingning.aura_recovery.world.tree.oriental;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.qingning.aura_recovery.registry.AuraRecoveryTrunkProvider;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.intprovider.IntProvider;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.TestableWorld;
import net.minecraft.world.gen.feature.TreeFeatureConfig;
import net.minecraft.world.gen.foliage.FoliagePlacer;
import net.minecraft.world.gen.foliage.FoliagePlacerType;

/**
 * 江南「垂丝灵柳」树冠生成器：
 * 圆润蓬松的高拱伞冠 + 外圈自带 1~3 格自然垂帘柳叶（再由 {@code WillowStrandTreeDecorator} 延伸细腻垂丝），
 * 呈现出临水照影、万条垂下绿丝绦的诗意剪影。
 */
public class WeepingWillowFoliagePlacer extends FoliagePlacer {

    public static final MapCodec<WeepingWillowFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            fillFoliagePlacerFields(instance).and(instance.group(
                    IntProvider.createValidatingCodec(2, 5).fieldOf("height").forGetter(p -> p.height),
                    Codec.intRange(1, 5).fieldOf("curtain_length").forGetter(p -> p.curtainLength)
            )).apply(instance, WeepingWillowFoliagePlacer::new)
    );

    private final IntProvider height;
    private final int curtainLength;

    public WeepingWillowFoliagePlacer(IntProvider radius, IntProvider offset, IntProvider height, int curtainLength) {
        super(radius, offset);
        this.height = height;
        this.curtainLength = curtainLength;
    }

    @Override
    protected FoliagePlacerType<?> getType() {
        return AuraRecoveryTrunkProvider.WEEPING_WILLOW_FOLIAGE_TYPE;
    }

    @Override
    protected void generate(TestableWorld world, BlockPlacer placer, Random random, TreeFeatureConfig config,
                            int trunkHeight, TreeNode treeNode, int foliageHeight, int radius, int offset) {
        int r = Math.max(2, radius + treeNode.getFoliageRadius());
        BlockPos center = treeNode.getCenter().up(offset);
        BlockPos.Mutable mut = new BlockPos.Mutable();

        // 1. 拱形伞冠
        for (int dy = 0; dy < foliageHeight; dy++) {
            float layerR = (dy == foliageHeight - 1) ? Math.max(1.2F, r * 0.55F) : (r + 0.25F - dy * 0.45F);
            int bound = (int) Math.ceil(layerR);
            for (int dx = -bound; dx <= bound; dx++) {
                for (int dz = -bound; dz <= bound; dz++) {
                    float distSq = dx * dx + dz * dz;
                    if (distSq > layerR * layerR) {
                        continue;
                    }
                    if (distSq > (layerR - 0.7F) * (layerR - 0.7F) && random.nextFloat() < 0.22F) {
                        continue;
                    }
                    mut.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    placeFoliageBlock(world, placer, random, config, mut);

                    // 2. 外缘柳幕：自然向下垂挂 1..curtainLength 格
                    if (dy == 0 && distSq >= (layerR - 1.25F) * (layerR - 1.25F) && random.nextFloat() < 0.58F) {
                        int drop = 1 + random.nextInt(this.curtainLength);
                        for (int k = 1; k <= drop; k++) {
                            mut.set(center.getX() + dx, center.getY() - k, center.getZ() + dz);
                            if (!placeFoliageBlock(world, placer, random, config, mut)) {
                                break;
                            }
                        }
                    }
                }
            }
        }
    }

    @Override
    public int getRandomHeight(Random random, int trunkHeight, TreeFeatureConfig config) {
        return this.height.get(random);
    }

    @Override
    protected boolean isInvalidForLeaves(Random random, int dx, int y, int dz, int radius, boolean giantTrunk) {
        return false;
    }
}
