package com.qingning.aura_recovery.screen;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.data.AccumulateSpiritTableData;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Identifier;

public final class ModScreenHandlers {

    private ModScreenHandlers() {
    }

    public static final ScreenHandlerType<AccumulateSpiritTableScreenHandler> ACCUMULATE_SPIRIT_TABLE_SCREEN_HANDLER =
            Registry.register(
                    Registries.SCREEN_HANDLER,
                    Identifier.of(Aura_Recovery.MOD_ID, "accumulate_spirit_table"),
                    new ExtendedScreenHandlerType<>(AccumulateSpiritTableScreenHandler::new, AccumulateSpiritTableData.CODEC)
            );

    public static final ScreenHandlerType<MeditationScreenHandler> MEDITATION_SCREEN_HANDLER =
            Registry.register(
                    Registries.SCREEN_HANDLER,
                    Identifier.of(Aura_Recovery.MOD_ID, "meditation"),
                    new ScreenHandlerType<>(MeditationScreenHandler::new, FeatureFlags.VANILLA_FEATURES)
            );

    public static final ScreenHandlerType<AlchemyFurnaceScreenHandler> ALCHEMY_FURNACE_SCREEN_HANDLER =
            Registry.register(
                    Registries.SCREEN_HANDLER,
                    Identifier.of(Aura_Recovery.MOD_ID, "alchemy_furnace"),
                    new ScreenHandlerType<>(AlchemyFurnaceScreenHandler::new, FeatureFlags.VANILLA_FEATURES)
            );

    public static final ScreenHandlerType<com.qingning.aura_recovery.kiln.CeramicKilnScreenHandler> CERAMIC_KILN_SCREEN_HANDLER =
            Registry.register(
                    Registries.SCREEN_HANDLER,
                    Identifier.of(Aura_Recovery.MOD_ID, "ceramic_kiln"),
                    new ScreenHandlerType<>(com.qingning.aura_recovery.kiln.CeramicKilnScreenHandler::new, FeatureFlags.VANILLA_FEATURES)
            );

    public static final ScreenHandlerType<com.qingning.aura_recovery.vase.FlowerVaseScreenHandler> FLOWER_VASE_SCREEN_HANDLER =
            Registry.register(
                    Registries.SCREEN_HANDLER,
                    Identifier.of(Aura_Recovery.MOD_ID, "flower_vase"),
                    new ExtendedScreenHandlerType<>(
                            com.qingning.aura_recovery.vase.FlowerVaseScreenHandler::new,
                            com.qingning.aura_recovery.vase.FlowerVaseOpenData.CODEC
                    )
            );

    public static void registerScreenHandlers() {
        Aura_Recovery.LOGGER.info("Registering ScreenHandlers");
    }
}
