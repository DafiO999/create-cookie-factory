package com.buildwithoutreason.createcookiefactory.recipe;

import com.buildwithoutreason.createcookiefactory.item.Sandwich;
import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** Presses an open sandwich, once it has both of its cookies. */
final class SandwichPressing extends PressingRecipe implements KeepsContents {
    private SandwichPressing(ProcessingRecipeParams params) {
        super(params);
    }

    static RecipeSerializer<SandwichPressing> serializer() {
        return new StandardProcessingRecipe.Serializer<>(SandwichPressing::new);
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
