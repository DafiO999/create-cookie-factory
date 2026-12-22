package com.buildwithoutreason.createcookiefactory.item;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

/**
 * Lets a Spout pour chocolate or cream over any cookie and keep what the cookie already is. A Spout fills anything
 * that takes fluids, so a cookie poses as a container that turns into its covered self.
 */
final class CookieGlaze implements IFluidHandlerItem {
    static final int AMOUNT = 100;
    private static final TagKey<Fluid> CHOCOLATE =
            TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("c", "chocolate"));
    private static final TagKey<Fluid> CREAM = TagKey.create(Registries.FLUID, CreateCookieFactory.id("cream"));

    private ItemStack cookie;

    private CookieGlaze(ItemStack cookie) {
        this.cookie = cookie;
    }

    static void register(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.FluidHandler.ITEM, (stack, context) -> new CookieGlaze(stack), CookieItems.finishedCookies());
    }

    private boolean takesChocolate() {
        return !CookieItem.isDipped(cookie);
    }

    private boolean takesCream() {
        return Sandwich.isLayer(cookie);
    }

    @Override
    public int fill(FluidStack fluid, FluidAction action) {
        boolean chocolate = fluid.is(CHOCOLATE) && takesChocolate();
        boolean cream = fluid.is(CREAM) && takesCream();
        if (!chocolate && !cream || fluid.getAmount() < AMOUNT || action.execute() && cookie.getCount() != 1) {
            return 0;
        }
        if (action.execute()) {
            if (cream) {
                cookie = Sandwich.of(CookieItems.OPEN_COOKIE_SANDWICH.get(), List.of(cookie.copy()));
            } else if (cookie.is(Items.COOKIE)) {
                cookie = cookie.transmuteCopy(CookieItems.DIPPED_COOKIE);
            } else {
                cookie = cookie.copy();
                cookie.set(CookieComponents.DIPPED, Unit.INSTANCE);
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
        return takesChocolate() || takesCream() ? AMOUNT : 0;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack fluid) {
        return fluid.is(CHOCOLATE) || fluid.is(CREAM);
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
