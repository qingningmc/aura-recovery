package com.qingning.aura_recovery.artifact;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;

/**
 * 赤热灵胚的炼制中间态数据（《仙工开物 · 铸造法》）：
 * <ul>
 *   <li>三段塑形（锋 {@code tipShape} / 脊 {@code bodyShape} / 柄 {@code hiltShape}，各 0..4）+ 宽窄倾向 {@code widthBias}（-4..+4）决定成品武器；</li>
 *   <li>余温 {@code temperature}（0..100）控制可塑性与金属炽热光色，冷却后可丢回岩浆灵池「回炉复热 + 百炼折叠」；</li>
 *   <li>百炼折数 {@code folds}（0..3）每多一折提高纯度上限并洗去杂质，助力冲击天品与先天灵兵！</li>
 * </ul>
 */
public record HotBlankData(
        int materialTier,
        PillGrade stoneGrade,
        String elementId,
        int purity,
        int hits,
        int tipShape,
        int bodyShape,
        int hiltShape,
        int widthBias,
        int temperature,
        int folds
) {

    public static final int REQUIRED_HITS = 5;
    public static final int MAX_ZONE_SHAPE = 4;
    public static final int MAX_FOLDS = 3;
    public static final int MIN_FORGE_TEMP = 15;

    public static final HotBlankData DEFAULT = new HotBlankData(1, PillGrade.MORTAL, "", 20, 0, 0, 0, 0, 0, 100, 0);

    public HotBlankData(int materialTier, PillGrade stoneGrade, String elementId, int purity, int hits) {
        this(materialTier, stoneGrade, elementId, purity, hits, 0, 0, 0, 0, 100, 0);
    }

    public static final Codec<HotBlankData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("material_tier", 1).forGetter(HotBlankData::materialTier),
            PillGrade.CODEC.optionalFieldOf("stone_grade", PillGrade.MORTAL).forGetter(HotBlankData::stoneGrade),
            Codec.STRING.optionalFieldOf("element", "").forGetter(HotBlankData::elementId),
            Codec.INT.optionalFieldOf("purity", 20).forGetter(HotBlankData::purity),
            Codec.INT.optionalFieldOf("hits", 0).forGetter(HotBlankData::hits),
            Codec.INT.optionalFieldOf("tip_shape", 0).forGetter(HotBlankData::tipShape),
            Codec.INT.optionalFieldOf("body_shape", 0).forGetter(HotBlankData::bodyShape),
            Codec.INT.optionalFieldOf("hilt_shape", 0).forGetter(HotBlankData::hiltShape),
            Codec.INT.optionalFieldOf("width_bias", 0).forGetter(HotBlankData::widthBias),
            Codec.INT.optionalFieldOf("temperature", 100).forGetter(HotBlankData::temperature),
            Codec.INT.optionalFieldOf("folds", 0).forGetter(HotBlankData::folds)
    ).apply(instance, HotBlankData::new));

    public static final PacketCodec<ByteBuf, HotBlankData> PACKET_CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, HotBlankData::materialTier,
            PillGrade.PACKET_CODEC, HotBlankData::stoneGrade,
            PacketCodecs.STRING, HotBlankData::elementId,
            PacketCodecs.VAR_INT, HotBlankData::purity,
            PacketCodecs.VAR_INT, HotBlankData::hits,
            PacketCodecs.VAR_INT, HotBlankData::tipShape,
            PacketCodecs.VAR_INT, HotBlankData::bodyShape,
            PacketCodecs.VAR_INT, HotBlankData::hiltShape,
            PacketCodecs.VAR_INT, HotBlankData::widthBias,
            PacketCodecs.VAR_INT, HotBlankData::temperature,
            PacketCodecs.VAR_INT, HotBlankData::folds,
            HotBlankData::new
    );

    public HotBlankData {
        materialTier = Math.clamp(materialTier, 1, 4);
        stoneGrade = stoneGrade == null ? PillGrade.MORTAL : stoneGrade;
        elementId = elementId == null ? "" : elementId;
        folds = Math.clamp(folds, 0, MAX_FOLDS);
        purity = Math.clamp(purity, 0, 100);
        hits = Math.clamp(hits, 0, 24);
        tipShape = Math.clamp(tipShape, 0, MAX_ZONE_SHAPE);
        bodyShape = Math.clamp(bodyShape, 0, MAX_ZONE_SHAPE);
        hiltShape = Math.clamp(hiltShape, 0, MAX_ZONE_SHAPE);
        widthBias = Math.clamp(widthBias, -4, 4);
        temperature = Math.clamp(temperature, 0, 100);
    }

    public int purityCap() {
        return Math.min(100, 82 + this.folds * 6);
    }

    public boolean isTooCold() {
        return this.temperature < MIN_FORGE_TEMP;
    }

    public boolean isReadyToQuench() {
        return ForgingWeaponType.matchExact(this) != null;
    }

    /**
     * 敲击达到 6 锤及以上却仍未落入任何兵器配方区间时，判定为「塑形偏差/敲废」，
     * 强行淬水会崩裂成废铁，丢回岩浆灵池则可「回炉重铸」清空三段形态！
     */
    public boolean isMalformed() {
        return this.hits >= 6 && ForgingWeaponType.matchExact(this) == null;
    }

    public HotBlankData afterZoneHammerHit(int zone, boolean heavy, boolean hitHotspot, int basePurityGain) {
        int nextTip = this.tipShape;
        int nextBody = this.bodyShape;
        int nextHilt = this.hiltShape;
        if (zone == 0) nextTip = Math.min(MAX_ZONE_SHAPE, nextTip + 1);
        else if (zone == 1) nextBody = Math.min(MAX_ZONE_SHAPE, nextBody + 1);
        else nextHilt = Math.min(MAX_ZONE_SHAPE, nextHilt + 1);

        int nextWidth = Math.clamp(this.widthBias + (heavy ? 1 : -1), -4, 4);
        int gain = hitHotspot ? basePurityGain * 2 : basePurityGain;
        if (this.temperature < 40) {
            gain = Math.max(2, gain / 2);
        }
        int nextPurity = Math.min(purityCap(), this.purity + gain);
        int nextTemp = Math.max(0, this.temperature - (heavy ? 10 : 6));
        return new HotBlankData(
                this.materialTier, this.stoneGrade, this.elementId,
                nextPurity, this.hits + 1,
                nextTip, nextBody, nextHilt, nextWidth,
                nextTemp, this.folds
        );
    }

    public HotBlankData cooledBy(int delta) {
        if (delta <= 0 || this.temperature <= 0) return this;
        return new HotBlankData(
                this.materialTier, this.stoneGrade, this.elementId,
                this.purity, this.hits,
                this.tipShape, this.bodyShape, this.hiltShape, this.widthBias,
                Math.max(0, this.temperature - delta), this.folds
        );
    }

    /**
     * 回炉复热并百炼折叠：在岩浆灵池中重新烧红至 100°；
     * 若此前已经敲歪（{@link #isMalformed()}），回炉会顺便融平三段形态以便重铸！
     */
    public HotBlankData reheatAndFold() {
        if (isMalformed()) {
            return new HotBlankData(
                    this.materialTier, this.stoneGrade, this.elementId,
                    Math.max(20, this.purity - 10),
                    0, 0, 0, 0, 0, 100, this.folds
            );
        }
        int nextFolds = this.hits >= 2 ? Math.min(MAX_FOLDS, this.folds + 1) : this.folds;
        int foldBonus = (nextFolds > this.folds) ? 8 : 0;
        int nextCap = Math.min(100, 82 + nextFolds * 6);
        return new HotBlankData(
                this.materialTier, this.stoneGrade, this.elementId,
                Math.min(nextCap, this.purity + foldBonus),
                this.hits,
                this.tipShape, this.bodyShape, this.hiltShape, this.widthBias,
                100, nextFolds
        );
    }

    public PillGrade resolveFinalGrade(CultivationStage stage, boolean creative) {
        int score = this.materialTier + this.stoneGrade.ordinal() * 2
                + (this.purity >= 92 ? 4 : (this.purity >= 80 ? 3 : (this.purity >= 65 ? 2 : 1)))
                + (this.folds >= 2 ? 1 : 0);
        PillGrade raw = PillGrade.fromScore(score);
        if (creative) {
            return raw;
        }
        PillGrade cap = PillGrade.capForStage(stage);
        return raw.ordinal() <= cap.ordinal() ? raw : cap;
    }
}
