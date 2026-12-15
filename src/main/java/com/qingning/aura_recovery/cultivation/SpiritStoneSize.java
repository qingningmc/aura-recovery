package com.qingning.aura_recovery.cultivation;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.StringIdentifiable;

/**
 * 灵石规格/大小（对应三套手绘晶体造型）：
 * <ul>
 *   <li>{@link #SHARD}：灵石碎晶（吸收快，基础倍率 0.55×）</li>
 *   <li>{@link #STANDARD}：灵石（常规大小，基础倍率 1.0×）</li>
 *   <li>{@link #PRISM}：棱灵石（硕大棱晶，基础倍率 1.85×）</li>
 * </ul>
 */
public enum SpiritStoneSize implements StringIdentifiable {
    SHARD("shard", 0.55F, 24),
    STANDARD("standard", 1.0F, 40),
    PRISM("prism", 1.85F, 56);

    public static final Codec<SpiritStoneSize> CODEC = StringIdentifiable.createCodec(SpiritStoneSize::values);
    public static final PacketCodec<ByteBuf, SpiritStoneSize> PACKET_CODEC = PacketCodecs.indexed(
            i -> values()[Math.clamp(i, 0, values().length - 1)],
            Enum::ordinal
    );

    private final String id;
    private final float multiplier;
    private final int useDurationTicks;

    SpiritStoneSize(String id, float multiplier, int useDurationTicks) {
        this.id = id;
        this.multiplier = multiplier;
        this.useDurationTicks = useDurationTicks;
    }

    public String id() {
        return this.id;
    }

    @Override
    public String asString() {
        return this.id;
    }

    public float multiplier() {
        return this.multiplier;
    }

    public int useDurationTicks() {
        return this.useDurationTicks;
    }

    public String translationKey() {
        return "spirit_stone.size.aura_recovery." + this.id;
    }
}
