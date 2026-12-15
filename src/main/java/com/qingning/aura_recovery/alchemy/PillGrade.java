package com.qingning.aura_recovery.alchemy;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.StringIdentifiable;

/**
 * 丹药品阶（凡 / 灵 / 地 / 天 / 先天）：
 * 决定丹药效果倍率、名称颜色、丹纹图层（layer1）以及天阶以上灵韵附魔光泽。
 */
public enum PillGrade implements StringIdentifiable {
    MORTAL("mortal", 0xFFD8D6CC, 1.0F, false),
    SPIRIT("spirit", 0xFF56E0B8, 1.45F, false),
    EARTH("earth", 0xFFF4C553, 2.1F, false),
    HEAVEN("heaven", 0xFFC97BFF, 3.0F, true),
    INNATE("innate", 0xFFFFE57F, 4.2F, true);

    public static final Codec<PillGrade> CODEC = StringIdentifiable.createCodec(PillGrade::values);
    public static final PacketCodec<ByteBuf, PillGrade> PACKET_CODEC = PacketCodecs.indexed(
            i -> values()[Math.clamp(i, 0, values().length - 1)],
            Enum::ordinal
    );

    private final String id;
    private final int color;
    private final float potencyMultiplier;
    private final boolean hasGlint;

    PillGrade(String id, int color, float potencyMultiplier, boolean hasGlint) {
        this.id = id;
        this.color = color;
        this.potencyMultiplier = potencyMultiplier;
        this.hasGlint = hasGlint;
    }

    public String id() {
        return this.id;
    }

    @Override
    public String asString() {
        return this.id;
    }

    public int color() {
        return this.color;
    }

    public float potencyMultiplier() {
        return this.potencyMultiplier;
    }

    public boolean hasGlint() {
        return this.hasGlint;
    }

    public String translationKey() {
        return "pill.grade.aura_recovery." + this.id;
    }

    /**
     * 生存模式修真百艺（炼丹 / 制符 / 锻器 / 百工）统一的大境界品阶上限：
     * 凡人/炼体→凡品，炼气→灵品，筑基→地品，金丹→天品，元婴及以上→先天。
     */
    public static PillGrade capForStage(com.qingning.aura_recovery.cultivation.CultivationStage stage) {
        if (stage == null) {
            return MORTAL;
        }
        return switch (stage) {
            case MORTAL -> MORTAL;
            case QI_REFINING -> SPIRIT;
            case FOUNDATION_ESTABLISHMENT -> EARTH;
            case GOLDEN_CORE -> HEAVEN;
            default -> INNATE;
        };
    }

    /**
     * 根据炼丹炉综合评分换算品阶。
     */
    public static PillGrade fromScore(int score) {
        if (score >= 9) {
            return INNATE;
        }
        if (score >= 7) {
            return HEAVEN;
        }
        if (score >= 5) {
            return EARTH;
        }
        if (score >= 3) {
            return SPIRIT;
        }
        return MORTAL;
    }
}
