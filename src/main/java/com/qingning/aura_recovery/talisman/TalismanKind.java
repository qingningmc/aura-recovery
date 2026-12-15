package com.qingning.aura_recovery.talisman;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.StringIdentifiable;

/**
 * 符箓种类：
 * <ul>
 *   <li>元素涂鸦类（3 种）：由画布几何特征自动判定攻伐 / 护身 / 灵域，并结合五行灵墨决定元素效果；</li>
 *   <li>古符临摹类（4 种）：按古符模板临摹评分成符（聚灵、神行、定身、护心）。</li>
 * </ul>
 */
public enum TalismanKind implements StringIdentifiable {
    ELEMENTAL_STRIKE("elemental_strike", true, 0xFFFF7A52),
    ELEMENTAL_SHIELD("elemental_shield", true, 0xFF66D8E8),
    ELEMENTAL_FIELD("elemental_field", true, 0xFF7BE88C),
    QI_GATHER_FU("qi_gather", false, 0xFF56E0B8),
    SWIFT_STEP_FU("swift_step", false, 0xFF8BE8FF),
    BINDING_FU("binding", false, 0xFFF4C553),
    HEART_GUARD_FU("heart_guard", false, 0xFFE88CF0);

    public static final Codec<TalismanKind> CODEC = StringIdentifiable.createCodec(TalismanKind::values);
    public static final PacketCodec<ByteBuf, TalismanKind> PACKET_CODEC = PacketCodecs.indexed(
            i -> values()[Math.clamp(i, 0, values().length - 1)],
            Enum::ordinal
    );

    private final String id;
    private final boolean elemental;
    private final int accentColor;

    TalismanKind(String id, boolean elemental, int accentColor) {
        this.id = id;
        this.elemental = elemental;
        this.accentColor = accentColor;
    }

    public String id() {
        return this.id;
    }

    @Override
    public String asString() {
        return this.id;
    }

    public boolean isElemental() {
        return this.elemental;
    }

    public int accentColor() {
        return this.accentColor;
    }

    public String translationKey() {
        return "talisman.kind.aura_recovery." + this.id;
    }

    public String descTranslationKey() {
        return "talisman.desc.aura_recovery." + this.id;
    }

    public static TalismanKind[] tracingTemplates() {
        return new TalismanKind[]{QI_GATHER_FU, SWIFT_STEP_FU, BINDING_FU, HEART_GUARD_FU};
    }
}
