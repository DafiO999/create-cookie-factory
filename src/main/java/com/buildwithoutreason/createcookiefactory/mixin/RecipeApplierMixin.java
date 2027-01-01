package com.buildwithoutreason.createcookiefactory.mixin;

import com.buildwithoutreason.createcookiefactory.recipe.KeepsContents;
import com.simibubi.create.foundation.item.ItemHelper;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Create's machines only read a recipe's fixed result. Mob, fortune and sandwich recipes need the input too. */
@Mixin(RecipeApplier.class)
abstract class RecipeApplierMixin {
    /** Create 6.0.7 and later. */
    @Group(name = "keepContents", min = 1, max = 1)
    @Inject(method = "applyRecipeOn(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/crafting/Recipe;Z)Ljava/util/List;",
            at = @At("HEAD"), cancellable = true)
    private static void createCookieFactory$keepContents(Level level, ItemStack input, Recipe<?> recipe, boolean remainder,
                                                         CallbackInfoReturnable<List<ItemStack>> result) {
        createCookieFactory$keep(input, recipe, result);
    }

    /** Create before 6.0.7. */
    @Group(name = "keepContents", min = 1, max = 1)
    @Inject(method = "applyRecipeOn(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/crafting/Recipe;)Ljava/util/List;",
            at = @At("HEAD"), cancellable = true)
    private static void createCookieFactory$keepContentsEarly(Level level, ItemStack input, Recipe<?> recipe,
                                                              CallbackInfoReturnable<List<ItemStack>> result) {
        createCookieFactory$keep(input, recipe, result);
    }

    @Unique
    private static void createCookieFactory$keep(ItemStack input, Recipe<?> recipe, CallbackInfoReturnable<List<ItemStack>> result) {
        if (recipe instanceof KeepsContents keeps) {
            result.setReturnValue(ItemHelper.multipliedOutput(input, keeps.resultFor(input)));
        }
    }
}
