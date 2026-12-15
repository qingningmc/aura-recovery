package com.qingning.aura_recovery.world.feature;

import com.mojang.serialization.Codec;
import com.qingning.aura_recovery.block.ModBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/**
 * 玄霜自然冰锥地物（大/中/小三级体型 + 多变斜度）：
 * <ul>
 *   <li>小型冰刺（高 7~11）与中型冰锥（高 12~18）：纯冰晶景观，不含万年冰髓；</li>
 *   <li>大型玄冰巨锥（高 19~28，粗壮斜耸）：唯有大型冰锥内部核心封存「万年冰髓」；</li>
 *   <li>外层采用半透明冰（{@link Blocks#ICE}，极寒群系永不融化且冰髓亮度 10 不触发融冰），
 *       让玩家从外部一眼就能望穿冰壁、辨别巨锥内部是否孕育着微光冰髓！</li>
 * </ul>
 */
public class FrostIceSpireFeature extends Feature<DefaultFeatureConfig> {

    public FrostIceSpireFeature(Codec<DefaultFeatureConfig> configCodec) {
        super(configCodec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        BlockPos origin = context.getOrigin();
        Random random = context.getRandom();

        BlockState below = world.getBlockState(origin.down());
        if (!below.isSolidBlock(world, origin.down()) || !world.getBlockState(origin).isAir()) {
            return false;
        }
        if (origin.getY() < 62) {
            return false;
        }

        // 三级体型：45% 小型、33% 中型、22% 大型（仅大型内含万年冰髓）
        float tierRoll = random.nextFloat();
        int height;
        float baseRadius;
        float leanRate;
        boolean hasCore;
        if (tierRoll < 0.45F) {
            height = random.nextBetween(7, 11);
            baseRadius = 1.6F + random.nextFloat() * 0.65F;
            leanRate = 0.12F + random.nextFloat() * 0.22F;
            hasCore = false;
        } else if (tierRoll < 0.78F) {
            height = random.nextBetween(12, 18);
            baseRadius = 2.3F + random.nextFloat() * 0.85F;
            leanRate = 0.16F + random.nextFloat() * 0.24F;
            hasCore = false;
        } else {
            height = random.nextBetween(19, 28);
            baseRadius = 3.4F + random.nextFloat() * 1.15F;
            leanRate = 0.18F + random.nextFloat() * 0.28F;
            hasCore = true;
        }

        float leanAngle = random.nextFloat() * MathHelper.TAU;
        float leanDx = MathHelper.cos(leanAngle) * leanRate;
        float leanDz = MathHelper.sin(leanAngle) * leanRate;

        BlockState clearIce = Blocks.ICE.getDefaultState();
        BlockState packedIce = Blocks.PACKED_ICE.getDefaultState();
        BlockState blueIce = Blocks.BLUE_ICE.getDefaultState();
        BlockState frostCore = ModBlocks.ETERNAL_FROST_CORE.getDefaultState();

        int coreMinY = Math.max(3, (int) (height * 0.22F));
        int coreMaxY = Math.max(coreMinY + 3, (int) (height * 0.54F));

        BlockPos.Mutable mut = new BlockPos.Mutable();
        // 向下深埋 3 格确保陡坡绝不悬空
        for (int y = -3; y < height; y++) {
            float t = Math.max(0.0F, (float) y / height);
            // 底部略粗壮、中上段利落收尖
            float radius = MathHelper.lerp(t * t * 0.35F + t * 0.65F, baseRadius, 0.45F);
            int cx = origin.getX() + Math.round(leanDx * Math.max(0, y));
            int cz = origin.getZ() + Math.round(leanDz * Math.max(0, y));
            int bound = (int) Math.ceil(radius);

            for (int dx = -bound; dx <= bound; dx++) {
                for (int dz = -bound; dz <= bound; dz++) {
                    float distSq = dx * dx + dz * dz;
                    float maxSq = radius * radius;
                    if (distSq > maxSq) {
                        continue;
                    }
                    mut.set(cx + dx, origin.getY() + y, cz + dz);
                    if (y >= 0 && !world.getBlockState(mut).isAir() && !world.getBlockState(mut).isOf(Blocks.SNOW)) {
                        continue;
                    }

                    boolean isOuterShell = distSq >= (radius - 1.15F) * (radius - 1.15F);
                    boolean inCoreBand = hasCore && y >= coreMinY && y <= coreMaxY;
                    boolean isHeart = inCoreBand && distSq <= 1.25F;

                    BlockState chosen;
                    if (isHeart) {
                        chosen = frostCore;
                    } else if (isOuterShell || inCoreBand) {
                        // 外层及冰髓所在高度段全部采用半透明冰，方便一眼透视内部是否藏有发光冰髓
                        chosen = clearIce;
                    } else {
                        chosen = random.nextFloat() < 0.35F ? blueIce : packedIce;
                    }
                    world.setBlockState(mut, chosen, Block.NOTIFY_LISTENERS);
                }
            }
        }
        return true;
    }
}
