package com.qingning.aura_recovery.block.custom;

import net.minecraft.util.StringIdentifiable;

/**
 * 桌面四象限可自由混搭的功能与书斋小摆件类型：
 * <ul>
 *   <li>{@link #NONE}：该象限空置；</li>
 *   <li>{@link #BRUSH_INKSTONE}：【笔砚】（开启静案画符）；</li>
 *   <li>{@link #CARVING_KIT}：【刻刀架】（开启百工造物）；</li>
 *   <li>{@link #DESK_INCENSE}：【小香炉】（点燃/熄灭袅袅檀香，凝神静气）；</li>
 *   <li>{@link #TEA_CUP}：【茶盏】（热气微袅，右键浅酌回春）；</li>
 *   <li>{@link #SCROLL_STACK}：【书卷】（案头竹帛卷轴，右键展卷翻阅）。</li>
 * </ul>
 */
public enum TabletopOrnamentType implements StringIdentifiable {
    NONE("none"),
    BRUSH_INKSTONE("brush_inkstone"),
    CARVING_KIT("carving_kit"),
    DESK_INCENSE("desk_incense"),
    TEA_CUP("tea_cup"),
    SCROLL_STACK("scroll_stack");

    private final String id;

    TabletopOrnamentType(String id) {
        this.id = id;
    }

    public String id() {
        return this.id;
    }

    @Override
    public String asString() {
        return this.id;
    }
}
