package com.buildwithoutreason.createcookiefactory.gametest;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.block.CookieBlocks;
import com.buildwithoutreason.createcookiefactory.block.CookieFrameBlockEntity;
import com.buildwithoutreason.createcookiefactory.block.CookieHolderBlockEntity;
import com.buildwithoutreason.createcookiefactory.block.CookieJarBlockEntity;
import com.buildwithoutreason.createcookiefactory.block.Gumdrop;
import com.buildwithoutreason.createcookiefactory.block.GumdropLampBlock;
import com.buildwithoutreason.createcookiefactory.block.IcingTrimBlock;
import com.buildwithoutreason.createcookiefactory.block.NeonSignBlock;
import com.buildwithoutreason.createcookiefactory.block.OvenTimerBlock;
import com.buildwithoutreason.createcookiefactory.block.TallGlassBlock;
import com.buildwithoutreason.createcookiefactory.block.TallGlassBlockEntity;
import com.buildwithoutreason.createcookiefactory.item.CookieComponents;
import com.buildwithoutreason.createcookiefactory.item.CookieItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.ControlledContraptionEntity;
import com.simibubi.create.content.contraptions.actors.seat.SeatBlock;
import com.simibubi.create.content.contraptions.actors.seat.SeatEntity;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.decoration.encasing.EncasedBlock;
import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The things around the cookies: what shows them, holds them, and what the baker wears. */
@GameTestHolder(CreateCookieFactory.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BakeryTests {
    private static final BlockPos SPOT = new BlockPos(5, 2, 3);

    private static Player player(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(SPOT.south(2))));
        return player;
    }

    private static void place(GameTestHelper helper, Block block) {
        helper.setBlock(SPOT.below(), Blocks.STONE);
        helper.setBlock(SPOT, block);
    }

    /** Clicks with the main hand the way a player does: first the item, then the block. */
    private static void click(GameTestHelper helper, Player player) {
        BlockPos pos = helper.absolutePos(SPOT);
        BlockState state = helper.getBlockState(SPOT);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, true);
        if (!state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
            state.useWithoutItem(helper.getLevel(), player, hit);
        }
    }

    private static void hold(Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    }

    private static void holds(GameTestHelper helper, Player player, ItemLike item, int count) {
        ItemStack held = player.getMainHandItem();
        helper.assertTrue(held.is(item.asItem()) && held.getCount() == count, "holds " + held + ", not " + count + " " + item.asItem());
    }

    private static int comparator(GameTestHelper helper) {
        return helper.getBlockState(SPOT).getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(SPOT));
    }

    // Display

    @GameTest(template = "empty")
    public static void standShowsOneCookie(GameTestHelper helper) {
        place(helper, CookieBlocks.COOKIE_STAND.get());
        Player player = player(helper);
        hold(player, new ItemStack(Items.DIRT, 5));
        click(helper, player);
        holds(helper, player, Items.DIRT, 5);
        hold(player, new ItemStack(CookieItems.HAUNTED_COOKIE.get(), 5));
        helper.assertValueEqual(comparator(helper), 0, "comparator when empty");
        click(helper, player);
        holds(helper, player, CookieItems.HAUNTED_COOKIE, 4);
        helper.assertValueEqual(comparator(helper), 15, "comparator when full");
        hold(player, ItemStack.EMPTY);
        click(helper, player);
        holds(helper, player, CookieItems.HAUNTED_COOKIE, 1);
        helper.assertValueEqual(comparator(helper), 0, "comparator when emptied");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void hopperFillsTheStand(GameTestHelper helper) {
        place(helper, CookieBlocks.COOKIE_STAND.get());
        helper.setBlock(SPOT.above(), Blocks.HOPPER);
        HopperBlockEntity hopper = helper.getBlockEntity(SPOT.above());
        hopper.setItem(0, new ItemStack(Items.COOKIE, 3));
        helper.runAfterDelay(60, () -> {
            helper.assertValueEqual(hopper.getItem(0).getCount(), 2, "cookies left in the hopper");
            CookieHolderBlockEntity stand = helper.getBlockEntity(SPOT);
            helper.assertValueEqual(stand.cookies().size(), 1, "cookies on the stand");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void jarHoldsFourStacks(GameTestHelper helper) {
        place(helper, CookieBlocks.COOKIE_JAR.get());
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, SPOT.east(2));
        Player player = player(helper);
        List<ItemLike> cookies = List.of(Items.COOKIE, CookieItems.STICKY_COOKIE, CookieItems.CRUMB_COOKIE, CookieItems.STUDY_COOKIE);
        for (ItemLike cookie : cookies) {
            hold(player, new ItemStack(cookie, 64));
            click(helper, player);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "a whole stack goes in");
        }
        helper.assertValueEqual(comparator(helper), 15, "comparator when full");
        hold(player, new ItemStack(Items.COOKIE, 2));
        CookieHolderBlockEntity jar = helper.getBlockEntity(SPOT);
        helper.assertValueEqual(jar.put(player.getMainHandItem().copy()).getCount(), 2, "cookies that don't fit");
        villager.getBrain().eraseMemory(MemoryModuleType.LOOK_TARGET);
        hold(player, ItemStack.EMPTY);
        click(helper, player);
        holds(helper, player, CookieItems.STUDY_COOKIE, 1);
        helper.assertTrue(villager.getBrain().getMemory(MemoryModuleType.LOOK_TARGET)
                .filter(target -> target.currentPosition().closerThan(player.getEyePosition(), 0.1)).isPresent(), "villagers stare");
        hold(player, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        click(helper, player);
        holds(helper, player, CookieItems.STUDY_COOKIE, 63);
        helper.setBlock(SPOT, Blocks.AIR);
        int dropped = helper.getEntities(EntityType.ITEM, SPOT, 3).stream().mapToInt(item -> item.getItem().getCount()).sum();
        helper.assertValueEqual(dropped, 192, "cookies dropped by a broken jar");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void jarPileShowsItsCookies(GameTestHelper helper) {
        place(helper, CookieBlocks.COOKIE_JAR.get());
        CookieJarBlockEntity jar = helper.getBlockEntity(SPOT);
        helper.assertTrue(jar.pile().isEmpty(), "an empty jar has no pile");
        jar.put(new ItemStack(CookieItems.STICKY_COOKIE.get(), 3));
        helper.assertValueEqual(jar.pile().size(), 3, "loose cookies");
        jar.put(new ItemStack(CookieItems.STICKY_COOKIE.get(), 125));
        jar.put(new ItemStack(Items.COOKIE, 128));
        helper.assertValueEqual(jar.pile().size(), 16, "the highest pile");
        helper.assertValueEqual(jar.pile().stream().filter(cookie -> cookie.is(Items.COOKIE)).count(), 8L, "plain cookies, the upper half");
        helper.assertTrue(jar.pile().getFirst().is(CookieItems.STICKY_COOKIE), "the oldest lie at the bottom");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void framePlaqueCanBeRenamed(GameTestHelper helper) {
        helper.setBlock(SPOT.north(), Blocks.STONE);
        helper.setBlock(SPOT, CookieBlocks.COOKIE_FRAME.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        CookieFrameBlockEntity frame = helper.getBlockEntity(SPOT);
        Player player = player(helper);
        helper.assertValueEqual(frame.title().getString(), "Employee of the Month", "first title");
        ItemStack tag = new ItemStack(Items.NAME_TAG);
        tag.set(DataComponents.CUSTOM_NAME, Component.literal("Wanted"));
        hold(player, tag);
        click(helper, player);
        holds(helper, player, Items.NAME_TAG, 1);
        hold(player, new ItemStack(Items.COOKIE));
        click(helper, player);
        var registries = helper.getLevel().registryAccess();
        CookieFrameBlockEntity loaded = new CookieFrameBlockEntity(frame.getBlockPos(), frame.getBlockState());
        loaded.loadWithComponents(frame.getUpdateTag(registries), registries);
        helper.assertValueEqual(loaded.title().getString(), "Wanted", "title players see");
        helper.assertTrue(loaded.cookies().getFirst().is(Items.COOKIE), "cookie players see");
        helper.setBlock(SPOT.north(), Blocks.AIR);
        helper.assertBlockPresent(Blocks.AIR, SPOT);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void trophyNeedsEveryMob(GameTestHelper helper) {
        AdvancementHolder trophy = helper.getLevel().getServer().getAdvancements().get(CreateCookieFactory.id("cookie_trophy"));
        helper.assertTrue(trophy != null, "advancement loads");
        helper.assertValueEqual(trophy.value().criteria().size(), 80, "mobs to collect");
        Player player = player(helper);
        trophy.value().criteria().forEach((name, criterion) -> {
            EntityType<?> mob = EntityType.byString("minecraft:" + name).orElseThrow();
            var carried = (InventoryChangeTrigger.TriggerInstance) criterion.triggerInstance();
            for (EntityType<?> other : List.of(mob, mob == EntityType.COW ? EntityType.PIG : EntityType.COW)) {
                ItemStack cookie = CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), other);
                player.getInventory().clearContent();
                player.getInventory().add(cookie.copy());
                helper.assertValueEqual(carried.matches(player.getInventory(), cookie, 0, 35, 1), other == mob, name + " with " + other);
            }
        });
        var reward = helper.getLevel().getServer().reloadableRegistries().getLootTable(trophy.value().rewards().loot().getFirst());
        var prize = reward.getRandomItems(new LootParams.Builder(helper.getLevel()).withParameter(LootContextParams.THIS_ENTITY, player)
                .withParameter(LootContextParams.ORIGIN, player.position()).create(LootContextParamSets.ADVANCEMENT_REWARD));
        helper.assertTrue(prize.size() == 1 && prize.getFirst().is(CookieItems.COOKIE_TROPHY), "prize " + prize);
        helper.succeed();
    }

    // Decoration

    @GameTest(template = "empty")
    public static void neonSignLosesABite(GameTestHelper helper) {
        helper.setBlock(SPOT.north(), Blocks.STONE);
        helper.setBlock(SPOT, CookieBlocks.NEON_COOKIE_SIGN.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        helper.setBlock(SPOT.east(), Blocks.REDSTONE_BLOCK);
        helper.assertBlockProperty(SPOT, NeonSignBlock.POWERED, true);
        helper.setBlock(SPOT.east(), Blocks.AIR);
        helper.assertBlockProperty(SPOT, NeonSignBlock.POWERED, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void icingFollowsTheRoof(GameTestHelper helper) {
        helper.setBlock(SPOT, CookieBlocks.ICING_TRIM.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        BlockState stairs = CookieBlocks.COOKIE_TILE_STAIRS.get().defaultBlockState();
        helper.setBlock(SPOT.north(), stairs.setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        helper.assertBlockProperty(SPOT, IcingTrimBlock.LOW, true);
        helper.setBlock(SPOT.north(), stairs.setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        helper.assertBlockProperty(SPOT, IcingTrimBlock.LOW, false);
        helper.setBlock(SPOT.north(), Blocks.AIR);
        helper.assertBlockPresent(Blocks.AIR, SPOT);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gumdropsStickToEverySide(GameTestHelper helper) {
        helper.setBlock(SPOT, Blocks.STONE);
        for (Direction side : Direction.values()) {
            helper.setBlock(SPOT.relative(side), CookieBlocks.GUMDROP_LAMPS.get(Gumdrop.RED).get().defaultBlockState()
                    .setValue(GumdropLampBlock.FACING, side));
            helper.assertBlockPresent(CookieBlocks.GUMDROP_LAMPS.get(Gumdrop.RED).get(), SPOT.relative(side));
        }
        helper.setBlock(SPOT, Blocks.AIR);
        for (Direction side : Direction.values()) {
            helper.assertBlockPresent(Blocks.AIR, SPOT.relative(side));
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cushionIsASeat(GameTestHelper helper) {
        Block cushion = CookieBlocks.COOKIE_CUSHION.get();
        place(helper, cushion);
        Player player = player(helper);
        hold(player, new ItemStack(Items.RED_DYE));
        click(helper, player);
        helper.assertBlockPresent(cushion, SPOT);
        helper.assertTrue(player.getVehicle() instanceof SeatEntity, "the player sits down");
        helper.assertTrue(MovementBehaviour.REGISTRY.get(cushion) != null && MovingInteractionBehaviour.REGISTRY.get(cushion) != null,
                "contraptions know the cushion");
        player.stopRiding();
        helper.succeed();
    }

    /** Whoever sits on a cushion stays on it while a machine spins it, and others can take a moving one. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void cushionRidesAlong(GameTestHelper helper) {
        Block cushion = CookieBlocks.COOKIE_CUSHION.get();
        BlockPos seat = SPOT.above();
        helper.setBlock(SPOT.below(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP));
        helper.setBlock(SPOT, AllBlocks.MECHANICAL_BEARING.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP));
        helper.setBlock(seat, cushion);
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, seat);
        SeatBlock.sitDown(helper.getLevel(), helper.absolutePos(seat), villager);
        centerSeat(helper, seat, villager);
        MechanicalBearingBlockEntity bearing = helper.getBlockEntity(SPOT);
        helper.runAfterDelay(20, bearing::assemble);
        helper.runAfterDelay(40, () -> {
            helper.assertBlockNotPresent(cushion, seat);
            helper.assertTrue(villager.getVehicle() instanceof ControlledContraptionEntity, "the villager rides along");
            ControlledContraptionEntity ride = (ControlledContraptionEntity) villager.getVehicle();
            helper.assertTrue(ride.getAngle(1) != 0, "the cushion spins");
            villager.stopRiding();
            Player player = player(helper);
            ride.handlePlayerInteraction(player, ride.getContraption().getSeats().getFirst(), Direction.UP, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.getVehicle() == ride, "the player sits down on the moving cushion");
            player.stopRiding();
            ride.addSittingPassenger(villager, 0);
        });
        helper.runAfterDelay(60, () -> {
            bearing.disassemble();
            centerSeat(helper, seat, villager);
        });
        helper.runAfterDelay(70, () -> {
            helper.assertBlockPresent(cushion, seat);
            helper.assertTrue(villager.getVehicle() instanceof SeatEntity, "the villager still sits after the ride");
            helper.succeed();
        });
    }

    /**
     * Create rounds a seat's place to a float. More than 8 million blocks out, where game tests may run, that can put the
     * seat beside its block, and it then drops whoever sits on it.
     */
    private static void centerSeat(GameTestHelper helper, BlockPos seat, Villager villager) {
        helper.assertTrue(villager.getVehicle() instanceof SeatEntity, "the villager sits down");
        villager.getVehicle().setPos(Vec3.atBottomCenterOf(helper.absolutePos(seat)));
    }

    // The counter

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void ovenTimerRings(GameTestHelper helper) {
        place(helper, CookieBlocks.OVEN_TIMER.get());
        helper.setBlock(SPOT.east(), Blocks.REDSTONE_LAMP);
        Player player = player(helper);
        for (int i = 0; i < 20; i++) {
            click(helper, player);
        }
        helper.assertBlockProperty(SPOT, OvenTimerBlock.DIAL, OvenTimerBlock.MAX_DIAL);
        player.setShiftKeyDown(true);
        click(helper, player);
        helper.assertBlockProperty(SPOT, OvenTimerBlock.DIAL, 0);
        player.setShiftKeyDown(false);
        click(helper, player);
        click(helper, player);
        helper.assertValueEqual(comparator(helper), 2, "comparator");
        helper.runAfterDelay(190, () -> helper.assertBlockProperty(SPOT.east(), RedstoneLampBlock.LIT, false));
        helper.runAfterDelay(210, () -> helper.assertBlockProperty(SPOT.east(), RedstoneLampBlock.LIT, true));
        helper.runAfterDelay(240, () -> {
            helper.assertBlockProperty(SPOT.east(), RedstoneLampBlock.LIT, false);
            helper.assertBlockProperty(SPOT, OvenTimerBlock.DIAL, 0);
            helper.succeed();
        });
    }

    private static Player dunking(GameTestHelper helper, ItemStack cookie) {
        place(helper, CookieBlocks.TALL_GLASS.get());
        helper.setBlock(SPOT, CookieBlocks.TALL_GLASS.get().defaultBlockState().setValue(TallGlassBlock.LEVEL, TallGlassBlock.FULL));
        Player player = player(helper);
        hold(player, cookie);
        click(helper, player);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the cookie is in the glass");
        return player;
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void dunkForAMoment(GameTestHelper helper) {
        Player player = dunking(helper, CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), EntityType.COW));
        helper.runAfterDelay(TallGlassBlockEntity.DUNKED_AFTER + 10, () -> {
            click(helper, player);
            ItemStack dunked = player.getMainHandItem();
            helper.assertTrue(dunked.has(CookieComponents.DUNKED) && dunked.get(CookieComponents.MOB) == EntityType.COW, "got " + dunked);
            helper.assertValueEqual(dunked.getUseDuration(player), 16, "ticks to eat it");
            helper.assertBlockProperty(SPOT, TallGlassBlock.LEVEL, 3);
            click(helper, player);
            helper.assertTrue(player.getMainHandItem().has(CookieComponents.DUNKED), "no second dunk");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void dunkTooShort(GameTestHelper helper) {
        Player player = dunking(helper, new ItemStack(Items.COOKIE));
        helper.runAfterDelay(TallGlassBlockEntity.DUNKED_AFTER - 10, () -> {
            click(helper, player);
            holds(helper, player, Items.COOKIE, 1);
            helper.assertBlockProperty(SPOT, TallGlassBlock.LEVEL, 4);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void dunkTooLong(GameTestHelper helper) {
        Player player = dunking(helper, new ItemStack(CookieItems.RESOURCE_COOKIES.values().iterator().next().get()));
        helper.runAfterDelay(TallGlassBlockEntity.FALLS_AFTER + 10, () -> {
            click(helper, player);
            holds(helper, player, CookieItems.SOGGY_COOKIE, 1);
            helper.assertBlockProperty(SPOT, TallGlassBlock.LEVEL, 3);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void cookieMilkStretchesEffects(GameTestHelper helper) {
        Player player = player(helper);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200));
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        ItemStack left = new ItemStack(CookieItems.GLASS_OF_COOKIE_MILK.get()).finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(left.is(CookieItems.TALL_GLASS), "the glass stays, not " + left);
        helper.assertValueEqual(player.getEffect(MobEffects.MOVEMENT_SPEED).getDuration(), 800, "speed");
        helper.assertValueEqual(player.getEffect(MobEffects.POISON).getDuration(), 200, "poison");
        place(helper, CookieBlocks.TALL_GLASS.get());
        helper.setBlock(SPOT, CookieBlocks.TALL_GLASS.get().defaultBlockState().setValue(TallGlassBlock.LEVEL, 1));
        click(helper, player);
        helper.assertValueEqual(player.getEffect(MobEffects.MOVEMENT_SPEED).getDuration(), 950, "speed after a sip");
        helper.assertBlockProperty(SPOT, TallGlassBlock.LEVEL, 0);
        click(helper, player);
        helper.assertValueEqual(player.getEffect(MobEffects.MOVEMENT_SPEED).getDuration(), 950, "speed after an empty glass");
        helper.succeed();
    }

    /** Breaking gives back the block itself; a glass is only full if nobody drank. */
    @GameTest(template = "empty")
    public static void everyBlockDrops(GameTestHelper helper) {
        for (Block block : BuiltInRegistries.BLOCK) {
            String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
            if (!BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(CreateCookieFactory.MOD_ID) || id.endsWith("aura")
                    || block instanceof EncasedBlock) {  // KineticTests looks after those.
                continue;
            }
            List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(SPOT), null);
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()) && drops.getFirst().getCount() == 1, id + " drops " + drops);
        }
        BlockState full = CookieBlocks.TALL_GLASS.get().defaultBlockState().setValue(TallGlassBlock.LEVEL, TallGlassBlock.FULL);
        helper.assertTrue(Block.getDrops(full, helper.getLevel(), helper.absolutePos(SPOT), null).getFirst()
                .is(CookieItems.GLASS_OF_COOKIE_MILK), "a full glass stays full");
        helper.succeed();
    }

    // The baker

    @GameTest(template = "empty")
    public static void villagersGreetTheBaker(GameTestHelper helper) {
        for (int x = 3; x < 8; x++) {
            helper.setBlock(new BlockPos(x, 1, 5), Blocks.STONE);
        }
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, SPOT.offset(2, 0, 2));
        Player player = player(helper);
        villager.getBrain().eraseMemory(MemoryModuleType.LOOK_TARGET);
        player.tickCount = 20;
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        helper.assertFalse(villager.getBrain().hasMemoryValue(MemoryModuleType.LOOK_TARGET), "nobody greets a bare head");
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(CookieItems.BAKERS_HAT.get()));
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        helper.assertTrue(villager.getBrain().hasMemoryValue(MemoryModuleType.LOOK_TARGET), "the villager greets the baker");
        villager.getBrain().eraseMemory(MemoryModuleType.LOOK_TARGET);
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        helper.assertFalse(villager.getBrain().hasMemoryValue(MemoryModuleType.LOOK_TARGET), "once is enough");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shieldLosesOneBitePerHit(GameTestHelper helper) {
        Player player = player(helper);
        ItemStack shield = new ItemStack(CookieItems.COOKIE_SHIELD.get());
        hold(player, shield);
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, SPOT.south(3));
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, zombie.getEyePosition());
        player.setYHeadRot(player.getYRot());
        shield.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        // Shields only block after a quarter of a second.
        for (int i = 0; i < 6; i++) {
            player.tick();
        }
        helper.assertTrue(player.isBlocking(), "the shield is up");
        for (float damage : new float[] {1, 18}) {
            player.invulnerableTime = 0;
            player.hurt(helper.getLevel().damageSources().mobAttack(zombie), damage);
        }
        helper.assertValueEqual(player.getHealth(), 20F, "health");
        helper.assertValueEqual(shield.getDamageValue(), 2, "bites after two hits");
        player.stopUsingItem();
        player.setShiftKeyDown(true);
        shield.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertValueEqual(shield.getDamageValue(), 2, "bites when not hungry");
        player.stopUsingItem();
        player.getFoodData().setFoodLevel(10);
        shield.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertValueEqual(shield.getDamageValue(), 3, "bites after a snack");
        helper.assertValueEqual(player.getFoodData().getFoodLevel(), 12, "hunger after a snack");
        helper.succeed();
    }
}
