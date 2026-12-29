package com.buildwithoutreason.createcookiefactory.client;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.SweetFluid;
import com.buildwithoutreason.createcookiefactory.block.CookieBlocks;
import com.buildwithoutreason.createcookiefactory.block.RawGiantCookieBlock;
import com.buildwithoutreason.createcookiefactory.item.CookieComponents;
import com.buildwithoutreason.createcookiefactory.item.CookieItem;
import com.buildwithoutreason.createcookiefactory.item.CookieItems;
import com.buildwithoutreason.createcookiefactory.item.MobColors;
import com.buildwithoutreason.createcookiefactory.item.Sandwich;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.model.DynamicFluidContainerModel;

/** Client-only setup; only loaded on the physical client. */
public final class CookieClient {
    private static final int BAKED_TINT = 0xD99A5B;

    private CookieClient() {}

    public static void register(IEventBus modBus, ModContainer mod) {
        mod.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(CookieClient::models);
        modBus.addListener(CookieClient::modelLoaders);
        modBus.addListener(CookieClient::itemColors);
        modBus.addListener(CookieClient::blockColors);
        modBus.addListener(CookieClient::fluids);
        modBus.addListener(CookieClient::renderers);
        Monocle.register(modBus);
        KineticParts.register(modBus);
    }

    private static void models(FMLClientSetupEvent event) {
        PonderIndex.addPlugin(new CookiePonder());
        event.enqueueWork(() -> {
            CookieItems.dippable().forEach(item -> ItemProperties.register(item, CreateCookieFactory.id("dipped"),
                    (stack, level, entity, seed) -> CookieItem.isDipped(stack) ? 1 : 0));
            CookieItems.dunkable().forEach(item -> ItemProperties.register(item, CreateCookieFactory.id("dunked"),
                    (stack, level, entity, seed) -> CookieItem.isDunked(stack) ? 1 : 0));
            ItemProperties.register(CookieItems.COOKIE_SHIELD.get(), CreateCookieFactory.id("bites"),
                    (stack, level, entity, seed) -> (float) stack.getDamageValue() / stack.getMaxDamage());
            ItemProperties.register(CookieItems.COOKIE_SHIELD.get(), ResourceLocation.withDefaultNamespace("blocking"),
                    (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1 : 0);
            ItemProperties.register(CookieItems.OPEN_COOKIE_SANDWICH.get(), CreateCookieFactory.id("full"),
                    (stack, level, entity, seed) -> Sandwich.isFull(stack) ? 1 : 0);
        });
    }

    private static void modelLoaders(ModelEvent.RegisterGeometryLoaders event) {
        event.register(CreateCookieFactory.id("mob_cookie"), MobCookieModel.LOADER);
    }

    private static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> {
            EntityType<?> mob = stack.get(CookieComponents.MOB);
            return layer < 2 ? FastColor.ARGB32.opaque(MobColors.of(mob, layer)) : -1;
        }, CookieItems.RAW_MOB_COOKIE, CookieItems.MOB_COOKIE);
        event.register((stack, layer) -> layer < 2 ? FastColor.ARGB32.opaque(Sandwich.color(stack, layer)) : -1,
                CookieItems.OPEN_COOKIE_SANDWICH, CookieItems.COOKIE_SANDWICH);
        event.register(new DynamicFluidContainerModel.Colors(), CookieItems.CREAM_BUCKET, CookieItems.COOKIE_MILK_BUCKET);
    }

    private static void blockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, layer) ->
                FastColor.ARGB32.lerp((float) state.getValue(RawGiantCookieBlock.BAKE) / (RawGiantCookieBlock.MAX_BAKE + 1),
                        -1, FastColor.ARGB32.opaque(BAKED_TINT)), CookieBlocks.RAW_GIANT_COOKIE.get());
    }

    private static void fluids(RegisterClientExtensionsEvent event) {
        event.registerFluidType(tintedMilk(0xFFFFEFC9), SweetFluid.CREAM.type.get());
        event.registerFluidType(tintedMilk(0xFFEBCDA2), SweetFluid.COOKIE_MILK.type.get());
    }

    private static IClientFluidTypeExtensions tintedMilk(int tint) {
        return new IClientFluidTypeExtensions() {
            private static final ResourceLocation STILL = ResourceLocation.fromNamespaceAndPath("neoforge", "block/milk_still");
            private static final ResourceLocation FLOWING = ResourceLocation.fromNamespaceAndPath("neoforge", "block/milk_flowing");

            @Override
            public ResourceLocation getStillTexture() {
                return STILL;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return FLOWING;
            }

            @Override
            public int getTintColor() {
                return tint;
            }
        };
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CookieBlocks.COOKIE_STAND_ENTITY.get(), CookieHolderRenderer.Stand::new);
        event.registerBlockEntityRenderer(CookieBlocks.COOKIE_JAR_ENTITY.get(), CookieHolderRenderer.Jar::new);
        event.registerBlockEntityRenderer(CookieBlocks.COOKIE_FRAME_ENTITY.get(), CookieHolderRenderer.Frame::new);
        event.registerBlockEntityRenderer(CookieBlocks.TALL_GLASS_ENTITY.get(), CookieHolderRenderer.Glass::new);
    }
}
