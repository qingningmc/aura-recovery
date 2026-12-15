package com.qingning.aura_recovery.tea;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;

/**
 * 成品点茶数据：记录建盏釉色、茶末品种、击拂品相以及 16×16 自由手绘「茶百戏」画布。
 * <p>
 * 画布编码为长度 256 的字符序列，每字符对应一位调色板索引（'0' = 洁白雪沫底，'1'..'5' = 各类茶膏/金粉颜料）。
 */
public record WhiskedTeaData(String bowlId, String teaId, int quality, String artPixels) {

    public static final int ART_SIZE = 16;
    public static final int ART_LEN = ART_SIZE * ART_SIZE;
    public static final String BLANK_ART = "0".repeat(ART_LEN);

    /** 茶百戏颜料调色板（索引 0 为雪沫底色，1..5 为可手绘的茶膏/墨茶/金粉/花朱）。 */
    public static final int[] PALETTE_RGB = {
            0xF4EFE2, // 0: 洁白雪沫（底色 / 擦除）
            0x6E4826, // 1: 焙茶褐膏
            0x4A7E3E, // 2: 末茶青翠
            0x2B241E, // 3: 浓茶墨膏
            0xD9AE4E, // 4: 沉沙描金
            0xBA483E  // 5: 落花朱点
    };

    public static final String[] PALETTE_NAMES = {
            "雪沫擦",
            "茶膏褐",
            "抹茶青",
            "浓茶墨",
            "描金粉",
            "落花朱"
    };

    public static final WhiskedTeaData DEFAULT =
            new WhiskedTeaData(TeaBowlStyle.BLACK.id(), TeaVariety.BAMBOO_DEW.id(), 2, BLANK_ART);

    public static final Codec<WhiskedTeaData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("bowl").forGetter(WhiskedTeaData::bowlId),
            Codec.STRING.fieldOf("tea").forGetter(WhiskedTeaData::teaId),
            Codec.INT.fieldOf("quality").forGetter(WhiskedTeaData::quality),
            Codec.STRING.optionalFieldOf("art", BLANK_ART).forGetter(WhiskedTeaData::artPixels)
    ).apply(instance, WhiskedTeaData::new));

    public static final PacketCodec<ByteBuf, WhiskedTeaData> PACKET_CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, WhiskedTeaData::bowlId,
            PacketCodecs.STRING, WhiskedTeaData::teaId,
            PacketCodecs.VAR_INT, WhiskedTeaData::quality,
            PacketCodecs.STRING, WhiskedTeaData::artPixels,
            WhiskedTeaData::new
    );

    public WhiskedTeaData {
        bowlId = TeaBowlStyle.byId(bowlId).id();
        teaId = TeaVariety.byId(teaId).id();
        quality = Math.clamp(quality, 1, 3);
        artPixels = sanitizeArt(artPixels);
    }

    public static String sanitizeArt(String raw) {
        if (raw == null || raw.isEmpty()) {
            return BLANK_ART;
        }
        StringBuilder sb = new StringBuilder(ART_LEN);
        int maxIdx = PALETTE_RGB.length - 1;
        for (int i = 0; i < ART_LEN; i++) {
            char c = i < raw.length() ? raw.charAt(i) : '0';
            int v = c - '0';
            if (v < 0 || v > maxIdx) {
                v = 0;
            }
            sb.append((char) ('0' + v));
        }
        return sb.toString();
    }

    public TeaBowlStyle bowlStyle() {
        return TeaBowlStyle.byId(this.bowlId);
    }

    public TeaVariety teaVariety() {
        return TeaVariety.byId(this.teaId);
    }

    public int pixelAt(int x, int y) {
        if (x < 0 || x >= ART_SIZE || y < 0 || y >= ART_SIZE) {
            return 0;
        }
        int v = this.artPixels.charAt(y * ART_SIZE + x) - '0';
        return (v >= 0 && v < PALETTE_RGB.length) ? v : 0;
    }

    public boolean hasCustomArt() {
        for (int i = 0; i < ART_LEN; i++) {
            if (this.artPixels.charAt(i) != '0') {
                return true;
            }
        }
        return false;
    }

    /** 判断 16×16 网格坐标是否位于圆形建盏沫面之内。 */
    public static boolean isInsideCircle(int x, int y) {
        float dx = (x + 0.5F) - ART_SIZE / 2.0F;
        float dy = (y + 0.5F) - ART_SIZE / 2.0F;
        return dx * dx + dy * dy <= 7.55F * 7.55F;
    }

    public static int paletteRgb(int index) {
        if (index < 0 || index >= PALETTE_RGB.length) {
            return PALETTE_RGB[0];
        }
        return PALETTE_RGB[index];
    }

    public String qualityName() {
        return switch (this.quality) {
            case 3 -> "妙品";
            case 2 -> "上品";
            default -> "凡品";
        };
    }
}
