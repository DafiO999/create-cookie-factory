package com.buildwithoutreason.createcookiefactory.gametest;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.block.CookieBlocks;
import com.buildwithoutreason.createcookiefactory.block.CookieHolderBlockEntity;
import com.buildwithoutreason.createcookiefactory.block.CookieKinetics;
import com.buildwithoutreason.createcookiefactory.block.Gumdrop;
import com.buildwithoutreason.createcookiefactory.item.CookieItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackShape;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Takes the mod's blocks on a train, built at a station the way players do it. */
@GameTestHolder(CreateCookieFactory.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TrainTests {
    private static final ChunkPos CENTER = new ChunkPos(0, 0);

    /** Tests run anywhere in the world, but Create's stations often fail millions of blocks out. So this one is near the center. */
    private static BlockPos stop(GameTestHelper helper) {
        helper.getLevel().setChunkForced(CENTER.x, CENTER.z, true);
        BlockPos start = helper.absolutePos(BlockPos.ZERO);
        BlockPos stop = CENTER.getBlockAt(3, start.getY(), 3);
        // The world stays for the next run, so what an earlier train left behind goes first, without dropping anything.
        for (BlockPos pos : BlockPos.betweenClosed(stop.offset(-3, 0, -3), stop.offset(7, 5, 3))) {
            if (helper.getLevel().getBlockEntity(pos) instanceof CookieHolderBlockEntity) {
                helper.getLevel().removeBlockEntity(pos);
            }
            helper.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        return stop.subtract(start);
    }

    private static StationBlockEntity station(GameTestHelper helper, BlockPos stop) {
        BlockPos pos = stop.south(3);
        helper.setBlock(pos, AllBlocks.TRACK_STATION.getDefaultState());
        StationBlockEntity station = helper.getBlockEntity(pos);
        CompoundTag tag = station.saveWithoutMetadata(helper.getLevel().registryAccess());
        tag.put("TargetTrack", NbtUtils.writeBlockPos(stop.subtract(pos)));
        tag.putBoolean("TargetDirection", true);
        station.loadWithComponents(tag, helper.getLevel().registryAccess());
        return station;
    }

    /** A floor of slime, which carries everything on and around it. */
    private static Map<BlockPos, BlockState> cargo(BlockPos floor) {
        BlockPos deck = floor.above();
        Map<BlockPos, BlockState> cargo = new LinkedHashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-1, 0, -1), floor.offset(1, 0, 1))) {
            cargo.put(pos.immutable(), Blocks.SLIME_BLOCK.defaultBlockState());
        }
        cargo.put(deck, AllBlocks.TRAIN_CONTROLS.getDefaultState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        cargo.put(deck.north(), CookieKinetics.COOKIE_COGWHEEL.get().defaultBlockState());
        cargo.put(deck.south(), CookieKinetics.LARGE_COOKIE_COGWHEEL.get().defaultBlockState());
        cargo.put(deck.east(), CookieKinetics.CHOCOLATE_SHAFT.get().defaultBlockState());
        cargo.put(deck.west(), CookieKinetics.COOKIE_CASING.block().get().defaultBlockState());
        cargo.put(deck.west().above(), CookieBlocks.GUMDROP_LAMPS.get(Gumdrop.RED).get().defaultBlockState());
        cargo.put(deck.offset(-1, 0, -1), CookieKinetics.CHOCOLATE_CASING.shafts().getLast().get().defaultBlockState());
        cargo.put(deck.offset(1, 0, -1), CookieKinetics.COOKIE_CASING.cogwheels().getLast().get().defaultBlockState());
        cargo.put(deck.offset(-1, 0, 1), CookieBlocks.COOKIE_JAR.get().defaultBlockState());
        cargo.put(deck.offset(1, 0, 1), CookieBlocks.COOKIE_STAND.get().defaultBlockState());
        cargo.put(floor.east(2), CookieBlocks.COOKIE_FRAME.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        return cargo;
    }

    private static int cookies(GameTestHelper helper, BlockPos pos) {
        CookieHolderBlockEntity holder = helper.getBlockEntity(pos);
        return holder.cookies().stream().mapToInt(ItemStack::getCount).sum();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void everythingTakesTheTrain(GameTestHelper helper) {
        BlockPos stop = stop(helper);
        BlockPos floor = stop.east().above(2);
        for (int x = -3; x < 8; x++) {
            helper.setBlock(stop.east(x), AllBlocks.TRACK.getDefaultState().setValue(TrackBlock.SHAPE, TrackShape.XO));
        }
        StationBlockEntity[] built = new StationBlockEntity[1];
        Map<BlockPos, BlockState> cargo = cargo(floor);
        BlockPos jar = floor.offset(-1, 1, 1);
        BlockPos stand = floor.offset(1, 1, 1);
        // A station placed in the same tick as its track sometimes can't build trains there.
        helper.startSequence().thenIdle(20).thenExecute(() -> built[0] = station(helper, stop))
                .thenWaitUntil(() -> helper.assertTrue(built[0].getStation() != null, "the station finds its track")).thenIdle(5)
                .thenExecute(() -> {
                    StationBlockEntity station = built[0];
                    helper.assertTrue(station.enterAssemblyMode(null), "the station starts building");
                    helper.setBlock(stop.east().above(), AllBlocks.SMALL_BOGEY.getDefaultState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
                    cargo.forEach(helper::setBlock);
                    helper.<CookieHolderBlockEntity>getBlockEntity(jar).put(new ItemStack(CookieItems.STICKY_COOKIE.get(), 40));
                    helper.<CookieHolderBlockEntity>getBlockEntity(stand).put(new ItemStack(CookieItems.STICKY_COOKIE.get()));
                }).thenIdle(5).thenExecute(() -> {
                    cargo.replaceAll((pos, state) -> helper.getBlockState(pos));
                    StationBlockEntity station = built[0];
                    station.assemble(UUID.randomUUID());
                    station.exitAssemblyMode();
                    cargo.forEach((pos, state) -> helper.assertTrue(helper.getBlockState(pos).isAir(), state + " stayed behind: "
                            + station.saveWithoutMetadata(helper.getLevel().registryAccess()).get("LastException")));
                }).thenIdle(20).thenWaitUntil(() -> helper.assertTrue(built[0].tryDisassembleTrain(null), "the train comes apart"))
                .thenIdle(4).thenExecute(() -> {
                    cargo.forEach((pos, state) -> helper.assertValueEqual(helper.getBlockState(pos), state, "block after the ride"));
                    helper.assertValueEqual(cookies(helper, jar), 40, "cookies in the jar");
                    helper.assertValueEqual(cookies(helper, stand), 1, "cookies on the stand");
                    helper.assertTrue(helper.getEntities(EntityType.ITEM, floor, 8).isEmpty(), "nothing fell off");
                    helper.getLevel().setChunkForced(CENTER.x, CENTER.z, false);
                }).thenSucceed();
    }
}
