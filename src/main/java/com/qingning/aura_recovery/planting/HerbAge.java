package com.qingning.aura_recovery.planting;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.StringIdentifiable;

/**
 * 灵草年份四阶：
 * <ul>
 *   <li>凡株（WILD）：野外采摘或普通生长初阶；</li>
 *   <li>十年份（TEN_YEAR）：自然生长上限，入丹评分 +1，药浴药效 ×1.25；</li>
 *   <li>百年份（HUNDRED_YEAR）：需蕴灵沃土追肥 + 水土/灵气滋养突破，入丹评分 +2，药浴药效 ×1.6；</li>
 *   <li>千年份（THOUSAND_YEAR）：需高肥力沃土 + 聚灵阵灵脉蕴养突破，入丹评分 +4（助推天品/先天仙丹！），药浴药效 ×2.2！</li>
 * </ul>
 */
public enum HerbAge implements StringIdentifiable {
    WILD("wild", 0, 1.0F, 0xFFA8B8B0),
    TEN_YEAR("ten_year", 1, 1.25F, 0xFF7BE898),
    HUNDRED_YEAR("hundred_year", 2, 1.65F, 0xFF68D8FF),
    THOUSAND_YEAR("thousand_year", 4, 2.25F, 0xFFFFD86B);

    public static final Codec<HerbAge> CODEC = StringIdentifiable.createCodec(HerbAge::values);
    public static final PacketCodec<ByteBuf, HerbAge> PACKET_CODEC = PacketCodecs.indexed(
            i -> values()[Math.clamp(i, 0, values().length - 1)],
            Enum::ordinal
    );

    private final String id;
    private final int alchemyScoreBonus;
    private final float potencyMultiplier;
    private final int color;

    HerbAge(String id, int alchemyScoreBonus, float potencyMultiplier, int color) {
        this.id = id;
        this.alchemyScoreBonus = alchemyScoreBonus;
        this.potencyMultiplier = potencyMultiplier;
        this.color = color;
    }

    public String id() {
        return id;
    }

    @Override
    public String asString() {
        return id;
    }

    public int alchemyScoreBonus() {
        return alchemyScoreBonus;
    }

    public float potencyMultiplier() {
        return potencyMultiplier;
    }

    public int color() {
        return color;
    }

    public String translationKey() {
        return "planting.aura_recovery.herb_age." + id;
    }

    public static HerbAge fromTier(int tier) {
        HerbAge[] vals = values();
        return vals[Math.clamp(tier, 0, vals.length - 1)];
    }
}
