package com.buildwithoutreason.createcookiefactory.recipe;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.item.Sandwich;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeSerializer;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** Presses an open sandwich, once it has both of its cookies. */
final class SandwichPressing extends PressingRecipe implements KeepsContents {
    /** Before 6.0.6, Create's own JSON codec only reads Create's recipe types. */
    private static final MapCodec<SandwichPressing> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.listOf().fieldOf("ingredients").forGetter(recipe -> recipe.getIngredients()),
            ProcessingOutput.CODEC.listOf().fieldOf("results").forGetter(recipe -> recipe.getRollableResults())
    ).apply(instance, SandwichPressing::of));

    private SandwichPressing(ProcessingRecipeParams params) {
        super(params);
    }

    /** The ID is sent to clients, so it can't be empty. */
    private static SandwichPressing of(List<Ingredient> ingredients, List<ProcessingOutput> results) {
        return new ProcessingRecipeBuilder<>(SandwichPressing::new, CreateCookieFactory.id("cookie_sandwich"))
                .withItemIngredients(ingredients.toArray(Ingredient[]::new))
                .withItemOutputs(results.toArray(ProcessingOutput[]::new))
                .build();
    }

    static RecipeSerializer<SandwichPressing> serializer() {
        return new ProcessingRecipeSerializer<>(SandwichPressing::new) {
            @Override
            public MapCodec<SandwichPressing> codec() {
                return SandwichPressing.CODEC;
            }
        };
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return super.matches(input, level) && Sandwich.isFull(input.item());
    }

    @Override
    public ItemStack resultFor(ItemStack input) {
        return KeepsContents.copy(input, getRollableResults().getFirst().getStack());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return CookieRecipes.SANDWICH.get();
    }
}
