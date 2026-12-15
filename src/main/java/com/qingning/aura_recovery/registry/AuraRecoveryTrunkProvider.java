package com.qingning.aura_recovery.registry;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.world.tree.oriental.AncientCypressTrunkPlacer;
import com.qingning.aura_recovery.world.tree.oriental.CloudPadFoliagePlacer;
import com.qingning.aura_recovery.world.tree.oriental.OrientalGnarledTrunkPlacer;
import com.qingning.aura_recovery.world.tree.oriental.WeepingWillowFoliagePlacer;
import com.qingning.aura_recovery.world.tree.peach.PeachTrunkPlacer;
import com.qingning.aura_recovery.world.tree.spirit.SpiritTrunkPlacer;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.world.gen.foliage.FoliagePlacerType;
import net.minecraft.world.gen.trunk.TrunkPlacerType;

public class AuraRecoveryTrunkProvider {
    public static final TrunkPlacerType<SpiritTrunkPlacer> SPIRIT_TRUNK_PLACER_TRUNK_PLACER_TYPE =
            Registry.register(Registries.TRUNK_PLACER_TYPE, Identifier.of(Aura_Recovery.MOD_ID, "spirit_trunk"), new TrunkPlacerType<>(SpiritTrunkPlacer.CODEC));

    public static final TrunkPlacerType<PeachTrunkPlacer> PEACH_TRUNK_PLACER_TRUNK_PLACER_TYPE =
            Registry.register(Registries.TRUNK_PLACER_TYPE, Identifier.of(Aura_Recovery.MOD_ID, "peach_trunk"), new TrunkPlacerType<>(PeachTrunkPlacer.CODEC));

    public static final TrunkPlacerType<OrientalGnarledTrunkPlacer> ORIENTAL_GNARLED_TRUNK_TYPE =
            Registry.register(Registries.TRUNK_PLACER_TYPE, Identifier.of(Aura_Recovery.MOD_ID, "oriental_gnarled_trunk"),
                    new TrunkPlacerType<>(OrientalGnarledTrunkPlacer.CODEC));

    public static final TrunkPlacerType<AncientCypressTrunkPlacer> ANCIENT_CYPRESS_TRUNK_TYPE =
            Registry.register(Registries.TRUNK_PLACER_TYPE, Identifier.of(Aura_Recovery.MOD_ID, "ancient_cypress_trunk"),
                    new TrunkPlacerType<>(AncientCypressTrunkPlacer.CODEC));

    public static final FoliagePlacerType<CloudPadFoliagePlacer> CLOUD_PAD_FOLIAGE_TYPE =
            Registry.register(Registries.FOLIAGE_PLACER_TYPE, Identifier.of(Aura_Recovery.MOD_ID, "cloud_pad_foliage"),
                    new FoliagePlacerType<>(CloudPadFoliagePlacer.CODEC));

    public static final FoliagePlacerType<WeepingWillowFoliagePlacer> WEEPING_WILLOW_FOLIAGE_TYPE =
            Registry.register(Registries.FOLIAGE_PLACER_TYPE, Identifier.of(Aura_Recovery.MOD_ID, "weeping_willow_foliage"),
                    new FoliagePlacerType<>(WeepingWillowFoliagePlacer.CODEC));

    public static void register() {}
}
