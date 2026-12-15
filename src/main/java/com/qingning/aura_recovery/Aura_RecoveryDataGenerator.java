package com.qingning.aura_recovery;

import com.qingning.aura_recovery.datagen.*;
import com.qingning.aura_recovery.world.ModConfiguredCarvers;
import com.qingning.aura_recovery.world.ModConfiguredFeatures;
import com.qingning.aura_recovery.world.ModPlacedFeatures;
import com.qingning.aura_recovery.world.biome.ModBiomes;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.minecraft.registry.RegistryBuilder;
import net.minecraft.registry.RegistryKeys;

public class Aura_RecoveryDataGenerator implements DataGeneratorEntrypoint {


	@Override
	public void onInitializeDataGenerator(FabricDataGenerator fabricDataGenerator) {
		FabricDataGenerator.Pack pack = fabricDataGenerator.createPack();

		pack.addProvider(AuraRecoveryRecipesProvider::new);
		pack.addProvider(AuraRecoveryBlockTagsProvider::new);
        pack.addProvider(AuraRecoveryItemTagsProvider::new);
		pack.addProvider(AuraRecoveryENUSLanProvider::new);
		pack.addProvider(AuraRecoveryZHCNLanProvider::new);
		pack.addProvider(AuraRecoveryLootTableProvider::new);
		pack.addProvider(AuraRecoveryModelsProvider::new);
		pack.addProvider(AuraRecoveryWorldGen::new);
	}

	@Override
	public void buildRegistry(RegistryBuilder registryBuilder) {
		DataGeneratorEntrypoint.super.buildRegistry(registryBuilder);
		registryBuilder.addRegistry(RegistryKeys.CONFIGURED_CARVER, ModConfiguredCarvers::bootstrap);
		registryBuilder.addRegistry(RegistryKeys.CONFIGURED_FEATURE, ModConfiguredFeatures::bootstrap);
		registryBuilder.addRegistry(RegistryKeys.PLACED_FEATURE, ModPlacedFeatures::bootstrap);
		registryBuilder.addRegistry(RegistryKeys.BIOME, ModBiomes::register);
	}

}
