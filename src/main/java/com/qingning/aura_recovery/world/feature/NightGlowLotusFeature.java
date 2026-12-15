package com.qingning.aura_recovery.world.feature;

import com.mojang.serialization.Codec;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.custom.NightGlowLotusBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

import java.util.ArrayList;
import java.util.List;

/**
 * 云梦「夜光大莲台」水面地物：
 * 在水面自然铺展 2×2 或圆角 3×3 的宽大「夜光莲叶」（{@link ModBlocks#NIGHT_LOTUS_PAD}），
 * 每片大莲叶上有概率在其中 1 格绽放至多一朵发光「夜光莲」（{@link ModBlocks#NIGHT_GLOW_LOTUS}），
 * 令荷叶与荷花自然共生、疏密有致。
 */
public class NightGlowLotusFeature extends Feature<DefaultFeatureConfig> {

    public NightGlowLotusFeature(Codec<DefaultFeatureConfig> configCodec) {
        super(configCodec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        BlockPos origin = context.getOrigin();
        Random random = context.getRandom();

        // 寻找水面正上方的空气格（origin 位于 WORLD_SURFACE_WG_HEIGHTMAP）
        BlockPos surfaceAir = origin;
        if (!world.getBlockState(surfaceAir).isAir() || !world.getBlockState(surfaceAir.down()).isOf(Blocks.WATER)) {
            if (world.getBlockState(origin.up()).isAir() && world.getBlockState(origin).isOf(Blocks.WATER)) {
                surfaceAir = origin.up();
            } else {
                return false;
            }
        }

        boolean is3x3 = random.nextFloat() < 0.42F;
        List<BlockPos> padPositions = new ArrayList<>();

        if (is3x3) {
            // 圆角 3×3（去掉 1~2 个随机外角显得更自然）
            int skipCorner = random.nextInt(4);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    boolean isCorner = Math.abs(dx) == 1 && Math.abs(dz) == 1;
                    if (isCorner) {
                        int cornerId = (dx > 0 ? 1 : 0) + (dz > 0 ? 2 : 0);
                        if (cornerId == skipCorner) {
                            continue;
                        }
                    }
                    BlockPos p = surfaceAir.add(dx, 0, dz);
                    if (world.getBlockState(p).isAir() && world.getBlockState(p.down()).isOf(Blocks.WATER)) {
                        padPositions.add(p);
                    }
                }
            }
            if (padPositions.size() < 5) {
                return false;
            }
        } else {
            // 2×2 大莲叶
            for (int dx = 0; dx <= 1; dx++) {
                for (int dz = 0; dz <= 1; dz++) {
                    BlockPos p = surfaceAir.add(dx, 0, dz);
                    if (world.getBlockState(p).isAir() && world.getBlockState(p.down()).isOf(Blocks.WATER)) {
                        padPositions.add(p);
                    }
                }
            }
            if (padPositions.size() < 3) {
                return false;
            }
        }

        BlockState padState = ModBlocks.NIGHT_LOTUS_PAD.getDefaultState();
        BlockState flowerState = ModBlocks.NIGHT_GLOW_LOTUS.getDefaultState().with(NightGlowLotusBlock.BLOOMING, true);

        // 每片大莲叶至多生成 1 朵夜光莲（65% 概率开花，35% 为纯翠绿大莲叶）
        int flowerIdx = random.nextFloat() < 0.65F ? random.nextInt(padPositions.size()) : -1;
        for (int i = 0; i < padPositions.size(); i++) {
            world.setBlockState(padPositions.get(i), i == flowerIdx ? flowerState : padState, Block.NOTIFY_LISTENERS);
        }
        return true;
    }
}
