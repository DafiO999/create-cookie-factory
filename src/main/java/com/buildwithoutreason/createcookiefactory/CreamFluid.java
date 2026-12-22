package com.buildwithoutreason.createcookiefactory;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Sweet cream for sandwiches. It has no block, so it never spills into the world. */
public final class CreamFluid {
    private static final DeferredRegister<FluidType> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, CreateCookieFactory.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, CreateCookieFactory.MOD_ID);

    public static final DeferredHolder<FluidType, FluidType> TYPE = TYPES.register("cream", () -> new FluidType(
            FluidType.Properties.create().descriptionId("fluid.create_cookie_factory.cream").density(1100).viscosity(1800)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid> SOURCE =
            FLUIDS.register("cream", () -> new BaseFlowingFluid.Source(properties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid> FLOWING =
            FLUIDS.register("flowing_cream", () -> new BaseFlowingFluid.Flowing(properties()));

    private CreamFluid() {}

    private static BaseFlowingFluid.Properties properties() {
        return new BaseFlowingFluid.Properties(TYPE, SOURCE, FLOWING);
    }

    static void register(IEventBus modBus) {
        TYPES.register(modBus);
        FLUIDS.register(modBus);
    }
}
