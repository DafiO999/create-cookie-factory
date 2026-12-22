package com.buildwithoutreason.createcookiefactory;

import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.DeferredSoundType;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sounds made of vanilla ones, so each can have its own subtitle. */
public final class CookieSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, CreateCookieFactory.MOD_ID);

    public static final Supplier<SoundEvent> CRUNCH = sound("crunch");
    public static final Supplier<SoundEvent> BREAK = sound("break");
    public static final Supplier<SoundEvent> CLINK = sound("clink");
    public static final Supplier<SoundEvent> DUNK = sound("dunk");
    public static final Supplier<SoundEvent> PLOP = sound("plop");
    public static final Supplier<SoundEvent> WIND = sound("wind");
    public static final Supplier<SoundEvent> TICK = sound("tick");
    public static final Supplier<SoundEvent> DING = sound("ding");

    /** For blocks made of cookies: every step is a bite. */
    public static final SoundType COOKIE = new DeferredSoundType(0.8F, 1, BREAK, CRUNCH, BREAK, CRUNCH, CRUNCH);

    private CookieSounds() {}

    private static Supplier<SoundEvent> sound(String id) {
        return SOUNDS.register(id, () -> SoundEvent.createVariableRangeEvent(CreateCookieFactory.id(id)));
    }

    static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
