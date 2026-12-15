package com.qingning.aura_recovery.entity;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.command.SpawnBoatsCommand;
import com.terraformersmc.terraform.boat.api.data.TerraformBoatData;
import com.terraformersmc.terraform.boat.api.data.TerraformBoatDfuApi;
import com.terraformersmc.terraform.boat.api.item.TerraformBoatItemHelper;
import com.terraformersmc.terraform.boat.impl.data.TerraformAddBoatsSchema;
import com.terraformersmc.terraform.boat.impl.data.TerraformBoatDataImpl;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.BoatItem;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;

public class ModBoats implements ModInitializer {
    private static final String MOD_ID = "aura_recovery";

    public static final Identifier SPIRIT_WOOD_BOATS_ID = Identifier.of(MOD_ID, "spirit_wood_boat");
    public static final Identifier SPIRIT_WOOD_CHEST_BOATS_ID = Identifier.of(MOD_ID, "spirit_wood_chest_boat");


    public static BoatItem spiritwoodBoatItem;
    public static BoatItem spiritwoodChestBoatItem;
    public static BoatItem spiritwoodRaftItem;
    public static BoatItem spiritwoodChestRaftItem;
    @Override
    public void onInitialize() {
        spiritwoodBoatItem = TerraformBoatItemHelper.registerBoatItem(SPIRIT_WOOD_BOATS_ID, false);
        spiritwoodChestBoatItem = TerraformBoatItemHelper.registerBoatItem(SPIRIT_WOOD_CHEST_BOATS_ID, true);

        spiritwoodRaftItem = TerraformBoatItemHelper.registerBoatItem(SPIRIT_WOOD_BOATS_ID, false, true);
        spiritwoodChestRaftItem = TerraformBoatItemHelper.registerBoatItem(SPIRIT_WOOD_CHEST_BOATS_ID, true, true);

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> {
            entries.addAfter(Items.CHERRY_CHEST_BOAT, spiritwoodBoatItem, spiritwoodChestBoatItem, spiritwoodRaftItem, spiritwoodChestRaftItem);
        });

//        Registry.register(Registries.ITEM,SPIRIT_WOOD_BOATS_ID,spiritwoodBoatItem);

        // Utility commands
        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> SpawnBoatsCommand.register(dispatcher)
        );

    }
//    public static final Identifier SPIRIT_WOOD_BOAT = Identifier.of(Aura_Recovery.MOD_ID, "spirit_wood_boat");
//    public static final Identifier SPIRIT_WOOD_CHEST_BOAT = Identifier.of(Aura_Recovery.MOD_ID, "spirit_wood_chest_boat");
//    public static final BoatItem SPIRIT_WOOD_BOAT_KEY = TerraformBoatItemHelper.registerBoatItem(SPIRIT_WOOD_BOAT,false);
//
//    public static BoatItem customBoatItem;
//    public static BoatItem customChestBoatItem;
//    public static BoatItem customRaftItem;
//    public static BoatItem customChestRaftItem;
//
//    public static void registerModBoats() {
//        TerraformBoatItemHelper spiritwoodBoat = new
//    }

}
