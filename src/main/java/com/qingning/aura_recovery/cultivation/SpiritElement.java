package com.qingning.aura_recovery.cultivation;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.util.math.random.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 八灵根体系（五行：金木水火土 + 亲和变异：风雷冰）及其数值规则：
 * <ul>
 *   <li>吸收与自身灵根对应属性的灵石，效率提升（受独立灵根品阶加成）；</li>
 *   <li>每多出 1 条灵根，下次突破消耗的灵气增加 120%（×(1 + 1.2 * (n - 1))）；</li>
 *   <li>每多出 1 条灵根，吸收灵石获得的灵气减少 10%（×(1 - 0.1 * (n - 1))）；</li>
 *   <li>每多出 1 条灵根，灵气存量上限增加 20%（×(1 + 0.2 * (n - 1))）。</li>
 * </ul>
 */
public enum SpiritElement {
    GOLD("gold", 0, 0xFFD24A, "金"),
    WOOD("wood", 1, 0x4CE07A, "木"),
    WATER("water", 2, 0x38D8FF, "水"),
    FIRE("fire", 3, 0xFF6A2B, "火"),
    DIRT("dirt", 4, 0xD49B4B, "土"),
    WIND("wind", 5, 0x66F0C2, "风"),
    LIGHTNING("lightning", 6, 0xB870FF, "雷"),
    ICE("ice", 7, 0x7CE8FF, "冰");

    /** 基础五行元素数组（供灵石、符墨、器物等五行系统复用）。 */
    public static final SpiritElement[] FIVE_ELEMENTS = {GOLD, WOOD, WATER, FIRE, DIRT};

    /** 对应属性灵石的吸收效率倍率。 */
    public static final double MATCHING_STONE_MULTIPLIER = 1.5;

    /** 每多 1 条灵根，突破消耗灵气增加的比例（+120%）。 */
    public static final double EXTRA_ROOT_BREAKTHROUGH_QI_PENALTY = 1.20;

    /** 每多 1 条灵根，吸收灵石获得灵气减少的比例（-10%）。 */
    public static final double EXTRA_ROOT_STONE_QI_PENALTY = 0.10;

    /** 每多 1 条灵根，灵气存量上限增加的比例（+20%，多灵根法力池更深厚）。 */
    public static final double EXTRA_ROOT_QI_CAPACITY_BONUS = 0.20;

    /** 单灵根突破时的基础灵气消耗占本境界灵气上限的比例。 */
    public static final double BASE_BREAKTHROUGH_QI_RATIO = 0.15;

    public static final int ALL_MASK = (1 << 8) - 1;
    public static final int FIVE_ELEMENTS_MASK = (1 << 5) - 1;

    private final String id;
    private final int index;
    private final int color;
    private final String glyph;

    SpiritElement(String id, int index, int color, String glyph) {
        this.id = id;
        this.index = index;
        this.color = color;
        this.glyph = glyph;
    }

    public String id() {
        return this.id;
    }

    public int bit() {
        return 1 << this.index;
    }

    public int color() {
        return this.color;
    }

    public String glyph() {
        return this.glyph;
    }

    public String translationKey() {
        return "spirit_root." + Aura_Recovery.MOD_ID + "." + this.id;
    }

    public static boolean hasRoot(int mask, @org.jspecify.annotations.Nullable SpiritElement element) {
        return element != null && (mask & element.bit()) != 0;
    }

    public static int count(int mask) {
        return Integer.bitCount(mask & ALL_MASK);
    }

    public boolean isMutated() {
        return this.index >= 5;
    }

    public static List<SpiritElement> fromMask(int mask) {
        List<SpiritElement> list = new ArrayList<>(8);
        for (SpiritElement element : values()) {
            if (hasRoot(mask, element)) {
                list.add(element);
            }
        }
        return list;
    }

    /**
     * 按修仙品阶权重随机觉醒基础五行灵根（单 8%、双 22%、三 35%、四 25%、五 10%），
     * 再按天然意象亲和判定随机异变（可替换原五行位，亦可衍生并存至 6~8 灵根）：
     * <ul>
     *   <li>含水 → 18% 概率异变/衍生为冰；</li>
     *   <li>含木 → 18% 概率异变/衍生为风；</li>
     *   <li>含金 → 18% 概率异变/衍生为雷。</li>
     * </ul>
     */
    public static int rollRandomMask(Random random) {
        int roll = random.nextInt(100);
        int count;
        if (roll < 8) {
            count = 1;
        } else if (roll < 30) {
            count = 2;
        } else if (roll < 65) {
            count = 3;
        } else if (roll < 90) {
            count = 4;
        } else {
            count = 5;
        }
        List<SpiritElement> pool = new ArrayList<>(List.of(FIVE_ELEMENTS));
        for (int i = pool.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Collections.swap(pool, i, j);
        }
        int mask = 0;
        for (int i = 0; i < count; i++) {
            mask |= pool.get(i).bit();
        }
        mask = applyAffinityMutation(random, mask, WATER, ICE);
        mask = applyAffinityMutation(random, mask, WOOD, WIND);
        mask = applyAffinityMutation(random, mask, GOLD, LIGHTNING);
        return mask;
    }

    private static int applyAffinityMutation(Random random, int mask, SpiritElement base, SpiritElement mutated) {
        if ((mask & base.bit()) != 0 && random.nextInt(100) < 18) {
            mask |= mutated.bit();
            // 一半概率由原五行异变替代，一半概率衍生并存
            if (random.nextBoolean()) {
                mask &= ~base.bit();
            }
        }
        return mask;
    }

    /** 对应属性灵石吸收倍率（结合独立灵根品阶；不匹配为 1.0）。 */
    public static double stoneMatchingMultiplier(int mask, SpiritElement stone, SpiritRootGrade grade) {
        return hasRoot(mask, stone) ? grade.matchingMultiplier() : 1.0;
    }

    /** 兼容旧调用：默认按灵品计算匹配倍率。 */
    public static double stoneMatchingMultiplier(int mask, SpiritElement stone) {
        return stoneMatchingMultiplier(mask, stone, SpiritRootGrade.SPIRIT);
    }

    /** 多灵根灵气存量上限倍率：每多 1 条灵根增加 20%（1 灵根 100% → 5 灵根 180%）。 */
    public static double qiCapacityMultiplier(int mask) {
        int extra = Math.max(0, count(mask) - 1);
        return 1.0 + EXTRA_ROOT_QI_CAPACITY_BONUS * extra;
    }

    /** 多灵根吸收灵石灵气倍率：每多 1 条灵根减少 10%。 */
    public static double stoneQiRootMultiplier(int mask) {
        int extra = Math.max(0, count(mask) - 1);
        return Math.max(0.1, 1.0 - EXTRA_ROOT_STONE_QI_PENALTY * extra);
    }

    /** 多灵根突破灵气消耗倍率：每多 1 条灵根增加 120%。 */
    public static double breakthroughQiMultiplier(int mask) {
        int extra = Math.max(0, count(mask) - 1);
        return 1.0 + EXTRA_ROOT_BREAKTHROUGH_QI_PENALTY * extra;
    }

    /** 当前境界突破到下一大境界所需消耗的灵气（凡人期无灵海，返回 0）。 */
    public static double breakthroughQiCost(CultivationStage stage, int mask) {
        if (stage == CultivationStage.MORTAL || stage.isLast()) {
            return 0.0;
        }
        double baseCost = stage.maxQi() * BASE_BREAKTHROUGH_QI_RATIO;
        return baseCost * breakthroughQiMultiplier(mask);
    }

    /** 仅描述元素数量（单灵根 ～ 八灵根/混元灵根），不再把单灵根等同于天灵根。 */
    public static String countTranslationKey(int mask) {
        return switch (count(mask)) {
            case 1 -> "spirit_root.count.aura_recovery.single";
            case 2 -> "spirit_root.count.aura_recovery.double";
            case 3 -> "spirit_root.count.aura_recovery.triple";
            case 4 -> "spirit_root.count.aura_recovery.quad";
            case 5 -> "spirit_root.count.aura_recovery.five";
            case 6 -> "spirit_root.count.aura_recovery.six";
            case 7 -> "spirit_root.count.aura_recovery.seven";
            case 8 -> "spirit_root.count.aura_recovery.eight";
            default -> "spirit_root.count.aura_recovery.none";
        };
    }
}
