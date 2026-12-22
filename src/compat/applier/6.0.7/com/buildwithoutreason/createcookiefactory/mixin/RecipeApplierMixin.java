package com.buildwithoutreason.createcookiefactory.mixin;

import com.buildwithoutreason.createcookiefactory.recipe.KeepsContents;
import com.simibubi.create.foundation.item.ItemHelper;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Create's machines only read a recipe's fixed result. Mob, fortune and sandwich recipes need the input too. */
@Mixin(RecipeApplier.class)
abstract class RecipeApplierMixin {
    @Inject(method = "applyRecipeOn(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/crafting/Recipe;Z)Ljava/util/List;",
            at = @At("HEAD"), cancellable = true)
    private static void createCookieFactory$keepContents(Level level, ItemStack input, Recipe<?> recipe, boolean remainder,
                                                         CallbackInfoReturnable<List<ItemStack>> result) {
        if (recipe instanceof KeepsContents keeps) {
            result.setReturnValue(ItemHelper.multipliedOutput(input, keeps.resultFor(input)));
        }
    }
}
