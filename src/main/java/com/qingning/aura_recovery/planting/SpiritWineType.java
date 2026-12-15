package com.qingning.aura_recovery.planting;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.StringIdentifiable;

/**
 * 五大修仙灵酿种类（由酿酒坛主料自动判定，无需穷举配方）：
 * <ul>
 *   <li>桃花醉：灵桃主酿，轻身迅捷、回气回血；</li>
 *   <li>青莲剑酒：清心兰/聚灵草主酿，剑修联动「酒剑仙」立涨剑势与锋芒；</li>
 *   <li>烈阳虎骨酒：赤炎芝/凝血草主酿，体修联动沸腾战意血气与刚猛力量；</li>
 *   <li>百草清心酿：玄甘草/雪莲主酿，涤荡负面状态、凝神清心；</li>
 *   <li>仙家琼浆：投入百年/千年灵草精酿而成的仙家佳酿，大幅增进灵气与修为！</li>
 * </ul>
 */
public enum SpiritWineType implements StringIdentifiable {
    PEACH_BLOSSOM("peach_blossom", 0xFFFF9EB8),
    AZURE_SWORD("azure_sword", 0xFF5AF2D6),
    BLAZING_TIGER("blazing_tiger", 0xFFFF7E47),
    CLEAR_HEART("clear_heart", 0xFF7BE8B2),
    IMMORTAL_NECTAR("immortal_nectar", 0xFFFFDC73);

    public static final Codec<SpiritWineType> CODEC = StringIdentifiable.createCodec(SpiritWineType::values);
    public static final PacketCodec<ByteBuf, SpiritWineType> PACKET_CODEC = PacketCodecs.indexed(
            i -> values()[Math.clamp(i, 0, values().length - 1)],
            Enum::ordinal
    );

    private final String id;
    private final int color;

    SpiritWineType(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public String id() {
        return id;
    }

    @Override
    public String asString() {
        return id;
    }

    public int color() {
        return color;
    }

    public int rgb() {
        return color & 0xFFFFFF;
    }

    public String translationKey() {
        return "planting.aura_recovery.wine." + id;
    }

    public String descKey() {
        return "planting.aura_recovery.wine." + id + ".desc";
    }

    public static SpiritWineType byId(String id) {
        if (id != null) {
            for (SpiritWineType t : values()) {
                if (t.id.equals(id)) {
                    return t;
                }
            }
        }
        return PEACH_BLOSSOM;
    }
}
