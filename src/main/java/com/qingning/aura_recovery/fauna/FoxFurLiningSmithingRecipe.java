package com.qingning.aura_recovery.fauna;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.alchemy.ModDataComponents;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.IngredientPlacement;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SmithingRecipe;
import net.minecraft.recipe.input.SmithingRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

import java.util.List;
import java.util.Optional;

/**
 * 锻造台「狐绒暖衬」自定义配方：
 * <ul>
 *   <li>无需锻造模板（模板槽留空），将任意盔甲与「山狐软绒」放入锻造台即可加衬；</li>
 *   <li>完整保留原盔甲的附魔、纹饰、耐久、命名与法宝词条，仅附加 {@link ModDataComponents#FOX_FUR_LINED}；</li>
 *   <li>穿戴任意一件已加衬盔甲即可免疫冻伤、走细雪不陷、并在雪地/冰面上获得步履轻快效果。</li>
 * </ul>
 */
public class FoxFurLiningSmithingRecipe implements SmithingRecipe {

    public static final RecipeSerializer<FoxFurLiningSmithingRecipe> SERIALIZER = Registry.register(
            Registries.RECIPE_SERIALIZER,
            Identifier.of(Aura_Recovery.MOD_ID, "fox_fur_lining"),
            new Serializer()
    );

    private final Optional<Ingredient> template;
    private final Ingredient base;
    private final Optional<Ingredient> addition;
    private IngredientPlacement ingredientPlacement;

    public FoxFurLiningSmithingRecipe(Optional<Ingredient> template, Ingredient base, Optional<Ingredient> addition) {
        this.template = template;
        this.base = base;
        this.addition = addition;
    }

    public static void register() {
        Aura_Recovery.LOGGER.info("Registering FoxFurLiningSmithingRecipe serializer");
    }

    @Override
    public boolean matches(SmithingRecipeInput input, World world) {
        if (!SmithingRecipe.super.matches(input, world)) {
            return false;
        }
        return !input.base().getOrDefault(ModDataComponents.FOX_FUR_LINED, false);
    }

    @Override
    public ItemStack craft(SmithingRecipeInput input, RegistryWrapper.WrapperLookup registries) {
        ItemStack result = input.base().copyWithCount(1);
        result.set(ModDataComponents.FOX_FUR_LINED, true);
        return result;
    }

    @Override
    public Optional<Ingredient> template() {
        return this.template;
    }

    @Override
    public Ingredient base() {
        return this.base;
    }

    @Override
    public Optional<Ingredient> addition() {
        return this.addition;
    }

    @Override
    public RecipeSerializer<? extends SmithingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public IngredientPlacement getIngredientPlacement() {
        if (this.ingredientPlacement == null) {
            this.ingredientPlacement = IngredientPlacement.forMultipleSlots(
                    List.of(this.template, Optional.of(this.base), this.addition));
        }
        return this.ingredientPlacement;
    }

    public static final class Serializer implements RecipeSerializer<FoxFurLiningSmithingRecipe> {
        private static final MapCodec<FoxFurLiningSmithingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Ingredient.CODEC.optionalFieldOf("template").forGetter(FoxFurLiningSmithingRecipe::template),
                Ingredient.CODEC.fieldOf("base").forGetter(FoxFurLiningSmithingRecipe::base),
                Ingredient.CODEC.optionalFieldOf("addition").forGetter(FoxFurLiningSmithingRecipe::addition)
        ).apply(instance, FoxFurLiningSmithingRecipe::new));

        private static final PacketCodec<RegistryByteBuf, FoxFurLiningSmithingRecipe> PACKET_CODEC = PacketCodec.tuple(
                Ingredient.OPTIONAL_PACKET_CODEC, FoxFurLiningSmithingRecipe::template,
                Ingredient.PACKET_CODEC, FoxFurLiningSmithingRecipe::base,
                Ingredient.OPTIONAL_PACKET_CODEC, FoxFurLiningSmithingRecipe::addition,
                FoxFurLiningSmithingRecipe::new
        );

        @Override
        public MapCodec<FoxFurLiningSmithingRecipe> codec() {
            return CODEC;
        }

        @Override
        public PacketCodec<RegistryByteBuf, FoxFurLiningSmithingRecipe> packetCodec() {
            return PACKET_CODEC;
        }
    }
}
