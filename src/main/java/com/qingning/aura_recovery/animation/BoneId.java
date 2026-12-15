package com.qingning.aura_recovery.animation;

/**
 * 11 节「黄金多关节人形骨架」+ 2 处独立手持物挂点枚举：
 * <ul>
 *   <li>父子层级：{@code PELVIS → CHEST → HEAD / UPPER_ARM → FOREARM → HAND_ITEM}，{@code PELVIS → THIGH → SHIN}；</li>
 *   <li>同一套骨骼定义由玩家、陆青崖剑傀、未来所有人形 NPC/Boss 以及后续「演武动作调整器」完全共享。</li>
 * </ul>
 */
public enum BoneId {
    PELVIS("pelvis", null),
    CHEST("chest", PELVIS),
    HEAD("head", CHEST),
    RIGHT_UPPER_ARM("right_upper_arm", CHEST),
    RIGHT_FOREARM("right_forearm", RIGHT_UPPER_ARM),
    RIGHT_HAND_ITEM("right_hand_item", RIGHT_FOREARM),
    LEFT_UPPER_ARM("left_upper_arm", CHEST),
    LEFT_FOREARM("left_forearm", LEFT_UPPER_ARM),
    LEFT_HAND_ITEM("left_hand_item", LEFT_FOREARM),
    RIGHT_THIGH("right_thigh", PELVIS),
    RIGHT_SHIN("right_shin", RIGHT_THIGH),
    LEFT_THIGH("left_thigh", PELVIS),
    LEFT_SHIN("left_shin", LEFT_THIGH);

    private final String id;
    private final BoneId parent;

    BoneId(String id, BoneId parent) {
        this.id = id;
        this.parent = parent;
    }

    public String id() {
        return this.id;
    }

    public BoneId parent() {
        return this.parent;
    }

    /** 返回左右镜像对应的骨骼（用于后续动作调整器一键镜像）。 */
    public BoneId mirrored() {
        return switch (this) {
            case RIGHT_UPPER_ARM -> LEFT_UPPER_ARM;
            case LEFT_UPPER_ARM -> RIGHT_UPPER_ARM;
            case RIGHT_FOREARM -> LEFT_FOREARM;
            case LEFT_FOREARM -> RIGHT_FOREARM;
            case RIGHT_HAND_ITEM -> LEFT_HAND_ITEM;
            case LEFT_HAND_ITEM -> RIGHT_HAND_ITEM;
            case RIGHT_THIGH -> LEFT_THIGH;
            case LEFT_THIGH -> RIGHT_THIGH;
            case RIGHT_SHIN -> LEFT_SHIN;
            case LEFT_SHIN -> RIGHT_SHIN;
            default -> this;
        };
    }

    public static BoneId byId(String id) {
        for (BoneId b : values()) {
            if (b.id.equals(id)) {
                return b;
            }
        }
        return null;
    }
}
