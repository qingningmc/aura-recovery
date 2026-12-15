package com.qingning.aura_recovery.formation;

import com.qingning.aura_recovery.cultivation.SpiritElement;

/**
 * 阵法大类（由地上闭合阵环的拓扑骨架 + 阵脚摆放灵石自动识别）。
 */
public enum FormationType {
    QI_GATHERING("qi_gathering", 0xFF56E0B8),
    PROTECTION("protection", 0xFF66C8FF),
    SLAYING("slaying", 0xFFFF6B57),
    TRAPPING("trapping", 0xFFF4C553);

    private final String id;
    private final int color;

    FormationType(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public String id() {
        return this.id;
    }

    public int color() {
        return this.color;
    }

    public String translationKey() {
        return "formation.type.aura_recovery." + this.id;
    }

    public static FormationType byId(String id) {
        if (id != null) {
            for (FormationType t : values()) {
                if (t.id.equals(id)) {
                    return t;
                }
            }
        }
        return QI_GATHERING;
    }

    public static FormationType inferFromNodes(int totalNodes, int fireGoldNodes, int waterDirtNodes,
                                               int woodNodes, int distinctElements, boolean doubleRing) {
        if (fireGoldNodes >= 2) {
            return SLAYING;
        }
        if (doubleRing || waterDirtNodes >= 2) {
            return PROTECTION;
        }
        if (distinctElements >= 3) {
            return TRAPPING;
        }
        if (woodNodes >= 1 || totalNodes == 0) {
            return QI_GATHERING;
        }
        return QI_GATHERING;
    }

    public int colorWithElement(SpiritElement el) {
        return el != null ? (0xFF000000 | (el.color() & 0xFFFFFF)) : this.color;
    }
}
