package com.qingning.aura_recovery.world.biome;

import net.minecraft.util.math.MathHelper;

/**
 * 「末法九州」九大州顶层地理定义：
 * <ul>
 *   <li>世界中心半径 {@value #CORE_RADIUS_BLOCKS} 格内，以中州「青崖州」为核心、八方环列其余八州；</li>
 *   <li>州界叠加低频坐标扭曲（Domain Warping），顺着自然山河蜿蜒交错；</li>
 *   <li>超出 {@value #OUTER_SEA_START_BLOCKS} 格以外过渡为广袤四海海域，海中散布岛屿且不阻止远方大陆再度浮现。</li>
 * </ul>
 */
public enum JiuzhouRegion {
    // 中心（中州）
    QINGYA("qingya", 0, 0, 0, 0, 0xFF5FB8A6, 0xFF2B665A),
    // 正北（极寒·干）
    XUANSHUANG("xuanshuang", 0, -1, 0, -12500, 0xFF7CB8D8, 0xFF2F4E66),
    // 东北（寒·中）
    CANGMING("cangming", 1, -1, 9200, -9200, 0xFF6B9EC4, 0xFF2C485C),
    // 正东（温·润）
    YOUHUANG("youhuang", 1, 0, 12500, 0, 0xFF5FA66E, 0xFF2D5938),
    // 东南（暖·润）
    YUNMENG("yunmeng", 1, 1, 9200, 9200, 0xFF54B8B0, 0xFF245C5A),
    // 正南（暖·中）
    QINGLIN("qinglin", 0, 1, 0, 12500, 0xFFD4A857, 0xFF6B4F24),
    // 西南（热·干）
    DANXIA("danxia", -1, 1, -9200, 9200, 0xFFD97252, 0xFF6E3224),
    // 正西（温·干）
    KUMAI("kumai", -1, 0, -12500, 0, 0xFFB09B6B, 0xFF574B32),
    // 西北（寒·湿）
    YOUWU("youwu", -1, -1, -9200, -9200, 0xFF7C8EA6, 0xFF36404F);

    /** 中州核心半径（格）。 */
    public static final double CENTRAL_RADIUS_BLOCKS = 5600.0;
    /** 九州主大陆外缘（约 2.6 万格起逐步过渡至四海海域，3 万格外进入高海频海外世界）。 */
    public static final double OUTER_SEA_START_BLOCKS = 26000.0;
    public static final double CORE_RADIUS_BLOCKS = 30000.0;

    private final String id;
    /** 在 3×3 九宫舆图上的网格坐标（-1, 0, +1）。 */
    private final int gridX;
    private final int gridZ;
    /** 玩家选择该州开局时的理想出生参考坐标。 */
    private final int spawnX;
    private final int spawnZ;
    private final int accentColor;
    private final int inkColor;

    JiuzhouRegion(String id, int gridX, int gridZ, int spawnX, int spawnZ, int accentColor, int inkColor) {
        this.id = id;
        this.gridX = gridX;
        this.gridZ = gridZ;
        this.spawnX = spawnX;
        this.spawnZ = spawnZ;
        this.accentColor = accentColor;
        this.inkColor = inkColor;
    }

    public String id() {
        return this.id;
    }

    public int gridX() {
        return this.gridX;
    }

    public int gridZ() {
        return this.gridZ;
    }

    public int spawnX() {
        return this.spawnX;
    }

    public int spawnZ() {
        return this.spawnZ;
    }

    public int accentColor() {
        return this.accentColor;
    }

    public int inkColor() {
        return this.inkColor;
    }

    public String nameKey() {
        return "jiuzhou.region." + this.id + ".name";
    }

    public String titleKey() {
        return "jiuzhou.region." + this.id + ".title";
    }

    public String descKey() {
        return "jiuzhou.region." + this.id + ".desc";
    }

    public String directionKey() {
        return "jiuzhou.region." + this.id + ".dir";
    }

    public String tagsKey() {
        return "jiuzhou.region." + this.id + ".tags";
    }

    /** 对应古风五声音阶（宫商角徵羽）泛音音高，点击不同大州如轻拨古琴编钟。 */
    public float chimePitch() {
        return switch (this) {
            case QINGYA -> 1.00F;
            case XUANSHUANG -> 1.42F;
            case CANGMING -> 1.26F;
            case YOUHUANG -> 1.12F;
            case YUNMENG -> 1.06F;
            case QINGLIN -> 0.94F;
            case DANXIA -> 0.89F;
            case KUMAI -> 0.79F;
            case YOUWU -> 0.84F;
        };
    }

    public static JiuzhouRegion byId(String id) {
        if (id != null) {
            for (JiuzhouRegion r : values()) {
                if (r.id.equals(id)) {
                    return r;
                }
            }
        }
        return QINGYA;
    }

    /**
     * 根据带自然扭曲后的世界方块坐标 {@code (wx, wz)} 判定所属大州：
     * <ul>
     *   <li>中心半径 {@value #CENTRAL_RADIUS_BLOCKS} 格以内为中州「青崖州」；</li>
     *   <li>外圈按八方 45° 扇区无缝分配给八大边州（使用低频三角函数扭曲坐标，令州界如山川河道般自然蜿蜒）。</li>
     * </ul>
     */
    public static JiuzhouRegion regionAt(int blockX, int blockZ) {
        // 轻量确定性低频坐标扭曲（±850 格柔和弯曲，消除任何人工直线边界，且纯数学零开销！）
        double warpX = blockX
                + Math.sin(blockZ * 0.00042) * 620.0
                + Math.cos((blockX + blockZ) * 0.00027) * 280.0;
        double warpZ = blockZ
                + Math.cos(blockX * 0.00042) * 620.0
                + Math.sin((blockX - blockZ) * 0.00027) * 280.0;

        double dist = Math.hypot(warpX, warpZ);
        if (dist < CENTRAL_RADIUS_BLOCKS) {
            return QINGYA;
        }

        // 以正北 (-Z) 为 0°，顺时针划分 8 个 45° 方位扇区
        double angleDeg = Math.toDegrees(Math.atan2(warpX, -warpZ));
        if (angleDeg < 0.0) {
            angleDeg += 360.0;
        }
        int sector = MathHelper.floor((angleDeg + 22.5) / 45.0) % 8;
        return switch (sector) {
            case 0 -> XUANSHUANG; // 正北
            case 1 -> CANGMING;   // 东北
            case 2 -> YOUHUANG;   // 正东
            case 3 -> YUNMENG;    // 东南
            case 4 -> QINGLIN;    // 正南
            case 5 -> DANXIA;     // 西南
            case 6 -> KUMAI;      // 正西
            default -> YOUWU;     // 西北
        };
    }

    /**
     * 判断该点在 3 万格以外的外海区域是否偏海洋（海洋频率大幅提高，但仍保留岛屿与远方大陆）。
     * 返回值 > 0 表示海洋下压权重，0 表示处于 2.6 万格以内的九州核心大陆。
     */
    public static double outerSeaBias(int blockX, int blockZ) {
        double dist = Math.hypot(blockX, blockZ);
        if (dist <= OUTER_SEA_START_BLOCKS) {
            return 0.0;
        }
        double t = MathHelper.clamp((dist - OUTER_SEA_START_BLOCKS) / 6000.0, 0.0, 1.0);
        // 远海区域叠加宏观岛屿/大陆起伏波：大多数海域下沉成海，但周期性浮现仙岛与海外大陆！
        double macroContinentWave = Math.sin(blockX * 0.00022 + 0.7) * Math.cos(blockZ * 0.00022 - 0.4)
                + 0.45 * Math.sin((blockX + blockZ) * 0.00065);
        // 若宏观波较高（> 0.55），允许海外大陆浮现；否则施加明显海洋倾向（+0.42）
        if (macroContinentWave > 0.58) {
            return 0.0;
        }
        return t * 0.42;
    }
}
