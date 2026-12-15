package com.qingning.aura_recovery.incense;

import java.util.List;

/**
 * 宋代「打香篆」四大经典花纹：
 * 每种花纹由 9×9 网格上的<b>有序连续路径点</b>（{@code int[]{gx, gz}}，范围 0..8）定义，
 * 打香篆小游戏的填粉轨迹与青铜香炉内的实时逐段燃烧火头共享完全一致的路径！
 */
public enum IncensePattern {
    HUIWEN("huiwen", "回纹", 2600, buildHuiwenPath()),
    CLOUD("cloud", "祥云", 2400, buildCloudPath()),
    LOTUS("lotus", "莲花", 2200, buildLotusPath()),
    BAGUA("bagua", "八卦", 2500, buildBaguaPath());

    public static final int GRID_SIZE = 9;

    private final String id;
    private final String displayName;
    private final int baseBurnTicks;
    private final List<int[]> path;

    IncensePattern(String id, String displayName, int baseBurnTicks, List<int[]> path) {
        this.id = id;
        this.displayName = displayName;
        this.baseBurnTicks = baseBurnTicks;
        this.path = List.copyOf(path);
    }

    public String id() {
        return this.id;
    }

    public String displayName() {
        return this.displayName;
    }

    public int baseBurnTicks() {
        return this.baseBurnTicks;
    }

    public List<int[]> path() {
        return this.path;
    }

    public List<int[]> orderedCells() {
        return this.path;
    }

    public String subtitle() {
        return switch (this) {
            case HUIWEN -> "方旋连绵";
            case CLOUD -> "如意祥云";
            case LOTUS -> "八瓣清莲";
            case BAGUA -> "八方太极";
        };
    }

    public static IncensePattern byId(String id) {
        for (IncensePattern p : values()) {
            if (p.id.equals(id)) {
                return p;
            }
        }
        return HUIWEN;
    }

    /** 1. 回纹：经典方螺旋，从外圈顺时针盘旋入心。 */
    private static List<int[]> buildHuiwenPath() {
        return List.of(
                new int[]{0, 0}, new int[]{1, 0}, new int[]{2, 0}, new int[]{3, 0}, new int[]{4, 0},
                new int[]{5, 0}, new int[]{6, 0}, new int[]{7, 0}, new int[]{8, 0},
                new int[]{8, 1}, new int[]{8, 2}, new int[]{8, 3}, new int[]{8, 4}, new int[]{8, 5},
                new int[]{8, 6}, new int[]{8, 7}, new int[]{8, 8},
                new int[]{7, 8}, new int[]{6, 8}, new int[]{5, 8}, new int[]{4, 8}, new int[]{3, 8},
                new int[]{2, 8}, new int[]{1, 8}, new int[]{0, 8},
                new int[]{0, 7}, new int[]{0, 6}, new int[]{0, 5}, new int[]{0, 4}, new int[]{0, 3}, new int[]{0, 2},
                new int[]{1, 2}, new int[]{2, 2}, new int[]{3, 2}, new int[]{4, 2}, new int[]{5, 2}, new int[]{6, 2},
                new int[]{6, 3}, new int[]{6, 4}, new int[]{6, 5}, new int[]{6, 6},
                new int[]{5, 6}, new int[]{4, 6}, new int[]{3, 6}, new int[]{2, 6},
                new int[]{2, 5}, new int[]{2, 4}, new int[]{3, 4}, new int[]{4, 4}
        );
    }

    /** 2. 祥云：如意双卷云头连绵舒展。 */
    private static List<int[]> buildCloudPath() {
        return List.of(
                new int[]{0, 6}, new int[]{1, 6}, new int[]{2, 6}, new int[]{2, 7}, new int[]{1, 7},
                new int[]{1, 5}, new int[]{2, 4}, new int[]{3, 4}, new int[]{4, 4},
                new int[]{4, 3}, new int[]{3, 2}, new int[]{2, 2}, new int[]{1, 2}, new int[]{1, 1}, new int[]{2, 1},
                new int[]{3, 1}, new int[]{4, 1}, new int[]{5, 1}, new int[]{6, 1}, new int[]{7, 2},
                new int[]{7, 3}, new int[]{6, 3}, new int[]{5, 3}, new int[]{5, 4}, new int[]{6, 4},
                new int[]{7, 5}, new int[]{8, 5}, new int[]{8, 6}, new int[]{7, 7}, new int[]{6, 7},
                new int[]{5, 7}, new int[]{4, 6}, new int[]{4, 5}
        );
    }

    /** 3. 莲花：八瓣清雅对称莲台纹。 */
    private static List<int[]> buildLotusPath() {
        return List.of(
                new int[]{4, 0}, new int[]{5, 1}, new int[]{6, 1}, new int[]{7, 2}, new int[]{7, 3},
                new int[]{8, 4}, new int[]{7, 5}, new int[]{7, 6}, new int[]{6, 7}, new int[]{5, 7},
                new int[]{4, 8}, new int[]{3, 7}, new int[]{2, 7}, new int[]{1, 6}, new int[]{1, 5},
                new int[]{0, 4}, new int[]{1, 3}, new int[]{1, 2}, new int[]{2, 1}, new int[]{3, 1},
                new int[]{3, 2}, new int[]{4, 2}, new int[]{5, 2}, new int[]{6, 3}, new int[]{6, 4},
                new int[]{6, 5}, new int[]{5, 6}, new int[]{4, 6}, new int[]{3, 6}, new int[]{2, 5},
                new int[]{2, 4}, new int[]{3, 4}, new int[]{4, 4}
        );
    }

    /** 4. 八卦：外八方卦框连入中央太极心。 */
    private static List<int[]> buildBaguaPath() {
        return List.of(
                new int[]{2, 0}, new int[]{3, 0}, new int[]{4, 0}, new int[]{5, 0}, new int[]{6, 0},
                new int[]{7, 1}, new int[]{8, 2}, new int[]{8, 3}, new int[]{8, 4}, new int[]{8, 5}, new int[]{8, 6},
                new int[]{7, 7}, new int[]{6, 8}, new int[]{5, 8}, new int[]{4, 8}, new int[]{3, 8}, new int[]{2, 8},
                new int[]{1, 7}, new int[]{0, 6}, new int[]{0, 5}, new int[]{0, 4}, new int[]{0, 3}, new int[]{0, 2},
                new int[]{1, 1}, new int[]{2, 2}, new int[]{3, 2}, new int[]{4, 2}, new int[]{5, 2}, new int[]{6, 2},
                new int[]{6, 3}, new int[]{6, 4}, new int[]{5, 4}, new int[]{4, 4}, new int[]{3, 4},
                new int[]{3, 5}, new int[]{4, 6}, new int[]{5, 6}
        );
    }
}
