package com.buildwithoutreason.createcookiefactory.client;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.item.CookieComponents;
import com.buildwithoutreason.createcookiefactory.item.CookieItems;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Explains the cookies that no recipe page can show. */
@JeiPlugin
public final class CookieJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return CreateCookieFactory.id("jei");
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        // Only the item list tells mobs apart. Recipes work for every mob.
        ISubtypeInterpreter<ItemStack> byMob = new ISubtypeInterpreter<>() {
            @Override
            @Nullable
            public Object getSubtypeData(ItemStack stack, UidContext context) {
                return context == UidContext.Ingredient ? stack.get(CookieComponents.MOB) : null;
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                return "";
            }
        };
        registration.registerSubtypeInterpreter(CookieItems.RAW_MOB_COOKIE.get(), byMob);
        registration.registerSubtypeInterpreter(CookieItems.MOB_COOKIE.get(), byMob);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (Item item : List.of(CookieItems.RAW_MOB_COOKIE.get(), CookieItems.COOKIE_SANDWICH.get(), CookieItems.DIPPED_COOKIE.get(),
                CookieItems.RAW_FORTUNE_COOKIE.get(), CookieItems.RAW_GIANT_COOKIE.get(), CookieItems.GIANT_COOKIE.get(),
                CookieItems.CHARCOAL_COOKIE.get(), CookieItems.DUNKED_COOKIE.get(), CookieItems.GLASS_OF_COOKIE_MILK.get(),
                CookieItems.COOKIE_JAR.get(), CookieItems.COOKIE_FRAME.get(), CookieItems.COOKIE_TROPHY.get(), CookieItems.OVEN_TIMER.get(),
                CookieItems.COOKIE_MONOCLE.get(), CookieItems.COOKIE_SHIELD.get())) {
            registration.addIngredientInfo(new ItemStack(item), VanillaTypes.ITEM_STACK, Component.translatable(item.getDescriptionId() + ".info"));
        }
    }
}
