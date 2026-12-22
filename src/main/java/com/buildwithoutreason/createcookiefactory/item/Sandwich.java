package com.buildwithoutreason.createcookiefactory.item;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** The cookies inside a sandwich: one while it is open, two when it can be pressed. */
public final class Sandwich {
    /** Every finished cookie, those of other mods included. */
    public static final TagKey<Item> COOKIES = TagKey.create(Registries.ITEM, CreateCookieFactory.id("cookies"));

    private Sandwich() {}

    public static List<ItemStack> cookies(ItemStack sandwich) {
        return sandwich.getOrDefault(CookieComponents.SANDWICH, ItemContainerContents.EMPTY).nonEmptyStream().toList();
    }

    public static boolean isFull(ItemStack sandwich) {
        return cookies(sandwich).size() == 2;
    }

    public static boolean isLayer(ItemStack cookie) {
        return cookie.is(COOKIES) && !cookie.has(CookieComponents.SANDWICH) && !cookie.is(CookieItems.COOKIE_SANDWICH);
    }

    public static boolean canAdd(ItemStack sandwich, ItemStack cookie) {
        return isLayer(cookie) && cookies(sandwich).size() == 1;
    }

    /** The open sandwich with one more cookie on top. */
    public static ItemStack add(ItemStack sandwich, ItemStack cookie) {
        List<ItemStack> cookies = new ArrayList<>(cookies(sandwich));
        cookies.add(cookie.copyWithCount(1));
        return of(CookieItems.OPEN_COOKIE_SANDWICH.get(), cookies);
    }

    public static ItemStack of(Item item, List<ItemStack> cookies) {
        ItemStack sandwich = new ItemStack(item);
        sandwich.set(CookieComponents.SANDWICH, ItemContainerContents.fromItems(cookies));
        return sandwich;
    }

    /** White past the last cookie: an open sandwich shows its untinted cream there. */
    public static int color(ItemStack sandwich, int index) {
        List<ItemStack> cookies = cookies(sandwich);
        if (cookies.isEmpty()) {
            return CookieItem.color(sandwich);
        }
        return index < cookies.size() ? CookieItem.color(cookies.get(index)) : 0xFFFFFF;
    }
}
