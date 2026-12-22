package com.buildwithoutreason.createcookiefactory.gametest;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.item.CookieItem;
import com.buildwithoutreason.createcookiefactory.item.CookieItems;
import com.buildwithoutreason.createcookiefactory.item.Sandwich;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllFluids;
import com.simibubi.create.api.equipment.potatoCannon.PotatoCannonProjectileType;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import java.io.IOException;
import java.io.Reader;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Other mods' cookies, milk and chocolate. Run with -PwithMods to load those mods; without them, nothing may break. */
@GameTestHolder(CreateCookieFactory.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CompatTests {
    private static JsonObject json(GameTestHelper helper, Resource resource) {
        try (Reader reader = resource.openAsReader()) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            helper.fail(e.toString());
            throw new AssertionError(e);
        }
    }

    private static Stream<Item> cookiesOfOtherMods() {
        return BuiltInRegistries.ITEM.stream().filter(item -> new ItemStack(item).is(Sandwich.COOKIES) && item != Items.COOKIE
                && !BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(CreateCookieFactory.MOD_ID));
    }

    private static ItemStack pour(GameTestHelper helper, ItemStack cookie, Fluid fluid) {
        IFluidHandlerItem spout = cookie.getCapability(Capabilities.FluidHandler.ITEM);
        helper.assertTrue(spout != null, cookie + " takes fluids");
        helper.assertValueEqual(spout.fill(new FluidStack(fluid, 1000), IFluidHandler.FluidAction.EXECUTE), 100, "poured over " + cookie);
        return spout.getContainer();
    }

    private static Fluid cream() {
        return BuiltInRegistries.FLUID.get(CreateCookieFactory.id("cream"));
    }

    @GameTest(template = "empty")
    public static void namedItemsExist(GameTestHelper helper) {
        var resources = helper.getLevel().getServer().getResourceManager();
        for (String kind : List.of("item", "fluid")) {
            resources.listResources("tags/" + kind, id -> id.getNamespace().equals(CreateCookieFactory.MOD_ID)).forEach((file, resource) -> {
                for (JsonElement value : json(helper, resource).getAsJsonArray("values")) {
                    String id = value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString();
                    if (!id.startsWith("#") && ModList.get().isLoaded(ResourceLocation.parse(id).getNamespace())) {
                        helper.assertTrue((kind.equals("item") ? BuiltInRegistries.ITEM : BuiltInRegistries.FLUID)
                                .containsKey(ResourceLocation.parse(id)), id + " in " + file);
                    }
                }
            });
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesFollowTheirMods(GameTestHelper helper) {
        var level = helper.getLevel();
        var files = level.getServer().getResourceManager().listResources("recipe",
                id -> id.getNamespace().equals(CreateCookieFactory.MOD_ID) && id.getPath().contains("/compat/"));
        helper.assertValueEqual(files.size(), 20, "compat recipes");
        files.forEach((file, resource) -> {
            String mod = json(helper, resource).getAsJsonArray("neoforge:conditions").get(0).getAsJsonObject().get("modid").getAsString();
            var recipe = level.getRecipeManager().byKey(file.withPath(path -> path.substring("recipe/".length(), path.length() - ".json".length())));
            helper.assertValueEqual(recipe.isPresent(), ModList.get().isLoaded(mod), file + " loaded");
            recipe.ifPresent(made -> {
                made.value().getIngredients().forEach(ingredient -> helper.assertTrue(ingredient.getItems().length > 0
                        && Stream.of(ingredient.getItems()).noneMatch(stack -> stack.is(Items.BARRIER)), "ingredients of " + file));
                helper.assertFalse(made.value().getResultItem(level.registryAccess()).isEmpty(), "results of " + file);
            });
        });
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void otherCookiesTakeChocolateAndCream(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        cookiesOfOtherMods().forEach(item -> {
            ItemStack cookie = new ItemStack(item);
            helper.assertTrue(PotatoCannonProjectileType.getTypeForItem(registries, item).isPresent(), item + " as ammo");
            FoodProperties food = cookie.getFoodProperties(null);
            if (food == null) {
                return;
            }
            ItemStack dipped = pour(helper, cookie.copy(), AllFluids.CHOCOLATE.get());
            helper.assertTrue(dipped.is(item) && CookieItem.isDipped(dipped), item + " dips");
            helper.assertValueEqual(dipped.getHoverName().getString(), "Dipped " + cookie.getHoverName().getString(), "name");
            helper.assertValueEqual(dipped.getFoodProperties(null).nutrition(), food.nutrition() + 2, item + " nutrition");
            helper.assertValueEqual(dipped.getCapability(Capabilities.FluidHandler.ITEM)
                    .fill(new FluidStack(AllFluids.CHOCOLATE.get(), 1000), IFluidHandler.FluidAction.SIMULATE), 0, "second coat");
            for (int i = 0; i < food.effects().size(); i++) {
                helper.assertValueEqual(dipped.getFoodProperties(null).effects().get(i).effect().getDuration(),
                        food.effects().get(i).effect().mapDuration(ticks -> ticks * 2), item + " effect " + i);
            }
            ItemStack dunked = CookieItem.dunk(dipped);
            helper.assertValueEqual(dunked.getHoverName().getString(), "Dunked Dipped " + cookie.getHoverName().getString(), "name");
            helper.assertValueEqual(dunked.getFoodProperties(null).nutrition(), food.nutrition() + 3, item + " nutrition with milk");
            ItemStack open = pour(helper, dipped, cream());
            helper.assertTrue(open.is(CookieItems.OPEN_COOKIE_SANDWICH) && Sandwich.canAdd(open, cookie), item + " in a sandwich");
            ItemStack sandwich = Sandwich.of(CookieItems.COOKIE_SANDWICH.get(), Sandwich.cookies(Sandwich.add(open, cookie)));
            var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
            sandwich.finishUsingItem(helper.getLevel(), player);
            food.effects().stream().filter(effect -> effect.probability() >= 1 && !effect.effect().getEffect().value().isInstantenous())
                    .forEach(effect -> helper.assertTrue(player.hasEffect(effect.effect().getEffect()), item + " works in a sandwich"));
        });
        helper.assertTrue(new ItemStack(Items.APPLE).getCapability(Capabilities.FluidHandler.ITEM) == null, "apples are not cookies");
        expectCookies(helper, "farmersdelight", 2);
        expectCookies(helper, "crispy", 23);
        expectCookies(helper, "bakery", 4);
        expectCookies(helper, "garnished", 2);
        expectCookies(helper, "create_confectionery", 2);
        expectCookies(helper, "cookielicious", 8);
        expectCookies(helper, "kafvalentine", 30);
        helper.succeed();
    }

    private static void expectCookies(GameTestHelper helper, String mod, int least) {
        long found = cookiesOfOtherMods().filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(mod)).count();
        helper.assertTrue(!ModList.get().isLoaded(mod) || found >= least, found + " cookies from " + mod);
    }

    @GameTest(template = "empty")
    public static void otherFlourAndChocolateWork(GameTestHelper helper) {
        TagKey<Item> flour = TagKey.create(Registries.ITEM, CreateCookieFactory.id("flour"));
        TagKey<Fluid> chocolate = TagKey.create(Registries.FLUID, CreateCookieFactory.id("chocolate"));
        for (String id : List.of("create:wheat_flour", "farm_and_charm:flour", "garnished:nut_flour")) {
            ResourceLocation key = ResourceLocation.parse(id);
            helper.assertTrue(!ModList.get().isLoaded(key.getNamespace()) || new ItemStack(BuiltInRegistries.ITEM.get(key)).is(flour), id);
        }
        helper.assertTrue(!ModList.get().isLoaded("create_confectionery")
                || BuiltInRegistries.FLUID.get(ResourceLocation.parse("create_confectionery:black_chocolate")).is(chocolate), "black chocolate");
        helper.succeed();
    }

    /** Emptied jars and bottles must come back exactly once. */
    @GameTest(template = "empty")
    public static void jamLeavesItsJar(GameTestHelper helper) {
        if (ModList.get().isLoaded("bakery")) {
            for (String jam : List.of("chocolate_jam", "strawberry_jam", "sweetberry_jam")) {
                ItemStack jar = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("bakery:" + jam))).getCraftingRemainingItem();
                helper.assertTrue(jar.is(BuiltInRegistries.ITEM.get(ResourceLocation.parse("bakery:jar"))), jam + " leaves " + jar);
            }
        }
        helper.succeed();
    }

    /** The milk of Create Mechanical Cow is what our cream asks for. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void mechanicalCowMakesMilk(GameTestHelper helper) {
        if (!ModList.get().isLoaded("mechanical_cow")) {
            helper.succeed();
            return;
        }
        BlockPos cow = new BlockPos(5, 2, 3);
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mechanical_cow:mechanical_cow"));
        helper.setBlock(cow, block.defaultBlockState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.NORTH));
        for (Direction side : Direction.values()) {
            helper.setBlock(cow.relative(side), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, side.getOpposite()));
            CreativeMotorBlockEntity motor = helper.getBlockEntity(cow.relative(side));
            motor.getBehaviour(ScrollValueBehaviour.TYPE).setValue(side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 128 : -128);
        }
        BlockPos pos = helper.absolutePos(cow);
        for (Direction side : Direction.values()) {
            IItemHandler feed = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
            if (feed != null && feed.insertItem(0, new ItemStack(Items.WHEAT, 16), false).getCount() < 16) {
                break;
            }
        }
        helper.succeedWhen(() -> {
            boolean milk = Stream.of(Direction.values()).map(side -> helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, pos, side))
                    .anyMatch(tank -> tank != null && tank.getFluidInTank(0).is(Tags.Fluids.MILK) && tank.getFluidInTank(0).getAmount() >= 250);
            helper.assertTrue(milk, "waiting for milk");
        });
    }
}
