package com.qingning.aura_recovery.animation;

import net.minecraft.util.math.MathHelper;

/**
 * 关键帧过渡缓动曲线枚举（JSON 中按小写名称读写）。
 */
public enum EasingType {
    LINEAR("linear"),
    EASE_IN("ease_in"),
    EASE_OUT("ease_out"),
    EASE_IN_OUT("ease_in_out"),
    SNAP("snap");

    private final String id;

    EasingType(String id) {
        this.id = id;
    }

    public String id() {
        return this.id;
    }

    public float apply(float rawT) {
        float t = MathHelper.clamp(rawT, 0.0F, 1.0F);
        return switch (this) {
            case LINEAR -> t;
            case EASE_IN -> t * t * t;
            case EASE_OUT -> {
                float u = 1.0F - t;
                yield 1.0F - u * u * u;
            }
            case EASE_IN_OUT -> t < 0.5F
                    ? 4.0F * t * t * t
                    : 1.0F - (float) Math.pow(-2.0F * t + 2.0F, 3.0) / 2.0F;
            case SNAP -> t < 0.15F ? (t / 0.15F) * 0.85F : 0.85F + ((t - 0.15F) / 0.85F) * 0.15F;
        };
    }

    public static EasingType byId(String id) {
        if (id == null) {
            return EASE_IN_OUT;
        }
        for (EasingType e : values()) {
            if (e.id.equalsIgnoreCase(id)) {
                return e;
            }
        }
        return EASE_IN_OUT;
    }
}
