package com.buildwithoutreason.createcookiefactory.block;

import com.buildwithoutreason.createcookiefactory.CookieSounds;
import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.encasing.CasingBlock;
import com.simibubi.create.content.decoration.encasing.EncasableBlock;
import com.simibubi.create.content.decoration.encasing.EncasedBlock;
import com.simibubi.create.content.decoration.encasing.EncasingRegistry;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.BracketedKineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Cogwheels, a shaft and casings that work like Create's own and connect to them. */
public final class CookieKinetics {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateCookieFactory.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateCookieFactory.MOD_ID);

    public static final DeferredBlock<ChocolateShaftBlock> CHOCOLATE_SHAFT = BLOCKS.registerBlock("chocolate_shaft",
            ChocolateShaftBlock::new, properties(MapColor.COLOR_BROWN).forceSolidOff());
    public static final DeferredBlock<CookieCogwheelBlock> COOKIE_COGWHEEL = BLOCKS.registerBlock("cookie_cogwheel",
            properties -> new CookieCogwheelBlock(false, properties), properties(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<CookieCogwheelBlock> LARGE_COOKIE_COGWHEEL = BLOCKS.registerBlock("large_cookie_cogwheel",
            properties -> new CookieCogwheelBlock(true, properties), properties(MapColor.COLOR_ORANGE));

    /** A casing, and everything that can turn inside it. */
    public record Casing(DeferredBlock<CasingBlock> block, List<DeferredBlock<CasedShaftBlock>> shafts,
                         List<DeferredBlock<CasedCogwheelBlock>> cogwheels, List<DeferredBlock<CasedCogwheelBlock>> largeCogwheels) {
        public Stream<DeferredBlock<CasedCogwheelBlock>> allCogwheels() {
            return Stream.of(cogwheels, largeCogwheels).flatMap(Collection::stream);
        }
    }

    private static final List<Runnable> ENCASINGS = new ArrayList<>();
    public static final Casing COOKIE_CASING = casing("cookie", MapColor.COLOR_ORANGE);
    public static final Casing CHOCOLATE_CASING = casing("chocolate", MapColor.COLOR_BROWN);
    public static final List<Casing> CASINGS = List.of(COOKIE_CASING, CHOCOLATE_CASING);

    public static final Supplier<BlockEntityType<BracketedKineticBlockEntity>> COGWHEEL_ENTITY =
            entity("cookie_cogwheel", CookieKinetics::cogwheelEntity, () -> Stream.of(CHOCOLATE_SHAFT, COOKIE_COGWHEEL, LARGE_COOKIE_COGWHEEL));
    public static final Supplier<BlockEntityType<KineticBlockEntity>> CASED_SHAFT_ENTITY =
            entity("cased_shaft", CookieKinetics::casedShaftEntity, () -> CASINGS.stream().flatMap(casing -> casing.shafts().stream()));
    public static final Supplier<BlockEntityType<SimpleKineticBlockEntity>> CASED_COGWHEEL_ENTITY =
            entity("cased_cogwheel", CookieKinetics::casedCogwheelEntity, () -> CASINGS.stream().flatMap(Casing::allCogwheels));

    private CookieKinetics() {}

    private static BlockBehaviour.Properties properties(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(1, 2).sound(CookieSounds.COOKIE);
    }

    private static Casing casing(String name, MapColor color) {
        DeferredBlock<CasingBlock> casing = BLOCKS.registerBlock(name + "_casing", CasingBlock::new, properties(color));
        String prefix = name + "_encased_";
        return new Casing(casing,
                List.of(casedShaft(prefix + "shaft", color, casing, AllBlocks.SHAFT),
                        casedShaft(prefix + "chocolate_shaft", color, casing, CHOCOLATE_SHAFT)),
                List.of(casedCogwheel(prefix + "cogwheel", color, false, casing, AllBlocks.COGWHEEL),
                        casedCogwheel(prefix + "cookie_cogwheel", color, false, casing, COOKIE_COGWHEEL)),
                List.of(casedCogwheel(prefix + "large_cogwheel", color, true, casing, AllBlocks.LARGE_COGWHEEL),
                        casedCogwheel(prefix + "large_cookie_cogwheel", color, true, casing, LARGE_COOKIE_COGWHEEL)));
    }

    private static <S extends Block & EncasableBlock> DeferredBlock<CasedShaftBlock> casedShaft(
            String id, MapColor color, DeferredBlock<CasingBlock> casing, Supplier<S> shaft) {
        return encasing(shaft, BLOCKS.registerBlock(id,
                properties -> new CasedShaftBlock(properties, casing::get, shaft::get), properties(color).noOcclusion()));
    }

    private static <C extends Block & EncasableBlock> DeferredBlock<CasedCogwheelBlock> casedCogwheel(
            String id, MapColor color, boolean large, DeferredBlock<CasingBlock> casing, Supplier<C> cogwheel) {
        return encasing(cogwheel, BLOCKS.registerBlock(id,
                properties -> new CasedCogwheelBlock(properties, large, casing::get, cogwheel::get), properties(color).noOcclusion()));
    }

    private static <I extends Block & EncasableBlock, C extends Block & EncasedBlock> DeferredBlock<C> encasing(
            Supplier<I> inside, DeferredBlock<C> cased) {
        ENCASINGS.add(() -> EncasingRegistry.addVariant(inside.get(), cased.get()));
        return cased;
    }

    // The entities need their own type, which is only there once it is registered.
    private static BracketedKineticBlockEntity cogwheelEntity(BlockPos pos, BlockState state) {
        return new BracketedKineticBlockEntity(COGWHEEL_ENTITY.get(), pos, state);
    }

    private static KineticBlockEntity casedShaftEntity(BlockPos pos, BlockState state) {
        return new KineticBlockEntity(CASED_SHAFT_ENTITY.get(), pos, state);
    }

    private static SimpleKineticBlockEntity casedCogwheelEntity(BlockPos pos, BlockState state) {
        return new SimpleKineticBlockEntity(CASED_COGWHEEL_ENTITY.get(), pos, state);
    }

    private static <T extends BlockEntity> Supplier<BlockEntityType<T>> entity(
            String id, BlockEntityType.BlockEntitySupplier<T> factory, Supplier<Stream<? extends Supplier<? extends Block>>> blocks) {
        return ENTITIES.register(id, () ->
                BlockEntityType.Builder.of(factory, blocks.get().map(Supplier::get).toArray(Block[]::new)).build(null));
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> ENCASINGS.forEach(Runnable::run)));
    }
}
