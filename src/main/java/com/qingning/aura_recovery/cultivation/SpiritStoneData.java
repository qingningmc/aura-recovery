package com.qingning.aura_recovery.cultivation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.qingning.aura_recovery.alchemy.PillGrade;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

/**
 * 通用灵石数据结构（三维度共同决定外观调色与灵根吸收倍率）：
 * <ol>
 *   <li>规格大小（{@link SpiritStoneSize}：碎晶 / 灵石 / 棱灵石）</li>
 *   <li>灵石品阶（{@link PillGrade}：凡品 → 先天）</li>
 *   <li>五行元素量（金/木/水/火/土各 0..100，全 0 表示无属性纯净灵石，可单属性也可多属性混元）</li>
 * </ol>
 */
public record SpiritStoneData(
        SpiritStoneSize size,
        PillGrade grade,
        int gold,
        int wood,
        int water,
        int fire,
        int dirt
) {

    /** 无属性纯净灵石的默认清透玉白色 RGB。 */
    public static final int PURE_COLOR = 0xE6F8F5;

    public static final SpiritStoneData PURE_DEFAULT = new SpiritStoneData(
            SpiritStoneSize.STANDARD, PillGrade.MORTAL, 0, 0, 0, 0, 0
    );

    public static final Codec<SpiritStoneData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            SpiritStoneSize.CODEC.optionalFieldOf("size", SpiritStoneSize.STANDARD).forGetter(SpiritStoneData::size),
            PillGrade.CODEC.optionalFieldOf("grade", PillGrade.MORTAL).forGetter(SpiritStoneData::grade),
            Codec.INT.optionalFieldOf("gold", 0).forGetter(SpiritStoneData::gold),
            Codec.INT.optionalFieldOf("wood", 0).forGetter(SpiritStoneData::wood),
            Codec.INT.optionalFieldOf("water", 0).forGetter(SpiritStoneData::water),
            Codec.INT.optionalFieldOf("fire", 0).forGetter(SpiritStoneData::fire),
            Codec.INT.optionalFieldOf("dirt", 0).forGetter(SpiritStoneData::dirt)
    ).apply(instance, SpiritStoneData::new));

    public static final PacketCodec<ByteBuf, SpiritStoneData> PACKET_CODEC = PacketCodec.tuple(
            SpiritStoneSize.PACKET_CODEC, SpiritStoneData::size,
            PillGrade.PACKET_CODEC, SpiritStoneData::grade,
            PacketCodecs.VAR_INT, SpiritStoneData::gold,
            PacketCodecs.VAR_INT, SpiritStoneData::wood,
            PacketCodecs.VAR_INT, SpiritStoneData::water,
            PacketCodecs.VAR_INT, SpiritStoneData::fire,
            PacketCodecs.VAR_INT, SpiritStoneData::dirt,
            SpiritStoneData::new
    );

    public SpiritStoneData {
        size = size == null ? SpiritStoneSize.STANDARD : size;
        grade = grade == null ? PillGrade.MORTAL : grade;
        gold = Math.clamp(gold, 0, 100);
        wood = Math.clamp(wood, 0, 100);
        water = Math.clamp(water, 0, 100);
        fire = Math.clamp(fire, 0, 100);
        dirt = Math.clamp(dirt, 0, 100);
    }

    public static SpiritStoneData singleElement(SpiritStoneSize size, PillGrade grade, @Nullable SpiritElement el, int amount) {
        if (el == null || amount <= 0) {
            return new SpiritStoneData(size, grade, 0, 0, 0, 0, 0);
        }
        return switch (el) {
            case GOLD -> new SpiritStoneData(size, grade, amount, 0, 0, 0, 0);
            case WOOD -> new SpiritStoneData(size, grade, 0, amount, 0, 0, 0);
            case WATER -> new SpiritStoneData(size, grade, 0, 0, amount, 0, 0);
            case FIRE -> new SpiritStoneData(size, grade, 0, 0, 0, amount, 0);
            case DIRT -> new SpiritStoneData(size, grade, 0, 0, 0, 0, amount);
            default -> new SpiritStoneData(size, grade, 0, 0, 0, 0, 0);
        };
    }

    public int amountOf(SpiritElement el) {
        return switch (el) {
            case GOLD -> this.gold;
            case WOOD -> this.wood;
            case WATER -> this.water;
            case FIRE -> this.fire;
            case DIRT -> this.dirt;
            default -> 0;
        };
    }

    public int totalElementAmount() {
        return this.gold + this.wood + this.water + this.fire + this.dirt;
    }

    public boolean isPure() {
        return totalElementAmount() == 0;
    }

    public int elementMask() {
        int mask = 0;
        for (SpiritElement el : SpiritElement.values()) {
            if (amountOf(el) >= 15) {
                mask |= el.bit();
            }
        }
        return mask;
    }

    public @Nullable SpiritElement dominantElement() {
        SpiritElement best = null;
        int bestVal = 0;
        for (SpiritElement el : SpiritElement.values()) {
            int v = amountOf(el);
            if (v > bestVal) {
                bestVal = v;
                best = el;
            }
        }
        return best;
    }

    /**
     * 按五行元素量加权混合出最终 RGB 调色（无属性则返回清透玉白色）。
     */
    public int blendColor() {
        int total = totalElementAmount();
        if (total <= 0) {
            return PURE_COLOR;
        }
        double r = 0, g = 0, b = 0;
        for (SpiritElement el : SpiritElement.values()) {
            int w = amountOf(el);
            if (w > 0) {
                int c = el.color();
                r += ((c >> 16) & 0xFF) * w;
                g += ((c >> 8) & 0xFF) * w;
                b += (c & 0xFF) * w;
            }
        }
        int rr = Math.clamp((int) Math.round(r / total), 0, 255);
        int gg = Math.clamp((int) Math.round(g / total), 0, 255);
        int bb = Math.clamp((int) Math.round(b / total), 0, 255);
        return (rr << 16) | (gg << 8) | bb;
    }

    /**
     * 计算某位修士（灵根掩码 + 灵根品阶）吸收这块灵石时的【元素共鸣倍率】：
     * <ul>
     *   <li>无属性纯净灵石：人人平稳吸收（1.0×）；</li>
     *   <li>元素量与修士灵根完全契合：享受完整灵根共鸣倍率；</li>
     *   <li>多元素灵石按契合元素占比线性插值；完全不契合则略微折损（0.85×）。</li>
     * </ul>
     */
    public double resonanceMultiplier(int rootMask, SpiritRootGrade rootGrade) {
        int total = totalElementAmount();
        if (total <= 0) {
            return 1.0;
        }
        int matched = 0;
        for (SpiritElement el : SpiritElement.values()) {
            if (SpiritElement.hasRoot(rootMask, el)) {
                matched += amountOf(el);
            }
        }
        if (matched <= 0) {
            return 0.85;
        }
        double matchRatio = (double) matched / total;
        return 1.0 + matchRatio * (rootGrade.matchingMultiplier() - 1.0);
    }

    /**
     * 综合吸收总倍率 = 大小规格倍率 × 灵石品阶倍率 × 元素灵根共鸣倍率。
     */
    public double totalAbsorptionMultiplier(int rootMask, SpiritRootGrade rootGrade) {
        return this.size.multiplier() * this.grade.potencyMultiplier() * resonanceMultiplier(rootMask, rootGrade);
    }

    /**
     * 模型选择键（供 1.21.11 items/spirit_stone.json 的 minecraft:select 匹配不同大小与品阶光晕）。
     */
    public String modelVariantKey() {
        return this.size.id() + "_" + this.grade.id();
    }

    /**
     * 按区块坐标确定该区块的主导灵脉元素（可为 null 表示纯净无属性灵脉）。
     * 用于统一通用灵石矿、灵石母岩、3 阶段灵石晶体的视觉染色与挖掘掉落属性。
     */
    public static @Nullable SpiritElement chunkDominantElement(BlockPos pos) {
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        long h = ((long) cx * 341873128712L) ^ ((long) cz * 132897987541L);
        int bucket = Math.floorMod((int) (h ^ (h >>> 16)), 6);
        if (bucket == 5) {
            return null; // 约 1/6 区块为纯净无属性灵脉
        }
        return SpiritElement.FIVE_ELEMENTS[bucket];
    }

    /**
     * 获取某方块坐标对应区块灵脉的渲染 RGB 颜色（供方块染色器使用）。
     */
    public static int chunkAuraColor(@Nullable BlockPos pos) {
        if (pos == null) {
            return PURE_COLOR;
        }
        SpiritElement el = chunkDominantElement(pos);
        return el == null ? PURE_COLOR : (el.color() & 0xFFFFFF);
    }

    /**
     * 按区块位置与离散量化档位（0 / 50 / 100）生成一块通用灵石：
     * 量化后同规格、同品阶、同属性组合的灵石可完美堆叠成 64 组，绝不爆背包！
     */
    public static SpiritStoneData rollRandom(World world, BlockPos pos, Random random, SpiritStoneSize size) {
        // 品阶权重：凡 50% / 灵 30% / 地 13% / 天 5% / 先天 2%
        int gRoll = random.nextInt(100);
        PillGrade grade = gRoll < 50 ? PillGrade.MORTAL
                : (gRoll < 80 ? PillGrade.SPIRIT
                : (gRoll < 93 ? PillGrade.EARTH
                : (gRoll < 98 ? PillGrade.HEAVEN : PillGrade.INNATE)));

        SpiritElement chunkEl = chunkDominantElement(pos);
        int eRoll = random.nextInt(100);
        // 纯净区块或 20% 随机：无属性纯净灵石
        if (chunkEl == null || eRoll < 20) {
            return new SpiritStoneData(size, grade, 0, 0, 0, 0, 0);
        }
        // 55% 纯单属性（量化为 100）
        if (eRoll < 75) {
            return singleElement(size, grade, chunkEl, 100);
        }
        // 25% 均衡双属性混元（量化为 50 + 50，方便堆叠）
        SpiritElement[] all = SpiritElement.FIVE_ELEMENTS;
        SpiritElement secondary = all[(chunkEl.ordinal() + 1) % all.length];
        int g = (chunkEl == SpiritElement.GOLD ? 50 : 0) + (secondary == SpiritElement.GOLD ? 50 : 0);
        int w = (chunkEl == SpiritElement.WOOD ? 50 : 0) + (secondary == SpiritElement.WOOD ? 50 : 0);
        int wa = (chunkEl == SpiritElement.WATER ? 50 : 0) + (secondary == SpiritElement.WATER ? 50 : 0);
        int f = (chunkEl == SpiritElement.FIRE ? 50 : 0) + (secondary == SpiritElement.FIRE ? 50 : 0);
        int d = (chunkEl == SpiritElement.DIRT ? 50 : 0) + (secondary == SpiritElement.DIRT ? 50 : 0);
        return new SpiritStoneData(size, grade, g, w, wa, f, d);
    }
}
