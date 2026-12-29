package com.buildwithoutreason.createcookiefactory.item;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.SweetFluid;
import com.buildwithoutreason.createcookiefactory.block.CookieBlocks;
import com.buildwithoutreason.createcookiefactory.block.CookieKinetics;
import com.buildwithoutreason.createcookiefactory.block.Gumdrop;
import com.simibubi.create.content.kinetics.simpleRelays.CogwheelBlockItem;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CookieItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateCookieFactory.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateCookieFactory.MOD_ID);

    public static final DeferredItem<Item> COOKIE_DOUGH = ITEMS.registerSimpleItem("cookie_dough");
    public static final DeferredItem<Item> RAW_COOKIE = ITEMS.registerSimpleItem("raw_cookie");
    public static final DeferredItem<Item> RAW_MOB_COOKIE =
            ITEMS.register("raw_mob_cookie", () -> new RawMobCookieItem(new Item.Properties()));
    public static final DeferredItem<Item> RAW_CINDER_COOKIE = ITEMS.registerSimpleItem("raw_cinder_cookie");
    public static final DeferredItem<Item> RAW_CARDBOARD_COOKIE = ITEMS.registerSimpleItem("raw_cardboard_cookie");
    public static final DeferredItem<Item> RAW_FORTUNE_COOKIE =
            ITEMS.register("raw_fortune_cookie", () -> new RawFortuneCookieItem(new Item.Properties()));
    public static final DeferredItem<Item> RAW_STUDY_COOKIE = ITEMS.registerSimpleItem("raw_study_cookie");
    public static final DeferredItem<Item> RAW_REDSTONE_COOKIE = ITEMS.registerSimpleItem("raw_redstone_cookie");
    public static final Map<Resource, DeferredItem<Item>> RAW_RESOURCE_COOKIES = resources("raw_", Resource::raw);

    // Fireproof, or the wind that makes it would burn it away a moment later.
    public static final DeferredItem<Item> CHARCOAL_COOKIE = ITEMS.register("charcoal_cookie", () -> new CookieItem(
            new Item.Properties().fireResistant().food(CookieItem.food(1, 1.6F)), CookieEffect.CHARCOAL, 0x3A3531));
    public static final DeferredItem<Item> MOB_COOKIE = cookie("mob_cookie", CookieEffect.MOB, 0xDC8B42);
    public static final DeferredItem<Item> HAUNTED_COOKIE = cookie("haunted_cookie", CookieEffect.HAUNTED, 0x6FC7C9);
    public static final DeferredItem<Item> SOGGY_COOKIE = ITEMS.register("soggy_cookie", () -> new CookieItem(
            new Item.Properties().food(CookieItem.food(1, 0.05F)), CookieEffect.NONE, 0x9A7B5C));
    public static final DeferredItem<Item> DIPPED_COOKIE = ITEMS.register("dipped_cookie", () -> new CookieItem(
            new Item.Properties().food(CookieItem.food(4, 1.6F)), CookieEffect.NONE, 0x5E3618));
    public static final DeferredItem<Item> DUNKED_COOKIE = ITEMS.register("dunked_cookie", () -> new CookieItem(
            new Item.Properties().food(CookieItem.food(3, 0.8F)), CookieEffect.NONE, 0xE3B27C));
    public static final DeferredItem<Item> STICKY_COOKIE = cookie("sticky_cookie", CookieEffect.STICKY, 0xF0A92E);
    public static final DeferredItem<Item> CINDER_COOKIE = cookie("cinder_cookie", CookieEffect.CINDER, 0x9C3B2C);
    public static final DeferredItem<Item> CARDBOARD_COOKIE = cookie("cardboard_cookie", CookieEffect.CARDBOARD, 0xB58A5E);
    public static final DeferredItem<Item> FORTUNE_COOKIE = cookie("fortune_cookie", CookieEffect.FORTUNE, 0xE8B45C);
    public static final DeferredItem<Item> STUDY_COOKIE = cookie("study_cookie", CookieEffect.STUDY, 0x8CCB3F);
    public static final DeferredItem<Item> REDSTONE_COOKIE = cookie("redstone_cookie", CookieEffect.REDSTONE, 0xC22A1C);
    public static final Map<Resource, DeferredItem<Item>> RESOURCE_COOKIES = resources("", Resource::cookie);
    public static final DeferredItem<Item> INCOMPLETE_CLOCKWORK_COOKIE = ITEMS.registerSimpleItem("incomplete_clockwork_cookie");
    public static final DeferredItem<Item> CLOCKWORK_COOKIE = cookie("clockwork_cookie", CookieEffect.CLOCKWORK, 0xE0B848);
    public static final DeferredItem<Item> COOKIE_CRUMBS = ITEMS.registerSimpleItem("cookie_crumbs");
    public static final DeferredItem<Item> CRUMB_COOKIE = cookie("crumb_cookie", CookieEffect.CRUMB, 0xB8783C);
    public static final DeferredItem<Item> OPEN_COOKIE_SANDWICH =
            ITEMS.registerSimpleItem("open_cookie_sandwich", new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> COOKIE_SANDWICH =
            ITEMS.register("cookie_sandwich", () -> new SandwichItem(new Item.Properties().food(CookieItem.food(5, 1.6F))));
    public static final DeferredItem<BlockItem> RAW_GIANT_COOKIE = ITEMS.registerSimpleBlockItem(CookieBlocks.RAW_GIANT_COOKIE);
    public static final DeferredItem<BlockItem> GIANT_COOKIE = ITEMS.registerSimpleBlockItem(CookieBlocks.GIANT_COOKIE);
    public static final DeferredItem<BucketItem> CREAM_BUCKET = ITEMS.register("cream_bucket", () -> new SweetBucketItem(
            SweetFluid.CREAM.source.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final DeferredItem<BucketItem> COOKIE_MILK_BUCKET = ITEMS.register("cookie_milk_bucket", () -> new SweetBucketItem(
            SweetFluid.COOKIE_MILK.source.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final DeferredItem<BlockItem> TALL_GLASS = ITEMS.registerSimpleBlockItem(CookieBlocks.TALL_GLASS);
    public static final DeferredItem<Item> GLASS_OF_COOKIE_MILK =
            ITEMS.register("glass_of_cookie_milk", () -> new CookieMilkItem(new Item.Properties()));

    public static final DeferredItem<BlockItem> COOKIE_STAND = ITEMS.registerSimpleBlockItem(CookieBlocks.COOKIE_STAND);
    public static final DeferredItem<BlockItem> COOKIE_JAR = ITEMS.registerSimpleBlockItem(CookieBlocks.COOKIE_JAR);
    public static final DeferredItem<BlockItem> COOKIE_FRAME = ITEMS.registerSimpleBlockItem(CookieBlocks.COOKIE_FRAME);
    public static final DeferredItem<BlockItem> COOKIE_TROPHY =
            ITEMS.registerSimpleBlockItem(CookieBlocks.COOKIE_TROPHY, new Item.Properties().rarity(Rarity.EPIC));
    public static final DeferredItem<BlockItem> OVEN_TIMER = ITEMS.registerSimpleBlockItem(CookieBlocks.OVEN_TIMER);
    public static final DeferredItem<BlockItem> NEON_COOKIE_SIGN = ITEMS.registerSimpleBlockItem(CookieBlocks.NEON_COOKIE_SIGN);
    public static final DeferredItem<BlockItem> COOKIE_CUSHION = ITEMS.registerSimpleBlockItem(CookieBlocks.COOKIE_CUSHION);
    public static final DeferredItem<Item> BAKERS_HAT = ITEMS.register("bakers_hat", () -> new HeadwearItem(new Item.Properties()));
    public static final DeferredItem<Item> COOKIE_MONOCLE = ITEMS.register("cookie_monocle", () -> new HeadwearItem(new Item.Properties()));
    public static final DeferredItem<Item> COOKIE_SHIELD = ITEMS.register("cookie_shield", () -> new CookieShieldItem(new Item.Properties()));

    public static final DeferredItem<Item> GINGERBREAD_DOUGH = ITEMS.registerSimpleItem("gingerbread_dough");
    public static final DeferredItem<Item> GINGERBREAD =
            ITEMS.registerSimpleItem("gingerbread", new Item.Properties().food(CookieItem.food(2, 1.6F)));

    // The cogwheels show where they will go when you point them at another one, as Create's do.
    public static final DeferredItem<BlockItem> CHOCOLATE_SHAFT = ITEMS.registerSimpleBlockItem(CookieKinetics.CHOCOLATE_SHAFT);
    public static final DeferredItem<CogwheelBlockItem> COOKIE_COGWHEEL = ITEMS.register("cookie_cogwheel",
            () -> new CogwheelBlockItem(CookieKinetics.COOKIE_COGWHEEL.get(), new Item.Properties()));
    public static final DeferredItem<CogwheelBlockItem> LARGE_COOKIE_COGWHEEL = ITEMS.register("large_cookie_cogwheel",
            () -> new CogwheelBlockItem(CookieKinetics.LARGE_COOKIE_COGWHEEL.get(), new Item.Properties()));

    static {
        CookieKinetics.CASINGS.forEach(casing -> ITEMS.registerSimpleBlockItem(casing.block()));
        Stream.of(CookieBlocks.COOKIE_BRICKS, CookieBlocks.COOKIE_BRICK_STAIRS, CookieBlocks.COOKIE_BRICK_SLAB, CookieBlocks.COOKIE_TILES,
                CookieBlocks.COOKIE_TILE_STAIRS, CookieBlocks.COOKIE_TILE_SLAB, CookieBlocks.GINGERBREAD_BLOCK, CookieBlocks.ICED_GINGERBREAD_BLOCK,
                CookieBlocks.GINGERBREAD_STAIRS, CookieBlocks.GINGERBREAD_SLAB, CookieBlocks.GINGERBREAD_WALL, CookieBlocks.ICING_TRIM)
                .forEach(ITEMS::registerSimpleBlockItem);
        for (Gumdrop flavor : Gumdrop.values()) {
            ITEMS.registerSimpleBlockItem(CookieBlocks.GUMDROP_LAMPS.get(flavor));
        }
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.create_cookie_factory"))
                    .icon(() -> COOKIE_DOUGH.get().getDefaultInstance())
                    .displayItems((parameters, output) ->
                            ITEMS.getEntries().stream().map(Supplier::get).flatMap(CookieItems::shown).forEach(output::accept))
                    .build());
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MOB_TAB = TABS.register("mobs", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.create_cookie_factory.mobs"))
                    .withTabsBefore(TAB.getKey())
                    .icon(() -> ofMob(MOB_COOKIE.get(), EntityType.CREEPER))
                    .displayItems((parameters, output) ->
                            shownMobs().map(mob -> ofMob(MOB_COOKIE.get(), mob)).forEach(output::accept))
                    .build());

    private CookieItems() {}

    private static Map<Resource, DeferredItem<Item>> resources(String prefix, Function<Resource, Item> item) {
        Map<Resource, DeferredItem<Item>> items = new EnumMap<>(Resource.class);
        for (Resource resource : Resource.values()) {
            items.put(resource, ITEMS.register(prefix + resource.id() + "_cookie", () -> item.apply(resource)));
        }
        return Collections.unmodifiableMap(items);
    }

    /** Every mob that has a spawn egg, those of other mods included. */
    public static Stream<EntityType<?>> shownMobs() {
        return BuiltInRegistries.ENTITY_TYPE.stream().filter(mob -> SpawnEggItem.byId(mob) != null && !mob.is(MobPower.NO_COOKIES));
    }

    private static DeferredItem<Item> cookie(String id, CookieEffect effect, int color) {
        return ITEMS.register(id, () -> new CookieItem(new Item.Properties().food(CookieItem.food(2, 1.6F)), effect, color));
    }

    /** Half-made items stay out of the creative tab, and mob cookies have a tab of their own. */
    private static Stream<ItemStack> shown(Item item) {
        if (item == OPEN_COOKIE_SANDWICH.get() || item == INCOMPLETE_CLOCKWORK_COOKIE.get() || item == MOB_COOKIE.get()) {
            return Stream.empty();
        }
        if (item == COOKIE_SANDWICH.get()) {
            return Stream.of(Sandwich.of(item, List.of(new ItemStack(Items.COOKIE), new ItemStack(Items.COOKIE))));
        }
        return Stream.of(new ItemStack(item));
    }

    public static ItemStack ofMob(Item item, EntityType<?> mob) {
        ItemStack stack = new ItemStack(item);
        stack.set(CookieComponents.MOB, mob);
        return stack;
    }

    /** Vanilla's cookie and every finished cookie of the mod. */
    static Item[] finishedCookies() {
        return Stream.concat(Stream.of(Items.COOKIE), ITEMS.getEntries().stream().map(Supplier::get)
                .filter(CookieItem.class::isInstance)).toArray(Item[]::new);
    }

    /** Finished cookies that can wear a chocolate coat; the plain dipped cookie is an item of its own. */
    public static List<Item> dippable() {
        return Stream.of(finishedCookies()).filter(item -> item != Items.COOKIE && item != DIPPED_COOKIE.get()).toList();
    }

    /** Finished cookies that show the milk they were dunked in; the plain dunked cookie is an item of its own. */
    public static List<Item> dunkable() {
        return Stream.of(finishedCookies()).filter(item -> item != Items.COOKIE && item != DUNKED_COOKIE.get()).toList();
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        TABS.register(modBus);
        modBus.addListener(CookieGlaze::register);
        SweetBucketItem.register(modBus);
        RawFortuneCookieItem.register(modBus);
    }
}
