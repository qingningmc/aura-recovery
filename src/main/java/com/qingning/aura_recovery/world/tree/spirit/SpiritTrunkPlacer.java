package com.qingning.aura_recovery.world.tree.spirit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.qingning.aura_recovery.registry.AuraRecoveryTrunkProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.PillarBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.intprovider.IntProvider;
import net.minecraft.util.math.intprovider.UniformIntProvider;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.TestableWorld;
import net.minecraft.world.gen.feature.TreeFeatureConfig;
import net.minecraft.world.gen.foliage.FoliagePlacer;
import net.minecraft.world.gen.trunk.CherryTrunkPlacer;
import net.minecraft.world.gen.trunk.TrunkPlacerType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

// 继承自 CherryTrunkPlacer
public class SpiritTrunkPlacer extends CherryTrunkPlacer {

    // 复制这段代码到你的 SpiritTrunkPlacer 类中
    private static final Codec<UniformIntProvider> BRANCH_START_OFFSET_FROM_TOP_CODEC = UniformIntProvider.CODEC
            .codec()
            .validate(branchStartOffsetFromTop -> branchStartOffsetFromTop.getMax() - branchStartOffsetFromTop.getMin() < 1
                    ? DataResult.error(() -> "Need at least 2 blocks variation for the branch starts to fit both branches")
                    : DataResult.success(branchStartOffsetFromTop)
            );

    public static final MapCodec<SpiritTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            fillTrunkPlacerFields(instance).and(instance.group(

                    IntProvider.createValidatingCodec(1, 13).fieldOf("branch_count").forGetter(p -> p.branchCount),

                    // 2. branch_horizontal_length: 允许 2 到 16 (原版是 2-16，没问题)
                    IntProvider.createValidatingCodec(2, 16).fieldOf("branch_horizontal_length").forGetter(p -> p.branchHorizontalLength),

                    // 3. branch_start_offset_from_top: 允许 -16 到 16 (关键修改！)
                    // 注意：这里必须使用你自定义的 BRANCH_START_OFFSET_FROM_TOP_CODEC
                    IntProvider.createValidatingCodec(-16, 16, BRANCH_START_OFFSET_FROM_TOP_CODEC).fieldOf("branch_start_offset_from_top").forGetter(p -> p.branchStartOffsetFromTop),

                    // 4. branch_end_offset_from_top: 允许 -16 到 16
                    IntProvider.createValidatingCodec(-16, 16).fieldOf("branch_end_offset_from_top").forGetter(p -> p.branchEndOffsetFromTop)
            )).apply(instance, SpiritTrunkPlacer::new)
    );

//    // 构造函数，必须与父类一致
//    public SpiritTrunkPlacer(int baseHeight, int firstRandomHeight, int secondRandomHeight, IntProvider branchCount, IntProvider branchHorizontalLength, UniformIntProvider branchStartOffsetFromTop, IntProvider branchEndOffsetFromTop) {
//        super(baseHeight, firstRandomHeight, secondRandomHeight, branchCount, branchHorizontalLength, branchStartOffsetFromTop, branchEndOffsetFromTop);
//    }

    @Override
    protected TrunkPlacerType<?> getType() {
        // 你需要在 Mod 初始化时注册这个类型，或者暂时返回父类的类型用于测试
        return AuraRecoveryTrunkProvider.SPIRIT_TRUNK_PLACER_TRUNK_PLACER_TYPE;
    }

 
    @Override
    public List<FoliagePlacer.TreeNode> generate(TestableWorld world, BiConsumer<BlockPos, BlockState> replacer, Random random, int height, BlockPos startPos, TreeFeatureConfig config) {

        setToDirt(world, replacer, random, startPos.down(), config);


        int i = Math.max(0, height - 1 + getBranchStartOffset(random)); // 这里需要辅助方法
        int j = Math.max(0, height - 1 + getSecondBranchStartOffset(random));
        if (j >= i) {
            j++;
        }

        int k = getBranchCount(random);
        boolean bl = k == 3;
        boolean bl2 = k >= 2;
        int l;
        if (bl) {
            l = height;
        } else if (bl2) {
            l = Math.max(i, j) + 1;
        } else {
            l = i + 1;
        }

        // 生成主干
        for (int m = 0; m < l; m++) {
            this.getAndSetState(world, replacer, random, startPos.up(m), config);
        }

        List<FoliagePlacer.TreeNode> list = new ArrayList<>();
        if (bl) {
            list.add(new FoliagePlacer.TreeNode(startPos.up(l), 0, false));
        }

        BlockPos.Mutable mutable = new BlockPos.Mutable();

        // --- 修改开始：强制生成 4 个方向 ---
        // 原版是 Direction.Type.HORIZONTAL.random(random);
        // 我们直接遍历 4 个方向

        // 为了保持樱花树的特性，我们需要计算每个方向的起始高度
        // 原版逻辑比较复杂，我们简化一下：
        // 方向 1 (北)
        list.add(generateBranch(world, replacer, random, height, startPos, config, Direction.NORTH, i, i < l - 1, mutable));
        // 方向 2 (南)
        list.add(generateBranch(world, replacer, random, height, startPos, config, Direction.SOUTH, j, j < l - 1, mutable));
        // 方向 3 (西) - 使用 i 或 j 均可，或者取平均值
        list.add(generateBranch(world, replacer, random, height, startPos, config, Direction.WEST, i, i < l - 1, mutable));
        // 方向 4 (东)
        list.add(generateBranch(world, replacer, random, height, startPos, config, Direction.EAST, j, j < l - 1, mutable));

        return list;
    }

    // 辅助方法：通过反射或复制逻辑来获取 private 字段的值
    // 由于 Java 访问控制，我们无法直接访问 private 字段。
    // 这里我们使用一种“笨办法”：在构造函数中保存一份副本（需要修改构造函数），或者使用反射。
    // 但最简单的方法是：直接复制父类的 private 字段定义到这里（不推荐，代码冗余）。

    // 更好的办法：利用父类的构造函数逻辑，我们自己保存一份
    private IntProvider branchCount;
    private IntProvider branchHorizontalLength;
    private UniformIntProvider branchStartOffsetFromTop;
    private UniformIntProvider secondBranchStartOffsetFromTop;
    private IntProvider branchEndOffsetFromTop;

    // 重新定义构造函数，保存字段
    public SpiritTrunkPlacer(int baseHeight, int firstRandomHeight, int secondRandomHeight, IntProvider branchCount, IntProvider branchHorizontalLength, UniformIntProvider branchStartOffsetFromTop, IntProvider branchEndOffsetFromTop) {
        super(baseHeight, firstRandomHeight, secondRandomHeight, branchCount, branchHorizontalLength, branchStartOffsetFromTop, branchEndOffsetFromTop);
        this.branchCount = branchCount;
        this.branchHorizontalLength = branchHorizontalLength;
        this.branchStartOffsetFromTop = branchStartOffsetFromTop;
        this.secondBranchStartOffsetFromTop = UniformIntProvider.create(branchStartOffsetFromTop.getMin(), branchStartOffsetFromTop.getMax() - 1);
        this.branchEndOffsetFromTop = branchEndOffsetFromTop;
    }

    private int getBranchCount(Random random) {
        return this.branchCount.get(random);
    }

    private int getBranchStartOffset(Random random) {
        return this.branchStartOffsetFromTop.get(random);
    }

    private int getSecondBranchStartOffset(Random random) {
        return this.secondBranchStartOffsetFromTop.get(random);
    }

    // 复制父类的 generateBranch 方法，因为它是 private
    private FoliagePlacer.TreeNode generateBranch(
            TestableWorld world,
            BiConsumer<BlockPos, BlockState> replacer,
            Random random,
            int height,
            BlockPos startPos,
            TreeFeatureConfig config,
            Direction direction,
            int branchStartOffset,
            boolean branchBelowHeight,
            BlockPos.Mutable mutablePos
    ) {
        mutablePos.set(startPos).move(Direction.UP, branchStartOffset);
        int i = height - 1 + this.branchEndOffsetFromTop.get(random);
        boolean bl = branchBelowHeight || i < branchStartOffset;
        int j = this.branchHorizontalLength.get(random) + (bl ? 1 : 0);
        BlockPos blockPos = startPos.offset(direction, j).up(i);
        int k = bl ? 2 : 1;

        Function<BlockState, BlockState> function = state -> state.withIfExists(PillarBlock.AXIS, direction.getAxis());

        for (int l = 0; l < k; l++) {
            this.getAndSetState(world, replacer, random, mutablePos.move(direction), config, function);
        }

        Direction direction2 = blockPos.getY() > mutablePos.getY() ? Direction.UP : Direction.DOWN;

        while (true) {
            int m = mutablePos.getManhattanDistance(blockPos);
            if (m == 0) {
                return new FoliagePlacer.TreeNode(blockPos.up(), 0, false);
            }

            float f = (float)Math.abs(blockPos.getY() - mutablePos.getY()) / m;
            boolean bl2 = random.nextFloat() < f;
            mutablePos.move(bl2 ? direction2 : direction);
            this.getAndSetState(world, replacer, random, mutablePos, config, bl2 ? Function.identity() : function);
        }
    }
}