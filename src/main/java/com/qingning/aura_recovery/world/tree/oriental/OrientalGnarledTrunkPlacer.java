package com.qingning.aura_recovery.world.tree.oriental;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.qingning.aura_recovery.registry.AuraRecoveryTrunkProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.PillarBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.intprovider.IntProvider;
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
 * 东方水墨「虬曲多枝」树干生成器：
 * 支持有机微弯/斜倾主干、盘根根基、多向错落横斜主枝（可上扬或末端微垂），
 * 彻底告别原版直筒或对称双叉樱花树，适配青崖丹枫、桃源仙桃、云梦灵柳、沧溟迎客松。
 */
public class OrientalGnarledTrunkPlacer extends TrunkPlacer {

    public static final MapCodec<OrientalGnarledTrunkPlacer> CODEC = RecordCodecBuilder.mapCodec(instance ->
            fillTrunkPlacerFields(instance).and(instance.group(
                    Codec.floatRange(0.0F, 2.0F).fieldOf("lean_strength").forGetter(p -> p.leanStrength),
                    IntProvider.createValidatingCodec(2, 6).fieldOf("branch_count").forGetter(p -> p.branchCount),
                    IntProvider.createValidatingCodec(2, 7).fieldOf("branch_length").forGetter(p -> p.branchLength),
                    Codec.BOOL.fieldOf("root_flare").forGetter(p -> p.rootFlare),
                    Codec.BOOL.fieldOf("droop_tip").forGetter(p -> p.droopTip)
            )).apply(instance, OrientalGnarledTrunkPlacer::new)
    );

    private final float leanStrength;
    private final IntProvider branchCount;
    private final IntProvider branchLength;
    private final boolean rootFlare;
    private final boolean droopTip;

    public OrientalGnarledTrunkPlacer(int baseHeight, int firstRandomHeight, int secondRandomHeight,
                                      float leanStrength, IntProvider branchCount, IntProvider branchLength,
                                      boolean rootFlare, boolean droopTip) {
        super(baseHeight, firstRandomHeight, secondRandomHeight);
        this.leanStrength = leanStrength;
        this.branchCount = branchCount;
        this.branchLength = branchLength;
        this.rootFlare = rootFlare;
        this.droopTip = droopTip;
    }

    @Override
    protected TrunkPlacerType<?> getType() {
        return AuraRecoveryTrunkProvider.ORIENTAL_GNARLED_TRUNK_TYPE;
    }

    @Override
    public List<FoliagePlacer.TreeNode> generate(TestableWorld world, BiConsumer<BlockPos, BlockState> replacer,
                                                 Random random, int height, BlockPos startPos, TreeFeatureConfig config) {
        setToDirt(world, replacer, random, startPos.down(), config);
        List<FoliagePlacer.TreeNode> nodes = new ArrayList<>();

        // 1. 主干倾斜方向角（水平随机朝向）
        float leanAngle = random.nextFloat() * MathHelper.TAU;
        float leanDx = MathHelper.cos(leanAngle);
        float leanDz = MathHelper.sin(leanAngle);

        // 2. 盘根老干根基（增强古树扎实感）
        if (this.rootFlare) {
            for (Direction dir : Direction.Type.HORIZONTAL) {
                if (random.nextFloat() < 0.65F) {
                    BlockPos rootPos = startPos.offset(dir);
                    this.getAndSetState(world, replacer, random, rootPos, config);
                    setToDirt(world, replacer, random, rootPos.down(), config);
                    if (random.nextFloat() < 0.35F) {
                        this.getAndSetState(world, replacer, random, rootPos.up(), config);
                    }
                }
            }
        }

        // 3. 虬曲/斜倾主干逐层生长，记录每一节的实际中心坐标
        BlockPos[] trunkSpine = new BlockPos[height];
        int prevX = startPos.getX();
        int prevZ = startPos.getZ();
        for (int y = 0; y < height; y++) {
            float t = (float) y / Math.max(1.0F, height - 1.0F);
            // 柔和 S 形弯折 + 整体斜倾
            float curve = MathHelper.sin(t * (float) Math.PI) * 0.45F * this.leanStrength;
            float drift = t * t * this.leanStrength * 2.2F;
            int cx = startPos.getX() + Math.round(leanDx * drift - leanDz * curve);
            int cz = startPos.getZ() + Math.round(leanDz * drift + leanDx * curve);

            BlockPos cur = new BlockPos(cx, startPos.getY() + y, cz);
            // 若水平跨步，补一格过渡木防止斜干悬空
            if (y > 0 && (cx != prevX || cz != prevZ)) {
                BlockPos bridge = new BlockPos(cx, startPos.getY() + y - 1, cz);
                this.getAndSetState(world, replacer, random, bridge, config);
            }
            this.getAndSetState(world, replacer, random, cur, config);
            trunkSpine[y] = cur;
            prevX = cx;
            prevZ = cz;
        }

        // 树顶主冠节点
        BlockPos topPos = trunkSpine[height - 1];
        nodes.add(new FoliagePlacer.TreeNode(topPos.up(), 0, false));

        // 4. 错落多向伸展主枝（在主干中上部均匀分布角度 + 高度错层）
        int count = this.branchCount.get(random);
        float baseAngle = leanAngle + (random.nextFloat() - 0.5F) * 0.6F;
        for (int i = 0; i < count; i++) {
            float bAngle = baseAngle + (MathHelper.TAU * i / count) + (random.nextFloat() - 0.5F) * 0.45F;
            float bDx = MathHelper.cos(bAngle);
            float bDz = MathHelper.sin(bAngle);

            // 高度错落：从 45% 到 88% 主干高度逐层分出
            int startIdx = MathHelper.clamp(
                    Math.round(height * (0.45F + 0.42F * ((float) i / Math.max(1, count - 1)))) + random.nextInt(2) - 1,
                    Math.min(2, height - 1),
                    height - 1
            );
            BlockPos origin = trunkSpine[startIdx];
            int len = this.branchLength.get(random);
            Direction.Axis horizAxis = Math.abs(bDx) >= Math.abs(bDz) ? Direction.Axis.X : Direction.Axis.Z;

            BlockPos tip = origin;
            for (int step = 1; step <= len; step++) {
                float frac = (float) step / len;
                int bx = origin.getX() + Math.round(bDx * step);
                int bz = origin.getZ() + Math.round(bDz * step);
                int by;
                if (this.droopTip) {
                    // 灵柳：先向上拱起，末端优雅微垂
                    by = origin.getY() + Math.round(MathHelper.sin(frac * (float) Math.PI * 0.85F) * 2.0F);
                } else {
                    // 丹枫 / 桃树 / 迎客松：向外平展微扬
                    by = origin.getY() + Math.round(frac * 1.4F);
                }
                BlockPos next = new BlockPos(bx, by, bz);
                if (!next.equals(tip)) {
                    Direction.Axis axis = (next.getY() != tip.getY() && next.getX() == tip.getX() && next.getZ() == tip.getZ())
                            ? Direction.Axis.Y : horizAxis;
                    this.getAndSetState(world, replacer, random, next, config,
                            state -> state.contains(PillarBlock.AXIS) ? state.with(PillarBlock.AXIS, axis) : state);
                    tip = next;
                }
            }
            // 枝端云冠节点（外枝略微平展，层次更丰富）
            int radiusOffset = (i % 2 == 0) ? 0 : -1;
            nodes.add(new FoliagePlacer.TreeNode(tip.up(), radiusOffset, false));
        }

        return nodes;
    }
}
