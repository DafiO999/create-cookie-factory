package com.buildwithoutreason.createcookiefactory;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(CreateCookieFactory.MOD_ID)
public final class CreateCookieFactory {
    public static final String MOD_ID = "create_cookie_factory";

    public CreateCookieFactory(IEventBus modBus) {
        CookieItems.register(modBus);
    }
}
