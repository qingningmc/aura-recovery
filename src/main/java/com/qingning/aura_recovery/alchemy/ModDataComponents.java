package com.qingning.aura_recovery.alchemy;

import com.mojang.serialization.Codec;
import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.artifact.ArtifactData;
import com.qingning.aura_recovery.artifact.HotBlankData;
import com.qingning.aura_recovery.cultivation.SpiritStoneData;
import com.qingning.aura_recovery.planting.HerbAge;
import com.qingning.aura_recovery.planting.SpiritWineData;
import com.qingning.aura_recovery.talisman.TalismanData;
import net.minecraft.component.ComponentType;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/**
 * 模组自定义物品数据组件注册表。
 */
public final class ModDataComponents {

    public static final ComponentType<PillData> PILL_DATA = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "pill_data"),
            ComponentType.<PillData>builder()
                    .codec(PillData.CODEC)
                    .packetCodec(PillData.PACKET_CODEC)
                    .build()
    );

    public static final ComponentType<TalismanData> TALISMAN_DATA = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "talisman_data"),
            ComponentType.<TalismanData>builder()
                    .codec(TalismanData.CODEC)
                    .packetCodec(TalismanData.PACKET_CODEC)
                    .build()
    );

    /** 灵笔地面作画笔宽（0=细毫 1px，1=中锋 2px，2=粗笔 3px）。 */
    public static final ComponentType<Integer> BRUSH_WIDTH = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "brush_width"),
            ComponentType.<Integer>builder()
                    .codec(Codec.INT)
                    .packetCodec(PacketCodecs.VAR_INT)
                    .build()
    );

    /** 通用灵石三维度数据（大小规格 + 品阶 + 五行元素量）。 */
    public static final ComponentType<SpiritStoneData> SPIRIT_STONE_DATA = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "spirit_stone_data"),
            ComponentType.<SpiritStoneData>builder()
                    .codec(SpiritStoneData.CODEC)
                    .packetCodec(SpiritStoneData.PACKET_CODEC)
                    .build()
    );

    /** 器修法宝 / 赋灵武器数据（品阶、五行、纯度、铭纹符箓）。 */
    public static final ComponentType<ArtifactData> ARTIFACT_DATA = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "artifact_data"),
            ComponentType.<ArtifactData>builder()
                    .codec(ArtifactData.CODEC)
                    .packetCodec(ArtifactData.PACKET_CODEC)
                    .build()
    );

    /** 赤热灵胚锻造进度数据。 */
    public static final ComponentType<HotBlankData> HOT_BLANK_DATA = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "hot_blank_data"),
            ComponentType.<HotBlankData>builder()
                    .codec(HotBlankData.CODEC)
                    .packetCodec(HotBlankData.PACKET_CODEC)
                    .build()
    );

    /** 灵草培育年份（凡株 / 十年 / 百年 / 千年）。 */
    public static final ComponentType<HerbAge> HERB_AGE = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "herb_age"),
            ComponentType.<HerbAge>builder()
                    .codec(HerbAge.CODEC)
                    .packetCodec(HerbAge.PACKET_CODEC)
                    .build()
    );

    /** 灵酒葫芦盛装的灵酒品种、陈酿品阶与剩余口数。 */
    public static final ComponentType<SpiritWineData> SPIRIT_WINE_DATA = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "spirit_wine_data"),
            ComponentType.<SpiritWineData>builder()
                    .codec(SpiritWineData.CODEC)
                    .packetCodec(SpiritWineData.PACKET_CODEC)
                    .build()
    );

    /** 成品篆香数据（花纹、香型与品相）。 */
    public static final ComponentType<com.qingning.aura_recovery.incense.SealIncenseData> SEAL_INCENSE_DATA = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "seal_incense_data"),
            ComponentType.<com.qingning.aura_recovery.incense.SealIncenseData>builder()
                    .codec(com.qingning.aura_recovery.incense.SealIncenseData.CODEC)
                    .packetCodec(com.qingning.aura_recovery.incense.SealIncenseData.PACKET_CODEC)
                    .build()
    );

    /** 成品点茶盏数据（建盏釉色、茶末品种、品相与自由手绘茶百戏画布）。 */
    public static final ComponentType<com.qingning.aura_recovery.tea.WhiskedTeaData> WHISKED_TEA_DATA = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "whisked_tea_data"),
            ComponentType.<com.qingning.aura_recovery.tea.WhiskedTeaData>builder()
                    .codec(com.qingning.aura_recovery.tea.WhiskedTeaData.CODEC)
                    .packetCodec(com.qingning.aura_recovery.tea.WhiskedTeaData.PACKET_CODEC)
                    .build()
    );

    /** 狐绒暖衬标记：锻造台以山狐软绒为任意盔甲加衬，赋予防冻伤、细雪不陷与踏雪疾步。 */
    public static final ComponentType<Boolean> FOX_FUR_LINED = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "fox_fur_lined"),
            ComponentType.<Boolean>builder()
                    .codec(Codec.BOOL)
                    .packetCodec(PacketCodecs.BOOLEAN)
                    .build()
    );

    /** 通用器物材质差分标识（如折扇扇面材质 {@code "crane_feather"} / {@code "talisman_paper"} 等）。 */
    public static final ComponentType<String> MATERIAL_VARIANT = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(Aura_Recovery.MOD_ID, "material_variant"),
            ComponentType.<String>builder()
                    .codec(Codec.STRING)
                    .packetCodec(PacketCodecs.STRING)
                    .build()
    );

    private ModDataComponents() {
    }

    public static void register() {
        Aura_Recovery.LOGGER.info("Registering Aura_Recovery Data Components");
    }
}
