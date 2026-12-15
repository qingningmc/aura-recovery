package com.qingning.aura_recovery.world.structure;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;

import java.util.Optional;

/**
 * 青崖剑冢自定义 NBT 模板加载器（为主人自建的断剑地物与露天大型遗迹预备）：
 * <ul>
 *   <li>放置前执行 9 点真实地表（{@code OCEAN_FLOOR_WG}）采样，彻底过滤树冠/水面/悬崖断层，并自动贴合地形高度；</li>
 *   <li>执行山体侵入预检：若模板主体区域已有过多实心山体方块（会切山或卡进地里），自动放弃本次生成；</li>
 *   <li>放置完成后扫描模板底面（含最底两层）实心方块，向下自动延伸补齐自然山体岩石地基，绝不悬空穿帮。</li>
 * </ul>
 */
public final class AzureCliffTemplateLoader {

    private AzureCliffTemplateLoader() {
    }

    /**
     * 尝试加载并放置一个 {@code data/<ns>/structure/<path>.nbt} 模板。
     *
     * @param templateId         模板 ID（例如 {@code aura_recovery:azure_cliff/sword_grave_tilted}）
     * @param groundCenterPos    地表落脚中心点
     * @param maxFoundationDepth 底部向下自动补齐岩石地基的最大深度（建议 8~16 格）
     * @return 成功加载并放置返回 {@code true}；若地形不合适或模板缺失则返回 {@code false}
     */
    public static boolean placeWithFoundation(
            StructureWorldAccess world,
            StructureTemplateManager manager,
            Identifier templateId,
            BlockPos groundCenterPos,
            Random random,
            int maxFoundationDepth
    ) {
        Optional<StructureTemplate> opt = manager.getTemplate(templateId);
        if (opt.isEmpty()) {
            return false;
        }
        StructureTemplate template = opt.get();
        BlockRotation rotation = BlockRotation.random(random);
        Vec3i size = template.getRotatedSize(rotation);

        int halfX = Math.max(1, size.getX() / 2);
        int halfZ = Math.max(1, size.getZ() / 2);
        int cx = groundCenterPos.getX();
        int cz = groundCenterPos.getZ();

        // 1. 9 点真实地表高度采样（使用 OCEAN_FLOOR_WG 跳过树叶树冠，杜绝生在树顶浮空！）
        int[] xs = {cx - halfX + 1, cx, cx + halfX - 1};
        int[] zs = {cz - halfZ + 1, cz, cz + halfZ - 1};
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        int sumY = 0;
        int count = 0;

        for (int sx : xs) {
            for (int sz : zs) {
                int y = world.getTopY(Heightmap.Type.OCEAN_FLOOR_WG, sx, sz);
                if (y < 64) {
                    return false;
                }
                BlockPos groundPos = new BlockPos(sx, y - 1, sz);
                BlockState ground = world.getBlockState(groundPos);
                // 跳过水体、树叶、原木，只允许落在真实岩石/泥土/草地/雪块上
                if (!ground.isSolidBlock(world, groundPos)
                        || ground.isIn(BlockTags.LEAVES)
                        || ground.isIn(BlockTags.LOGS)
                        || !world.getFluidState(groundPos.up()).isEmpty()) {
                    return false;
                }
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);
                sumY += y;
                count++;
            }
        }
        if (count == 0) {
            return false;
        }

        // 2. 坡度检验：避免在悬崖断层上严重悬空或半截埋进山壁
        int maxAllowedSlope = Math.max(size.getX(), size.getZ()) >= 9 ? 5 : 4;
        if (maxY - minY > maxAllowedSlope) {
            return false;
        }

        // 3. 跟随地形自动确定最贴地的锚点高度
        int avgY = Math.round(sumY / (float) count);
        int anchorY = Math.min(avgY, minY + 2);

        // 4. 防卡地里/防切割山体预检：采样模板主体上半身空间，若实心方块占比过高（>25%）则放弃放置
        int checkTop = Math.min(size.getY(), 8);
        int solidHits = 0;
        int totalChecks = 0;
        for (int sx : xs) {
            for (int sz : zs) {
                for (int dy = 2; dy < checkTop; dy += 2) {
                    BlockPos p = new BlockPos(sx, anchorY + dy, sz);
                    BlockState st = world.getBlockState(p);
                    if (st.isSolidBlock(world, p) && !st.isIn(BlockTags.LEAVES) && !st.isIn(BlockTags.LOGS)) {
                        solidHits++;
                    }
                    totalChecks++;
                }
            }
        }
        if (totalChecks > 0 && (solidHits * 4) > totalChecks) {
            return false;
        }

        StructurePlacementData placement = new StructurePlacementData()
                .setRotation(rotation)
                .setIgnoreEntities(false);

        // 计算旋转后的真实包围盒，反推使旋转后包围盒中心严格对齐 (cx, anchorY - 1, cz) 的实际放置原点
        BlockPos tempOrigin = new BlockPos(cx, anchorY - 1, cz);
        BlockBox tempBox = template.calculateBoundingBox(placement, tempOrigin);
        int boxCenterX = Math.floorDiv(tempBox.getMinX() + tempBox.getMaxX(), 2);
        int boxCenterZ = Math.floorDiv(tempBox.getMinZ() + tempBox.getMaxZ(), 2);
        BlockPos origin = new BlockPos(
                tempOrigin.getX() + (cx - boxCenterX),
                anchorY - 1,
                tempOrigin.getZ() + (cz - boxCenterZ)
        );
        BlockBox box = template.calculateBoundingBox(placement, origin);

        boolean placed = template.place(world, origin, origin, placement, random, Block.NOTIFY_LISTENERS);
        if (!placed) {
            return false;
        }

        // 5. 底部悬空自动向下补齐自然山体岩石基座（遍历旋转后的真实包围盒底面两层，防止偏离漏补）
        int baseY = box.getMinY();
        for (int bx = box.getMinX(); bx <= box.getMaxX(); bx++) {
            for (int bz = box.getMinZ(); bz <= box.getMaxZ(); bz++) {
                BlockPos foot0 = new BlockPos(bx, baseY, bz);
                BlockPos foot1 = foot0.up();
                boolean hasFoot = world.getBlockState(foot0).isSolidBlock(world, foot0)
                        || world.getBlockState(foot1).isSolidBlock(world, foot1);
                if (!hasFoot) {
                    continue;
                }
                int startDepth = world.getBlockState(foot0).isSolidBlock(world, foot0) ? 1 : 0;
                for (int depth = startDepth; depth <= maxFoundationDepth; depth++) {
                    BlockPos below = foot0.down(depth);
                    BlockState cur = world.getBlockState(below);
                    if (cur.isSolidBlock(world, below) && !cur.isIn(BlockTags.LEAVES)) {
                        break;
                    }
                    BlockState fill = depth <= 2
                            ? Blocks.ANDESITE.getDefaultState()
                            : ((below.getX() + below.getZ() + depth) % 3 == 0
                            ? Blocks.TUFF.getDefaultState()
                            : Blocks.DEEPSLATE.getDefaultState());
                    world.setBlockState(below, fill, Block.NOTIFY_LISTENERS);
                }
            }
        }
        return true;
    }
}
