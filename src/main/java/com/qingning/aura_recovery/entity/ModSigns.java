package com.qingning.aura_recovery.entity;

import com.terraformersmc.terraform.sign.api.block.TerraformSignBlockHelper;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.*;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

public class ModSigns implements ModInitializer {

    private static final String MOD_ID = "aura_recovery";
    public static final Identifier SPIRIT_WOOD_SIGN_ID = Identifier.of(MOD_ID, "spirit_wood_sign");
    public static final Identifier SPIRIT_WOOD_WALL_SIGN_ID = Identifier.of(MOD_ID, "spirit_wood_wall_sign");
    public static final Identifier SPIRIT_WOOD_HANGING_SIGN_ID = Identifier.of(MOD_ID, "spirit_wood_hanging_sign");
    public static final Identifier SPIRIT_WOOD_WALL_HANGING_SIGN_ID = Identifier.of(MOD_ID, "spirit_wood_wall_hanging_sign");
    public static SignBlock spiritwoodsign;
    public static HangingSignBlock spiritwoodhangingSign;
    public static WallSignBlock spiritwoodwallSign;
    public static WallHangingSignBlock spiritwoodwallHangingSign;
    public static SignItem spiritwoodsignItem;
    public static HangingSignItem spiritwoodhangingSignItem;
    public static final WoodType spiritwoodSignWoodType = TerraformSignBlockHelper.registerDefaultWoodType(Identifier.of(MOD_ID, "spirit_wood_type"));;

    @Override
    public void onInitialize() {


        spiritwoodsign = TerraformSignBlockHelper.registerSignBlock(SPIRIT_WOOD_SIGN_ID, settings -> new SignBlock(spiritwoodSignWoodType, settings), AbstractBlock.Settings.copy(Blocks.OAK_SIGN).sounds(BlockSoundGroup.ANVIL));

        spiritwoodwallSign = TerraformSignBlockHelper.registerSignBlock(SPIRIT_WOOD_WALL_SIGN_ID, settings -> new WallSignBlock(spiritwoodSignWoodType, settings), AbstractBlock.Settings.copy(Blocks.OAK_WALL_SIGN).sounds(BlockSoundGroup.SAND).lootTable(spiritwoodsign.getLootTableKey()));

        spiritwoodhangingSign = TerraformSignBlockHelper.registerSignBlock(SPIRIT_WOOD_HANGING_SIGN_ID, settings -> new HangingSignBlock(spiritwoodSignWoodType, settings), AbstractBlock.Settings.copy(Blocks.OAK_HANGING_SIGN).sounds(BlockSoundGroup.WOOL));
        spiritwoodwallHangingSign = TerraformSignBlockHelper.registerSignBlock(SPIRIT_WOOD_WALL_HANGING_SIGN_ID, settings -> new WallHangingSignBlock(spiritwoodSignWoodType, settings), AbstractBlock.Settings.copy(Blocks.OAK_WALL_HANGING_SIGN).sounds(BlockSoundGroup.SCULK_SENSOR).lootTable(spiritwoodhangingSign.getLootTableKey()));

        spiritwoodsignItem = new SignItem(spiritwoodsign, spiritwoodwallSign, new Item.Settings().maxCount(16).registryKey(RegistryKey.of(RegistryKeys.ITEM, SPIRIT_WOOD_SIGN_ID)).useBlockPrefixedTranslationKey());

        spiritwoodhangingSignItem = new HangingSignItem(spiritwoodhangingSign,spiritwoodwallHangingSign,new Item.Settings().maxCount(16).registryKey(RegistryKey.of(RegistryKeys.ITEM, SPIRIT_WOOD_HANGING_SIGN_ID)).useBlockPrefixedTranslationKey());

        spiritwoodsignItem.appendBlocks(Item.BLOCK_ITEMS, spiritwoodsignItem);
        spiritwoodhangingSignItem.appendBlocks(Item.BLOCK_ITEMS, spiritwoodhangingSignItem);


        Registry.register(Registries.ITEM, SPIRIT_WOOD_SIGN_ID, spiritwoodsignItem);
        Registry.register(Registries.ITEM, SPIRIT_WOOD_HANGING_SIGN_ID, spiritwoodhangingSignItem);

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(entries -> {
            entries.addAfter(Items.CHERRY_HANGING_SIGN, spiritwoodsignItem, spiritwoodhangingSignItem);
        });
    }
}
