package com.buildwithoutreason.createcookiefactory.gametest;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.block.CookieBlocks;
import com.buildwithoutreason.createcookiefactory.block.GiantCookieBlock;
import com.buildwithoutreason.createcookiefactory.effect.CookieMobEffects;
import com.buildwithoutreason.createcookiefactory.item.CookieComponents;
import com.buildwithoutreason.createcookiefactory.item.CookieItems;
import com.buildwithoutreason.createcookiefactory.item.MobPower;
import com.buildwithoutreason.createcookiefactory.item.Resource;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
    public static void everyMobHasAPower(GameTestHelper helper) {
        List<EntityType<?>> mobs = CookieItems.shownMobs().filter(mob -> EntityType.getKey(mob).getNamespace().equals("minecraft")).toList();
        helper.assertTrue(mobs.size() >= 78 && mobs.containsAll(List.of(EntityType.WITHER, EntityType.ENDER_DRAGON)), mobs.size() + " mobs");
        List<EntityType<?>> plain = mobs.stream().filter(mob -> MobPower.of(mob) == null).toList();
        helper.assertTrue(plain.isEmpty(), "no power: " + plain);
        for (EntityType<?> mob : mobs) {
            eat(helper, CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), mob));
        }
        helper.succeed();
    }

    /** Powers that reach out to others: monsters only, never the eater or a farm animal. */
    @GameTest(template = "empty")
    public static void mobPowersAroundTheEater(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, SPOT.east());
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, SPOT.west());
        Player player = player(helper);
        for (EntityType<?> mob : List.of(EntityType.WITHER, EntityType.STRAY)) {
            eat(helper, player, CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), mob));
        }
        helper.assertTrue(zombie.hasEffect(MobEffects.WITHER) && zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "monsters suffer");
        helper.assertTrue(pig.getActiveEffects().isEmpty() && player.getActiveEffects().isEmpty(), "nobody else does");
        zombie.setDeltaMovement(Vec3.ZERO);
        eat(helper, player, CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), EntityType.RAVAGER));
        helper.assertTrue(zombie.getDeltaMovement().x > 0.2, "roars push away, not " + zombie.getDeltaMovement());
        ItemEntity item = helper.spawnItem(Items.STICK, 9.5F, 2, 3.5F);
        eat(helper, player, CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), EntityType.ALLAY));
        helper.assertTrue(item.distanceTo(player) < 0.1, "allay cookies bring items");
        player.getFoodData().setFoodLevel(5);
        eat(helper, player, CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), EntityType.PIG));
        helper.assertValueEqual(player.getFoodData().getFoodLevel(), 10, "food after a pig cookie");
        helper.succeed();
    }

    private static ItemStack cookie(Resource resource) {
        return new ItemStack(CookieItems.RESOURCE_COOKIES.get(resource).get());
    }

    @GameTest(template = "empty")
    public static void resourceEffects(GameTestHelper helper) {
        lasts(helper, eat(helper, cookie(Resource.COAL)), MobEffects.MOVEMENT_SPEED, 60);
        lasts(helper, eat(helper, cookie(Resource.IRON)), MobEffects.DAMAGE_RESISTANCE, 45);
        lasts(helper, eat(helper, cookie(Resource.GOLD)), MobEffects.ABSORPTION, 90);
        lasts(helper, eat(helper, cookie(Resource.LAPIS)), MobEffects.LUCK, 180);
        lasts(helper, eat(helper, cookie(Resource.PRISMARINE)), MobEffects.WATER_BREATHING, 120);
        lasts(helper, eat(helper, cookie(Resource.EMERALD)), MobEffects.HERO_OF_THE_VILLAGE, 180);
        lasts(helper, eat(helper, cookie(Resource.DIAMOND)), MobEffects.DIG_SPEED, 90);
        ItemStack dipped = cookie(Resource.COAL);
        dipped.set(CookieComponents.DIPPED, Unit.INSTANCE);
        lasts(helper, eat(helper, dipped), MobEffects.MOVEMENT_SPEED, 120);

        Player player = eat(helper, cookie(Resource.BRASS));
        helper.assertTrue(player.maxUpStep() >= 1, "brass steps up full blocks");
        double reach = player.blockInteractionRange();
        eat(helper, player, cookie(Resource.QUARTZ));
        helper.assertValueEqual(player.blockInteractionRange(), reach + 2, "quartz reach");
        eat(helper, player, cookie(Resource.NETHERITE));
        lasts(helper, player, MobEffects.FIRE_RESISTANCE, 180);
        helper.assertValueEqual(player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 1.0, "netherite knockback resistance");
        eat(helper, player, cookie(Resource.OBSIDIAN));
        player.hurt(helper.getLevel().damageSources().explosion(null, null), 10);
        helper.assertValueEqual(player.getHealth(), 20.0F, "health after an explosion");

        player.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        eat(helper, player, cookie(Resource.ZINC));
        helper.assertTrue(!player.hasEffect(MobEffects.POISON) && player.hasEffect(MobEffects.FIRE_RESISTANCE), "zinc clears harm only");

        Player hungry = player(helper);
        hungry.getFoodData().setFoodLevel(5);
        eat(helper, hungry, cookie(Resource.ANDESITE));
        helper.assertValueEqual(hungry.getFoodData().getFoodLevel(), 11, "food after an andesite cookie");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void resourcesAgainstMonsters(GameTestHelper helper) {
        Zombie near = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, SPOT.east());
        Zombie far = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, SPOT.east(4));
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, SPOT.west());
        Player player = eat(helper, cookie(Resource.AMETHYST));
        helper.assertTrue(near.hasEffect(MobEffects.GLOWING) && far.hasEffect(MobEffects.GLOWING) && !pig.hasEffect(MobEffects.GLOWING),
                "amethyst shows monsters");
        eat(helper, player, cookie(Resource.COPPER));
        helper.assertTrue(near.getHealth() < near.getMaxHealth() && far.getHealth() == far.getMaxHealth()
                && pig.getHealth() == pig.getMaxHealth() && player.getHealth() == 20, "lightning strikes the nearest monster only");
        helper.succeed();
    }

    /** Light and redstone share the player's two blocks. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void glowstoneCookieGivesLight(GameTestHelper helper) {
        Player player = eat(helper, cookie(Resource.GLOWSTONE));
        eat(helper, player, new ItemStack(CookieItems.REDSTONE_COOKIE.get()));
        for (int i = 0; i < 2; i++) {
            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        }
        helper.assertBlockPresent(CookieBlocks.LIGHT_AURA.get(), SPOT.above());
        helper.assertBlockPresent(CookieBlocks.REDSTONE_AURA.get(), SPOT);
        helper.assertValueEqual(helper.getBlockState(SPOT.above()).getLightEmission(helper.getLevel(), helper.absolutePos(SPOT.above())), 15, "light");
        helper.startSequence().thenWaitUntil(() -> helper.assertBlockPresent(Blocks.AIR, SPOT.above()))
                .thenWaitUntil(() -> helper.assertBlockPresent(Blocks.AIR, SPOT)).thenSucceed();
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
        // Bosses stay out of the world: they would wreck the other tests. The dragon is clicked by its parts.
        EnderDragon dragon = EntityType.ENDER_DRAGON.create(helper.getLevel());
        for (Entity target : List.of(EntityType.WITHER.create(helper.getLevel()), dragon.getSubEntities()[0])) {
            EntityType<?> type = target instanceof EnderDragonPart ? EntityType.ENDER_DRAGON : target.getType();
            Player player = player(helper);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CookieItems.COOKIE_DOUGH.get(), 2));
            CommonHooks.onInteractEntity(player, target, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.getInventory().items.stream().anyMatch(stack -> stack.is(CookieItems.RAW_MOB_COOKIE)
                    && stack.get(CookieComponents.MOB) == type), "raw cookies from " + type);
        }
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
