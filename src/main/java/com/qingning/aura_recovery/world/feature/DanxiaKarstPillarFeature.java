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
 * 丹霞「喀斯特险峰 / 瘦削石柱」地物：
 * <ul>
 *   <li>强烈体型对比：矮的更瘦削险峻（高 12~19、半径 1.7~2.8），高的更雄浑高耸粗壮（高 26~44、半径 5.5~8.5）；</li>
 *   <li>多谐波不规则轮廓 + 垂直岩阶起伏 + 峰体微漂移 + 参差峰顶，彻底告别规整圆柱；</li>
 *   <li>底部每一列自动持续向下检测空气/水/可替换方块并延伸岩体直达坚实地面（最深 36 格），绝不半浮空中！</li>
 * </ul>
 */
public class DanxiaKarstPillarFeature extends Feature<DefaultFeatureConfig> {

    public DanxiaKarstPillarFeature(Codec<DefaultFeatureConfig> configCodec) {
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
        if (origin.getY() < 63) {
            return false;
        }

        // 强烈体型反差：48% 瘦削矮石柱（细而险），52% 高耸粗壮丹霞巨峰（高而雄）
        boolean isGiantPeak = random.nextFloat() < 0.52F;
        int height = isGiantPeak ? random.nextBetween(26, 44) : random.nextBetween(12, 19);
        float baseRx = isGiantPeak ? (5.5F + random.nextFloat() * 3.0F) : (1.7F + random.nextFloat() * 1.1F);
        float baseRz = baseRx * (0.68F + random.nextFloat() * 0.58F);

        // 多组随机相位，制造不规则山脊棱角与垂直风化岩阶
        float phase1 = random.nextFloat() * MathHelper.TAU;
        float phase2 = random.nextFloat() * MathHelper.TAU;
        float phase3 = random.nextFloat() * MathHelper.TAU;
        int lobe1 = random.nextBetween(2, 4);
        int lobe2 = random.nextBetween(5, 7);
        float rotAngle = random.nextFloat() * MathHelper.TAU;
        float cosR = MathHelper.cos(rotAngle);
        float sinR = MathHelper.sin(rotAngle);

        // 峰体随高度的轻微自然偏斜（打破机械垂直）
        float driftAngle = random.nextFloat() * MathHelper.TAU;
        float driftAmp = isGiantPeak ? (1.2F + random.nextFloat() * 1.6F) : (0.6F + random.nextFloat() * 1.0F);
        float driftX = MathHelper.cos(driftAngle) * driftAmp;
        float driftZ = MathHelper.sin(driftAngle) * driftAmp;

        int strataSeed = random.nextInt(16);

        BlockState danxiaRock = ModBlocks.DANXIA_RED_ROCK.getDefaultState();
        BlockState redTerra = Blocks.RED_TERRACOTTA.getDefaultState();
        BlockState orangeTerra = Blocks.ORANGE_TERRACOTTA.getDefaultState();
        BlockState brownTerra = Blocks.BROWN_TERRACOTTA.getDefaultState();
        BlockState plainTerra = Blocks.TERRACOTTA.getDefaultState();
        BlockState grass = Blocks.GRASS_BLOCK.getDefaultState();
        BlockState coarseDirt = Blocks.COARSE_DIRT.getDefaultState();

        BlockPos.Mutable mut = new BlockPos.Mutable();

        // 1. 生成地上主峰体（y = 0 .. height - 1）
        for (int y = 0; y < height; y++) {
            float t = (float) y / Math.max(1, height - 1);
            // 陡峭喀斯特轮廓 + 水平风化凹槽（垂直方向微微凹凸）
            float ledgeWave = 1.0F + 0.08F * MathHelper.sin(y * 0.55F + phase3);
            float taper;
            if (t < 0.72F) {
                taper = (1.0F - t * (isGiantPeak ? 0.20F : 0.26F)) * ledgeWave;
            } else {
                float capT = (t - 0.72F) / 0.28F;
                float baseCap = 1.0F - 0.72F * (isGiantPeak ? 0.20F : 0.26F);
                taper = baseCap * MathHelper.lerp(capT * capT, 1.0F, isGiantPeak ? 0.42F : 0.22F);
            }

            float curRx = Math.max(0.9F, baseRx * taper);
            float curRz = Math.max(0.9F, baseRz * taper);
            int shiftX = Math.round(driftX * t * t);
            int shiftZ = Math.round(driftZ * t * t);
            int bound = (int) Math.ceil(Math.max(curRx, curRz) * 1.35F) + 1;

            BlockState strataBlock = pickStrataBlock(origin.getY() + y, strataSeed,
                    danxiaRock, redTerra, orangeTerra, brownTerra, plainTerra);

            for (int dx = -bound; dx <= bound; dx++) {
                for (int dz = -bound; dz <= bound; dz++) {
                    // 旋转局部坐标，让椭圆与棱脊朝向随机
                    float lx = dx * cosR - dz * sinR;
                    float lz = dx * sinR + dz * cosR;
                    double ang = Math.atan2(lz, lx);
                    // 三重谐波叠加：制造陡峭棱沟与自然不对称山壁
                    float crag = 1.0F
                            + 0.18F * MathHelper.sin((float) (ang * lobe1 + phase1 + y * 0.06F))
                            + 0.11F * MathHelper.cos((float) (ang * lobe2 + phase2 - y * 0.09F));
                    float nx = lx / (curRx * crag);
                    float nz = lz / (curRz * crag);
                    float normSq = nx * nx + nz * nz;
                    if (normSq > 1.0F) {
                        continue;
                    }

                    // 峰顶高低参差：根据方位角微调每一列最高点，不再齐平切顶
                    int topJitter = Math.round(1.6F * MathHelper.sin((float) (ang * 2.0 + phase2)));
                    int localMaxY = Math.min(height - 1, height - 2 + topJitter);
                    if (y > localMaxY) {
                        continue;
                    }

                    int wx = origin.getX() + shiftX + dx;
                    int wy = origin.getY() + y;
                    int wz = origin.getZ() + shiftZ + dz;
                    mut.set(wx, wy, wz);
                    BlockState existing = world.getBlockState(mut);
                    if (!existing.isAir() && !existing.isReplaceable()) {
                        continue;
                    }

                    boolean isTopBlock = (y == localMaxY) && normSq < 0.78F;
                    if (isTopBlock) {
                        world.setBlockState(mut, random.nextFloat() < 0.58F ? grass : coarseDirt, Block.NOTIFY_LISTENERS);
                    } else {
                        world.setBlockState(mut, strataBlock, Block.NOTIFY_LISTENERS);
                    }

                    // 2. 底层（y == 0）每一列持续向下延伸基座，直到碰到坚实地表（绝不半浮空中！）
                    if (y == 0) {
                        int minAllowedY = Math.max(world.getBottomY() + 1, origin.getY() - 36);
                        for (int dy = -1; origin.getY() + dy >= minAllowedY; dy--) {
                            mut.set(wx, origin.getY() + dy, wz);
                            BlockState belowState = world.getBlockState(mut);
                            if (!belowState.isAir() && !belowState.isReplaceable()
                                    && belowState.isSolidBlock(world, mut)) {
                                break;
                            }
                            BlockState baseStrata = pickStrataBlock(origin.getY() + dy, strataSeed,
                                    danxiaRock, redTerra, orangeTerra, brownTerra, plainTerra);
                            world.setBlockState(mut, baseStrata, Block.NOTIFY_LISTENERS);
                        }
                    }
                }
            }
        }
        return true;
    }

    private static BlockState pickStrataBlock(int worldY, int seed,
                                              BlockState danxiaRock, BlockState redTerra,
                                              BlockState orangeTerra, BlockState brownTerra,
                                              BlockState plainTerra) {
        int band = Math.floorMod(worldY + seed, 11);
        return switch (band) {
            case 2, 3 -> redTerra;
            case 5 -> orangeTerra;
            case 7 -> plainTerra;
            case 9 -> brownTerra;
            default -> danxiaRock;
        };
    }
}
