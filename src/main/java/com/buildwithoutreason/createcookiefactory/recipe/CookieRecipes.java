package com.buildwithoutreason.createcookiefactory.recipe;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.item.CookieComponents;
import com.buildwithoutreason.createcookiefactory.item.CookieItems;
import com.buildwithoutreason.createcookiefactory.item.Sandwich;
import com.simibubi.create.content.kinetics.deployer.DeployerRecipeSearchEvent;
import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCookingSerializer;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Recipes that a fixed result can't describe. Everything else is plain Create and vanilla recipe data. */
public final class CookieRecipes {
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, CreateCookieFactory.MOD_ID);

    static final DeferredHolder<RecipeSerializer<?>, SimpleCookingSerializer<Smelting>> SMELTING =
            SERIALIZERS.register("smelting", () -> new SimpleCookingSerializer<>(Smelting::new, 200));
    static final DeferredHolder<RecipeSerializer<?>, SimpleCookingSerializer<Smoking>> SMOKING =
            SERIALIZERS.register("smoking", () -> new SimpleCookingSerializer<>(Smoking::new, 100));
    static final DeferredHolder<RecipeSerializer<?>, SimpleCookingSerializer<Campfire>> CAMPFIRE =
            SERIALIZERS.register("campfire_cooking", () -> new SimpleCookingSerializer<>(Campfire::new, 600));
    static final DeferredHolder<RecipeSerializer<?>, StandardProcessingRecipe.Serializer<SandwichPressing>> SANDWICH =
            SERIALIZERS.register("sandwich_pressing", () -> new StandardProcessingRecipe.Serializer<>(SandwichPressing::new));

    private CookieRecipes() {}

    public static void register(IEventBus modBus) {
        SERIALIZERS.register(modBus);
        NeoForge.EVENT_BUS.addListener(CookieRecipes::deploy);
    }

    /** A Deployer closes a sandwich with the cookie it holds, and folds a named paper in as a fortune. */
    private static void deploy(DeployerRecipeSearchEvent event) {
        ItemStack target = event.getInventory().getItem(0);
        ItemStack held = event.getInventory().getItem(1);
        if (target.is(CookieItems.OPEN_COOKIE_SANDWICH) && Sandwich.canAdd(target, held)) {
            offer(event, "close_sandwich", Sandwich.add(target, held));
        } else if (target.is(CookieItems.COOKIE_DOUGH) && held.is(Items.PAPER) && held.has(DataComponents.CUSTOM_NAME)) {
            ItemStack cookies = new ItemStack(CookieItems.RAW_FORTUNE_COOKIE.get(), 4);
            cookies.set(CookieComponents.FORTUNE, held.get(DataComponents.CUSTOM_NAME));
            offer(event, "named_fortune", cookies);
        }
    }

    private static void offer(DeployerRecipeSearchEvent event, String name, ItemStack result) {
        event.addRecipe(() -> Optional.of(new RecipeHolder<>(CreateCookieFactory.id(name), new Deployed(result))), 150);
    }

    static final class Smelting extends SmeltingRecipe implements KeepsContents {
        Smelting(String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience, int time) {
            super(group, category, ingredient, result, experience, time);
        }

        @Override
        public ItemStack resultFor(ItemStack input) {
            return KeepsContents.copy(input, result);
        }

        @Override
        public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
            return resultFor(input.item());
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return SMELTING.get();
        }
    }

    static final class Smoking extends SmokingRecipe implements KeepsContents {
        Smoking(String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience, int time) {
            super(group, category, ingredient, result, experience, time);
        }

        @Override
        public ItemStack resultFor(ItemStack input) {
            return KeepsContents.copy(input, result);
        }

        @Override
        public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
            return resultFor(input.item());
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return SMOKING.get();
        }
    }

    static final class Campfire extends CampfireCookingRecipe implements KeepsContents {
        Campfire(String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience, int time) {
            super(group, category, ingredient, result, experience, time);
        }

        @Override
        public ItemStack resultFor(ItemStack input) {
            return KeepsContents.copy(input, result);
        }

        @Override
        public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
            return resultFor(input.item());
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return CAMPFIRE.get();
        }
    }

    /** Presses an open sandwich, once it has both of its cookies. */
    static final class SandwichPressing extends PressingRecipe implements KeepsContents {
        SandwichPressing(ProcessingRecipeParams params) {
            super(params);
        }

        @Override
        public boolean matches(SingleRecipeInput input, Level level) {
            return super.matches(input, level) && Sandwich.isFull(input.item());
        }

        @Override
        public ItemStack resultFor(ItemStack input) {
            return KeepsContents.copy(input, getRollableResults().getFirst().getStack());
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return SANDWICH.get();
        }
    }

    /** Built on the spot for one Deployer action and never saved, so it has no serializer. */
    private record Deployed(ItemStack result) implements Recipe<RecipeInput> {
        @Override
        public boolean matches(RecipeInput input, Level level) {
            return true;
        }

        @Override
        public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
            return result.copy();
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return true;
        }

        @Override
        public ItemStack getResultItem(HolderLookup.Provider registries) {
            return result;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            throw new UnsupportedOperationException("Deployer actions are never saved");
        }

        @Override
        public RecipeType<?> getType() {
            throw new UnsupportedOperationException("Deployer actions are never looked up");
        }
    }
}
