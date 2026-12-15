package com.qingning.aura_recovery.item;

import com.qingning.aura_recovery.Aura_Recovery;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroupEntries;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

import java.util.function.Function;

public class ModFoodComponents {

    public static final FoodComponent PEACH = new FoodComponent.Builder().saturationModifier(0.4f).nutrition(2).build();

}
