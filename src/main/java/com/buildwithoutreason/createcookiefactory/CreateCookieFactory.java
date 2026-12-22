package com.buildwithoutreason.createcookiefactory;

import com.buildwithoutreason.createcookiefactory.block.CookieBlocks;
import com.buildwithoutreason.createcookiefactory.client.CookieClient;
import com.buildwithoutreason.createcookiefactory.effect.CookieMobEffects;
import com.buildwithoutreason.createcookiefactory.effect.EffectEvents;
import com.buildwithoutreason.createcookiefactory.item.CookieComponents;
import com.buildwithoutreason.createcookiefactory.item.CookieItems;
import com.buildwithoutreason.createcookiefactory.recipe.CookieRecipes;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(CreateCookieFactory.MOD_ID)
public final class CreateCookieFactory {
    public static final String MOD_ID = "create_cookie_factory";

    public CreateCookieFactory(IEventBus modBus, Dist dist) {
        CookieComponents.register(modBus);
        CookieMobEffects.register(modBus);
        CreamFluid.register(modBus);
        CookieBlocks.register(modBus);
        CookieItems.register(modBus);
        CookieRecipes.register(modBus);
        MobCookieHit.register(modBus);
        EffectEvents.register(NeoForge.EVENT_BUS);
        MobDough.register(NeoForge.EVENT_BUS);
        if (dist.isClient()) {
            CookieClient.register(modBus);
        }
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
