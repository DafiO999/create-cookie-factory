package com.buildwithoutreason.createcookiefactory.gametest;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.SweetFluid;
import com.buildwithoutreason.createcookiefactory.block.CookieBlocks;
import com.buildwithoutreason.createcookiefactory.block.CookieKinetics;
import com.buildwithoutreason.createcookiefactory.item.CookieComponents;
import com.buildwithoutreason.createcookiefactory.item.CookieItems;
import com.buildwithoutreason.createcookiefactory.item.Resource;
import com.buildwithoutreason.createcookiefactory.item.Sandwich;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllFluids;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.equipment.potatoCannon.PotatoCannonProjectileType;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.crafter.RecipeGridHandler;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelBlock;
import com.simibubi.create.content.kinetics.deployer.DeployerBlock;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.network.connection.ConnectionType;

/** Makes every cookie on the machines players would use. */
@GameTestHolder(CreateCookieFactory.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FactoryTests {
    private static final BlockPos DEPOT = new BlockPos(5, 1, 3);
    private static final BlockPos TOOL = DEPOT.above(2);

    private static void motor(GameTestHelper helper, BlockPos pos, Direction facing, int speed) {
        helper.setBlock(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, facing));
        CreativeMotorBlockEntity motor = helper.getBlockEntity(pos);
        motor.getBehaviour(com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour.TYPE).setValue(speed);
    }

    private static IItemHandler items(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), Direction.UP);
    }

    private static void insert(GameTestHelper helper, BlockPos pos, ItemStack stack) {
        ItemStack left = ItemHandlerHelper.insertItem(items(helper, pos), stack.copy(), false);
        helper.assertTrue(left.isEmpty(), "no room for " + stack);
    }

    private static int count(GameTestHelper helper, BlockPos pos, Predicate<ItemStack> wanted) {
        IItemHandler items = items(helper, pos);
        int count = 0;
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            count += wanted.test(stack) ? stack.getCount() : 0;
        }
        return count;
    }

    private static String contents(GameTestHelper helper, BlockPos pos) {
        IItemHandler items = items(helper, pos);
        StringBuilder out = new StringBuilder();
        for (int slot = 0; slot < items.getSlots(); slot++) {
            out.append(items.getStackInSlot(slot)).append(' ');
        }
        return out.toString();
    }

    private static void expect(GameTestHelper helper, BlockPos pos, int count, Predicate<ItemStack> wanted) {
        helper.succeedWhen(() -> helper.assertTrue(count(helper, pos, wanted) >= count, "waiting, found " + contents(helper, pos)));
    }

    private static Predicate<ItemStack> is(ItemLike item) {
        return stack -> stack.is(item.asItem());
    }

    private static ItemStack stack(ItemLike item, int count) {
        return new ItemStack(item, count);
    }

    // Machines

    private static void deployer(GameTestHelper helper, ItemStack held) {
        helper.setBlock(DEPOT, AllBlocks.DEPOT.getDefaultState());
        helper.setBlock(TOOL, AllBlocks.DEPLOYER.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.DOWN)
                .setValue(DeployerBlock.AXIS_ALONG_FIRST_COORDINATE, true));
        motor(helper, TOOL.east(), Direction.WEST, 256);
        helper.setBlock(TOOL.above(), Blocks.HOPPER);
        HopperBlockEntity hopper = helper.getBlockEntity(TOOL.above());
        hopper.setItem(0, held);
    }

    private static void press(GameTestHelper helper) {
        helper.setBlock(TOOL, AllBlocks.MECHANICAL_PRESS.getDefaultState()
                .setValue(com.simibubi.create.content.kinetics.base.HorizontalKineticBlock.HORIZONTAL_FACING, Direction.EAST));
        for (Direction side : List.of(Direction.EAST)) {
            motor(helper, TOOL.relative(side), side.getOpposite(), 256);
        }
    }

    private static void fan(GameTestHelper helper, BlockState catalyst) {
        helper.setBlock(DEPOT, AllBlocks.DEPOT.getDefaultState());
        hotAir(helper, DEPOT.above(), catalyst);
    }

    /** A fan two blocks west of the target, with the catalyst in between. */
    private static void hotAir(GameTestHelper helper, BlockPos target, BlockState catalyst) {
        helper.setBlock(target.west().below(), Blocks.NETHERRACK);
        helper.setBlock(target.west(), catalyst);
        helper.setBlock(target.west(2), AllBlocks.ENCASED_FAN.getDefaultState().setValue(EncasedFanBlock.FACING, Direction.EAST));
        motor(helper, target.west(3), Direction.EAST, 256);
    }

    /** A burner only stays lit while it has fuel. */
    private static void fuel(GameTestHelper helper, BlockPos burner) {
        BlazeBurnerBlock.tryInsert(helper.getBlockState(burner), helper.getLevel(), helper.absolutePos(burner), stack(Items.COAL, 1),
                false, false, false);
        helper.assertTrue(helper.getBlockState(burner).getValue(BlazeBurnerBlock.HEAT_LEVEL)
                .isAtLeast(BlazeBurnerBlock.HeatLevel.FADING), "burner is lit");
    }

    private static BlockState burner() {
        return AllBlocks.BLAZE_BURNER.getDefaultState().setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.SMOULDERING);
    }

    private static void spout(GameTestHelper helper, Fluid fluid) {
        helper.setBlock(DEPOT, AllBlocks.DEPOT.getDefaultState());
        helper.setBlock(TOOL, AllBlocks.SPOUT.getDefaultState());
        IFluidHandler tank = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(TOOL), Direction.UP);
        helper.assertValueEqual(tank.fill(new FluidStack(fluid, 500), IFluidHandler.FluidAction.EXECUTE), 500, "fluid in spout");
    }

    private static void mixer(GameTestHelper helper, boolean heated, FluidStack fluid, ItemStack... ingredients) {
        if (heated) {
            helper.setBlock(DEPOT, burner());
            fuel(helper, DEPOT);
        }
        BlockPos basin = DEPOT.above();
        helper.setBlock(basin, AllBlocks.BASIN.getDefaultState());
        helper.setBlock(basin.above(2), AllBlocks.MECHANICAL_MIXER.getDefaultState());
        helper.setBlock(basin.above(2).west(), AllBlocks.COGWHEEL.getDefaultState());
        for (ItemStack ingredient : ingredients) {
            insert(helper, basin, ingredient);
        }
        if (!fluid.isEmpty()) {
            helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(basin), Direction.UP)
                    .fill(fluid, IFluidHandler.FluidAction.EXECUTE);
        }
        motor(helper, basin.above(1).west(), Direction.UP, 128);
    }

    // Raw cookies

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mixDough(GameTestHelper helper) {
        mixer(helper, false, new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 250),
                stack(AllItems.WHEAT_FLOUR, 1), stack(Items.SUGAR, 1));
        expect(helper, DEPOT.above(), 2, is(CookieItems.COOKIE_DOUGH));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mixCinder(GameTestHelper helper) {
        mixer(helper, true, FluidStack.EMPTY, stack(CookieItems.COOKIE_DOUGH, 1), stack(AllItems.CINDER_FLOUR, 1));
        expect(helper, DEPOT.above(), 4, is(CookieItems.RAW_CINDER_COOKIE));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mixCardboard(GameTestHelper helper) {
        mixer(helper, false, FluidStack.EMPTY, stack(CookieItems.COOKIE_DOUGH, 1), stack(AllItems.PULP, 1));
        expect(helper, DEPOT.above(), 4, is(CookieItems.RAW_CARDBOARD_COOKIE));
    }

    private static void expectFluid(GameTestHelper helper, SweetFluid fluid) {
        helper.succeedWhen(() -> {
            IFluidHandler tanks = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                    helper.absolutePos(DEPOT.above()), Direction.UP);
            boolean found = false;
            for (int tank = 0; tank < tanks.getTanks(); tank++) {
                found |= tanks.getFluidInTank(tank).is(fluid.source.get()) && tanks.getFluidInTank(tank).getAmount() == 250;
            }
            helper.assertTrue(found, "nothing mixed yet");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mixCream(GameTestHelper helper) {
        mixer(helper, false, new FluidStack(NeoForgeMod.MILK.get(), 250), stack(Items.SUGAR, 1));
        expectFluid(helper, SweetFluid.CREAM);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mixCookieMilk(GameTestHelper helper) {
        mixer(helper, false, new FluidStack(NeoForgeMod.MILK.get(), 250), stack(CookieItems.COOKIE_CRUMBS, 2));
        expectFluid(helper, SweetFluid.COOKIE_MILK);
    }

    private static void deploy(GameTestHelper helper, ItemStack target, ItemStack held, int count, Predicate<ItemStack> wanted) {
        deployer(helper, held);
        insert(helper, DEPOT, target);
        expect(helper, DEPOT, count, wanted);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void deployCocoa(GameTestHelper helper) {
        deploy(helper, stack(CookieItems.COOKIE_DOUGH, 1), stack(Items.COCOA_BEANS, 1), 8, is(CookieItems.RAW_COOKIE));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void deployRedstone(GameTestHelper helper) {
        deploy(helper, stack(CookieItems.COOKIE_DOUGH, 1), stack(Items.REDSTONE, 1), 4, is(CookieItems.RAW_REDSTONE_COOKIE));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void deployExperience(GameTestHelper helper) {
        deploy(helper, stack(CookieItems.COOKIE_DOUGH, 1), stack(AllItems.EXP_NUGGET, 1), 1, is(CookieItems.RAW_STUDY_COOKIE));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void deployPlainPaper(GameTestHelper helper) {
        deploy(helper, stack(CookieItems.COOKIE_DOUGH, 1), stack(Items.PAPER, 1), 4,
                stack -> stack.is(CookieItems.RAW_FORTUNE_COOKIE) && !stack.has(CookieComponents.FORTUNE));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void deployNamedPaper(GameTestHelper helper) {
        ItemStack paper = stack(Items.PAPER, 1);
        paper.set(DataComponents.CUSTOM_NAME, Component.literal("Hi!"));
        deploy(helper, stack(CookieItems.COOKIE_DOUGH, 1), paper, 4, stack -> stack.is(CookieItems.RAW_FORTUNE_COOKIE)
                && Component.literal("Hi!").equals(stack.get(CookieComponents.FORTUNE)));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void deployCogwheel(GameTestHelper helper) {
        deploy(helper, stack(CookieItems.CHOCOLATE_SHAFT, 1), stack(Items.COOKIE, 1), 1, is(CookieItems.COOKIE_COGWHEEL));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void deployLargeCogwheel(GameTestHelper helper) {
        deploy(helper, stack(CookieItems.COOKIE_COGWHEEL, 1), stack(Items.COOKIE, 1), 1, is(CookieItems.LARGE_COOKIE_COGWHEEL));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void deployCookieCasing(GameTestHelper helper) {
        deploy(helper, stack(Items.STRIPPED_OAK_LOG, 1), stack(Items.COOKIE, 1), 1, is(CookieKinetics.COOKIE_CASING.block()));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void deployChocolateCasing(GameTestHelper helper) {
        deploy(helper, stack(Items.STRIPPED_SPRUCE_WOOD, 1), stack(AllItems.BAR_OF_CHOCOLATE, 1), 1, is(CookieKinetics.CHOCOLATE_CASING.block()));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void pourChocolateShaft(GameTestHelper helper) {
        spout(helper, AllFluids.CHOCOLATE.get());
        insert(helper, DEPOT, stack(AllBlocks.SHAFT, 1));
        expect(helper, DEPOT, 1, is(CookieItems.CHOCOLATE_SHAFT));
    }

    /** One test per resource, each with its own Deployer. */
    @GameTestGenerator
    public static Collection<TestFunction> deployResources() {
        Map<Resource, ItemLike> parts = new EnumMap<>(Map.of(Resource.COAL, Items.COAL, Resource.IRON, Items.IRON_NUGGET,
                Resource.GOLD, Items.GOLD_NUGGET, Resource.LAPIS, Items.LAPIS_LAZULI, Resource.QUARTZ, Items.QUARTZ,
                Resource.AMETHYST, Items.AMETHYST_SHARD, Resource.PRISMARINE, Items.PRISMARINE_CRYSTALS,
                Resource.GLOWSTONE, Items.GLOWSTONE_DUST, Resource.EMERALD, Items.EMERALD, Resource.DIAMOND, Items.DIAMOND));
        parts.putAll(Map.of(Resource.NETHERITE, Items.NETHERITE_SCRAP, Resource.COPPER, AllItems.COPPER_NUGGET,
                Resource.ZINC, AllItems.ZINC_NUGGET, Resource.BRASS, AllItems.BRASS_NUGGET, Resource.ANDESITE, AllItems.ANDESITE_ALLOY,
                Resource.OBSIDIAN, AllItems.POWDERED_OBSIDIAN));
        return Stream.of(Resource.values()).map(resource -> new TestFunction("defaultBatch", "deploy_" + resource.id(),
                CreateCookieFactory.MOD_ID + ":empty", 200, 0, true, helper -> deploy(helper, stack(CookieItems.COOKIE_DOUGH, 1),
                        stack(parts.get(resource), 1), 4, is(CookieItems.RAW_RESOURCE_COOKIES.get(resource))))).toList();
    }

    /** The Deployer presses dough onto a mob and keeps the raw cookies for a funnel to take out. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void deployDoughOnMob(GameTestHelper helper) {
        deployer(helper, stack(CookieItems.COOKIE_DOUGH, 1));
        helper.setBlock(DEPOT, Blocks.AIR);
        helper.setBlock(DEPOT.below(), Blocks.STONE);
        helper.spawnWithNoFreeWill(EntityType.CHICKEN, DEPOT);
        helper.succeedWhen(() -> {
            IItemHandler deployer = items(helper, TOOL);
            boolean found = false;
            for (int slot = 0; slot < deployer.getSlots(); slot++) {
                ItemStack stack = deployer.getStackInSlot(slot);
                found |= stack.is(CookieItems.RAW_MOB_COOKIE) && stack.get(CookieComponents.MOB) == EntityType.CHICKEN && stack.getCount() == 4;
            }
            helper.assertTrue(found, "no raw chicken cookies yet: " + contents(helper, TOOL));
        });
    }

    // Wind

    private static void blow(GameTestHelper helper, BlockState catalyst, ItemStack input, int count, Predicate<ItemStack> wanted) {
        fan(helper, catalyst);
        insert(helper, DEPOT, input);
        expect(helper, DEPOT, count, wanted);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void bakeMobCookie(GameTestHelper helper) {
        ItemStack raw = CookieItems.ofMob(CookieItems.RAW_MOB_COOKIE.get(), EntityType.CREEPER);
        raw.setCount(4);
        blow(helper, Blocks.FIRE.defaultBlockState(), raw, 4,
                stack -> stack.is(CookieItems.MOB_COOKIE) && stack.get(CookieComponents.MOB) == EntityType.CREEPER);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void bakeFortuneCookie(GameTestHelper helper) {
        ItemStack raw = stack(CookieItems.RAW_FORTUNE_COOKIE, 4);
        raw.set(CookieComponents.FORTUNE, Component.literal("Hi!"));
        blow(helper, Blocks.FIRE.defaultBlockState(), raw, 4, stack -> stack.is(CookieItems.FORTUNE_COOKIE)
                && Component.literal("Hi!").equals(stack.get(CookieComponents.FORTUNE)));
    }

    /** Each on a campfire slot, which reads recipes the way furnaces do. */
    @GameTest(template = "empty")
    public static void everyRawCookieBakes(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        List<List<ItemLike>> pairs = new ArrayList<>(List.of(List.of(CookieItems.RAW_COOKIE, Items.COOKIE), List.of(CookieItems.SOGGY_COOKIE, Items.COOKIE),
                List.of(CookieItems.RAW_MOB_COOKIE, CookieItems.MOB_COOKIE), List.of(CookieItems.RAW_CINDER_COOKIE, CookieItems.CINDER_COOKIE),
                List.of(CookieItems.RAW_CARDBOARD_COOKIE, CookieItems.CARDBOARD_COOKIE), List.of(CookieItems.RAW_FORTUNE_COOKIE, CookieItems.FORTUNE_COOKIE),
                List.of(CookieItems.RAW_STUDY_COOKIE, CookieItems.STUDY_COOKIE), List.of(CookieItems.RAW_REDSTONE_COOKIE, CookieItems.REDSTONE_COOKIE)));
        CookieItems.RAW_RESOURCE_COOKIES.forEach((resource, raw) -> pairs.add(List.of(raw, CookieItems.RESOURCE_COOKIES.get(resource))));
        for (List<ItemLike> pair : pairs) {
            var input = new net.minecraft.world.item.crafting.SingleRecipeInput(stack(pair.get(0), 1));
            for (var type : List.of(net.minecraft.world.item.crafting.RecipeType.SMELTING, net.minecraft.world.item.crafting.RecipeType.SMOKING,
                    net.minecraft.world.item.crafting.RecipeType.CAMPFIRE_COOKING)) {
                @SuppressWarnings({"unchecked", "rawtypes"})
                var recipe = recipes.getRecipeFor((net.minecraft.world.item.crafting.RecipeType) type, input, helper.getLevel());
                helper.assertTrue(recipe.isPresent(), type + " for " + pair.get(0).asItem());
                var holder = (net.minecraft.world.item.crafting.RecipeHolder<?>) recipe.get();
                @SuppressWarnings("unchecked")
                var cooking = (net.minecraft.world.item.crafting.Recipe<net.minecraft.world.item.crafting.SingleRecipeInput>) holder.value();
                helper.assertTrue(cooking.assemble(input, helper.getLevel().registryAccess()).is(pair.get(1).asItem()), type + " result");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void burnCookieToCharcoal(GameTestHelper helper) {
        fan(helper, burner());
        fuel(helper, DEPOT.above().west());
        insert(helper, DEPOT, stack(Items.COOKIE, 8));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(count(helper, DEPOT, is(CookieItems.CHARCOAL_COOKIE)) == 8, contents(helper, DEPOT)))
                // The hot wind keeps blowing and must leave them alone.
                .thenIdle(200)
                .thenExecute(() -> helper.assertTrue(count(helper, DEPOT, is(CookieItems.CHARCOAL_COOKIE)) == 8, "burnt away"))
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void hauntCookie(GameTestHelper helper) {
        helper.setBlock(DEPOT.west(), Blocks.SOUL_SAND);
        blow(helper, Blocks.SOUL_CAMPFIRE.defaultBlockState(), stack(Items.COOKIE, 8), 8, is(CookieItems.HAUNTED_COOKIE));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void soakCookie(GameTestHelper helper) {
        for (BlockPos wall : List.of(DEPOT.above().west().north(), DEPOT.above().west().south())) {
            helper.setBlock(wall, Blocks.GLASS);
        }
        blow(helper, Blocks.WATER.defaultBlockState(), stack(Items.COOKIE, 8), 8, is(CookieItems.SOGGY_COOKIE));
    }

    @GameTest(template = "empty", timeoutTicks = 700)
    public static void bakeGiantCookie(GameTestHelper helper) {
        helper.setBlock(DEPOT, Blocks.STONE);
        helper.setBlock(DEPOT.above(), CookieBlocks.RAW_GIANT_COOKIE.get());
        hotAir(helper, DEPOT.above(), Blocks.FIRE.defaultBlockState());
        helper.succeedWhenBlockPresent(CookieBlocks.GIANT_COOKIE.get(), DEPOT.above());
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void coldGiantCookieStaysRaw(GameTestHelper helper) {
        helper.setBlock(DEPOT, Blocks.STONE);
        helper.setBlock(DEPOT.above(), CookieBlocks.RAW_GIANT_COOKIE.get());
        hotAir(helper, DEPOT.above(), Blocks.AIR.defaultBlockState());
        helper.runAfterDelay(400, () -> {
            helper.assertBlockPresent(CookieBlocks.RAW_GIANT_COOKIE.get(), DEPOT.above());
            helper.succeed();
        });
    }

    // Finishing

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void dipAnyCookie(GameTestHelper helper) {
        spout(helper, AllFluids.CHOCOLATE.get().getSource());
        insert(helper, DEPOT, CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), EntityType.CREEPER));
        expect(helper, DEPOT, 1, stack -> stack.has(CookieComponents.DIPPED) && stack.get(CookieComponents.MOB) == EntityType.CREEPER
                && stack.getHoverName().getString().equals("Dipped Creeper Cookie"));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void dipPlainCookie(GameTestHelper helper) {
        spout(helper, AllFluids.CHOCOLATE.get().getSource());
        insert(helper, DEPOT, stack(Items.COOKIE, 1));
        expect(helper, DEPOT, 1, is(CookieItems.DIPPED_COOKIE));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void dunkAnyCookie(GameTestHelper helper) {
        spout(helper, SweetFluid.COOKIE_MILK.source.get());
        insert(helper, DEPOT, CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), EntityType.CREEPER));
        expect(helper, DEPOT, 1, stack -> stack.has(CookieComponents.DUNKED) && stack.getHoverName().getString().equals("Dunked Creeper Cookie"));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void dunkPlainCookie(GameTestHelper helper) {
        spout(helper, SweetFluid.COOKIE_MILK.source.get());
        insert(helper, DEPOT, stack(Items.COOKIE, 1));
        expect(helper, DEPOT, 1, is(CookieItems.DUNKED_COOKIE));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void pourCookieMilk(GameTestHelper helper) {
        spout(helper, SweetFluid.COOKIE_MILK.source.get());
        insert(helper, DEPOT, stack(CookieItems.TALL_GLASS, 1));
        expect(helper, DEPOT, 1, is(CookieItems.GLASS_OF_COOKIE_MILK));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void iceGingerbread(GameTestHelper helper) {
        spout(helper, SweetFluid.CREAM.source.get());
        insert(helper, DEPOT, stack(CookieBlocks.GINGERBREAD_BLOCK, 1));
        expect(helper, DEPOT, 1, is(CookieBlocks.ICED_GINGERBREAD_BLOCK));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mixGingerbread(GameTestHelper helper) {
        mixer(helper, false, new FluidStack(AllFluids.HONEY.get().getSource(), 100), stack(CookieItems.COOKIE_DOUGH, 2));
        expect(helper, DEPOT.above(), 4, is(CookieItems.GINGERBREAD_DOUGH));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void pressIcingTrim(GameTestHelper helper) {
        BlockPos basin = DEPOT.above();
        helper.setBlock(basin, AllBlocks.BASIN.getDefaultState());
        insert(helper, basin, stack(Items.SUGAR, 1));
        helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(basin), Direction.UP)
                .fill(new FluidStack(SweetFluid.CREAM.source.get(), 100), IFluidHandler.FluidAction.EXECUTE);
        helper.setBlock(basin.above(2), AllBlocks.MECHANICAL_PRESS.getDefaultState()
                .setValue(com.simibubi.create.content.kinetics.base.HorizontalKineticBlock.HORIZONTAL_FACING, Direction.EAST));
        motor(helper, basin.above(2).east(), Direction.WEST, 256);
        expect(helper, basin, 4, is(CookieBlocks.ICING_TRIM));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void coverInHoney(GameTestHelper helper) {
        spout(helper, AllFluids.HONEY.get().getSource());
        insert(helper, DEPOT, stack(Items.COOKIE, 1));
        expect(helper, DEPOT, 1, is(CookieItems.STICKY_COOKIE));
    }

    /** Spout, Deployer and Press in turn over one depot. */
    @GameTest(template = "empty", timeoutTicks = 700)
    public static void makeSandwich(GameTestHelper helper) {
        ItemStack creeper = CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), EntityType.CREEPER);
        Predicate<ItemStack> hasBoth = stack -> {
            List<ItemStack> cookies = Sandwich.cookies(stack);
            return cookies.size() == 2 && cookies.get(0).is(CookieItems.HAUNTED_COOKIE) && ItemStack.matches(cookies.get(1), creeper);
        };
        spout(helper, SweetFluid.CREAM.source.get());
        insert(helper, DEPOT, stack(CookieItems.HAUNTED_COOKIE, 1));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(count(helper, DEPOT, is(CookieItems.OPEN_COOKIE_SANDWICH)) == 1, contents(helper, DEPOT)))
                .thenExecuteAfter(20, () -> {
                    ItemStack open = items(helper, DEPOT).getStackInSlot(0).copy();
                    helper.destroyBlock(TOOL);
                    deployer(helper, creeper.copy());
                    if (count(helper, DEPOT, is(CookieItems.OPEN_COOKIE_SANDWICH)) == 0) {
                        insert(helper, DEPOT, open);
                    }
                })
                .thenWaitUntil(() -> helper.assertTrue(count(helper, DEPOT, hasBoth) == 1, contents(helper, DEPOT)))
                .thenExecuteAfter(20, () -> {
                    helper.setBlock(TOOL.above(), Blocks.AIR);
                    press(helper);
                })
                .thenWaitUntil(() -> helper.assertTrue(count(helper, DEPOT, hasBoth.and(is(CookieItems.COOKIE_SANDWICH))) == 1, contents(helper, DEPOT)))
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void pressCrumbs(GameTestHelper helper) {
        BlockPos basin = DEPOT.above();
        helper.setBlock(basin, AllBlocks.BASIN.getDefaultState());
        insert(helper, basin, stack(CookieItems.COOKIE_CRUMBS, 4));
        helper.setBlock(basin.above(2), AllBlocks.MECHANICAL_PRESS.getDefaultState()
                .setValue(com.simibubi.create.content.kinetics.base.HorizontalKineticBlock.HORIZONTAL_FACING, Direction.EAST));
        motor(helper, basin.above(2).east(), Direction.WEST, 256);
        expect(helper, basin, 1, is(CookieItems.CRUMB_COOKIE));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void crushCookies(GameTestHelper helper) {
        BlockPos gap = new BlockPos(5, 3, 3);
        BlockState wheel = AllBlocks.CRUSHING_WHEEL.getDefaultState().setValue(CrushingWheelBlock.AXIS, Direction.Axis.Z);
        helper.setBlock(gap.west(), wheel);
        helper.setBlock(gap.east(), wheel);
        motor(helper, gap.west().south(), Direction.NORTH, 128);
        motor(helper, gap.east().south(), Direction.NORTH, -128);
        helper.runAfterDelay(10, () -> helper.spawnItem(CookieItems.HAUNTED_COOKIE.get(), 5.5F, 5, 3.5F));
        helper.succeedWhen(() -> helper.assertTrue(helper.getEntities(EntityType.ITEM, gap, 5).stream().map(ItemEntity::getItem)
                .filter(is(CookieItems.COOKIE_CRUMBS)).mapToInt(ItemStack::getCount).sum() == 2, "no crumbs yet"));
    }

    @GameTest(template = "empty")
    public static void recipesLoad(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        long own = recipes.getRecipeIds().filter(id -> id.getNamespace().equals(CreateCookieFactory.MOD_ID)
                && !id.getPath().contains("/compat/")).count();
        helper.assertValueEqual(own, 157L, "recipes loaded");
        helper.assertTrue(craftGiantCookie(helper).is(CookieItems.RAW_GIANT_COOKIE.asItem()), "giant cookie recipe");
        helper.succeed();
    }

    /** Players receive every recipe when they join. */
    @GameTest(template = "empty")
    public static void recipesReachPlayers(GameTestHelper helper) {
        for (RecipeHolder<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
            if (recipe.id().getNamespace().equals(CreateCookieFactory.MOD_ID)) {
                RegistryFriendlyByteBuf packet = new RegistryFriendlyByteBuf(
                        Unpooled.buffer(), helper.getLevel().registryAccess(), ConnectionType.NEOFORGE);
                RecipeHolder.STREAM_CODEC.encode(packet, recipe);
                RecipeHolder<?> received = RecipeHolder.STREAM_CODEC.decode(packet);
                helper.assertValueEqual(received.value().getClass(), recipe.value().getClass(), recipe.id() + " class");
                helper.assertValueEqual(packet.readableBytes(), 0, recipe.id() + " bytes left over");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyCookieFitsThePotatoCannon(GameTestHelper helper) {
        for (Item item : new Item[] {Items.COOKIE, CookieItems.MOB_COOKIE.get(), CookieItems.COOKIE_SANDWICH.get(), CookieItems.CHARCOAL_COOKIE.get(),
                CookieItems.STICKY_COOKIE.get(), CookieItems.CRUMB_COOKIE.get()}) {
            helper.assertTrue(PotatoCannonProjectileType.getTypeForItem(helper.getLevel().registryAccess(), item).isPresent(), item + " as ammo");
        }
        CookieItems.dippable().forEach(item -> helper.assertTrue(
                PotatoCannonProjectileType.getTypeForItem(helper.getLevel().registryAccess(), item).isPresent(), item + " as ammo"));
        var target = helper.spawnWithNoFreeWill(EntityType.PIG, DEPOT);
        PotatoCannonProjectileType.getTypeForItem(helper.getLevel().registryAccess(), CookieItems.MOB_COOKIE.get()).get().value()
                .onEntityHit(CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), EntityType.CREEPER), new net.minecraft.world.phys.EntityHitResult(target));
        helper.assertTrue(target.getHealth() < target.getMaxHealth(), "creeper cookies pop");
        helper.succeed();
    }

    /** Cogwheel, nugget and press, twice over. The last press finishes the cookie or breaks it. */
    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void assembleClockwork(GameTestHelper helper) {
        helper.setBlock(DEPOT, AllBlocks.DEPOT.getDefaultState());
        insert(helper, DEPOT, stack(Items.COOKIE, 1));
        var steps = helper.startSequence();
        for (int loop = 0; loop < 2; loop++) {
            for (ItemLike part : List.of(AllBlocks.COGWHEEL, Items.GOLD_NUGGET)) {
                steps.thenExecuteAfter(10, () -> {
                    helper.setBlock(TOOL, Blocks.AIR);
                    deployer(helper, stack(part, 1));
                }).thenIdle(80);
            }
            steps.thenExecute(() -> {
                helper.setBlock(TOOL.above(), Blocks.AIR);
                helper.setBlock(TOOL, Blocks.AIR);
                press(helper);
            }).thenIdle(80);
        }
        steps.thenExecute(() -> helper.assertTrue(count(helper, DEPOT, is(CookieItems.CLOCKWORK_COOKIE)) == 2
                || count(helper, DEPOT, is(CookieItems.COOKIE_CRUMBS)) == 1, contents(helper, DEPOT))).thenSucceed();
    }

    /** What a 3x3 field of Mechanical Crafters puts together from cookie dough and cocoa. */
    private static ItemStack craftGiantCookie(GameTestHelper helper) {
        ListTag grid = new ListTag();
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                CompoundTag cell = new CompoundTag();
                cell.putInt("x", x);
                cell.putInt("y", y);
                cell.put("item", stack((x + y) % 2 == 0 ? CookieItems.COOKIE_DOUGH : Items.COCOA_BEANS, 1)
                        .save(helper.getLevel().registryAccess()));
                grid.add(cell);
            }
        }
        CompoundTag tag = new CompoundTag();
        tag.put("Grid", grid);
        ItemStack crafted = RecipeGridHandler.tryToApplyRecipe(helper.getLevel(),
                RecipeGridHandler.GroupedItems.read(tag, helper.getLevel().registryAccess()));
        return crafted == null ? ItemStack.EMPTY : crafted;
    }
}
