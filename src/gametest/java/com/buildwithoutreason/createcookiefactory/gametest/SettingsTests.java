package com.buildwithoutreason.createcookiefactory.gametest;

import com.buildwithoutreason.createcookiefactory.CookieConfig;
import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.block.CookieBlocks;
import com.buildwithoutreason.createcookiefactory.item.CookieComponents;
import com.buildwithoutreason.createcookiefactory.item.CookieItems;
import com.buildwithoutreason.createcookiefactory.item.Resource;
import com.buildwithoutreason.createcookiefactory.item.Sandwich;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.ModConfigSpec.ConfigValue;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Settings and advancements. Each setting is back to normal before the test returns, because all tests share them. */
@GameTestHolder(CreateCookieFactory.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SettingsTests {
    private static final BlockPos SPOT = new BlockPos(3, 2, 3);

    private static <T> void with(ConfigValue<T> setting, T value, Runnable test) {
        T normal = setting.get();
        setting.set(value);
        try {
            test.run();
        } finally {
            setting.set(normal);
        }
    }

    private static Player player(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(SPOT.getBottomCenter()));
        return player;
    }

    private static Player eat(GameTestHelper helper, ItemStack cookie) {
        Player player = player(helper);
        cookie.finishUsingItem(helper.getLevel(), player);
        return player;
    }

    private static ItemStack mobCookie(EntityType<?> mob) {
        return CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), mob);
    }

    private static ItemStack resourceCookie(Resource resource) {
        return new ItemStack(CookieItems.RESOURCE_COOKIES.get(resource).get());
    }

    @GameTest(template = "empty")
    public static void effectsFollowTheDurationSetting(GameTestHelper helper) {
        with(CookieConfig.EFFECT_DURATION, 2.5, () -> helper.assertValueEqual(
                eat(helper, resourceCookie(Resource.COAL)).getEffect(MobEffects.MOVEMENT_SPEED).getDuration(), 3000, "longer speed"));
        with(CookieConfig.EFFECT_DURATION, 0.0, () -> helper.assertTrue(
                eat(helper, resourceCookie(Resource.COAL)).getActiveEffects().isEmpty(), "no effect"));
        helper.assertValueEqual(eat(helper, resourceCookie(Resource.COAL)).getEffect(MobEffects.MOVEMENT_SPEED).getDuration(), 1200, "speed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void loudCookiesCanBeTurnedOff(GameTestHelper helper) {
        var pig = helper.spawnWithNoFreeWill(EntityType.PIG, SPOT.east());
        with(CookieConfig.EXPLOSIONS, false, () -> eat(helper, mobCookie(EntityType.CREEPER)));
        helper.assertValueEqual(pig.getHealth(), pig.getMaxHealth(), "health without explosions");
        with(CookieConfig.TELEPORTING, false, () -> {
            Player player = eat(helper, mobCookie(EntityType.ENDERMAN));
            helper.assertValueEqual(player.position(), helper.absoluteVec(SPOT.getBottomCenter()), "place without teleporting");
        });
        pig.discard();
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, SPOT.east());
        with(CookieConfig.LIGHTNING, false, () -> eat(helper, resourceCookie(Resource.COPPER)));
        helper.assertValueEqual(zombie.getHealth(), zombie.getMaxHealth(), "health without lightning");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(LightningBolt.class, zombie.getBoundingBox().inflate(3)).isEmpty(), "no bolt");
        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void amountsAndDoughFollowTheirSettings(GameTestHelper helper) {
        with(CookieConfig.MOB_COOKIES, false, () -> {
            Player player = player(helper);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CookieItems.COOKIE_DOUGH.get(), 2));
            var creeper = helper.spawnWithNoFreeWill(EntityType.CREEPER, SPOT.east());
            CommonHooks.onInteractEntity(player, creeper, InteractionHand.MAIN_HAND);
            helper.assertValueEqual(player.getMainHandItem().getCount(), 2, "dough kept");
            creeper.discard();
        });
        with(CookieConfig.GIANT_COOKIE_FOOD, 3, () -> {
            Player player = player(helper);
            helper.setBlock(SPOT.west().below(), Blocks.STONE);
            helper.setBlock(SPOT.west(), CookieBlocks.GIANT_COOKIE.get());
            player.getFoodData().setFoodLevel(5);
            helper.useBlock(SPOT.west(), player);
            helper.assertValueEqual(player.getFoodData().getFoodLevel(), 8, "food after a smaller slice");
        });
        helper.succeed();
    }

    private static AdvancementHolder advancement(GameTestHelper helper, String name) {
        AdvancementHolder advancement = helper.getLevel().getServer().getAdvancements().get(CreateCookieFactory.id(name));
        helper.assertTrue(advancement != null, "advancement " + name);
        return advancement;
    }

    private static boolean done(GameTestHelper helper, ServerPlayer player, String name) {
        return player.getAdvancements().getOrStartProgress(advancement(helper, name)).isDone();
    }

    private static void got(ServerPlayer player, ItemStack stack) {
        CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), stack);
    }

    @GameTest(template = "empty")
    public static void advancementsAreReachable(GameTestHelper helper) {
        // Never joins, so nothing is sent to it.
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "advancements"), ClientInformation.createDefault());
        long own = helper.getLevel().getServer().getAdvancements().getAllAdvancements().stream()
                .filter(advancement -> advancement.id().getNamespace().equals(CreateCookieFactory.MOD_ID)).count();
        helper.assertValueEqual(own, 13L, "advancements loaded");
        for (ItemStack stack : List.of(new ItemStack(CookieItems.COOKIE_DOUGH.get()), mobCookie(EntityType.CREEPER),
                new ItemStack(CookieItems.CHARCOAL_COOKIE.get()), new ItemStack(CookieItems.HAUNTED_COOKIE.get()),
                Sandwich.of(CookieItems.COOKIE_SANDWICH.get(), List.of(new ItemStack(Items.COOKIE))),
                new ItemStack(CookieItems.CLOCKWORK_COOKIE.get()))) {
            got(player, stack);
        }
        helper.assertFalse(done(helper, player, "winds"), "winds needs all three");
        got(player, new ItemStack(CookieItems.SOGGY_COOKIE.get()));
        helper.assertFalse(done(helper, player, "dipped"), "nothing dipped yet");
        ItemStack dipped = resourceCookie(Resource.IRON);
        dipped.set(CookieComponents.DIPPED, Unit.INSTANCE);
        got(player, dipped);
        for (Resource resource : Resource.values()) {
            CriteriaTriggers.CONSUME_ITEM.trigger(player, resourceCookie(resource));
        }
        CriteriaTriggers.CONSUME_ITEM.trigger(player, new ItemStack(CookieItems.FORTUNE_COOKIE.get()));
        CriteriaTriggers.CONSUME_ITEM.trigger(player, new ItemStack(CookieItems.CRUMB_COOKIE.get()));
        helper.setBlock(SPOT.west(), CookieBlocks.GIANT_COOKIE.get());
        CriteriaTriggers.DEFAULT_BLOCK_USE.trigger(player, helper.absolutePos(SPOT.west()));
        CookieItems.shownMobs().forEach(mob -> got(player, mobCookie(mob)));
        for (String name : List.of("root", "mob_cookie", "cookie_trophy", "resource_cookie", "every_resource", "winds", "dipped", "sandwich",
                "fortune", "clockwork", "crumbs", "giant_cookie")) {
            helper.assertTrue(done(helper, player, name), name + " done");
        }
        helper.succeed();
    }
}
