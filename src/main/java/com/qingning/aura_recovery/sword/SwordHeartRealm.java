package com.qingning.aura_recovery.sword;

/**
 * 剑心四境：剑修核心精神成长线，与大境界并行。
 */
public enum SwordHeartRealm {
    NONE("none", 0, 0.0F, 0xFF9AA7AD),
    GLIMPSE("glimpse", 100, 0.10F, 0xFF9DE6FF),
    FORMED("formed", 300, 0.22F, 0xFF7BE8C8),
    LUCID("lucid", 700, 0.36F, 0xFF8CD6FF),
    IMMACULATE("immaculate", 1400, 0.55F, 0xFFFFD878);

    private final String id;
    private final int requiredXp;
    private final float damageBonus;
    private final int color;

    SwordHeartRealm(String id, int requiredXp, float damageBonus, int color) {
        this.id = id;
        this.requiredXp = requiredXp;
        this.damageBonus = damageBonus;
        this.color = color;
    }

    public String id() {
        return id;
    }

    public int requiredXp() {
        return requiredXp;
    }

    public float damageBonus() {
        return damageBonus;
    }

    public int color() {
        return color;
    }

    public String translationKey() {
        return "sword.aura_recovery.realm." + id;
    }

    public String descKey() {
        return "sword.aura_recovery.realm." + id + ".desc";
    }

    public SwordHeartRealm next() {
        SwordHeartRealm[] vals = values();
        return ordinal() + 1 < vals.length ? vals[ordinal() + 1] : null;
    }

    public static SwordHeartRealm fromXp(int xp) {
        SwordHeartRealm best = NONE;
        for (SwordHeartRealm r : values()) {
            if (xp >= r.requiredXp) {
                best = r;
            }
        }
        return best;
    }
}
