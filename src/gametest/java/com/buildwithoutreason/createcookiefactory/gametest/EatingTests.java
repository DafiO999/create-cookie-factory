package com.buildwithoutreason.createcookiefactory.gametest;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.block.CookieBlocks;
import com.buildwithoutreason.createcookiefactory.block.GiantCookieBlock;
import com.buildwithoutreason.createcookiefactory.effect.CookieMobEffects;
import com.buildwithoutreason.createcookiefactory.item.CookieComponents;
import com.buildwithoutreason.createcookiefactory.item.CookieItems;
import com.buildwithoutreason.createcookiefactory.item.Sandwich;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What every cookie does to whoever eats it. */
@GameTestHolder(CreateCookieFactory.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EatingTests {
    private static final BlockPos SPOT = new BlockPos(5, 2, 3);

    private static Player player(GameTestHelper helper) {
        helper.setBlock(SPOT.below(), Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(SPOT)));
        return player;
    }

    private static Player eat(GameTestHelper helper, ItemStack cookie) {
        Player player = player(helper);
        eat(helper, player, cookie);
        return player;
    }

    private static void eat(GameTestHelper helper, Player player, ItemStack cookie) {
        cookie.finishUsingItem(helper.getLevel(), player);
    }

    private static void lasts(GameTestHelper helper, Player player, Holder<MobEffect> effect, int seconds) {
        MobEffectInstance active = player.getEffect(effect);
        helper.assertTrue(active != null, "missing " + effect.getRegisteredName());
        helper.assertValueEqual(active.getDuration(), seconds * 20, effect.getRegisteredName());
    }

    @GameTest(template = "empty")
    public static void simpleEffects(GameTestHelper helper) {
        lasts(helper, eat(helper, new ItemStack(CookieItems.HAUNTED_COOKIE.get())), MobEffects.INVISIBILITY, 45);
        lasts(helper, eat(helper, new ItemStack(CookieItems.STICKY_COOKIE.get())), CookieMobEffects.STICKY, 60);
        lasts(helper, eat(helper, new ItemStack(CookieItems.CARDBOARD_COOKIE.get())), CookieMobEffects.UNNOTICED, 60);
        lasts(helper, eat(helper, new ItemStack(CookieItems.REDSTONE_COOKIE.get())), CookieMobEffects.CHARGED, 30);
        Player burnt = eat(helper, new ItemStack(CookieItems.CINDER_COOKIE.get()));
        lasts(helper, burnt, MobEffects.FIRE_RESISTANCE, 60);
        helper.assertTrue(burnt.isOnFire() && burnt.getHealth() == 19, "cinder cookies burn a little, health " + burnt.getHealth());
        Player poisoned = player(helper);
        poisoned.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        eat(helper, poisoned, new ItemStack(CookieItems.CHARCOAL_COOKIE.get()));
        helper.assertFalse(poisoned.hasEffect(MobEffects.POISON), "charcoal cures poison");
        for (int i = 0; i < 40; i++) {
            eat(helper, new ItemStack(CookieItems.CRUMB_COOKIE.get()));
            eat(helper, new ItemStack(CookieItems.FORTUNE_COOKIE.get()));
        }
        helper.assertTrue(helper.getLevel().getDayTime() % 24000 >= 0
                && eat(helper, new ItemStack(CookieItems.CLOCKWORK_COOKIE.get())).getActiveEffects().size() == 1, "clockwork gives one effect");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mobPowers(GameTestHelper helper) {
        ItemStack chicken = CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), EntityType.CHICKEN);
        Player player = eat(helper, chicken.copy());
        lasts(helper, player, MobEffects.SLOW_FALLING, 45);
        eat(helper, player, CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), EntityType.COW));
        helper.assertTrue(player.getActiveEffects().isEmpty(), "cow cookies clear effects");
        eat(helper, player, CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), EntityType.SPIDER));
        lasts(helper, player, CookieMobEffects.CLIMBING, 45);
        eat(helper, player, CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), EntityType.SLIME));
        lasts(helper, player, CookieMobEffects.BOUNCY, 45);
        eat(helper, player, CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), EntityType.VILLAGER));
        lasts(helper, player, MobEffects.HERO_OF_THE_VILLAGE, 120);
        chicken.set(CookieComponents.DIPPED, Unit.INSTANCE);
        lasts(helper, eat(helper, chicken), MobEffects.SLOW_FALLING, 90);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, SPOT.offset(1, 0, 0));
        helper.setBlock(SPOT.offset(1, -1, 0), Blocks.STONE);
        eat(helper, player, CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), EntityType.WARDEN));
        helper.assertTrue(pig.hasEffect(MobEffects.GLOWING), "warden cookies reveal mobs");
        float health = player.getHealth();
        eat(helper, player, CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), EntityType.CREEPER));
        helper.assertTrue(player.getHealth() == health && pig.getHealth() < pig.getMaxHealth(), "creeper cookies hurt others only");
        helper.assertBlockPresent(Blocks.STONE, SPOT.below());
        helper.assertTrue(CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), EntityType.CREEPER).getHoverName().getString().equals("Creeper Cookie"),
                "mob cookies are named after the mob");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sandwichGivesBothEffects(GameTestHelper helper) {
        ItemStack sandwich = Sandwich.of(CookieItems.COOKIE_SANDWICH.get(), List.of(new ItemStack(CookieItems.HAUNTED_COOKIE.get()),
                CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), EntityType.CHICKEN)));
        Player player = player(helper);
        helper.assertValueEqual(sandwich.getFoodProperties(player).nutrition(), 5, "sandwich nutrition");
        eat(helper, player, sandwich);
        lasts(helper, player, MobEffects.INVISIBILITY, 45);
        lasts(helper, player, MobEffects.SLOW_FALLING, 45);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void studyCookieGivesExperience(GameTestHelper helper) {
        eat(helper, new ItemStack(CookieItems.STUDY_COOKIE.get()));
        int experience = helper.getEntities(EntityType.EXPERIENCE_ORB, SPOT, 3).stream().mapToInt(ExperienceOrb::getValue).sum();
        helper.assertValueEqual(experience, 3, "experience");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void redstoneCookiePowersLamps(GameTestHelper helper) {
        helper.setBlock(SPOT.east(), Blocks.REDSTONE_LAMP);
        Player player = eat(helper, new ItemStack(CookieItems.REDSTONE_COOKIE.get()));
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        helper.startSequence()
                .thenExecuteAfter(1, () -> helper.assertBlockProperty(SPOT.east(), RedstoneLampBlock.LIT, true))
                // The mock player isn't in the world, so the signal finds nobody and fades.
                .thenWaitUntil(() -> helper.assertBlockPresent(Blocks.AIR, SPOT))
                .thenWaitUntil(() -> helper.assertBlockProperty(SPOT.east(), RedstoneLampBlock.LIT, false))
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void cardboardHidesSneakers(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, SPOT.east());
        Player player = eat(helper, new ItemStack(CookieItems.CARDBOARD_COOKIE.get()));
        zombie.setTarget(player);
        helper.assertTrue(zombie.getTarget() == player, "standing players are noticed");
        zombie.setTarget(null);
        player.setPose(Pose.CROUCHING);
        zombie.setTarget(player);
        helper.assertTrue(zombie.getTarget() == null, "sneaking players are not");
        helper.assertTrue(player.getVisibilityPercent(zombie) == 0, "sneaking players are out of sight");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bouncyLandingsDontHurt(GameTestHelper helper) {
        Player player = eat(helper, CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), EntityType.SLIME));
        player.causeFallDamage(20, 1, helper.getLevel().damageSources().fall());
        helper.assertValueEqual(player.getHealth(), 20.0F, "health");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void doughTakesMobShape(GameTestHelper helper) {
        for (EntityType<?> type : List.of(EntityType.CREEPER, EntityType.VILLAGER, EntityType.HORSE)) {
            Player player = player(helper);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CookieItems.COOKIE_DOUGH.get(), 2));
            var mob = helper.spawn(type, SPOT.east());
            CommonHooks.onInteractEntity(player, mob, InteractionHand.MAIN_HAND);
            ItemStack raw = CookieItems.ofMob(CookieItems.RAW_MOB_COOKIE.get(), type);
            helper.assertTrue(player.getInventory().items.stream().anyMatch(stack -> ItemStack.isSameItemSameComponents(stack, raw)
                    && stack.getCount() == 4), "4 raw cookies from " + type);
            helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "dough left");
            mob.discard();
        }
        Player player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CookieItems.COOKIE_DOUGH.get()));
        var wither = helper.spawnWithNoFreeWill(EntityType.WITHER, SPOT.above(2));
        CommonHooks.onInteractEntity(player, wither, InteractionHand.MAIN_HAND);
        wither.discard();
        helper.assertTrue(player.getMainHandItem().is(CookieItems.COOKIE_DOUGH), "bosses don't work");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void giantCookieIsSharedBySlice(GameTestHelper helper) {
        Player player = player(helper);
        BlockPos pos = SPOT.east();
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, CookieBlocks.GIANT_COOKIE.get());
        for (int slice = 1; slice <= GiantCookieBlock.MAX_BITES + 1; slice++) {
            helper.assertBlockPresent(CookieBlocks.GIANT_COOKIE.get(), pos);
            player.getFoodData().setFoodLevel(5);
            helper.useBlock(pos, player);
            helper.assertValueEqual(player.getFoodData().getFoodLevel(), 11, "food after slice " + slice);
        }
        helper.assertBlockPresent(Blocks.AIR, pos);
        helper.succeed();
    }
}
