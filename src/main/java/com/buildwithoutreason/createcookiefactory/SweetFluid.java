package com.buildwithoutreason.createcookiefactory;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** The mod's milky fluids. They have no block, so they never spill into the world. */
public final class SweetFluid {
    private static final DeferredRegister<FluidType> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, CreateCookieFactory.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, CreateCookieFactory.MOD_ID);

    /** Holds sandwiches together. */
    public static final SweetFluid CREAM = new SweetFluid("cream", 1100, 1800);
    /** Milk with cookie crumbs, to drink and to dunk cookies in. */
    public static final SweetFluid COOKIE_MILK = new SweetFluid("cookie_milk", 1030, 1100);

    public final DeferredHolder<FluidType, FluidType> type;
    public final DeferredHolder<Fluid, BaseFlowingFluid> source;
    public final DeferredHolder<Fluid, BaseFlowingFluid> flowing;

    private SweetFluid(String id, int density, int viscosity) {
        type = TYPES.register(id, () -> new FluidType(FluidType.Properties.create()
                .descriptionId("fluid.create_cookie_factory." + id).density(density).viscosity(viscosity)));
        source = FLUIDS.register(id, () -> new BaseFlowingFluid.Source(properties()));
        flowing = FLUIDS.register("flowing_" + id, () -> new BaseFlowingFluid.Flowing(properties()));
    }

    private BaseFlowingFluid.Properties properties() {
        return new BaseFlowingFluid.Properties(type, source, flowing);
    }

    static void register(IEventBus modBus) {
        TYPES.register(modBus);
        FLUIDS.register(modBus);
    }
}
