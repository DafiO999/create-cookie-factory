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

/** {@code SandwichPressing} for Create before 6.0.6. */
final class EarlySandwichPressing extends PressingRecipe implements KeepsContents {
    /** Before 6.0.6, Create's own JSON codec only reads Create's recipe types. */
    private static final MapCodec<EarlySandwichPressing> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.listOf().fieldOf("ingredients").forGetter(recipe -> recipe.getIngredients()),
            ProcessingOutput.CODEC.listOf().fieldOf("results").forGetter(recipe -> recipe.getRollableResults())
    ).apply(instance, EarlySandwichPressing::of));

    private EarlySandwichPressing(ProcessingRecipeParams params) {
        super(params);
    }

    /** The ID is sent to clients, so it can't be empty. */
    private static EarlySandwichPressing of(List<Ingredient> ingredients, List<ProcessingOutput> results) {
        return new ProcessingRecipeBuilder<>(EarlySandwichPressing::new, CreateCookieFactory.id("cookie_sandwich"))
                .withItemIngredients(ingredients.toArray(Ingredient[]::new))
                .withItemOutputs(results.toArray(ProcessingOutput[]::new))
                .build();
    }

    static RecipeSerializer<EarlySandwichPressing> serializer() {
        return new ProcessingRecipeSerializer<>(EarlySandwichPressing::new) {
            @Override
            public MapCodec<EarlySandwichPressing> codec() {
                return EarlySandwichPressing.CODEC;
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
