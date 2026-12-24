package com.buildwithoutreason.createcookiefactory.block;

import com.buildwithoutreason.createcookiefactory.CookieSounds;
import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.contraption.BlockMovementChecks.CheckResult;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CookieBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateCookieFactory.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateCookieFactory.MOD_ID);

    public static final DeferredBlock<RawGiantCookieBlock> RAW_GIANT_COOKIE = BLOCKS.registerBlock("raw_giant_cookie",
            RawGiantCookieBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.5F)
                    .sound(SoundType.SLIME_BLOCK).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<GiantCookieBlock> GIANT_COOKIE = BLOCKS.registerBlock("giant_cookie",
            GiantCookieBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.5F)
                    .sound(SoundType.WOOL).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<RedstoneAuraBlock> REDSTONE_AURA = BLOCKS.registerBlock("redstone_aura",
            RedstoneAuraBlock::new, BlockBehaviour.Properties.of().replaceable().noCollission().noLootTable().air()
                    .pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<LightAuraBlock> LIGHT_AURA = BLOCKS.registerBlock("light_aura",
            LightAuraBlock::new, BlockBehaviour.Properties.of().replaceable().noCollission().noLootTable().air()
                    .lightLevel(state -> 15).pushReaction(PushReaction.DESTROY));

    // Shows cookies off.
    public static final DeferredBlock<CookieStandBlock> COOKIE_STAND = BLOCKS.registerBlock("cookie_stand", CookieStandBlock::new, glass());
    public static final DeferredBlock<CookieJarBlock> COOKIE_JAR = BLOCKS.registerBlock("cookie_jar", CookieJarBlock::new, glass());
    public static final DeferredBlock<CookieFrameBlock> COOKIE_FRAME = BLOCKS.registerBlock("cookie_frame", CookieFrameBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.5F).sound(SoundType.WOOD).noOcclusion().noCollission());
    public static final DeferredBlock<CookieTrophyBlock> COOKIE_TROPHY = BLOCKS.registerBlock("cookie_trophy", CookieTrophyBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(1, 1200).sound(SoundType.METAL).noOcclusion().lightLevel(state -> 5));

    // Builds gingerbread houses.
    public static final DeferredBlock<Block> COOKIE_BRICKS = BLOCKS.registerSimpleBlock("cookie_bricks", cookie(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<StairBlock> COOKIE_BRICK_STAIRS = stairs("cookie_brick_stairs", COOKIE_BRICKS);
    public static final DeferredBlock<SlabBlock> COOKIE_BRICK_SLAB = slab("cookie_brick_slab", COOKIE_BRICKS);
    public static final DeferredBlock<Block> COOKIE_TILES = BLOCKS.registerSimpleBlock("cookie_tiles", cookie(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<StairBlock> COOKIE_TILE_STAIRS = stairs("cookie_tile_stairs", COOKIE_TILES);
    public static final DeferredBlock<SlabBlock> COOKIE_TILE_SLAB = slab("cookie_tile_slab", COOKIE_TILES);
    public static final DeferredBlock<Block> GINGERBREAD_BLOCK = BLOCKS.registerSimpleBlock("gingerbread_block", cookie(MapColor.COLOR_BROWN));
    public static final DeferredBlock<Block> ICED_GINGERBREAD_BLOCK =
            BLOCKS.registerSimpleBlock("iced_gingerbread_block", cookie(MapColor.COLOR_BROWN));
    public static final DeferredBlock<StairBlock> GINGERBREAD_STAIRS = stairs("gingerbread_stairs", GINGERBREAD_BLOCK);
    public static final DeferredBlock<SlabBlock> GINGERBREAD_SLAB = slab("gingerbread_slab", GINGERBREAD_BLOCK);
    public static final DeferredBlock<WallBlock> GINGERBREAD_WALL = BLOCKS.registerBlock("gingerbread_wall", WallBlock::new,
            cookie(MapColor.COLOR_BROWN).forceSolidOn());
    public static final DeferredBlock<IcingTrimBlock> ICING_TRIM = BLOCKS.registerBlock("icing_trim", IcingTrimBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.2F).sound(SoundType.SLIME_BLOCK).noOcclusion().noCollission()
                    .pushReaction(PushReaction.DESTROY));
    public static final Map<Gumdrop, DeferredBlock<GumdropLampBlock>> GUMDROP_LAMPS = gumdropLamps();
    public static final DeferredBlock<NeonSignBlock> NEON_COOKIE_SIGN = BLOCKS.registerBlock("neon_cookie_sign", NeonSignBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(0.5F).sound(SoundType.GLASS).noOcclusion().noCollission()
                    .lightLevel(state -> state.getValue(NeonSignBlock.POWERED) ? 9 : 12));
    public static final DeferredBlock<CookieCushionBlock> COOKIE_CUSHION = BLOCKS.registerBlock("cookie_cushion", CookieCushionBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.5F).sound(SoundType.WOOL).noOcclusion());

    // Sits on the counter.
    public static final DeferredBlock<OvenTimerBlock> OVEN_TIMER = BLOCKS.registerBlock("oven_timer", OvenTimerBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.5F).sound(SoundType.COPPER).noOcclusion());
    public static final DeferredBlock<TallGlassBlock> TALL_GLASS = BLOCKS.registerBlock("tall_glass", TallGlassBlock::new,
            glass().pushReaction(PushReaction.DESTROY));

    public static final Supplier<BlockEntityType<CookieHolderBlockEntity>> COOKIE_STAND_ENTITY =
            entity("cookie_stand", CookieHolderBlockEntity::stand, COOKIE_STAND);
    public static final Supplier<BlockEntityType<CookieHolderBlockEntity>> COOKIE_JAR_ENTITY =
            entity("cookie_jar", CookieHolderBlockEntity::jar, COOKIE_JAR);
    public static final Supplier<BlockEntityType<CookieFrameBlockEntity>> COOKIE_FRAME_ENTITY =
            entity("cookie_frame", CookieFrameBlockEntity::new, COOKIE_FRAME);
    public static final Supplier<BlockEntityType<OvenTimerBlockEntity>> OVEN_TIMER_ENTITY =
            entity("oven_timer", OvenTimerBlockEntity::new, OVEN_TIMER);
    public static final Supplier<BlockEntityType<TallGlassBlockEntity>> TALL_GLASS_ENTITY =
            entity("tall_glass", TallGlassBlockEntity::new, TALL_GLASS);

    private CookieBlocks() {}

    private static BlockBehaviour.Properties glass() {
        return BlockBehaviour.Properties.of().strength(0.3F).sound(SoundType.GLASS).noOcclusion();
    }

    private static BlockBehaviour.Properties cookie(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(1, 2).sound(CookieSounds.COOKIE);
    }

    private static DeferredBlock<StairBlock> stairs(String id, DeferredBlock<Block> full) {
        return BLOCKS.register(id, () -> new StairBlock(full.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(full.get())));
    }

    private static DeferredBlock<SlabBlock> slab(String id, DeferredBlock<Block> full) {
        return BLOCKS.register(id, () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(full.get())));
    }

    private static Map<Gumdrop, DeferredBlock<GumdropLampBlock>> gumdropLamps() {
        Map<Gumdrop, DeferredBlock<GumdropLampBlock>> lamps = new EnumMap<>(Gumdrop.class);
        for (Gumdrop flavor : Gumdrop.values()) {
            lamps.put(flavor, BLOCKS.registerBlock(flavor.id(), GumdropLampBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(flavor.mapColor).strength(0.3F).sound(SoundType.SLIME_BLOCK).noOcclusion().lightLevel(state -> 14)
                    .pushReaction(PushReaction.DESTROY)));
        }
        return Collections.unmodifiableMap(lamps);
    }

    private static <T extends BlockEntity> Supplier<BlockEntityType<T>> entity(
            String id, BlockEntityType.BlockEntitySupplier<T> factory, Supplier<? extends Block> block) {
        return ENTITIES.register(id, () -> BlockEntityType.Builder.of(factory, block.get()).build(null));
    }

    /** Belts, funnels and hoppers reach into the stand, the jar and the frame. */
    private static void capabilities(RegisterCapabilitiesEvent event) {
        for (var type : List.of(COOKIE_STAND_ENTITY, COOKIE_JAR_ENTITY)) {
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type.get(), (holder, side) -> holder.items());
        }
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, COOKIE_FRAME_ENTITY.get(), (frame, side) -> frame.items());
    }

    /** Whether a block hangs on or lies on its neighbor, so that contraptions carry the two together. */
    private static CheckResult holdsOnTo(BlockState state, Level level, BlockPos pos, Direction neighbor) {
        Block block = state.getBlock();
        if (block instanceof GumdropLampBlock) {
            return CheckResult.of(neighbor == state.getValue(GumdropLampBlock.FACING).getOpposite());
        }
        if (block instanceof WallMountedBlock) {
            return CheckResult.of(neighbor == state.getValue(WallMountedBlock.FACING).getOpposite());
        }
        return block instanceof GiantCookieBlock || block instanceof RawGiantCookieBlock
                ? CheckResult.of(neighbor == Direction.DOWN) : CheckResult.PASS;
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener(CookieBlocks::capabilities);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(CookieCushionBlock::ride));
        modBus.addListener((FMLCommonSetupEvent event) ->
                event.enqueueWork(() -> BlockMovementChecks.registerAttachedCheck(CookieBlocks::holdsOnTo)));
    }
}
