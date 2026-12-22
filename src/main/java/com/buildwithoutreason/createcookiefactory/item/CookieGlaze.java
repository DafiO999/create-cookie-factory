package com.buildwithoutreason.createcookiefactory.item;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import java.util.List;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

/**
 * Lets a Spout pour chocolate, cream or cookie milk over any cookie and keep what the cookie already is. A Spout fills anything
 * that takes fluids, so a cookie poses as a container that turns into its covered self.
 */
final class CookieGlaze implements IFluidHandlerItem {
    static final int AMOUNT = 100;
    private static final TagKey<Fluid> CHOCOLATE = TagKey.create(Registries.FLUID, CreateCookieFactory.id("chocolate"));
    private static final TagKey<Fluid> CREAM = TagKey.create(Registries.FLUID, CreateCookieFactory.id("cream"));
    private static final TagKey<Fluid> COOKIE_MILK = TagKey.create(Registries.FLUID, CreateCookieFactory.id("cookie_milk"));

    private ItemStack cookie;

    private CookieGlaze(ItemStack cookie) {
        this.cookie = cookie;
    }

    static void register(RegisterCapabilitiesEvent event) {
        Item[] own = CookieItems.finishedCookies();
        event.registerItem(Capabilities.FluidHandler.ITEM, (stack, context) -> new CookieGlaze(stack), own);
        // Tags say which foods of other mods are cookies, and they load later than this.
        Set<Item> known = Set.of(own);
        Item[] others = BuiltInRegistries.ITEM.stream()
                .filter(item -> item.components().has(DataComponents.FOOD) && !known.contains(item)).toArray(Item[]::new);
        event.registerItem(Capabilities.FluidHandler.ITEM, (stack, context) -> stack.is(Sandwich.COOKIES) ? new CookieGlaze(stack) : null, others);
    }

    private boolean takesChocolate() {
        return !CookieItem.isDipped(cookie);
    }

    private boolean takesCream() {
        return Sandwich.isLayer(cookie);
    }

    private boolean takesMilk() {
        return !CookieItem.isDunked(cookie) && !cookie.is(CookieItems.SOGGY_COOKIE);
    }

    @Override
    public int fill(FluidStack fluid, FluidAction action) {
        boolean chocolate = fluid.is(CHOCOLATE) && takesChocolate();
        boolean cream = fluid.is(CREAM) && takesCream();
        boolean milk = fluid.is(COOKIE_MILK) && takesMilk();
        if (!chocolate && !cream && !milk || fluid.getAmount() < AMOUNT || action.execute() && cookie.getCount() != 1) {
            return 0;
        }
        if (action.execute()) {
            if (cream) {
                cookie = Sandwich.of(CookieItems.OPEN_COOKIE_SANDWICH.get(), List.of(cookie.copy()));
            } else if (milk) {
                cookie = CookieItem.dunk(cookie);
            } else {
                cookie = CookieItem.dip(cookie);
            }
        }
        return AMOUNT;
    }

    @Override
    public ItemStack getContainer() {
        return cookie;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) {
        return takesChocolate() || takesCream() || takesMilk() ? AMOUNT : 0;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack fluid) {
        return fluid.is(CHOCOLATE) || fluid.is(CREAM) || fluid.is(COOKIE_MILK);
    }

    @Override
    public FluidStack drain(FluidStack fluid, FluidAction action) {
        return FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int amount, FluidAction action) {
        return FluidStack.EMPTY;
    }
}
