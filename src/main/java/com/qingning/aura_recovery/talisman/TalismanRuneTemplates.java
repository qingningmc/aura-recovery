package com.qingning.aura_recovery.talisman;

import com.qingning.aura_recovery.alchemy.PillGrade;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 符箓 32×48 画布的古符模板库与双轨判定算法：
 * <ul>
 *   <li>轨道 A（元素涂鸦类）：依据笔画折角锐度、闭合/左右对称度、画幅覆盖率自动判定攻伐 / 护身 / 灵域并评分；</li>
 *   <li>轨道 B（古符临摹类）：依据 2 格容差内的模板覆盖率（召回）与出界率（精确）计算 F1 贴合分，支持盲画加成与静案加持。</li>
 * </ul>
 */
public final class TalismanRuneTemplates {

    public static final int GRID_W = 32;
    public static final int GRID_H = 48;

    private static final Map<TalismanKind, boolean[]> TEMPLATES = new EnumMap<>(TalismanKind.class);

    static {
        TEMPLATES.put(TalismanKind.QI_GATHER_FU, buildQiGatherTemplate());
        TEMPLATES.put(TalismanKind.SWIFT_STEP_FU, buildSwiftStepTemplate());
        TEMPLATES.put(TalismanKind.BINDING_FU, buildBindingTemplate());
        TEMPLATES.put(TalismanKind.HEART_GUARD_FU, buildHeartGuardTemplate());
    }

    private TalismanRuneTemplates() {
    }

    public static boolean[] getTemplate(TalismanKind kind) {
        return TEMPLATES.getOrDefault(kind, TEMPLATES.get(TalismanKind.QI_GATHER_FU));
    }

    public record Evaluation(TalismanKind kind, PillGrade grade, int score) {
    }

    /**
     * 轨道 B：古符临摹评分（严格 1 格容差 + 出界精度惩罚，杜绝胡乱涂满骗分）。
     */
    public static Evaluation evaluateTracing(TalismanKind templateKind, boolean[] drawn,
                                             boolean blindTraced, boolean onDesk) {
        boolean[] tmpl = getTemplate(templateKind);
        int drawnCount = 0;
        int tmplCount = 0;
        int drawnNearTmpl = 0;
        int tmplNearDrawn = 0;

        for (int y = 0; y < GRID_H; y++) {
            for (int x = 0; x < GRID_W; x++) {
                int idx = y * GRID_W + x;
                if (drawn[idx]) {
                    drawnCount++;
                    if (hasNeighbor(tmpl, x, y, 1)) {
                        drawnNearTmpl++;
                    }
                }
                if (tmpl[idx]) {
                    tmplCount++;
                    if (hasNeighbor(drawn, x, y, 1)) {
                        tmplNearDrawn++;
                    }
                }
            }
        }

        if (drawnCount < 14 || tmplCount == 0) {
            return new Evaluation(templateKind, PillGrade.MORTAL, 12);
        }

        double precision = (double) drawnNearTmpl / drawnCount;
        double recall = (double) tmplNearDrawn / tmplCount;
        double strictPrec = precision * precision;
        double f1 = (strictPrec + recall) > 1e-6 ? (2.0 * strictPrec * recall) / (strictPrec + recall) : 0.0;

        // 基础临摹满分 78；静案加持 +6；盲画且贴合达标 +10
        int score = (int) Math.round(f1 * 78.0);
        if (blindTraced && f1 >= 0.58) {
            score += 10;
        }
        if (onDesk) {
            score += 6;
        }
        score = Math.clamp(score, 10, 100);
        return new Evaluation(templateKind, TalismanData.gradeFromScore(score), score);
    }

    /**
     * 轨道 A：元素涂鸦几何判定（攻伐 / 护身 / 灵域）——收紧构图、墨量与对称评分，杜绝随手成高阶符。
     */
    public static Evaluation evaluateElementalDoodle(boolean[] drawn, List<List<int[]>> strokes, boolean onDesk) {
        int pixels = 0;
        int minX = GRID_W, maxX = -1, minY = GRID_H, maxY = -1;
        int symMatches = 0;

        for (int y = 0; y < GRID_H; y++) {
            for (int x = 0; x < GRID_W; x++) {
                if (drawn[y * GRID_W + x]) {
                    pixels++;
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                    int mirrorX = (GRID_W - 1) - x;
                    if (hasNeighbor(drawn, mirrorX, y, 1)) {
                        symMatches++;
                    }
                }
            }
        }

        if (pixels < 18) {
            return new Evaluation(TalismanKind.ELEMENTAL_STRIKE, PillGrade.MORTAL, 15);
        }

        double symmetry = (double) symMatches / pixels;
        double fillRatio = (double) pixels / (GRID_W * GRID_H);
        double spanW = (maxX - minX + 1) / (double) GRID_W;
        double spanH = (maxY - minY + 1) / (double) GRID_H;
        double spanArea = spanW * spanH;

        int sharpTurns = 0;
        int turnSamples = 0;
        int closedStrokes = 0;

        for (List<int[]> stroke : strokes) {
            if (stroke.size() >= 8) {
                int[] first = stroke.get(0);
                int[] last = stroke.get(stroke.size() - 1);
                double endDist = Math.hypot(first[0] - last[0], first[1] - last[1]);
                if (endDist <= 4.0) {
                    closedStrokes++;
                }
            }
            for (int i = 2; i < stroke.size() - 2; i += 2) {
                int[] a = stroke.get(i - 2);
                int[] b = stroke.get(i);
                int[] c = stroke.get(i + 2);
                double v1x = b[0] - a[0], v1y = b[1] - a[1];
                double v2x = c[0] - b[0], v2y = c[1] - b[1];
                double m1 = Math.hypot(v1x, v1y);
                double m2 = Math.hypot(v2x, v2y);
                if (m1 > 0.8 && m2 > 0.8) {
                    turnSamples++;
                    double cos = (v1x * v2x + v1y * v2y) / (m1 * m2);
                    if (cos < 0.55) {
                        sharpTurns++;
                    }
                }
            }
        }

        double sharpness = turnSamples > 0 ? (double) sharpTurns / turnSamples : 0.0;

        TalismanKind kind;
        if (closedStrokes > 0 || symmetry >= 0.65) {
            kind = TalismanKind.ELEMENTAL_SHIELD;
        } else if (sharpness >= 0.24 || spanArea < 0.35) {
            kind = TalismanKind.ELEMENTAL_STRIKE;
        } else {
            kind = TalismanKind.ELEMENTAL_FIELD;
        }

        // 收紧评分：适中墨量（10%~28%）+ 严格对称 + 合理构图 + 至少 4 笔层次
        double inkQuality = fillRatio < 0.10 ? (fillRatio / 0.10)
                : (fillRatio <= 0.28 ? 1.0 : Math.max(0.15, 1.0 - (fillRatio - 0.28) * 2.4));
        double strictSym = Math.pow(symmetry, 1.5);
        double composition = Math.min(1.0, Math.sqrt(spanW * spanH) * 1.15);
        double richness = Math.min(1.0, strokes.size() / 5.0);
        int score = (int) Math.round(
                inkQuality * 22.0
                        + strictSym * 24.0
                        + composition * 16.0
                        + richness * 14.0
        );
        if (onDesk) {
            score += 6;
        }
        score = Math.clamp(score, 12, 100);
        return new Evaluation(kind, TalismanData.gradeFromScore(score), score);
    }

    private static boolean hasNeighbor(boolean[] grid, int cx, int cy, int radius) {
        int minY = Math.max(0, cy - radius);
        int maxY = Math.min(GRID_H - 1, cy + radius);
        int minX = Math.max(0, cx - radius);
        int maxX = Math.min(GRID_W - 1, cx + radius);
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                if (grid[y * GRID_W + x]) {
                    return true;
                }
            }
        }
        return false;
    }

    // ---- 四张古符模板（经典符头 + 符身道纹 + 符胆）----

    private static boolean[] buildQiGatherTemplate() {
        boolean[] g = new boolean[GRID_W * GRID_H];
        // 符头：三清勾
        drawLine(g, 8, 7, 16, 4);
        drawLine(g, 16, 4, 24, 7);
        drawLine(g, 16, 4, 16, 41);
        // 符身：聚灵菱环与双横脉
        drawLine(g, 9, 14, 23, 14);
        drawLine(g, 16, 17, 24, 25);
        drawLine(g, 24, 25, 16, 33);
        drawLine(g, 16, 33, 8, 25);
        drawLine(g, 8, 25, 16, 17);
        // 符胆：聚气托底
        drawLine(g, 10, 39, 22, 39);
        drawLine(g, 12, 43, 20, 43);
        return g;
    }

    private static boolean[] buildSwiftStepTemplate() {
        boolean[] g = new boolean[GRID_W * GRID_H];
        // 疾风双翼符头
        drawLine(g, 7, 9, 16, 5);
        drawLine(g, 16, 5, 25, 9);
        // 闪电折线主干（神行疾影）
        drawLine(g, 20, 10, 10, 20);
        drawLine(g, 10, 20, 23, 24);
        drawLine(g, 23, 24, 10, 35);
        drawLine(g, 10, 35, 22, 42);
        // 两侧风痕
        drawLine(g, 6, 16, 12, 13);
        drawLine(g, 20, 33, 26, 30);
        return g;
    }

    private static boolean[] buildBindingTemplate() {
        boolean[] g = new boolean[GRID_W * GRID_H];
        // 镇封方印外框
        drawLine(g, 7, 10, 25, 10);
        drawLine(g, 25, 10, 25, 36);
        drawLine(g, 25, 36, 7, 36);
        drawLine(g, 7, 36, 7, 10);
        // 封镇交叉十字锁
        drawLine(g, 16, 5, 16, 42);
        drawLine(g, 7, 23, 25, 23);
        drawLine(g, 10, 14, 22, 32);
        drawLine(g, 22, 14, 10, 32);
        return g;
    }

    private static boolean[] buildHeartGuardTemplate() {
        boolean[] g = new boolean[GRID_W * GRID_H];
        // 护心八卦圆环
        drawCircle(g, 16, 22, 10);
        drawCircle(g, 16, 22, 5);
        // 上下护脉竖轴与护心翼
        drawLine(g, 16, 5, 16, 12);
        drawLine(g, 16, 32, 16, 42);
        drawLine(g, 9, 40, 16, 43);
        drawLine(g, 16, 43, 23, 40);
        return g;
    }

    private static void drawLine(boolean[] g, int x0, int y0, int x1, int y1) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        if (steps == 0) {
            mark(g, x0, y0);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            int x = (int) Math.round(x0 + (x1 - x0) * (i / (double) steps));
            int y = (int) Math.round(y0 + (y1 - y0) * (i / (double) steps));
            mark(g, x, y);
        }
    }

    private static void drawCircle(boolean[] g, int cx, int cy, int r) {
        for (int deg = 0; deg < 360; deg += 4) {
            double rad = Math.toRadians(deg);
            int x = (int) Math.round(cx + Math.cos(rad) * r);
            int y = (int) Math.round(cy + Math.sin(rad) * r);
            mark(g, x, y);
        }
    }

    private static void mark(boolean[] g, int x, int y) {
        if (x >= 0 && x < GRID_W && y >= 0 && y < GRID_H) {
            g[y * GRID_W + x] = true;
        }
    }
}
