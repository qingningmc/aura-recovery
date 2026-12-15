package com.qingning.aura_recovery.world.feature;

import com.mojang.serialization.Codec;
import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.world.structure.AzureCliffTemplateLoader;
import net.minecraft.block.BlockState;
import net.minecraft.structure.StructureTemplateManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/**
 * 青崖剑冢地物随机池（全部使用主人亲手搭建的 .nbt 结构模板，支持 structure_void 与陡坡自动补基）：
 * <ul>
 *   <li>4 款断剑地物（88% 概率）：斜插断剑、擎天古巨剑、红枫倚剑、百剑残冢；</li>
 *   <li>中型地标（12% 概率）：残破青崖山门遗址。</li>
 * </ul>
 */
public class BrokenSwordGraveFeature extends Feature<DefaultFeatureConfig> {

    private static final Identifier SWORD_GRAVE_TILTED =
            Identifier.of(Aura_Recovery.MOD_ID, "azure_cliff/sword_grave_tilted");
    private static final Identifier SWORD_GRAVE_COLOSSAL =
            Identifier.of(Aura_Recovery.MOD_ID, "azure_cliff/sword_grave_colossal");
    private static final Identifier SWORD_GRAVE_MAPLE =
            Identifier.of(Aura_Recovery.MOD_ID, "azure_cliff/sword_grave_maple");
    private static final Identifier SWORD_GRAVE_CLUSTER =
            Identifier.of(Aura_Recovery.MOD_ID, "azure_cliff/sword_grave_cluster");
    private static final Identifier AZURE_CLIFF_GATE_RUIN =
            Identifier.of(Aura_Recovery.MOD_ID, "azure_cliff/azure_cliff_gate_ruin");

    public BrokenSwordGraveFeature(Codec<DefaultFeatureConfig> configCodec) {
        super(configCodec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        BlockPos origin = context.getOrigin();
        Random random = context.getRandom();

        BlockState below = world.getBlockState(origin.down());
        if (!below.isSolidBlock(world, origin.down()) || !world.getBlockState(origin).isAir()) {
            return false;
        }
        if (origin.getY() < 70) {
            return false;
        }

        StructureTemplateManager manager = world.toServerWorld().getStructureTemplateManager();
        Identifier chosen = pickTemplate(random);
        int foundationDepth = chosen.equals(AZURE_CLIFF_GATE_RUIN) ? 16 : 12;
        return AzureCliffTemplateLoader.placeWithFoundation(
                world, manager, chosen, origin, random, foundationDepth);
    }

    private static Identifier pickTemplate(Random random) {
        int roll = random.nextInt(100);
        // 宗门大门大幅下调至 3%（叠加 1/16 区块稀有度 ≈ 每片剑冢群系偶见一座，后续可独立拆为大型宗门结构）
        if (roll < 3) {
            return AZURE_CLIFF_GATE_RUIN;
        }
        if (roll < 34) {
            return SWORD_GRAVE_TILTED;
        }
        if (roll < 62) {
            return SWORD_GRAVE_MAPLE;
        }
        if (roll < 84) {
            return SWORD_GRAVE_CLUSTER;
        }
        return SWORD_GRAVE_COLOSSAL;
    }
}
