package com.buildwithoutreason.createcookiefactory.client;

import com.buildwithoutreason.createcookiefactory.item.CookieComponents;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.NeoForgeRenderTypes;
import net.neoforged.neoforge.client.RenderTypeGroup;
import net.neoforged.neoforge.client.model.CompositeModel;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import net.neoforged.neoforge.client.model.geometry.UnbakedGeometryHelper;
import org.jetbrains.annotations.Nullable;

/**
 * A flat item that shows the face of the mob it was shaped on. Every mob listed in the model has a picture of its own, on a
 * biscuit in the shape of its group, and the coatings of that shape go on top. All other mobs get the model's plain layers,
 * the first two of them tinted like the mob's spawn egg.
 */
record MobCookieModel(ResourceLocation pictures, List<ResourceLocation> coatings, Map<ResourceLocation, String> shapes) implements IUnbakedGeometry<MobCookieModel> {
    private static final int TINTED_LAYERS = 2;

    static final IGeometryLoader<MobCookieModel> LOADER = new IGeometryLoader<>() {
        @Override
        public MobCookieModel read(JsonObject json, JsonDeserializationContext context) {
            List<ResourceLocation> coatings = new ArrayList<>();
            GsonHelper.getAsJsonArray(json, "coatings").forEach(coating -> coatings.add(ResourceLocation.parse(coating.getAsString())));
            Map<ResourceLocation, String> shapes = new HashMap<>();
            GsonHelper.getAsJsonObject(json, "shapes").entrySet().forEach(shape -> shape.getValue().getAsJsonArray()
                    .forEach(mob -> shapes.put(ResourceLocation.parse(mob.getAsString()), shape.getKey())));
            return new MobCookieModel(ResourceLocation.parse(GsonHelper.getAsString(json, "pictures")), coatings, shapes);
        }
    };

    @Override
    public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> sprites,
            ModelState state, ItemOverrides overrides) {
        List<TextureAtlasSprite> plain = new ArrayList<>();
        for (int layer = 0; context.hasMaterial("layer" + layer); layer++) {
            plain.add(sprites.apply(context.getMaterial("layer" + layer)));
        }
        Map<EntityType<?>, BakedModel> byMob = new HashMap<>();
        shapes.forEach((id, shape) -> BuiltInRegistries.ENTITY_TYPE.getOptional(id).ifPresent(mob -> {
            List<TextureAtlasSprite> layers = new ArrayList<>();
            layers.add(sprites.apply(picture(pictures, shape + "/" + id.getPath())));
            coatings.forEach(coating -> layers.add(sprites.apply(picture(coating, shape))));
            byMob.put(mob, layers(context, state, layers, TINTED_LAYERS, ItemOverrides.EMPTY));
        }));
        return layers(context, state, plain, 0, new ByMob(overrides, byMob));
    }

    private static Material picture(ResourceLocation folder, String name) {
        return new Material(InventoryMenu.BLOCK_ATLAS, folder.withSuffix("/" + name));
    }

    /** The tint of a layer goes by its number, so layers with colors of their own start after the tinted ones. */
    private static BakedModel layers(IGeometryBakingContext context, ModelState state, List<TextureAtlasSprite> layers, int first,
            ItemOverrides overrides) {
        var renderTypes = new RenderTypeGroup(RenderType.translucent(), NeoForgeRenderTypes.ITEM_UNSORTED_TRANSLUCENT.get());
        var model = CompositeModel.Baked.builder(context, layers.getFirst(), overrides, context.getTransforms());
        for (int layer = 0; layer < layers.size(); layer++) {
            TextureAtlasSprite sprite = layers.get(layer);
            model.addQuads(renderTypes, UnbakedGeometryHelper.bakeElements(
                    UnbakedGeometryHelper.createUnbakedItemElements(first + layer, sprite), material -> sprite, state));
        }
        return model.build();
    }

    /** Chooses the dipped or dunked model first, as the model file says, and then the mob in it. */
    private static final class ByMob extends ItemOverrides {
        private final ItemOverrides states;
        private final Map<EntityType<?>, BakedModel> byMob;

        ByMob(ItemOverrides states, Map<EntityType<?>, BakedModel> byMob) {
            this.states = states;
            this.byMob = byMob;
        }

        @Nullable
        @Override
        public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
            BakedModel state = states.resolve(model, stack, level, entity, seed);
            if (state != null && state != model) {
                return state.getOverrides().resolve(state, stack, level, entity, seed);
            }
            return byMob.getOrDefault(stack.get(CookieComponents.MOB), model);
        }
    }
}
