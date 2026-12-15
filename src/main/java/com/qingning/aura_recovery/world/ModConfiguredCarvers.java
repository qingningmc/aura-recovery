package com.qingning.aura_recovery.world;

import com.qingning.aura_recovery.Aura_Recovery;
import net.minecraft.block.Block;
import net.minecraft.registry.Registerable;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.floatprovider.TrapezoidFloatProvider;
import net.minecraft.util.math.floatprovider.UniformFloatProvider;
import net.minecraft.world.gen.YOffset;
import net.minecraft.world.gen.carver.Carver;
import net.minecraft.world.gen.carver.CarverDebugConfig;
import net.minecraft.world.gen.carver.ConfiguredCarver;
import net.minecraft.world.gen.carver.RavineCarverConfig;
import net.minecraft.world.gen.heightprovider.UniformHeightProvider;

/**
 * 九州末法地貌专属地形雕刻器：
 * 为「枯脉荒原」提供高频深邃的灵脉崩断裂谷。
 */
public final class ModConfiguredCarvers {

    public static final RegistryKey<ConfiguredCarver<?>> WITHERED_RIFT = RegistryKey.of(
            RegistryKeys.CONFIGURED_CARVER,
            Identifier.of(Aura_Recovery.MOD_ID, "withered_rift"));

    private ModConfiguredCarvers() {
    }

    public static void bootstrap(Registerable<ConfiguredCarver<?>> context) {
        RegistryEntryLookup<Block> blocks = context.getRegistryLookup(RegistryKeys.BLOCK);
        context.register(WITHERED_RIFT, Carver.RAVINE.configure(new RavineCarverConfig(
                0.085F,
                UniformHeightProvider.create(YOffset.fixed(22), YOffset.fixed(92)),
                UniformFloatProvider.create(3.2F, 4.2F),
                YOffset.aboveBottom(8),
                CarverDebugConfig.DEFAULT,
                blocks.getOrThrow(BlockTags.OVERWORLD_CARVER_REPLACEABLES),
                UniformFloatProvider.create(-0.14F, 0.14F),
                new RavineCarverConfig.Shape(
                        UniformFloatProvider.create(0.85F, 1.35F),
                        TrapezoidFloatProvider.create(0.0F, 6.5F, 2.2F),
                        3,
                        UniformFloatProvider.create(0.78F, 1.12F),
                        1.0F,
                        0.0F
                )
        )));
    }
}
