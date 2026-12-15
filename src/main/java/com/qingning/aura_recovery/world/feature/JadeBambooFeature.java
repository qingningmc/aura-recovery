package com.qingning.aura_recovery.world.feature;

import com.mojang.serialization.Codec;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.custom.JadeBambooBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BambooLeaves;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/**
 * 幽篁「玉节竹丛」地物：
 * 在幽篁古林成丛生成 3~6 竿高大粗壮的玉节竹；最顶端为 {@code natural_top = true}，
 * 砍断顶端露出中段后，在露天雨天即可自动蓄积「墨竹沥」。
 */
public class JadeBambooFeature extends Feature<DefaultFeatureConfig> {

    public JadeBambooFeature(Codec<DefaultFeatureConfig> configCodec) {
        super(configCodec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        BlockPos origin = context.getOrigin();
        Random random = context.getRandom();

        BlockState body = ModBlocks.JADE_BAMBOO.getDefaultState()
                .with(JadeBambooBlock.NATURAL_TOP, false)
                .with(JadeBambooBlock.HAS_SAP, false);
        BlockState top = ModBlocks.JADE_BAMBOO.getDefaultState()
                .with(JadeBambooBlock.NATURAL_TOP, true)
                .with(JadeBambooBlock.HAS_SAP, false);

        int stalks = random.nextBetween(3, 6);
        int placedAny = 0;
        for (int i = 0; i < stalks; i++) {
            int ox = random.nextBetween(-2, 2);
            int oz = random.nextBetween(-2, 2);
            BlockPos base = origin.add(ox, 0, oz);
            // 上下微调 2 格贴合地面
            for (int dy = 2; dy >= -2; dy--) {
                BlockPos cand = base.up(dy);
                if (world.isAir(cand) && body.canPlaceAt(world, cand)) {
                    int h = random.nextBetween(4, 9);
                    int actualH = 0;
                    for (int k = 0; k < h; k++) {
                        if (!world.isAir(cand.up(k))) {
                            break;
                        }
                        actualH = k + 1;
                    }
                    if (actualH >= 3) {
                        for (int k = 0; k < actualH; k++) {
                            boolean isTop = (k == actualH - 1);
                            int distFromTop = (actualH - 1) - k;
                            BambooLeaves leafStage = distFromTop <= 1 ? BambooLeaves.LARGE
                                    : (distFromTop == 2 ? BambooLeaves.SMALL : BambooLeaves.NONE);
                            BlockState segment = (isTop ? top : body).with(JadeBambooBlock.LEAVES, leafStage);
                            world.setBlockState(cand.up(k), segment, Block.NOTIFY_LISTENERS);
                        }
                        placedAny++;
                    }
                    break;
                }
            }
        }
        return placedAny > 0;
    }
}
