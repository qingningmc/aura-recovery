package com.qingning.aura_recovery.artifact;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.cultivation.SpiritElement;
import com.qingning.aura_recovery.talisman.TalismanKind;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import org.jspecify.annotations.Nullable;

/**
 * 器修法宝与赋灵武器数据组件：
 * 记录品阶、五行灵韵、锻打纯度、主材阶位，以及铭纹槽中铭刻的符箓神通！
 */
public record ArtifactData(
        PillGrade grade,
        String elementId,
        int purity,
        int materialTier,
        String talismanKindId,
        String talismanElementId,
        int talismanGradeOrdinal,
        int catalystMask
) {

    public static final ArtifactData DEFAULT = new ArtifactData(
            PillGrade.MORTAL, "", 50, 1, "", "", 0, 0
    );

    public static final Codec<ArtifactData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            PillGrade.CODEC.optionalFieldOf("grade", PillGrade.MORTAL).forGetter(ArtifactData::grade),
            Codec.STRING.optionalFieldOf("element", "").forGetter(ArtifactData::elementId),
            Codec.INT.optionalFieldOf("purity", 50).forGetter(ArtifactData::purity),
            Codec.INT.optionalFieldOf("material_tier", 1).forGetter(ArtifactData::materialTier),
            Codec.STRING.optionalFieldOf("talisman_kind", "").forGetter(ArtifactData::talismanKindId),
            Codec.STRING.optionalFieldOf("talisman_element", "").forGetter(ArtifactData::talismanElementId),
            Codec.INT.optionalFieldOf("talisman_grade", 0).forGetter(ArtifactData::talismanGradeOrdinal),
            Codec.INT.optionalFieldOf("catalyst_mask", 0).forGetter(ArtifactData::catalystMask)
    ).apply(instance, ArtifactData::new));

    public static final PacketCodec<ByteBuf, ArtifactData> PACKET_CODEC = PacketCodec.ofStatic(
            (buf, data) -> {
                PillGrade.PACKET_CODEC.encode(buf, data.grade);
                PacketCodecs.STRING.encode(buf, data.elementId);
                PacketCodecs.VAR_INT.encode(buf, data.purity);
                PacketCodecs.VAR_INT.encode(buf, data.materialTier);
                PacketCodecs.STRING.encode(buf, data.talismanKindId);
                PacketCodecs.STRING.encode(buf, data.talismanElementId);
                PacketCodecs.VAR_INT.encode(buf, data.talismanGradeOrdinal);
                PacketCodecs.VAR_INT.encode(buf, data.catalystMask);
            },
            buf -> new ArtifactData(
                    PillGrade.PACKET_CODEC.decode(buf),
                    PacketCodecs.STRING.decode(buf),
                    PacketCodecs.VAR_INT.decode(buf),
                    PacketCodecs.VAR_INT.decode(buf),
                    PacketCodecs.STRING.decode(buf),
                    PacketCodecs.STRING.decode(buf),
                    PacketCodecs.VAR_INT.decode(buf),
                    PacketCodecs.VAR_INT.decode(buf)
            )
    );

    /** 向后兼容旧 7 参构造。 */
    public ArtifactData(
            PillGrade grade,
            String elementId,
            int purity,
            int materialTier,
            String talismanKindId,
            String talismanElementId,
            int talismanGradeOrdinal
    ) {
        this(grade, elementId, purity, materialTier, talismanKindId, talismanElementId, talismanGradeOrdinal, 0);
    }

    public ArtifactData {
        grade = grade == null ? PillGrade.MORTAL : grade;
        elementId = elementId == null ? "" : elementId;
        purity = Math.clamp(purity, 0, 100);
        materialTier = Math.clamp(materialTier, 1, 4);
        talismanKindId = talismanKindId == null ? "" : talismanKindId;
        talismanElementId = talismanElementId == null ? "" : talismanElementId;
        talismanGradeOrdinal = Math.clamp(talismanGradeOrdinal, 0, PillGrade.values().length - 1);
        catalystMask = catalystMask & SpiritElement.ALL_MASK;
    }

    public @Nullable SpiritElement element() {
        if (this.elementId.isEmpty()) {
            return null;
        }
        for (SpiritElement el : SpiritElement.values()) {
            if (el.id().equals(this.elementId)) {
                return el;
            }
        }
        return null;
    }

    public boolean hasInscribedTalisman() {
        return !this.talismanKindId.isEmpty();
    }

    public @Nullable TalismanKind inscribedTalismanKind() {
        if (this.talismanKindId.isEmpty()) {
            return null;
        }
        for (TalismanKind k : TalismanKind.values()) {
            if (k.id().equals(this.talismanKindId)) {
                return k;
            }
        }
        return null;
    }

    public PillGrade inscribedTalismanGrade() {
        PillGrade[] all = PillGrade.values();
        return all[Math.clamp(this.talismanGradeOrdinal, 0, all.length - 1)];
    }

    public ArtifactData withInscribedTalisman(TalismanKind kind, String elId, PillGrade tGrade) {
        return new ArtifactData(
                this.grade, this.elementId, this.purity, this.materialTier,
                kind.id(), elId == null ? "" : elId, tGrade.ordinal(), this.catalystMask
        );
    }

    public ArtifactData withCatalystMask(int mask) {
        return new ArtifactData(
                this.grade, this.elementId, this.purity, this.materialTier,
                this.talismanKindId, this.talismanElementId, this.talismanGradeOrdinal,
                mask & SpiritElement.ALL_MASK
        );
    }

    /** 本件器物实际可引动的元素触媒位掩码（含显式 catalystMask 与自身元素灵韵）。 */
    public int effectiveCatalystMask() {
        int mask = this.catalystMask & SpiritElement.ALL_MASK;
        SpiritElement el = element();
        if (el != null) {
            mask |= el.bit();
        }
        return mask;
    }

    /** 飞剑剑气与攻击的综合灵力伤害值。 */
    public float swordQiDamage() {
        return 4.5F + this.materialTier * 1.4F + this.grade.potencyMultiplier() * 2.2F + (this.purity / 30.0F);
    }

    public int accentColor() {
        SpiritElement el = element();
        return el != null ? (el.color() & 0xFFFFFF) : (this.grade.color() & 0xFFFFFF);
    }
}
