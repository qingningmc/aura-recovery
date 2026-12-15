package com.qingning.aura_recovery.world.tree.oriental;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.qingning.aura_recovery.registry.AuraRecoveryTrunkProvider;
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

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * 九州道观「千年古柏」树干生成器：
 * 高耸苍劲老干 + 四向盘根根盘 + 中上部螺旋伸展的苍翠横枝，
 * 搭配 {@link CloudPadFoliagePlacer} 形成层叠分明的东方古柏轮廓，告别原版云杉圣诞树！
 */
public class AncientCypressTrunkPlacer extends TrunkPlacer {

    public static final MapCodec<AncientCypressTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            fillTrunkPlacerFields(instance).apply(instance, AncientCypressTrunkPlacer::new)
    );

    public AncientCypressTrunkPlacer(int baseHeight, int firstRandomHeight, int secondRandomHeight) {
        super(baseHeight, firstRandomHeight, secondRandomHeight);
    }

    @Override
    protected TrunkPlacerType<?> getType() {
        return AuraRecoveryTrunkProvider.ANCIENT_CYPRESS_TRUNK_TYPE;
    }

    @Override
    public List<FoliagePlacer.TreeNode> generate(TestableWorld world, BiConsumer<BlockPos, BlockState> replacer,
                                                 Random random, int height, BlockPos startPos, TreeFeatureConfig config) {
        setToDirt(world, replacer, random, startPos.down(), config);
        List<FoliagePlacer.TreeNode> nodes = new ArrayList<>();

        // 1. 千年古柏厚重根盘（四向 1~2 格高根肋）
        for (Direction dir : Direction.Type.HORIZONTAL) {
            BlockPos root = startPos.offset(dir);
            this.getAndSetState(world, replacer, random, root, config);
            setToDirt(world, replacer, random, root.down(), config);
            if (random.nextFloat() < 0.70F) {
                this.getAndSetState(world, replacer, random, root.up(), config);
            }
            if (random.nextFloat() < 0.30F) {
                this.getAndSetState(world, replacer, random, root.up(2), config);
            }
        }

        // 2. 高耸挺拔微曲主干
        BlockPos[] spine = new BlockPos[height];
        float swayAngle = random.nextFloat() * MathHelper.TAU;
        for (int y = 0; y < height; y++) {
            float t = (float) y / Math.max(1.0F, height - 1.0F);
            int ox = Math.round(MathHelper.cos(swayAngle) * MathHelper.sin(t * (float) Math.PI) * 0.65F);
            int oz = Math.round(MathHelper.sin(swayAngle) * MathHelper.sin(t * (float) Math.PI) * 0.65F);
            BlockPos p = startPos.add(ox, y, oz);
            this.getAndSetState(world, replacer, random, p, config);
            spine[y] = p;
        }

        // 3. 中上部螺旋错落横枝（下长上短，形成古画层叠苍柏冠）
        int startLayer = Math.max(4, (int) (height * 0.38F));
        float angle = random.nextFloat() * MathHelper.TAU;
        for (int y = startLayer; y < height - 1; y += 2) {
            float progress = (float) (y - startLayer) / Math.max(1.0F, height - startLayer);
            int branchCount = (progress < 0.65F) ? 2 : 1;
            for (int b = 0; b < branchCount; b++) {
                angle += 2.35F + (random.nextFloat() - 0.5F) * 0.35F; // 黄金角近似，避免上下重叠
                float dx = MathHelper.cos(angle);
                float dz = MathHelper.sin(angle);
                int len = Math.max(1, Math.round((3.2F - progress * 1.8F) + (random.nextFloat() - 0.3F)));
                Direction.Axis axis = Math.abs(dx) >= Math.abs(dz) ? Direction.Axis.X : Direction.Axis.Z;

                BlockPos origin = spine[y];
                BlockPos tip = origin;
                for (int s = 1; s <= len; s++) {
                    int by = origin.getY() + (s == len && len >= 2 ? 1 : 0);
                    BlockPos next = new BlockPos(origin.getX() + Math.round(dx * s), by, origin.getZ() + Math.round(dz * s));
                    if (!next.equals(tip)) {
                        this.getAndSetState(world, replacer, random, next, config,
                                st -> st.contains(PillarBlock.AXIS) ? st.with(PillarBlock.AXIS, axis) : st);
                        tip = next;
                    }
                }
                int rOff = progress > 0.65F ? -1 : 0;
                nodes.add(new FoliagePlacer.TreeNode(tip.up(), rOff, false));
            }
        }

        // 4. 顶冠收束层云
        nodes.add(new FoliagePlacer.TreeNode(spine[height - 1].up(), -1, false));
        return nodes;
    }
}
