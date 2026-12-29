package com.buildwithoutreason.createcookiefactory.gametest;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.block.CookieBlocks;
import com.buildwithoutreason.createcookiefactory.block.CookieHolderBlockEntity;
import com.buildwithoutreason.createcookiefactory.block.CookieKinetics;
import com.buildwithoutreason.createcookiefactory.block.Gumdrop;
import com.buildwithoutreason.createcookiefactory.block.GumdropLampBlock;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Rides the mod's blocks on a Mechanical Bearing: all of them have to come back. */
@GameTestHolder(CreateCookieFactory.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ContraptionTests {
    private static final BlockPos SPOT = new BlockPos(5, 2, 4);
    private static final List<Direction> SIDES = List.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST);

    /** A bearing without power, so that nothing moves while the test builds on it. */
    private static MechanicalBearingBlockEntity bearing(GameTestHelper helper, Block core) {
        helper.setBlock(SPOT, AllBlocks.MECHANICAL_BEARING.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP));
        helper.setBlock(SPOT.above(), core);
        return helper.getBlockEntity(SPOT);
    }

    /** How many of these blocks stand around the core, in place of the contraption that carried them. */
    private static int around(GameTestHelper helper, Block block) {
        int found = 0;
        for (BlockPos pos : BlockPos.betweenClosed(SPOT.offset(-1, 1, -1), SPOT.offset(1, 2, 1))) {
            found += helper.getBlockState(pos).is(block) ? 1 : 0;
        }
        return found;
    }

    private static String drops(GameTestHelper helper) {
        return helper.getEntities(EntityType.ITEM, SPOT, 6).stream().map(item -> item.getItem().toString()).toList().toString();
    }

    /** Starts the bearing, stops it this many ticks after it has picked up the core, and counts what is back. */
    private static void ride(GameTestHelper helper, MechanicalBearingBlockEntity bearing, int ticks, Block block, int expected, Runnable after) {
        String[] log = {""};
        helper.runAfterDelay(4, () -> {
            helper.assertValueEqual(around(helper, block), expected, "blocks before the ride");
            helper.setBlock(SPOT.below(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP));
        });
        helper.startSequence().thenIdle(5).thenWaitUntil(() -> helper.assertTrue(helper.getBlockState(SPOT.above()).isAir(), "the core moves"))
                .thenExecute(() -> log[0] = "left behind " + around(helper, block) + " and dropped " + drops(helper) + " at the start")
                .thenIdle(ticks).thenExecute(() -> {
                    log[0] += ", stopped at " + Math.round(bearing.getInterpolatedAngle(1)) + " degrees";
                    bearing.disassemble();
                }).thenIdle(4).thenExecute(() -> {
                    helper.assertFalse(helper.getBlockState(SPOT.above()).isAir(), "the core is back");
                    helper.assertTrue(around(helper, block) == expected, expected + " before the ride, " + around(helper, block)
                            + " after it, dropped " + drops(helper) + "; " + log[0]);
                }).thenExecute(after).thenSucceed();
    }

    private static void lamps(GameTestHelper helper, int ticks) {
        MechanicalBearingBlockEntity bearing = bearing(helper, Blocks.SLIME_BLOCK);
        Block lamp = CookieBlocks.GUMDROP_LAMPS.get(Gumdrop.RED).get();
        for (Direction side : SIDES) {
            helper.setBlock(SPOT.above().relative(side), lamp.defaultBlockState().setValue(GumdropLampBlock.FACING, side));
        }
        helper.setBlock(SPOT.above(2), lamp.defaultBlockState());
        ride(helper, bearing, ticks, lamp, 5, () -> {});
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void lampsSurviveAShortRide(GameTestHelper helper) {
        lamps(helper, 1);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void lampsSurviveAQuarterTurn(GameTestHelper helper) {
        lamps(helper, 18);
    }

    @GameTest(template = "empty")
    public static void lampsTurnWithStructures(GameTestHelper helper) {
        BlockState lamp = CookieBlocks.GUMDROP_LAMPS.get(Gumdrop.RED).get().defaultBlockState().setValue(GumdropLampBlock.FACING, Direction.NORTH);
        helper.assertValueEqual(lamp.rotate(helper.getLevel(), helper.absolutePos(SPOT), Rotation.CLOCKWISE_90).getValue(GumdropLampBlock.FACING),
                Direction.EAST, "facing after a quarter turn");
        helper.succeed();
    }

    private static void cookieOnContraption(GameTestHelper helper, Block cookie) {
        MechanicalBearingBlockEntity bearing = bearing(helper, Blocks.SLIME_BLOCK);
        for (Direction side : SIDES) {
            helper.setBlock(SPOT.above().relative(side), Blocks.SLIME_BLOCK);
            helper.setBlock(SPOT.above(2).relative(side), cookie);
        }
        helper.setBlock(SPOT.above(2), cookie);
        ride(helper, bearing, 1, cookie, 5, () -> {});
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void giantCookiesRideAlong(GameTestHelper helper) {
        cookieOnContraption(helper, CookieBlocks.GIANT_COOKIE.get());
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void rawGiantCookiesRideAlong(GameTestHelper helper) {
        cookieOnContraption(helper, CookieBlocks.RAW_GIANT_COOKIE.get());
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void cogwheelsRideAlong(GameTestHelper helper) {
        cookieOnContraption(helper, CookieKinetics.COOKIE_COGWHEEL.get());
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void casedCogwheelsRideAlong(GameTestHelper helper) {
        cookieOnContraption(helper, CookieKinetics.COOKIE_CASING.cogwheels().getLast().get());
    }

    /** Like torches, wall blocks ride along with the block they hang on, glued or not. */
    private static void hanging(GameTestHelper helper, Block block, boolean glue, Runnable after) {
        MechanicalBearingBlockEntity bearing = bearing(helper, Blocks.STONE);
        BlockPos core = SPOT.above();
        for (Direction side : SIDES) {
            helper.setBlock(core.relative(side), block.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, side));
            if (helper.getLevel().getBlockEntity(helper.absolutePos(core.relative(side))) instanceof CookieHolderBlockEntity frame) {
                frame.put(new ItemStack(Items.COOKIE));
            }
            if (glue) {
                helper.getLevel().addFreshEntity(new SuperGlueEntity(helper.getLevel(),
                        SuperGlueEntity.span(helper.absolutePos(core), helper.absolutePos(core.relative(side)))));
            }
        }
        ride(helper, bearing, 18, block, 4, after);
    }

    private static void framedCookies(GameTestHelper helper) {
        for (Direction side : SIDES) {
            CookieHolderBlockEntity frame = helper.getBlockEntity(SPOT.above().relative(side));
            helper.assertValueEqual(frame.cookies().size(), 1, "framed cookies after the ride");
        }
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void gluedFramesRideAlong(GameTestHelper helper) {
        hanging(helper, CookieBlocks.COOKIE_FRAME.get(), true, () -> framedCookies(helper));
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void framesRideAlong(GameTestHelper helper) {
        hanging(helper, CookieBlocks.COOKIE_FRAME.get(), false, () -> framedCookies(helper));
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void neonSignsRideAlong(GameTestHelper helper) {
        hanging(helper, CookieBlocks.NEON_COOKIE_SIGN.get(), false, () -> {});
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void icingRidesAlong(GameTestHelper helper) {
        hanging(helper, CookieBlocks.ICING_TRIM.get(), false, () -> {});
    }
}
