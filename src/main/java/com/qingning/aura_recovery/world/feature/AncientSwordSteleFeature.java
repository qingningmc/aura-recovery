package com.qingning.aura_recovery.world.feature;

import com.mojang.serialization.Codec;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.block.custom.AncientSwordSteleBlock;
import net.minecraft.block.BlockState;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/**
 * 山巅古剑碑遗址地物：在开阔高地或桃源生成 3×3 青石残台、中央古剑碑与碑前蒲团。
 * 生成前自动进行 3×3 真实地表（OCEAN_FLOOR_WG）贴地与防切山检测，杜绝浮空或卡进山壁。
 */
public class AncientSwordSteleFeature extends Feature<DefaultFeatureConfig> {

    public AncientSwordSteleFeature(Codec<DefaultFeatureConfig> configCodec) {
        super(configCodec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        BlockPos rawOrigin = context.getOrigin();
        Random random = context.getRandom();

        int cx = rawOrigin.getX();
        int cz = rawOrigin.getZ();

        // 3×3 真实地表采样：跳过树冠与水面，要求坡差 <= 2 格
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int y = world.getTopY(Heightmap.Type.OCEAN_FLOOR_WG, cx + dx, cz + dz);
                if (y < 64) {
                    return false;
                }
                BlockPos gp = new BlockPos(cx + dx, y - 1, cz + dz);
                BlockState gs = world.getBlockState(gp);
                if (!gs.isSolidBlock(world, gp) || gs.isIn(BlockTags.LEAVES) || gs.isIn(BlockTags.LOGS)
                        || !world.getFluidState(gp.up()).isEmpty()) {
                    return false;
                }
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);
            }
        }
        if (maxY - minY > 2) {
            return false;
        }

        BlockPos origin = new BlockPos(cx, minY, cz);
        // 上方净空检测（防止卡在山壁/屋檐里）
        for (int dy = 0; dy <= 2; dy++) {
            BlockPos check = origin.up(dy);
            BlockState st = world.getBlockState(check);
            if (st.isSolidBlock(world, check)) {
                return false;
            }
        }

        // 3×3 青石古台 + 自动向下补齐悬空基座（最多 6 格）
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos floorPos = origin.add(dx, -1, dz);
                boolean corner = Math.abs(dx) == 1 && Math.abs(dz) == 1;
                BlockState tile = corner
                        ? ModBlocks.CRACKED_ANDESITE_BRICKS.getDefaultState()
                        : ModBlocks.BLUESTONE_PAVING.getDefaultState();
                world.setBlockState(floorPos, tile, 2);
                for (int d = 1; d <= 6; d++) {
                    BlockPos sub = floorPos.down(d);
                    if (world.getBlockState(sub).isSolidBlock(world, sub)) {
                        break;
                    }
                    world.setBlockState(sub, ModBlocks.ANDESITE_BRICKS.getDefaultState(), 2);
                }
            }
        }

        Direction facing = Direction.Type.HORIZONTAL.random(random);
        world.setBlockState(origin,
                ModBlocks.ANCIENT_SWORD_STELE.getDefaultState().with(AncientSwordSteleBlock.FACING, facing), 2);

        // 碑前放置一尊静心蒲团
        BlockPos cushionPos = origin.offset(facing, 2);
        int cy = world.getTopY(Heightmap.Type.OCEAN_FLOOR_WG, cushionPos.getX(), cushionPos.getZ());
        if (Math.abs(cy - origin.getY()) <= 1) {
            BlockPos exactCushion = new BlockPos(cushionPos.getX(), cy, cushionPos.getZ());
            if (world.getBlockState(exactCushion).isAir() && world.getBlockState(exactCushion.down()).isSolidBlock(world, exactCushion.down())) {
                world.setBlockState(exactCushion, ModBlocks.MEDITATION_CUSHION.getDefaultState(), 2);
            }
        }
        return true;
    }
}
