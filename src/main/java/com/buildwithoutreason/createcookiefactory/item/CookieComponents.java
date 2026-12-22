package com.buildwithoutreason.createcookiefactory.item;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CookieComponents {
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CreateCookieFactory.MOD_ID);

    /** The mob a mob cookie was shaped on. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<EntityType<?>>> MOB =
            COMPONENTS.registerComponentType("mob", builder -> builder
                    .persistent(BuiltInRegistries.ENTITY_TYPE.byNameCodec())
                    .networkSynchronized(ByteBufCodecs.registry(Registries.ENTITY_TYPE)));
    /** Covered in chocolate. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> DIPPED =
            COMPONENTS.registerComponentType("dipped", builder -> builder
                    .persistent(Codec.unit(Unit.INSTANCE))
                    .networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));
    /** Held in cookie milk for just long enough. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> DUNKED =
            COMPONENTS.registerComponentType("dunked", builder -> builder
                    .persistent(Codec.unit(Unit.INSTANCE))
                    .networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));
    /** A message someone put into a fortune cookie. Without one, eating it picks a fortune. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Component>> FORTUNE =
            COMPONENTS.registerComponentType("fortune", builder -> builder
                    .persistent(ComponentSerialization.FLAT_CODEC)
                    .networkSynchronized(ComponentSerialization.STREAM_CODEC));
    /** The cookies of a sandwich, bottom first. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> SANDWICH =
            COMPONENTS.registerComponentType("sandwich", builder -> builder
                    .persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC));

    private CookieComponents() {}

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
    }
}
