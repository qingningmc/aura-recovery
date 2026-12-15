package com.qingning.aura_recovery.block.custom;

import net.minecraft.util.StringIdentifiable;

/**
 * 竖向连接部位（供连接柱子、连接粉墙等古建方块共用）：
 * <ul>
 *   <li>{@link #SINGLE}：上下均未连接同类方块（同时带顶和底）</li>
 *   <li>{@link #BOTTOM}：仅上方连接同类方块（带底座/墙脚阴影）</li>
 *   <li>{@link #MIDDLE}：上下均连接同类方块（纯净中段，无接缝）</li>
 *   <li>{@link #TOP}：仅下方连接同类方块（带柱头/檐下阴影）</li>
 * </ul>
 */
public enum VerticalPart implements StringIdentifiable {
    SINGLE("single"),
    BOTTOM("bottom"),
    MIDDLE("middle"),
    TOP("top");

    private final String name;

    VerticalPart(String name) {
        this.name = name;
    }

    @Override
    public String asString() {
        return this.name;
    }

    public static VerticalPart compute(boolean connectedAbove, boolean connectedBelow) {
        if (connectedAbove && connectedBelow) {
            return MIDDLE;
        }
        if (connectedAbove) {
            return BOTTOM;
        }
        if (connectedBelow) {
            return TOP;
        }
        return SINGLE;
    }
}
