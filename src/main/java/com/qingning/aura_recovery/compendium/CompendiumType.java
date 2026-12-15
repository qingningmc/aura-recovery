package com.qingning.aura_recovery.compendium;

/**
 * 双书并立指导典籍类型：
 * <ul>
 *   <li>{@link #SEEKING_IMMORTALITY} —— <b>《寻仙复道》</b>：专载纯粹修行、境界破劫、功法周天、剑体大道与神识识海；</li>
 *   <li>{@link #IMMORTAL_CRAFTS} —— <b>《仙工开物》</b>：专载修真百艺（丹道、符箓、阵法、冶炼锻兵、雅器百工与灵植仙酿）及多方块逐层图解。</li>
 * </ul>
 */
public enum CompendiumType {
    SEEKING_IMMORTALITY("seeking_immortality", "screen.aura_recovery.compendium.seeking_title", 0xFF7BE8D8),
    IMMORTAL_CRAFTS("immortal_crafts", "screen.aura_recovery.compendium.crafts_title", 0xFFF2C86B);

    private final String id;
    private final String titleKey;
    private final int accentColor;

    CompendiumType(String id, String titleKey, int accentColor) {
        this.id = id;
        this.titleKey = titleKey;
        this.accentColor = accentColor;
    }

    public String id() {
        return this.id;
    }

    public String titleKey() {
        return this.titleKey;
    }

    public int accentColor() {
        return this.accentColor;
    }
}
