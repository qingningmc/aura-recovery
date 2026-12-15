package com.qingning.aura_recovery.world.tree.peach;

import com.google.common.collect.Lists;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.qingning.aura_recovery.registry.AuraRecoveryTrunkProvider;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import net.minecraft.block.BlockState;
import net.minecraft.block.PillarBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.TestableWorld;
import net.minecraft.world.gen.feature.TreeFeatureConfig;
import net.minecraft.world.gen.foliage.FoliagePlacer;
import net.minecraft.world.gen.trunk.TrunkPlacer;
import net.minecraft.world.gen.trunk.TrunkPlacerType;


public class PeachTrunkPlacer extends TrunkPlacer {
    public static final MapCodec<PeachTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            PeachTrunkPlacer.fillTrunkPlacerFields(instance).apply(instance, PeachTrunkPlacer::new));

    public PeachTrunkPlacer(int i, int j, int k) {
        super(i, j, k);
    }

    @Override
    protected TrunkPlacerType<?> getType() {
        // 必须返回在 AuraRecoveryTrunkProvider 里注册的自定义类型。
        // 若返回原版类型（例如 FANCY_TRUNK_PLACER），datagen 会把 JSON 写成
        //   "trunk_placer": { "type": "minecraft:fancy_trunk_placer", ... }
        // 运行时加载的就是原版生成器，本类的 generate() 永远不会被调用
        // ——这正是之前修改桃树形状完全不生效的原因。
        return AuraRecoveryTrunkProvider.PEACH_TRUNK_PLACER_TRUNK_PLACER_TYPE;
    }

    @Override
    public List<FoliagePlacer.TreeNode> generate(TestableWorld world, BiConsumer<BlockPos, BlockState> replacer, Random random, int height, BlockPos startPos, TreeFeatureConfig config) {
        // 1. 基础设置与根部处理
        setToDirt(world, replacer, random, startPos.down(), config);

        // TrunkPlacer.getHeight() 已经包含 baseHeight，不能再加一次；
        // 否则 (baseHeight,randA,randB) = (4,4,4) 会变成 8~16 格高的巨树。
        int trunkHeight = height;
        ArrayList<FoliagePlacer.TreeNode> foliageNodes = Lists.newArrayList();

        // 2. 主枝只从主干上部开始长，避免"每一层都长 2~4 根"把树变成一团乱枝
        int firstBranchY = Math.max(1, trunkHeight - 3);
        for (int y = firstBranchY; y < trunkHeight; ++y) {
            // 控制分枝生成的概率，数值越大分枝越稀疏
            if (random.nextFloat() > 0.85f) continue;

            // 每层 1~2 根主枝
            int branchesPerLayer = 1 + random.nextInt(2);

            for (int b = 0; b < branchesPerLayer; ++b) {
                // 【不偏向一边】：使用均匀的随机角度 (0 ~ 2PI)，确保四周都有分枝
                float angle = (float) (random.nextFloat() * Math.PI * 2.0F);

                // 【短】：水平延伸距离控制在 1 到 3 格之间
                float horizontalDist = 1.0F + random.nextFloat() * 2.0F;

                int xOffset = MathHelper.floor(MathHelper.cos(angle) * horizontalDist);
                int zOffset = MathHelper.floor(MathHelper.sin(angle) * horizontalDist);

                BlockPos branchStart = startPos.up(y);

                // 【向上趋势】：垂直高度额外增加 2 到 4 格，让树枝明显上扬
                int upwardLift = random.nextBetween(2, 4);
                BlockPos branchEnd = branchStart.add(xOffset, upwardLift, zOffset);

                // 调用辅助方法实际放置原木方块
                this.makeOrCheckBranch(world, replacer, random, branchStart, branchEnd, true, config);

                // 记录树叶生成的位置（通常在树枝末端）
                // 这里的 0 代表树叶半径，false 代表不是巨型树叶节点
                foliageNodes.add(new FoliagePlacer.TreeNode(branchEnd, 0, false));
            }
        }

        // 3. 确保主树干顶端也生成树叶
        BlockPos topPos = startPos.up(trunkHeight);
        this.getAndSetState(world, replacer, random, topPos, config, state -> state.withIfExists(PillarBlock.AXIS, Direction.Axis.Y));
        foliageNodes.add(new FoliagePlacer.TreeNode(topPos, 0, false));

        return foliageNodes;
    }

    /**
     * 辅助方法：在两点之间生成连续的原木方块 (参考 LargeOakTrunkPlacer 的逻辑)
     */
    private boolean makeOrCheckBranch(TestableWorld world, BiConsumer<BlockPos, BlockState> replacer, Random random, BlockPos startPos, BlockPos branchPos, boolean make, TreeFeatureConfig config) {
        if (!make && Objects.equals(startPos, branchPos)) {
            return true;
        }
        BlockPos blockPos = branchPos.add(-startPos.getX(), -startPos.getY(), -startPos.getZ());
        int longestSide = getLongestSide(blockPos);

        float f = (float)blockPos.getX() / (float)longestSide;
        float g = (float)blockPos.getY() / (float)longestSide;
        float h = (float)blockPos.getZ() / (float)longestSide;

        for (int j = 0; j <= longestSide; ++j) {
            BlockPos currentPos = startPos.add(
                    MathHelper.floor(0.5f + (float)j * f),
                    MathHelper.floor(0.5f + (float)j * g),
                    MathHelper.floor(0.5f + (float)j * h)
            );
            if (make) {
                this.getAndSetState(world, replacer, random, currentPos, config,
                        state -> (BlockState)state.withIfExists(PillarBlock.AXIS, getLogAxis(startPos, currentPos)));
            } else if (!this.canReplaceOrIsLog(world, currentPos)) {
                return false;
            }
        }
        return true;
    }

    private int getLongestSide(BlockPos offset) {
        int i = MathHelper.abs(offset.getX());
        int j = MathHelper.abs(offset.getY());
        int k = MathHelper.abs(offset.getZ());
        return Math.max(i, Math.max(j, k));
    }

    private Direction.Axis getLogAxis(BlockPos branchStart, BlockPos branchEnd) {
        int dx = Math.abs(branchEnd.getX() - branchStart.getX());
        int dz = Math.abs(branchEnd.getZ() - branchStart.getZ());
        int maxHorizontal = Math.max(dx, dz);

        if (maxHorizontal == 0) return Direction.Axis.Y;
        return dx == dz ? Direction.Axis.X : (dx > dz ? Direction.Axis.X : Direction.Axis.Z);
    }
}