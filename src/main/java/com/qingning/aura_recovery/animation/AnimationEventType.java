package com.qingning.aura_recovery.animation;

/**
 * 关键帧事件标记枚举（序列化为 JSON {@code events} 数组，在播放经过该帧时实时触发音效/粒子或供战斗判定读取）。
 */
public enum AnimationEventType {
    SOUND_SWORD_SWING("sound_sword_swing", "挥剑声"),
    SOUND_SWORD_CHIME("sound_sword_chime", "剑鸣声"),
    SOUND_HEAVY_IMPACT("sound_heavy_impact", "重击声"),
    PARTICLE_SWORD_ARC("particle_sword_arc", "剑弧光"),
    PARTICLE_AURA_BURST("particle_aura_burst", "灵气爆"),
    COMBAT_HIT_WINDOW("combat_hit_window", "判定帧"),
    PARRY_WINDOW("parry_window", "弹反窗");

    private final String id;
    private final String cnName;

    AnimationEventType(String id, String cnName) {
        this.id = id;
        this.cnName = cnName;
    }

    public String id() {
        return this.id;
    }

    public String cnName() {
        return this.cnName;
    }

    public static AnimationEventType byId(String id) {
        if (id == null) {
            return null;
        }
        for (AnimationEventType t : values()) {
            if (t.id.equalsIgnoreCase(id)) {
                return t;
            }
        }
        return null;
    }
}
