package com.qingning.aura_recovery.vase;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

/**
 * 三款插花器皿形制：决定瓶口高度、碰撞箱轮廓与界面题额。
 */
public enum FlowerVaseStyle implements StringIdentifiable {
    CELADON("celadon", "青瓷胆瓶", 10.2F / 16.0F),
    KINTSUGI("kintsugi", "金缮梅瓶", 11.2F / 16.0F),
    BAMBOO("bamboo", "玉节竹花筒", 9.6F / 16.0F);

    public static final Codec<FlowerVaseStyle> CODEC = StringIdentifiable.createCodec(FlowerVaseStyle::values);

    private final String id;
    private final String displayName;
    private final float mouthY;

    FlowerVaseStyle(String id, String displayName, float mouthY) {
        this.id = id;
        this.displayName = displayName;
        this.mouthY = mouthY;
    }

    public String id() {
        return this.id;
    }

    @Override
    public String asString() {
        return this.id;
    }

    public String displayName() {
        return this.displayName;
    }

    /** 瓶口液面/承枝高度（方块坐标 0..1）。 */
    public float mouthY() {
        return this.mouthY;
    }
}
