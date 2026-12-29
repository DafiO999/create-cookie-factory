package com.buildwithoutreason.createcookiefactory.gametest;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.block.CasedCogwheelBlock;
import com.buildwithoutreason.createcookiefactory.block.CasedShaftBlock;
import com.buildwithoutreason.createcookiefactory.block.CookieKinetics;
import com.buildwithoutreason.createcookiefactory.block.CookieKinetics.Casing;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import com.simibubi.create.content.decoration.encasing.EncasedBlock;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Turns the mod's cogwheels, shaft and casings together with Create's. */
@GameTestHolder(CreateCookieFactory.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KineticTests {
    private static final BlockPos MOTOR = new BlockPos(3, 1, 3);
    private static final BlockPos SPOT = MOTOR.above();

    private static void motor(GameTestHelper helper) {
        helper.setBlock(MOTOR, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.UP));
        CreativeMotorBlockEntity motor = helper.getBlockEntity(MOTOR);
        motor.getBehaviour(ScrollValueBehaviour.TYPE).setValue(64);
    }

    private static BlockState upright(Block block) {
        return block.defaultBlockState().setValue(BlockStateProperties.AXIS, Axis.Y);
    }

    private static void turns(GameTestHelper helper, BlockPos pos, float speed) {
        KineticBlockEntity entity = helper.getBlockEntity(pos);
        helper.assertTrue(entity.getSpeed() == speed, helper.getBlockState(pos).getBlock() + " turns at " + entity.getSpeed() + ", not " + speed);
    }

    private static Player player(GameTestHelper helper, ItemLike held) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(SPOT.south(2))));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(held, 8));
        return player;
    }

    private static BlockHitResult hit(GameTestHelper helper, Direction side) {
        BlockPos pos = helper.absolutePos(SPOT);
        return new BlockHitResult(Vec3.atCenterOf(pos), side, pos, false);
    }

    private static void use(GameTestHelper helper, Player player, Direction side) {
        helper.getBlockState(SPOT).useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit(helper, side));
    }

    private static Stream<DeferredBlock<? extends Block>> cased(Casing casing) {
        return Stream.concat(casing.shafts().stream(), casing.allCogwheels());
    }

    private static Block inside(Block cased) {
        return cased instanceof CasedShaftBlock shaft ? shaft.inside() : ((CasedCogwheelBlock) cased).inside();
    }

    private static List<ItemStack> drops(GameTestHelper helper, Block block) {
        return Block.getDrops(block.defaultBlockState(), helper.getLevel(), helper.absolutePos(SPOT), null);
    }

    @GameTest(template = "empty")
    public static void shaftsPassRotationOn(GameTestHelper helper) {
        motor(helper);
        helper.setBlock(SPOT, upright(CookieKinetics.CHOCOLATE_SHAFT.get()));
        helper.setBlock(SPOT.above(), upright(AllBlocks.SHAFT.get()));
        helper.setBlock(SPOT.above(2), upright(CookieKinetics.CHOCOLATE_SHAFT.get()));
        helper.succeedWhen(() -> turns(helper, SPOT.above(2), 64));
    }

    @GameTest(template = "empty")
    public static void cogwheelsMeshWithCreates(GameTestHelper helper) {
        motor(helper);
        helper.setBlock(SPOT, upright(CookieKinetics.COOKIE_COGWHEEL.get()));
        helper.setBlock(SPOT.east(), upright(AllBlocks.COGWHEEL.get()));
        helper.setBlock(SPOT.east(2), upright(CookieKinetics.COOKIE_COGWHEEL.get()));
        helper.succeedWhen(() -> {
            turns(helper, SPOT.east(), -64);
            turns(helper, SPOT.east(2), 64);
        });
    }

    @GameTest(template = "empty")
    public static void largeCogwheelsHalveTheSpeed(GameTestHelper helper) {
        motor(helper);
        helper.setBlock(SPOT, upright(CookieKinetics.COOKIE_COGWHEEL.get()));
        helper.setBlock(SPOT.offset(1, 0, 1), upright(CookieKinetics.LARGE_COOKIE_COGWHEEL.get()));
        helper.setBlock(SPOT.offset(2, 0, 2), upright(AllBlocks.COGWHEEL.get()));
        helper.succeedWhen(() -> {
            turns(helper, SPOT.offset(1, 0, 1), -32);
            turns(helper, SPOT.offset(2, 0, 2), 64);
        });
    }

    /** One test for everything that goes in a casing: it keeps turning in there, and a Wrench takes it out again. */
    @GameTestGenerator
    public static Collection<TestFunction> casingsWrapWhatTurns() {
        return CookieKinetics.CASINGS.stream().flatMap(casing -> cased(casing).map(cased -> new TestFunction("defaultBatch",
                "wrap_" + cased.getId().getPath(), CreateCookieFactory.MOD_ID + ":empty", 100, 0, true, helper -> {
                    motor(helper);
                    Block inside = inside(cased.get());
                    helper.setBlock(SPOT, upright(inside));
                    helper.startSequence().thenIdle(3).thenExecute(() -> {
                        use(helper, player(helper, casing.block()), Direction.NORTH);
                        helper.assertBlockPresent(cased.get(), SPOT);
                        BlockState state = helper.getBlockState(SPOT);
                        helper.assertTrue(state.getValue(BlockStateProperties.AXIS) == Axis.Y, "it still stands upright");
                        if (cased.get() instanceof EncasedCogwheelBlock) {
                            helper.assertTrue(state.getValue(EncasedCogwheelBlock.BOTTOM_SHAFT), "it has a shaft towards the motor");
                        }
                    }).thenWaitUntil(() -> turns(helper, SPOT, 64)).thenExecute(() -> {
                        Player player = player(helper, AllItems.WRENCH);
                        BlockState state = helper.getBlockState(SPOT);
                        ((IWrenchable) state.getBlock()).onSneakWrenched(state, new UseOnContext(player, InteractionHand.MAIN_HAND, hit(helper, Direction.NORTH)));
                        helper.assertBlockPresent(inside, SPOT);
                    }).thenWaitUntil(() -> turns(helper, SPOT, 64)).thenSucceed();
                }))).toList();
    }

    @GameTest(template = "empty")
    public static void casingsDropWhatIsInside(GameTestHelper helper) {
        CookieKinetics.CASINGS.forEach(casing -> cased(casing).forEach(cased -> {
            List<ItemStack> drops = drops(helper, cased.get());
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(inside(cased.get()).asItem()), cased.getId() + " drops " + drops);
            helper.assertTrue(((EncasedBlock) cased.get()).getCasing() == casing.block().get(), cased.getId() + " is made of its casing");
        }));
        Stream.concat(CookieKinetics.CASINGS.stream().map(Casing::block),
                Stream.of(CookieKinetics.CHOCOLATE_SHAFT, CookieKinetics.COOKIE_COGWHEEL, CookieKinetics.LARGE_COOKIE_COGWHEEL)).forEach(block -> {
            List<ItemStack> drops = drops(helper, block.get());
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(block.get().asItem()), block.getId() + " drops " + drops);
        });
        helper.succeed();
    }

    /** A shaft used on a shaft goes on its end, whichever of the two it is. */
    @GameTest(template = "empty")
    public static void shaftsExtend(GameTestHelper helper) {
        helper.setBlock(SPOT, upright(CookieKinetics.CHOCOLATE_SHAFT.get()));
        Player player = player(helper, CookieKinetics.CHOCOLATE_SHAFT);
        use(helper, player, Direction.NORTH);
        long shafts = Stream.of(SPOT.above(), SPOT.below()).filter(pos -> helper.getBlockState(pos).equals(upright(CookieKinetics.CHOCOLATE_SHAFT.get()))).count();
        helper.assertValueEqual(shafts, 1L, "shafts added");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 7, "shafts left");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bracketsHold(GameTestHelper helper) {
        for (Block block : List.of(CookieKinetics.CHOCOLATE_SHAFT.get(), CookieKinetics.COOKIE_COGWHEEL.get(), CookieKinetics.LARGE_COOKIE_COGWHEEL.get())) {
            helper.setBlock(SPOT, block.defaultBlockState().setValue(BlockStateProperties.AXIS, Axis.X));
            Player player = player(helper, AllBlocks.WOODEN_BRACKET);
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(helper, Direction.UP)));
            BracketedBlockEntityBehaviour bracket = BlockEntityBehaviour.get(helper.getLevel(), helper.absolutePos(SPOT), BracketedBlockEntityBehaviour.TYPE);
            helper.assertTrue(bracket != null && bracket.isBracketPresent(), block + " takes a bracket");
        }
        helper.succeed();
    }
}
