package com.qingning.aura_recovery.formation;

import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.block.entity.custom.ArrayInkBlockEntity;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 事件驱动阵法拓扑分析器（仅在玩家点击阵眼「起阵」瞬间运行一次，运转期零扫描开销）：
 * <ul>
 *   <li>根据布阵者修为境界限制最大导灵半径与最大墨格数，从根源杜绝“全图画大圈卡服”；</li>
 *   <li>将半径内所有 16×16 灵墨画布降采样拼合为 4×4/格 的精细拓扑网，执行外围泛洪校验闭合阵环；</li>
 *   <li>结合对称度、阵脚镶嵌灵石种类与数量自动判定阵法大类与品阶（凡→先天）。</li>
 * </ul>
 */
public final class FormationAnalyzer {

    public static final int HARD_MAX_RADIUS = 15;
    public static final int HARD_MAX_TILES = 500;

    private FormationAnalyzer() {
    }

    public record Result(
            boolean valid,
            @Nullable BlockPos leakPos,
            FormationType type,
            PillGrade grade,
            @Nullable SpiritElement dominantElement,
            int radius,
            int enclosedBlocks,
            int nodeCount,
            List<BlockPos> inkPositions,
            int ignoredOutsideCount
    ) {
    }

    public static int maxRadiusForStage(CultivationStage stage) {
        return switch (stage) {
            case MORTAL -> 3;
            case QI_REFINING -> 5;
            case FOUNDATION_ESTABLISHMENT -> 8;
            case GOLDEN_CORE -> 11;
            default -> HARD_MAX_RADIUS;
        };
    }

    public static int maxTilesForStage(CultivationStage stage) {
        return switch (stage) {
            case MORTAL -> 40;
            case QI_REFINING -> 96;
            case FOUNDATION_ESTABLISHMENT -> 190;
            case GOLDEN_CORE -> 330;
            default -> HARD_MAX_TILES;
        };
    }

    public static Result analyze(World world, BlockPos corePos, @Nullable ServerPlayerEntity caster) {
        CultivationStage stage = caster != null ? CultivationData.stage(caster) : CultivationStage.QI_REFINING;
        int maxR = caster != null && caster.isCreative() ? HARD_MAX_RADIUS : maxRadiusForStage(stage);
        int maxTiles = caster != null && caster.isCreative() ? HARD_MAX_TILES : maxTilesForStage(stage);

        int gridBlocks = maxR * 2 + 1;
        int fineSize = gridBlocks * 4;
        boolean[] wall = new boolean[fineSize * fineSize];

        List<BlockPos> inkPositions = new ArrayList<>();
        Set<Long> inkXZ = new HashSet<>();
        Map<SpiritElement, Integer> nodeCounts = new EnumMap<>(SpiritElement.class);
        int totalNodes = 0;
        int actualMaxDist = 1;
        int ignoredOutside = 0;

        // 收集半径内（允许 ±1 格地形起伏）的所有灵墨方块
        int scanR = Math.min(HARD_MAX_RADIUS + 2, maxR + 2);
        for (int dx = -scanR; dx <= scanR; dx++) {
            for (int dz = -scanR; dz <= scanR; dz++) {
                boolean insideCap = Math.abs(dx) <= maxR && Math.abs(dz) <= maxR;
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos p = corePos.add(dx, dy, dz);
                    if (world.getBlockEntity(p) instanceof ArrayInkBlockEntity ink && !ink.isEmpty()) {
                        if (!insideCap || inkPositions.size() >= maxTiles) {
                            ignoredOutside++;
                            break;
                        }
                        inkPositions.add(p);
                        inkXZ.add(packXZ(dx, dz));
                        actualMaxDist = Math.max(actualMaxDist, Math.max(Math.abs(dx), Math.abs(dz)));

                        SpiritElement nodeEl = ink.getNodeElement();
                        if (nodeEl != null) {
                            totalNodes++;
                            nodeCounts.merge(nodeEl, 1, Integer::sum);
                        }

                        // 将 16×16 投影到 4×4 精细拓扑格（带 1 格微膨胀，确保细笔斜线不断裂）
                        int bx = (dx + maxR) * 4;
                        int bz = (dz + maxR) * 4;
                        for (int qz = 0; qz < 4; qz++) {
                            for (int qx = 0; qx < 4; qx++) {
                                if (ink.hasPixelInQuad(qx, qz)) {
                                    markWall(wall, fineSize, bx + qx, bz + qz);
                                }
                            }
                        }
                        break;
                    }
                }
            }
        }

        if (inkPositions.size() < 4) {
            return new Result(false, corePos, FormationType.QI_GATHERING, PillGrade.MORTAL, null,
                    1, 0, totalNodes, inkPositions, ignoredOutside);
        }

        // 外围泛洪并记录父节点：若外部空气能漫入阵眼中心，则回溯路径精准定位漏气缺口！
        boolean[] outside = new boolean[fineSize * fineSize];
        int[] parent = new int[fineSize * fineSize];
        java.util.Arrays.fill(parent, -1);
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        for (int i = 0; i < fineSize; i++) {
            enqueueIfOpen(wall, outside, parent, queue, fineSize, i, 0, -1);
            enqueueIfOpen(wall, outside, parent, queue, fineSize, i, fineSize - 1, -1);
            enqueueIfOpen(wall, outside, parent, queue, fineSize, 0, i, -1);
            enqueueIfOpen(wall, outside, parent, queue, fineSize, fineSize - 1, i, -1);
        }

        int centerFine = maxR * 4 + 2;
        int centerIdx = centerFine * fineSize + centerFine;
        while (!queue.isEmpty()) {
            int idx = queue.poll();
            int x = idx % fineSize;
            int z = idx / fineSize;
            enqueueIfOpen(wall, outside, parent, queue, fineSize, x + 1, z, idx);
            enqueueIfOpen(wall, outside, parent, queue, fineSize, x - 1, z, idx);
            enqueueIfOpen(wall, outside, parent, queue, fineSize, x, z + 1, idx);
            enqueueIfOpen(wall, outside, parent, queue, fineSize, x, z - 1, idx);
        }

        boolean centerReached = outside[centerIdx];
        if (centerReached) {
            BlockPos leak = traceLeakGapPos(corePos, wall, parent, fineSize, maxR, centerIdx);
            return new Result(false, leak, FormationType.QI_GATHERING, PillGrade.MORTAL, null,
                    actualMaxDist, 0, totalNodes, inkPositions, ignoredOutside);
        }

        // 统计闭合阵域面积
        int enclosedFine = 0;
        for (int i = 0; i < outside.length; i++) {
            if (!outside[i] && !wall[i]) {
                enclosedFine++;
            }
        }
        int enclosedBlocks = Math.max(4, enclosedFine / 16);

        // 计算对称度与是否具备多层阵环特征
        int symHits = 0;
        for (long packed : inkXZ) {
            int dx = unpackX(packed);
            int dz = unpackZ(packed);
            if (inkXZ.contains(packXZ(-dx, -dz))) {
                symHits++;
            }
        }
        double symmetry = inkXZ.isEmpty() ? 0.0 : (double) symHits / inkXZ.size();
        boolean doubleRing = inkPositions.size() >= actualMaxDist * 10 && actualMaxDist >= 3;

        // 统计阵脚五行分布
        int fireGold = nodeCounts.getOrDefault(SpiritElement.FIRE, 0) + nodeCounts.getOrDefault(SpiritElement.GOLD, 0);
        int waterDirt = nodeCounts.getOrDefault(SpiritElement.WATER, 0) + nodeCounts.getOrDefault(SpiritElement.DIRT, 0);
        int wood = nodeCounts.getOrDefault(SpiritElement.WOOD, 0);
        SpiritElement dominant = null;
        int bestNode = 0;
        for (Map.Entry<SpiritElement, Integer> e : nodeCounts.entrySet()) {
            if (e.getValue() > bestNode) {
                bestNode = e.getValue();
                dominant = e.getKey();
            }
        }

        FormationType type = FormationType.inferFromNodes(
                totalNodes, fireGold, waterDirt, wood, nodeCounts.size(), doubleRing);

        // 品阶综合评定（阵脚数量 + 对称画工 + 双环结构，并受境界上限约束）
        int gradeScore = 1 + Math.min(4, totalNodes) + (symmetry >= 0.7 ? 2 : (symmetry >= 0.45 ? 1 : 0)) + (doubleRing ? 1 : 0);
        PillGrade rawGrade = PillGrade.fromScore(gradeScore);
        PillGrade cap = caster != null && caster.isCreative() ? PillGrade.INNATE : maxGradeForStage(stage);
        PillGrade finalGrade = rawGrade.ordinal() > cap.ordinal() ? cap : rawGrade;

        return new Result(true, null, type, finalGrade, dominant,
                Math.max(2, actualMaxDist), enclosedBlocks, totalNodes, inkPositions, ignoredOutside);
    }

    private static PillGrade maxGradeForStage(CultivationStage stage) {
        return switch (stage) {
            case MORTAL -> PillGrade.MORTAL;
            case QI_REFINING -> PillGrade.SPIRIT;
            case FOUNDATION_ESTABLISHMENT -> PillGrade.EARTH;
            case GOLDEN_CORE -> PillGrade.HEAVEN;
            default -> PillGrade.INNATE;
        };
    }

    private static void markWall(boolean[] wall, int size, int cx, int cz) {
        for (int dz = -1; dz <= 1; dz++) {
            int nz = cz + dz;
            if (nz < 0 || nz >= size) continue;
            for (int dx = -1; dx <= 1; dx++) {
                int nx = cx + dx;
                if (nx < 0 || nx >= size) continue;
                wall[nz * size + nx] = true;
            }
        }
    }

    private static void enqueueIfOpen(boolean[] wall, boolean[] visited, int[] parent,
                                      ArrayDeque<Integer> q, int size, int x, int z, int fromIdx) {
        if (x < 0 || x >= size || z < 0 || z >= size) return;
        int idx = z * size + x;
        if (!wall[idx] && !visited[idx]) {
            visited[idx] = true;
            parent[idx] = fromIdx;
            q.add(idx);
        }
    }

    /**
     * 沿外围泛洪到达阵眼的最短漏气路径向外回溯：
     * 跳过阵眼自身所在格，取路径上【最后一个紧邻墨迹的格】——即灵气真正穿过外环缺口逸出的准确位置！
     */
    private static BlockPos traceLeakGapPos(BlockPos corePos, boolean[] wall, int[] parent,
                                            int fineSize, int maxR, int centerIdx) {
        int cur = centerIdx;
        int bestIdx = -1;
        int fallbackIdx = -1;
        int steps = 0;
        while (cur >= 0 && steps < fineSize * 4) {
            int x = cur % fineSize;
            int z = cur / fineSize;
            int dx = (x / 4) - maxR;
            int dz = (z / 4) - maxR;
            if (dx != 0 || dz != 0) {
                if (fallbackIdx < 0) {
                    fallbackIdx = cur;
                }
                if (hasAdjacentWall(wall, fineSize, x, z, 2)) {
                    // 不提前 break，持续更新为外环最外侧的真实缺口！
                    bestIdx = cur;
                }
            }
            cur = parent[cur];
            steps++;
        }
        int pick = bestIdx >= 0 ? bestIdx : (fallbackIdx >= 0 ? fallbackIdx : centerIdx);
        int gx = pick % fineSize;
        int gz = pick / fineSize;
        int dx = (gx / 4) - maxR;
        int dz = (gz / 4) - maxR;
        return corePos.add(dx, 0, dz);
    }

    private static boolean hasAdjacentWall(boolean[] wall, int size, int cx, int cz, int radius) {
        for (int dz = -radius; dz <= radius; dz++) {
            int nz = cz + dz;
            if (nz < 0 || nz >= size) continue;
            for (int dx = -radius; dx <= radius; dx++) {
                int nx = cx + dx;
                if (nx < 0 || nx >= size) continue;
                if (wall[nz * size + nx]) return true;
            }
        }
        return false;
    }

    private static long packXZ(int x, int z) {
        return (((long) x) << 32) ^ (z & 0xFFFFFFFFL);
    }

    private static int unpackX(long packed) {
        return (int) (packed >> 32);
    }

    private static int unpackZ(long packed) {
        return (int) packed;
    }
}
