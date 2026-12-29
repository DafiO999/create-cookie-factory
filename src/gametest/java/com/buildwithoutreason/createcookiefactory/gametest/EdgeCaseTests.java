package com.buildwithoutreason.createcookiefactory.gametest;

import com.buildwithoutreason.createcookiefactory.CookieConfig;
import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.MobCookieHit;
import com.buildwithoutreason.createcookiefactory.SweetFluid;
import com.buildwithoutreason.createcookiefactory.block.CookieBlocks;
import com.buildwithoutreason.createcookiefactory.block.CookieFrameBlockEntity;
import com.buildwithoutreason.createcookiefactory.block.CookieHolderBlockEntity;
import com.buildwithoutreason.createcookiefactory.block.OvenTimerBlock;
import com.buildwithoutreason.createcookiefactory.block.TallGlassBlock;
import com.buildwithoutreason.createcookiefactory.block.TallGlassBlockEntity;
import com.buildwithoutreason.createcookiefactory.effect.CookieMobEffects;
import com.buildwithoutreason.createcookiefactory.item.CookieComponents;
import com.buildwithoutreason.createcookiefactory.item.CookieItem;
import com.buildwithoutreason.createcookiefactory.item.CookieItems;
import com.buildwithoutreason.createcookiefactory.item.CookieMilkItem;
import com.buildwithoutreason.createcookiefactory.item.MobPower;
import com.buildwithoutreason.createcookiefactory.item.RawFortuneCookieItem;
import com.buildwithoutreason.createcookiefactory.item.Resource;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.equipment.potatoCannon.PotatoProjectileEntityHitAction;
import com.simibubi.create.content.logistics.funnel.FunnelBlock;
import com.simibubi.create.content.logistics.funnel.FunnelBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.ModConfigSpec.ConfigValue;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Rare situations: two players at once, full inventories, odd settings, saving, automation and blocks that break. */
@GameTestHolder(CreateCookieFactory.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EdgeCaseTests {
    private static final BlockPos SPOT = new BlockPos(5, 2, 4);

    private static Player player(GameTestHelper helper, GameType mode) {
        Player player = helper.makeMockPlayer(mode);
        player.getAbilities().instabuild = mode == GameType.CREATIVE;
        player.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(SPOT.south(2))));
        return player;
    }

    private static Player player(GameTestHelper helper) {
        return player(helper, GameType.SURVIVAL);
    }

    private static void place(GameTestHelper helper, Block block) {
        helper.setBlock(SPOT.below(), Blocks.STONE);
        helper.setBlock(SPOT, block);
    }

    private static void frame(GameTestHelper helper) {
        helper.setBlock(SPOT.north(), Blocks.STONE);
        helper.setBlock(SPOT, CookieBlocks.COOKIE_FRAME.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
    }

    private static void click(GameTestHelper helper, Player player, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        BlockPos pos = helper.absolutePos(SPOT);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, true);
        BlockState state = helper.getBlockState(SPOT);
        if (!state.useItemOn(held, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
            state.useWithoutItem(helper.getLevel(), player, hit);
        }
    }

    private static int inside(GameTestHelper helper) {
        CookieHolderBlockEntity holder = helper.getBlockEntity(SPOT);
        return holder.cookies().stream().mapToInt(ItemStack::getCount).sum();
    }

    private static int carried(Player player) {
        return player.getInventory().items.stream().filter(stack -> stack.getItem() instanceof CookieItem || stack.is(Items.COOKIE))
                .mapToInt(ItemStack::getCount).sum();
    }

    private static int dropped(GameTestHelper helper, ItemLike item) {
        return helper.getEntities(EntityType.ITEM, SPOT, 6).stream().filter(drop -> drop.getItem().is(item.asItem()))
                .mapToInt(drop -> drop.getItem().getCount()).sum();
    }

    private static <T> void with(ConfigValue<T> setting, T value, Runnable test) {
        T normal = setting.get();
        setting.set(value);
        try {
            test.run();
        } finally {
            setting.set(normal);
        }
    }

    // Two players, full inventories and creative mode

    @GameTest(template = "empty")
    public static void twoPlayersNeverDuplicateCookies(GameTestHelper helper) {
        for (Block block : List.of(CookieBlocks.COOKIE_STAND.get(), CookieBlocks.COOKIE_JAR.get(), CookieBlocks.TALL_GLASS.get())) {
            helper.setBlock(SPOT, Blocks.AIR);
            place(helper, block);
            if (block == CookieBlocks.TALL_GLASS.get()) {
                helper.setBlock(SPOT, block.defaultBlockState().setValue(TallGlassBlock.LEVEL, 4));
            }
            Player one = player(helper);
            Player two = player(helper);
            one.getInventory().selected = 8;
            two.getInventory().selected = 8;
            one.getInventory().setItem(5, new ItemStack(CookieItems.STICKY_COOKIE.get(), 10));
            two.getInventory().setItem(5, new ItemStack(CookieItems.CINDER_COOKIE.get(), 10));
            for (int i = 0; i < 40; i++) {
                Player player = i % 2 == 0 ? one : two;
                int slot = 0;
                while (i % 3 == 0 && slot < 7 && player.getInventory().getItem(slot).isEmpty()) {
                    slot++;
                }
                ItemStack held = i % 3 == 0 ? player.getInventory().removeItemNoUpdate(slot) : ItemStack.EMPTY;
                click(helper, player, held);
                ItemStack back = player.getMainHandItem().copy();
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                if (!back.isEmpty()) {
                    player.getInventory().add(back);
                }
                helper.assertValueEqual(inside(helper) + carried(one) + carried(two), 20, block + " after click " + i);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fullInventoryDropsTheCookie(GameTestHelper helper) {
        for (Block block : List.of(CookieBlocks.COOKIE_STAND.get(), CookieBlocks.COOKIE_JAR.get())) {
            helper.killAllEntities();
            place(helper, block);
            Player player = player(helper);
            click(helper, player, new ItemStack(CookieItems.STICKY_COOKIE.get()));
            for (int slot = 0; slot < 36; slot++) {
                player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
            }
            click(helper, player, player.getMainHandItem());
            helper.assertValueEqual(inside(helper), 0, "cookies left in " + block);
            int found = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(4)).stream()
                    .filter(drop -> drop.getItem().is(CookieItems.STICKY_COOKIE)).mapToInt(drop -> drop.getItem().getCount()).sum();
            helper.assertValueEqual(found, 1, "cookies dropped by " + block);
        }
        Player player = player(helper);
        for (int slot = 0; slot < 36; slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CookieItems.COOKIE_DOUGH.get(), 2));
        var cow = helper.spawnWithNoFreeWill(EntityType.COW, SPOT.east(2));
        CommonHooks.onInteractEntity(player, cow, InteractionHand.MAIN_HAND);
        int raw = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(4)).stream()
                .filter(drop -> drop.getItem().is(CookieItems.RAW_MOB_COOKIE)).mapToInt(drop -> drop.getItem().getCount()).sum();
        helper.assertValueEqual(raw, 4, "raw mob cookies dropped");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creativePlayersKeepTheirItems(GameTestHelper helper) {
        Player player = player(helper, GameType.CREATIVE);
        for (Block block : List.of(CookieBlocks.COOKIE_STAND.get(), CookieBlocks.COOKIE_JAR.get())) {
            place(helper, block);
            click(helper, player, new ItemStack(CookieItems.STICKY_COOKIE.get(), 5));
            helper.assertValueEqual(player.getMainHandItem().getCount(), 5, "cookies in hand");
            helper.assertTrue(inside(helper) > 0, block + " got one");
        }
        ItemStack dough = new ItemStack(CookieItems.COOKIE_DOUGH.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, dough);
        var cow = helper.spawnWithNoFreeWill(EntityType.COW, SPOT.east(2));
        CommonHooks.onInteractEntity(player, cow, InteractionHand.MAIN_HAND);
        helper.assertValueEqual(dough.getCount(), 2, "dough in hand");
        helper.succeed();
    }

    // Saving

    private static <T extends BlockEntity> T reload(GameTestHelper helper, T entity) {
        var registries = helper.getLevel().registryAccess();
        CompoundTag tag = entity.saveWithFullMetadata(registries);
        @SuppressWarnings("unchecked")
        T loaded = (T) BlockEntity.loadStatic(entity.getBlockPos(), entity.getBlockState(), tag, registries);
        helper.assertTrue(loaded != null, "loads again");
        helper.assertValueEqual(loaded.saveWithFullMetadata(registries), tag, "saved data after a reload");
        return loaded;
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void contentsSurviveSaving(GameTestHelper helper) {
        place(helper, CookieBlocks.COOKIE_JAR.get());
        CookieHolderBlockEntity jar = helper.getBlockEntity(SPOT);
        for (EntityType<?> mob : List.of(EntityType.COW, EntityType.PIG, EntityType.WITHER, EntityType.ENDER_DRAGON)) {
            ItemStack cookies = CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), mob);
            cookies.setCount(64);
            helper.assertTrue(jar.put(cookies).isEmpty(), "fits");
        }
        List<ItemStack> loaded = reload(helper, jar).cookies();
        helper.assertTrue(ItemStack.listMatches(loaded, jar.cookies()), "jar holds " + loaded);
        frame(helper);
        CookieFrameBlockEntity frame = helper.getBlockEntity(SPOT);
        frame.setTitle(Component.literal("§cBaker \"of\" the week ✓"));
        frame.put(new ItemStack(Items.COOKIE));
        helper.assertValueEqual(reload(helper, frame).title(), frame.title(), "title");
        place(helper, CookieBlocks.OVEN_TIMER.get());
        click(helper, player(helper), ItemStack.EMPTY);
        helper.runAfterDelay(35, () -> {
            CompoundTag timer = reload(helper, (BlockEntity) helper.getBlockEntity(SPOT)).saveWithoutMetadata(helper.getLevel().registryAccess());
            helper.assertTrue(timer.getInt("left") > 50 && timer.getInt("left") < 75, "timer " + timer);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void glassKeepsSoakingAfterSaving(GameTestHelper helper) {
        place(helper, CookieBlocks.TALL_GLASS.get());
        helper.setBlock(SPOT, CookieBlocks.TALL_GLASS.get().defaultBlockState().setValue(TallGlassBlock.LEVEL, 4));
        TallGlassBlockEntity glass = helper.getBlockEntity(SPOT);
        glass.put(new ItemStack(Items.COOKIE));
        helper.runAfterDelay(TallGlassBlockEntity.DUNKED_AFTER + 5, () -> {
            helper.assertTrue(reload(helper, glass).take(1).is(CookieItems.DUNKED_COOKIE), "still dunked after a reload");
            helper.succeed();
        });
    }

    // Hoppers, funnels, comparators and dispensers

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void hopperEmptiesHolders(GameTestHelper helper) {
        helper.setBlock(SPOT, CookieBlocks.COOKIE_JAR.get());
        helper.setBlock(SPOT.below(), Blocks.HOPPER);
        helper.setBlock(SPOT.south(), Blocks.COMPARATOR.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        helper.setBlock(SPOT.south().below(), Blocks.STONE);
        CookieHolderBlockEntity jar = helper.getBlockEntity(SPOT);
        jar.put(new ItemStack(CookieItems.STICKY_COOKIE.get(), 5));
        helper.runAfterDelay(6, () -> helper.assertBlockProperty(SPOT.south(), ComparatorBlock.POWERED, true));
        helper.runAfterDelay(80, () -> {
            HopperBlockEntity hopper = helper.getBlockEntity(SPOT.below());
            helper.assertValueEqual(hopper.getItem(0).getCount(), 5, "cookies in the hopper");
            helper.assertBlockProperty(SPOT.south(), ComparatorBlock.POWERED, false);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void hoppersLeaveOtherItemsOut(GameTestHelper helper) {
        place(helper, CookieBlocks.COOKIE_JAR.get());
        helper.setBlock(SPOT.above(), Blocks.HOPPER);
        HopperBlockEntity hopper = helper.getBlockEntity(SPOT.above());
        hopper.setItem(0, new ItemStack(Items.DIRT, 3));
        hopper.setItem(1, new ItemStack(Items.COOKIE, 3));
        helper.runAfterDelay(60, () -> {
            helper.assertValueEqual(hopper.getItem(0).getCount(), 3, "dirt in the hopper");
            helper.assertValueEqual(inside(helper), 3, "cookies in the jar");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void funnelsAndBeltsReachTheJar(GameTestHelper helper) {
        // Jar over a chute over a depot: the chute pulls, as a funnel or belt would through the same capability.
        helper.setBlock(SPOT.above(), CookieBlocks.COOKIE_JAR.get());
        helper.setBlock(SPOT, AllBlocks.CHUTE.getDefaultState());
        helper.setBlock(SPOT.below(), AllBlocks.DEPOT.getDefaultState());
        CookieHolderBlockEntity jar = helper.getBlockEntity(SPOT.above());
        jar.put(new ItemStack(CookieItems.STICKY_COOKIE.get(), 3));
        // An andesite funnel on the jar's side spits cookies out.
        helper.setBlock(SPOT.above().east(), AllBlocks.ANDESITE_FUNNEL.getDefaultState().setValue(FunnelBlock.FACING, Direction.EAST)
                .setValue(FunnelBlock.EXTRACTING, true));
        helper.assertTrue(helper.getBlockEntity(SPOT.above().east()) instanceof FunnelBlockEntity, "funnel");
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(jar.cookies().isEmpty(), "the jar is empty, not " + jar.cookies());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void dispensersTakeEveryItem(GameTestHelper helper) {
        helper.setBlock(SPOT.below(), Blocks.STONE);
        helper.setBlock(SPOT, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
        helper.setBlock(SPOT.east(), Blocks.WATER);
        DispenserBlockEntity dispenser = helper.getBlockEntity(SPOT);
        for (Item item : BuiltInRegistries.ITEM) {
            if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(CreateCookieFactory.MOD_ID)) {
                dispenser.setItem(0, new ItemStack(item));
                helper.getBlockState(SPOT).tick(helper.getLevel(), helper.absolutePos(SPOT), helper.getLevel().random);
                helper.assertTrue(dispenser.getItem(0).isEmpty(), item + " leaves the dispenser");
            }
        }
        helper.killAllEntities();
        helper.succeed();
    }

    // Breaking and moving

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void waterWashesFramesAway(GameTestHelper helper) {
        frame(helper);
        CookieFrameBlockEntity frame = helper.getBlockEntity(SPOT);
        frame.put(new ItemStack(CookieItems.STICKY_COOKIE.get()));
        helper.setBlock(SPOT.below(), Blocks.STONE);
        helper.setBlock(SPOT.above(), Blocks.WATER);
        helper.runAfterDelay(40, () -> {
            helper.setBlock(SPOT.above(), Blocks.AIR);
            helper.assertValueEqual(dropped(helper, CookieItems.STICKY_COOKIE) + " " + dropped(helper, CookieItems.COOKIE_FRAME), "1 1", "cookie and frame");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void pistonsNeverLoseContents(GameTestHelper helper) {
        place(helper, CookieBlocks.COOKIE_JAR.get());
        CookieHolderBlockEntity jar = helper.getBlockEntity(SPOT);
        jar.put(new ItemStack(Items.COOKIE, 10));
        helper.setBlock(SPOT.west(), Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
        helper.setBlock(SPOT.west().below(), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(10, () -> {
            helper.assertBlockPresent(CookieBlocks.COOKIE_JAR.get(), SPOT);
            helper.assertValueEqual(inside(helper), 10, "cookies");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void brokenTimerStopsItsSignal(GameTestHelper helper) {
        helper.setBlock(SPOT.below(), Blocks.REDSTONE_LAMP);
        helper.setBlock(SPOT.below(2), Blocks.STONE);
        helper.setBlock(SPOT, CookieBlocks.OVEN_TIMER.get());
        helper.setBlock(SPOT.east(), Blocks.REDSTONE_LAMP);
        click(helper, player(helper), ItemStack.EMPTY);
        helper.runAfterDelay(107, () -> {
            helper.assertBlockProperty(SPOT, OvenTimerBlock.POWERED, true);
            helper.assertBlockProperty(SPOT.below(), RedstoneLampBlock.LIT, true);
            helper.destroyBlock(SPOT);
        });
        helper.runAfterDelay(120, () -> {
            helper.assertBlockProperty(SPOT.below(), RedstoneLampBlock.LIT, false);
            helper.assertBlockProperty(SPOT.east(), RedstoneLampBlock.LIT, false);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void brokenGlassKeepsWhatTheMilkDid(GameTestHelper helper) {
        helper.setBlock(SPOT.below(), Blocks.STONE);
        helper.setBlock(SPOT, CookieBlocks.TALL_GLASS.get().defaultBlockState().setValue(TallGlassBlock.LEVEL, TallGlassBlock.FULL));
        CookieHolderBlockEntity glass = helper.getBlockEntity(SPOT);
        glass.put(new ItemStack(CookieItems.RESOURCE_COOKIES.get(Resource.NETHERITE).get()));
        helper.runAfterDelay(TallGlassBlockEntity.FALLS_AFTER + 10, () -> {
            helper.destroyBlock(SPOT);
            helper.assertTrue(dropped(helper, CookieItems.SOGGY_COOKIE) == 1, "a cookie soaked through stays soggy");
            helper.succeed();
        });
    }

    /** Neither bucket has a fluid that can lie in the world. */
    @GameTest(template = "empty")
    public static void bucketsNeverSpill(GameTestHelper helper) {
        for (Item bucket : List.of(CookieItems.CREAM_BUCKET.get(), CookieItems.COOKIE_MILK_BUCKET.get())) {
            for (Block into : List.of(Blocks.WATER, Blocks.LAVA, Blocks.SNOW, Blocks.SHORT_GRASS)) {
                helper.setBlock(SPOT.below(), Blocks.GRASS_BLOCK);
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    helper.setBlock(SPOT.relative(side), Blocks.GLASS);
                }
                helper.setBlock(SPOT, into);
                Player player = player(helper);
                player.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(SPOT.above())));
                player.setXRot(90);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(bucket));
                ItemStack left = player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getObject();
                helper.assertTrue(helper.getBlockState(SPOT).is(into) && left.is(bucket),
                        into + " became " + helper.getBlockState(SPOT).getBlock() + " and " + bucket + " became " + left);
            }
        }
        helper.succeed();
    }

    /** Tanks, drains and spouts all reach a bucket this way. */
    @GameTest(template = "empty")
    public static void machinesFillAndEmptyBuckets(GameTestHelper helper) {
        Map.of(CookieItems.CREAM_BUCKET.get(), SweetFluid.CREAM, CookieItems.COOKIE_MILK_BUCKET.get(), SweetFluid.COOKIE_MILK).forEach((bucket, sweet) -> {
            FluidStack fluid = new FluidStack(sweet.source.get(), FluidType.BUCKET_VOLUME);
            IFluidHandlerItem full = new ItemStack(bucket).getCapability(Capabilities.FluidHandler.ITEM);
            helper.assertTrue(full != null && FluidStack.matches(full.drain(FluidType.BUCKET_VOLUME, FluidAction.EXECUTE), fluid)
                    && full.getContainer().is(Items.BUCKET), bucket + " can be emptied");
            IFluidHandlerItem empty = new ItemStack(Items.BUCKET).getCapability(Capabilities.FluidHandler.ITEM);
            helper.assertTrue(empty.fill(fluid, FluidAction.EXECUTE) == FluidType.BUCKET_VOLUME && empty.getContainer().is(bucket),
                    bucket + " can be filled, not " + empty.getContainer());
        });
        helper.succeed();
    }

    // Powers and settings

    @GameTest(template = "empty")
    public static void noEffectAtDurationZero(GameTestHelper helper) {
        with(CookieConfig.EXPLOSIONS, false, () -> with(CookieConfig.TELEPORTING, false, () -> with(CookieConfig.LIGHTNING, false,
                () -> with(CookieConfig.EFFECT_DURATION, 0.0, () -> {
                    List<String> left = new ArrayList<>();
                    Consumer<ItemStack> eat = cookie -> {
                        Player player = player(helper);
                        cookie.finishUsingItem(helper.getLevel(), player);
                        if (!player.getActiveEffects().isEmpty()) {
                            left.add(cookie + " " + player.getActiveEffects());
                        }
                    };
                    CookieItems.shownMobs().forEach(mob -> eat.accept(CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), mob)));
                    CookieItems.dippable().forEach(item -> eat.accept(new ItemStack(item)));
                    helper.assertTrue(left.isEmpty(), "effects left: " + left);
                }))));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void limitsOfTheNumbers(GameTestHelper helper) {
        with(CookieConfig.EFFECT_DURATION, 10.0, () -> {
            for (Resource resource : Resource.values()) {
                Player player = player(helper);
                ItemStack cookie = new ItemStack(CookieItems.RESOURCE_COOKIES.get(resource).get());
                cookie.set(CookieComponents.DIPPED, Unit.INSTANCE);
                cookie.finishUsingItem(helper.getLevel(), player);
                for (MobEffectInstance effect : player.getActiveEffects()) {
                    helper.assertTrue(effect.getDuration() >= 45 * 2 * 10 * 20, resource + " " + effect);
                }
            }
        });
        for (int amount : new int[] {0, 100}) {
            helper.getEntities(EntityType.EXPERIENCE_ORB, SPOT, 5).forEach(ExperienceOrb::discard);
            with(CookieConfig.STUDY_EXPERIENCE, amount, () ->
                    new ItemStack(CookieItems.STUDY_COOKIE.get()).finishUsingItem(helper.getLevel(), player(helper)));
            helper.assertValueEqual(helper.getEntities(EntityType.EXPERIENCE_ORB, SPOT, 5).stream().mapToInt(ExperienceOrb::getValue).sum(),
                    amount, "experience");
        }
        with(CookieConfig.GIANT_COOKIE_FOOD, 0, () -> {
            place(helper, CookieBlocks.GIANT_COOKIE.get());
            Player player = player(helper);
            player.getFoodData().setFoodLevel(5);
            click(helper, player, ItemStack.EMPTY);
            helper.assertValueEqual(player.getFoodData().getFoodLevel(), 5, "food after an empty slice");
        });
        helper.succeed();
    }

    /** Every mob cookie shot at a zombie, as the Potato Cannon does it. */
    @GameTest(template = "empty")
    public static void everyPowerHitsATarget(GameTestHelper helper) {
        helper.setBlock(SPOT.below(), Blocks.STONE);
        with(CookieConfig.EXPLOSIONS, false, () -> CookieItems.shownMobs().forEach(mob -> {
            Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, SPOT);
            MobCookieHit.INSTANCE.execute(CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), mob), new EntityHitResult(zombie),
                    PotatoProjectileEntityHitAction.Type.ON_HIT);
            if (MobPower.of(mob) == MobPower.SWIFT) {
                helper.assertTrue(zombie.hasEffect(MobEffects.MOVEMENT_SPEED), mob + " cookies speed up what they hit");
            }
            zombie.discard();
        }));
        helper.succeed();
    }

    /** The two auras never replace a block, and leave when the effect ends. */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void aurasOnlyFillAir(GameTestHelper helper) {
        Player player = player(helper);
        BlockPos feet = SPOT.south(2);
        player.addEffect(new MobEffectInstance(CookieMobEffects.RADIANT, 100));
        player.addEffect(new MobEffectInstance(CookieMobEffects.CHARGED, 100));
        helper.setBlock(feet, Blocks.WATER);
        helper.setBlock(feet.above(), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.POWERED, false));
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        helper.assertBlockPresent(Blocks.WATER, feet);
        helper.assertBlockPresent(Blocks.LEVER, feet.above());
        helper.succeed();
    }

    /** What the player reads after eating the cookie. */
    private static Component read(GameTestHelper helper, ItemStack cookie) {
        List<Component> messages = new ArrayList<>();
        Player reader = new Player(helper.getLevel(), BlockPos.ZERO, 0, new GameProfile(UUID.randomUUID(), "reader")) {
            @Override
            public void sendSystemMessage(Component message) {
                messages.add(message);
            }

            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
        cookie.copy().finishUsingItem(helper.getLevel(), reader);
        helper.assertValueEqual(messages.size(), 1, "messages in a fortune cookie");
        helper.assertTrue(messages.getFirst().getContents() instanceof TranslatableContents text
                && text.getKey().equals("fortune.create_cookie_factory"), "unexpected message " + messages);
        return (Component) ((TranslatableContents) messages.getFirst().getContents()).getArgs()[0];
    }

    @GameTest(template = "empty")
    public static void fortunesSayOnlyWhatWasWritten(GameTestHelper helper) {
        helper.assertValueEqual(read(helper, new ItemStack(CookieItems.FORTUNE_COOKIE.get())).getString(), "", "a cookie nobody wrote in");
        ItemStack raw = new ItemStack(CookieItems.RAW_FORTUNE_COOKIE.get(), 4);
        RawFortuneCookieItem.write(raw, "  Hi, \u00a7cyou!\n ");
        helper.assertValueEqual(raw.get(CookieComponents.FORTUNE), Component.literal("Hi, cyou!"), "the message without control characters");
        ItemStack baked = raw.transmuteCopy(CookieItems.FORTUNE_COOKIE);
        helper.assertValueEqual(read(helper, baked).getString(), "Hi, cyou!", "the message of a baked cookie");
        RawFortuneCookieItem.write(baked, "Changed");
        helper.assertValueEqual(read(helper, baked).getString(), "Hi, cyou!", "baking seals the message");
        RawFortuneCookieItem.write(raw, "   ");
        helper.assertTrue(ItemStack.isSameItemSameComponents(raw, new ItemStack(CookieItems.RAW_FORTUNE_COOKIE.get())),
                "a blank message leaves the cookies as they were made");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void namedFortunesReachTheEater(GameTestHelper helper) {
        ItemStack cookie = new ItemStack(CookieItems.FORTUNE_COOKIE.get());
        cookie.set(CookieComponents.FORTUNE, Component.literal("x".repeat(500)));
        cookie.set(DataComponents.CUSTOM_NAME, Component.literal("Mine"));
        helper.assertValueEqual(cookie.getHoverName().getString(), "Mine", "a named cookie keeps its name");
        cookie.finishUsingItem(helper.getLevel(), player(helper));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cinderNeverBurnsWithoutProtection(GameTestHelper helper) {
        with(CookieConfig.EFFECT_DURATION, 0.0, () -> {
            Player player = player(helper);
            new ItemStack(CookieItems.CINDER_COOKIE.get()).finishUsingItem(helper.getLevel(), player);
            helper.assertFalse(player.isOnFire(), "with effects off, a cinder cookie doesn't burn");
        });
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tooltipsWorkOnServers(GameTestHelper helper) {
        try {
            new ItemStack(CookieItems.STICKY_COOKIE.get()).getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null, TooltipFlag.NORMAL);
        } catch (IllegalStateException e) {
            helper.fail("reading a cookie's tooltip on a server throws " + e);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cardboardShakesOffHunters(GameTestHelper helper) {
        Player player = player(helper);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, SPOT.east());
        Piglin piglin = helper.spawnWithNoFreeWill(EntityType.PIGLIN, SPOT.west());
        zombie.setTarget(player);
        piglin.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, player);
        new ItemStack(CookieItems.CARDBOARD_COOKIE.get()).finishUsingItem(helper.getLevel(), player);
        player.setPose(Pose.CROUCHING);
        player.tickCount = 10;
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        helper.assertTrue(zombie.getTarget() == null, "the zombie forgets");
        helper.assertTrue(piglin.getTarget() == null, "the piglin still hunts the hidden player");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sipsDontMendGoldenHearts(GameTestHelper helper) {
        Player player = player(helper);
        new ItemStack(CookieItems.RESOURCE_COOKIES.get(Resource.GOLD).get()).finishUsingItem(helper.getLevel(), player);
        helper.assertValueEqual(player.getAbsorptionAmount(), 4F, "golden hearts");
        player.setAbsorptionAmount(1);
        CookieMilkItem.sip(player, 1);
        helper.assertValueEqual(player.getAbsorptionAmount(), 1F, "golden hearts after a hit and a sip");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void milkKeepsGhostsAudible(GameTestHelper helper) {
        Player player = player(helper);
        new ItemStack(CookieItems.HAUNTED_COOKIE.get()).finishUsingItem(helper.getLevel(), player);
        new ItemStack(CookieItems.GLASS_OF_COOKIE_MILK.get()).finishUsingItem(helper.getLevel(), player);
        helper.assertValueEqual(player.getEffect(CookieMobEffects.HAUNTED).getDuration(), player.getEffect(MobEffects.INVISIBILITY).getDuration(),
                "ticks of footsteps next to ticks of invisibility");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void milkKeepsStrongEffects(GameTestHelper helper) {
        Player player = player(helper);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 2000, 0));
        CookieMilkItem.sip(player, 1);
        MobEffectInstance speed = player.getEffect(MobEffects.MOVEMENT_SPEED);
        helper.assertTrue(speed.getAmplifier() == 1 && speed.getDuration() == 250, "strong speed after a sip: " + speed);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cookiesOutliveTheirMobsMod(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        CompoundTag tag = (CompoundTag) CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), EntityType.COW).save(registries);
        tag.getCompound("components").putString("create_cookie_factory:mob", "removed_mod:beast");
        ItemStack loaded = ItemStack.parse(registries, tag).orElse(ItemStack.EMPTY);
        helper.assertTrue(loaded.is(CookieItems.MOB_COOKIE), "a cookie of a mob whose mod is gone loads as " + loaded);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void lightningIgnoresTheDead(GameTestHelper helper) {
        Zombie dead = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, SPOT.east());
        Zombie alive = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, SPOT.east(3));
        Player player = player(helper);
        dead.setHealth(0);
        new ItemStack(CookieItems.RESOURCE_COOKIES.get(Resource.COPPER).get()).finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(alive.getHealth() < alive.getMaxHealth(), "lightning struck the corpse instead of the living zombie");
        helper.succeed();
    }
}
