package com.qingning.aura_recovery.cultivation;

import com.qingning.aura_recovery.Aura_Recovery;

/**
 * 主修修仙大境界（凡人 → 炼气 → 筑基 → 金丹 → 元婴 → 分神 → 化神 → 合体 → 渡劫 → 大乘）。
 * <p>
 * 体修已彻底独立为平行肉身大道（见 {@link com.qingning.aura_recovery.body.BodyRealm}），不再占据主境界台阶；
 * 每个修真大境界内部统一细分为 {@link SubRealm}（前期 / 中期 / 后期 / 圆满），并设大小双重瓶颈。
 */
public enum CultivationStage {

    /** 凡人：尚未引气入体，可自由修体，需寻访古仙残碑悟道引气踏入炼气前期。 */
    MORTAL("mortal", 0.0, true, 0.0, 0.0),

    /** 炼气：初引天地灵气开辟气海，分前期/中期/后期/圆满。 */
    QI_REFINING("qi_refining", 0.0, true, 500.0, 8.0),

    /** 筑基：气海凝泉，开启识海维度与更广神识。 */
    FOUNDATION_ESTABLISHMENT("foundation_establishment", 600.0, true, 2000.0, 16.0),

    /** 金丹（占位）。 */
    GOLDEN_CORE("golden_core", 3000.0, false, 8000.0, 32.0),
    /** 元婴（占位）。 */
    NASCENT_SOUL("nascent_soul", 10000.0, false, 30000.0, 64.0),
    /** 分神（占位）。 */
    SPIRIT_SEPARATION("spirit_separation", 30000.0, false, 100000.0, 96.0),
    /** 化神（占位）。 */
    SPIRIT_TRANSFORMATION("spirit_transformation", 80000.0, false, 300000.0, 128.0),
    /** 合体（占位）。 */
    INTEGRATION("integration", 200000.0, false, 800000.0, 160.0),
    /** 渡劫（占位）。 */
    TRIBULATION("tribulation", 500000.0, false, 2000000.0, 192.0),
    /** 大乘（占位）。 */
    MAHAYANA("mahayana", 1200000.0, false, 5000000.0, 256.0);

    public static final double OVERFLOW_RATIO = 1.05;

    private final String id;
    private final double entryValue;
    private final boolean implemented;
    private final double maxQi;
    private final double shenShiRange;

    CultivationStage(String id, double entryValue, boolean implemented, double maxQi, double shenShiRange) {
        this.id = id;
        this.entryValue = entryValue;
        this.implemented = implemented;
        this.maxQi = maxQi;
        this.shenShiRange = shenShiRange;
    }

    public String id() {
        return this.id;
    }

    public double entryValue() {
        return this.entryValue;
    }

    public boolean implemented() {
        return this.implemented;
    }

    /** 本大境界满额目标值（即下一大境界门槛；大乘期则向上延展一段）。 */
    public double fullTargetValue() {
        if (this == MORTAL) {
            return 0.0;
        }
        return isLast() ? this.entryValue * 1.5 : this.next().entryValue();
    }

    /** 本大境界绝对修为上限。 */
    public double maxValue() {
        if (this == MORTAL) {
            return 0.0;
        }
        return fullTargetValue() * OVERFLOW_RATIO;
    }

    public double seaHeight() {
        return switch (this) {
            case MORTAL, QI_REFINING -> 0.0;
            case FOUNDATION_ESTABLISHMENT -> 8.0;
            case GOLDEN_CORE -> 12.0;
            case NASCENT_SOUL -> 16.0;
            case SPIRIT_SEPARATION -> 20.0;
            case SPIRIT_TRANSFORMATION -> 24.0;
            case INTEGRATION -> 28.0;
            case TRIBULATION -> 32.0;
            case MAHAYANA -> 40.0;
        };
    }

    public double maxQi() {
        return this.maxQi;
    }

    public double shenShiRange() {
        return this.shenShiRange;
    }

    public double seaRadius() {
        return switch (this) {
            case MORTAL, QI_REFINING -> 0.0;
            case FOUNDATION_ESTABLISHMENT -> 16.0;
            case GOLDEN_CORE -> 24.0;
            case NASCENT_SOUL -> 32.0;
            case SPIRIT_SEPARATION -> 48.0;
            case SPIRIT_TRANSFORMATION -> 64.0;
            case INTEGRATION -> 80.0;
            case TRIBULATION -> 96.0;
            case MAHAYANA -> 128.0;
        };
    }

    public String translationKey() {
        return "realm." + Aura_Recovery.MOD_ID + "." + this.id;
    }

    public CultivationStage next() {
        CultivationStage[] values = values();
        int next = ordinal() + 1;
        return next < values.length ? values[next] : this;
    }

    public boolean isLast() {
        return ordinal() == values().length - 1;
    }

    public static CultivationStage byId(String id) {
        if ("body_refining".equals(id)) {
            // 平滑兼容旧存档：原炼体主境界自动迁入炼气前期
            return QI_REFINING;
        }
        if (id != null) {
            for (CultivationStage stage : values()) {
                if (stage.id.equals(id)) {
                    return stage;
                }
            }
        }
        return MORTAL;
    }
}
