package com.qingning.aura_recovery.datagen;

import com.google.common.collect.Interners;
import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.block.ModBlocks;
import com.qingning.aura_recovery.item.ModItemGroups;
import com.qingning.aura_recovery.item.ModItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.text.html.HTML;
import java.util.concurrent.CompletableFuture;

public class AuraRecoveryItemTagsProvider extends FabricTagProvider.ItemTagProvider {

    public static final TagKey<Item> SPIRIT_ITEM = TagKey.of(Registries.ITEM.getKey(),Identifier.of(Aura_Recovery.MOD_ID,"spirit_item"));



    public AuraRecoveryItemTagsProvider(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registriesFuture) {
        super(output, registriesFuture);
    }



    @Override
    protected void configure(RegistryWrapper.WrapperLookup wrapperLookup) {
        valueLookupBuilder(SPIRIT_ITEM)
                .add(ModItems.SPIRIT_STONE);

        valueLookupBuilder(ItemTags.LOGS_THAT_BURN)
                .add(ModBlocks.SPIRIT_LOG.asItem())
                .add(ModBlocks.STRIPPED_SPIRIT_LOG.asItem())
                .add(ModBlocks.SPIRIT_WOOD.asItem())
                .add(ModBlocks.STRIPPED_SPIRIT_WOOD.asItem())
                .add(ModBlocks.PEACH_LOG.asItem())
                .add(ModBlocks.STRIPPED_PEACH_LOG.asItem())
                .add(ModBlocks.PEACH_WOOD.asItem())
                .add(ModBlocks.STRIPPED_PEACH_WOOD.asItem())
                .add(ModBlocks.CRIMSON_MAPLE_LOG.asItem())
                .add(ModBlocks.STRIPPED_CRIMSON_MAPLE_LOG.asItem())
                .add(ModBlocks.CRIMSON_MAPLE_WOOD.asItem())
                .add(ModBlocks.STRIPPED_CRIMSON_MAPLE_WOOD.asItem())
                .add(ModBlocks.ANCIENT_CYPRESS_LOG.asItem())
                .add(ModBlocks.STRIPPED_ANCIENT_CYPRESS_LOG.asItem())
                .add(ModBlocks.ANCIENT_CYPRESS_WOOD.asItem())
                .add(ModBlocks.STRIPPED_ANCIENT_CYPRESS_WOOD.asItem())
                .add(ModBlocks.SPIRIT_WILLOW_LOG.asItem())
                .add(ModBlocks.STRIPPED_SPIRIT_WILLOW_LOG.asItem())
                .add(ModBlocks.SPIRIT_WILLOW_WOOD.asItem())
                .add(ModBlocks.STRIPPED_SPIRIT_WILLOW_WOOD.asItem());

        valueLookupBuilder(ItemTags.PLANKS)
                .add(ModBlocks.SPIRIT_PLANKS.asItem())
                .add(ModBlocks.PEACH_PLANKS.asItem())
                .add(ModBlocks.CRIMSON_MAPLE_PLANKS.asItem())
                .add(ModBlocks.ANCIENT_CYPRESS_PLANKS.asItem())
                .add(ModBlocks.SPIRIT_WILLOW_PLANKS.asItem());

        valueLookupBuilder(ItemTags.LEAVES)
                .add(ModBlocks.SPIRIT_LEAVES.asItem())
                .add(ModBlocks.PEACH_LEAVES.asItem())
                .add(ModBlocks.PEACH_BLOSSOM_LEAVES.asItem())
                .add(ModBlocks.CRIMSON_MAPLE_LEAVES.asItem())
                .add(ModBlocks.ANCIENT_CYPRESS_LEAVES.asItem())
                .add(ModBlocks.SPIRIT_WILLOW_LEAVES.asItem());
        valueLookupBuilder(ItemTags.FLOWERS)
                .add(ModBlocks.PEACH_BLOSSOM_CLUSTER.asItem())
                .add(ModBlocks.PEACH_BLOSSOM_LEAVES.asItem());

    }



}