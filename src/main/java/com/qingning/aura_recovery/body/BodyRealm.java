package com.qingning.aura_recovery.body;

/**
 * 体修肉身六境（与剑修剑心对偶，独立于炼体/炼气大境界之外持续成长）。
 */
public enum BodyRealm {
    MORTAL("mortal", 0, 0.0F, 0, 0xFF9AA7AD),
    IRON_SKIN("iron_skin", 120, 2.5F, 0, 0xFFB89E82),
    BONE_RESONANCE("bone_resonance", 320, 5.0F, 1, 0xFFD9B277),
    MARROW_WASH("marrow_wash", 680, 8.0F, 2, 0xFFE88868),
    INDESTRUCTIBLE("indestructible", 1250, 11.5F, 3, 0xFFFFC95E),
    BODY_SAINT("body_saint", 2200, 16.0F, 4, 0xFFFFEA94);

    private final String id;
    private final int requiredXp;
    private final float bareHandBonus;
    private final int shatterTier;
    private final int color;

    BodyRealm(String id, int requiredXp, float bareHandBonus, int shatterTier, int color) {
        this.id = id;
        this.requiredXp = requiredXp;
        this.bareHandBonus = bareHandBonus;
        this.shatterTier = shatterTier;
        this.color = color;
    }

    public String id() {
        return id;
    }

    public int requiredXp() {
        return requiredXp;
    }

    /** 仅在空手近战时触发的体修重拳附加伤害（不叠加到飞剑/远程/法宝技能）。 */
    public float bareHandBonus() {
        return bareHandBonus;
    }

    /** 开山拳破坏档位：0=未解锁，1=1×2×2，2=3×3×2，3=3×3×4，4=5×5×5。 */
    public int shatterTier() {
        return shatterTier;
    }

    public int color() {
        return color;
    }

    public int rgb() {
        return color & 0xFFFFFF;
    }

    public String translationKey() {
        return "body.aura_recovery.realm." + id;
    }

    public String descKey() {
        return "body.aura_recovery.realm." + id + ".desc";
    }

    public BodyRealm next() {
        BodyRealm[] vals = values();
        return ordinal() + 1 < vals.length ? vals[ordinal() + 1] : null;
    }

    public static BodyRealm fromXp(int xp) {
        BodyRealm best = MORTAL;
        for (BodyRealm r : values()) {
            if (xp >= r.requiredXp) {
                best = r;
            }
        }
        return best;
    }
}
