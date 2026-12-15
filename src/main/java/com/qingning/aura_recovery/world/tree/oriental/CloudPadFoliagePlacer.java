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
 * 东方水墨「层云伞盖」树冠生成器：
 * 每个树枝节点生成宽平舒展、底部平齐微垂、顶部圆润如云片的树冠层，
 * 多节点叠加后自然构成国画风格的层叠云冠（丹枫、仙桃、古柏、迎客松通用）。
 */
public class CloudPadFoliagePlacer extends FoliagePlacer {

    public static final MapCodec<CloudPadFoliagePlacer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            fillFoliagePlacerFields(instance).and(instance.group(
                    IntProvider.createValidatingCodec(2, 5).fieldOf("height").forGetter(p -> p.height),
                    Codec.floatRange(0.0F, 1.0F).fieldOf("edge_fray").forGetter(p -> p.edgeFray),
                    Codec.floatRange(0.0F, 1.0F).fieldOf("hanging_chance").forGetter(p -> p.hangingChance)
            )).apply(instance, CloudPadFoliagePlacer::new)
    );

    private final IntProvider height;
    private final float edgeFray;
    private final float hangingChance;

    public CloudPadFoliagePlacer(IntProvider radius, IntProvider offset, IntProvider height,
                                 float edgeFray, float hangingChance) {
        super(radius, offset);
        this.height = height;
        this.edgeFray = edgeFray;
        this.hangingChance = hangingChance;
    }

    @Override
    protected FoliagePlacerType<?> getType() {
        return AuraRecoveryTrunkProvider.CLOUD_PAD_FOLIAGE_TYPE;
    }

    @Override
    protected void generate(TestableWorld world, BlockPlacer placer, Random random, TreeFeatureConfig config,
                            int trunkHeight, TreeNode treeNode, int foliageHeight, int radius, int offset) {
        int r = Math.max(1, radius + treeNode.getFoliageRadius());
        BlockPos center = treeNode.getCenter().up(offset);

        // 从下到上生成扁平舒展的「云盘」：
        // y = 0（底层主云盘，最宽）、y = 1（中层圆润收拢）、y >= 2（顶冠小圆丘）
        for (int dy = 0; dy < foliageHeight; dy++) {
            float layerRadius;
            if (dy == 0) {
                layerRadius = r + 0.35F;
            } else if (dy == foliageHeight - 1) {
                layerRadius = Math.max(1.1F, r * 0.52F);
            } else {
                layerRadius = Math.max(1.4F, r - dy * 0.65F);
            }

            int bound = (int) Math.ceil(layerRadius);
            BlockPos.Mutable mut = new BlockPos.Mutable();
            for (int dx = -bound; dx <= bound; dx++) {
                for (int dz = -bound; dz <= bound; dz++) {
                    float distSq = dx * dx + dz * dz;
                    float maxSq = layerRadius * layerRadius;
                    if (distSq > maxSq) {
                        continue;
                    }
                    // 外缘做柔和的羽毛状参差，避免生硬的方块矩形
                    if (distSq > (layerRadius - 0.85F) * (layerRadius - 0.85F) && random.nextFloat() < this.edgeFray) {
                        continue;
                    }
                    mut.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    placeFoliageBlock(world, placer, random, config, mut);

                    // 底层外缘偶发微垂一格叶片，增加轻盈感
                    if (dy == 0 && this.hangingChance > 0.0F
                            && distSq >= (layerRadius - 1.3F) * (layerRadius - 1.3F)
                            && random.nextFloat() < this.hangingChance) {
                        mut.set(center.getX() + dx, center.getY() - 1, center.getZ() + dz);
                        placeFoliageBlock(world, placer, random, config, mut);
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
