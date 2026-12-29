package com.buildwithoutreason.createcookiefactory.client;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.block.CasedCogwheelBlock;
import com.buildwithoutreason.createcookiefactory.block.CasedShaftBlock;
import com.buildwithoutreason.createcookiefactory.block.CookieKinetics;
import com.buildwithoutreason.createcookiefactory.block.CookieKinetics.Casing;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.CreateClient;
import com.simibubi.create.content.decoration.encasing.EncasedCTBehaviour;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
import com.simibubi.create.content.kinetics.simpleRelays.BracketedKineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.simpleRelays.BracketedKineticBlockModel;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogCTBehaviour;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;
import com.simibubi.create.foundation.render.AllInstanceTypes;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.createmod.catnip.data.Couple;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Draws the turning parts of cookie cogwheels, and casings that grow together. */
final class KineticParts {
    private KineticParts() {}

    /** The models of a shaft and the cogwheels on it. */
    private record Look(PartialModel shaft, PartialModel halfShaft, PartialModel cogwheel, PartialModel bareCogwheel, PartialModel bareLargeCogwheel) {
        private static final Look CREATE = new Look(AllPartialModels.SHAFT, AllPartialModels.SHAFT_HALF, AllPartialModels.COGWHEEL,
                AllPartialModels.SHAFTLESS_COGWHEEL, AllPartialModels.SHAFTLESS_LARGE_COGWHEEL);
        private static final Look COOKIE = new Look(partial("chocolate_shaft"), partial("chocolate_shaft_half"), partial("cookie_cogwheel"),
                partial("cookie_cogwheel_shaftless"), partial("large_cookie_cogwheel_shaftless"));

        private static PartialModel partial(String name) {
            return PartialModel.of(CreateCookieFactory.id("block/" + name));
        }

        private static Look of(Block inside) {
            return CreateCookieFactory.MOD_ID.equals(BuiltInRegistries.BLOCK.getKey(inside).getNamespace())
                    ? COOKIE : CREATE;
        }
    }

    /** A model that points from one side and is turned to another. The shaft of a large cogwheel can be a few degrees off its teeth. */
    private record Part(PartialModel model, Direction from, Direction to, boolean onLargeCogwheel) {}

    private static List<Part> parts(KineticBlockEntity entity) {
        BlockState state = entity.getBlockState();
        Block block = state.getBlock();
        Direction up = Direction.fromAxisAndDirection(((IRotate) block).getRotationAxis(state), AxisDirection.POSITIVE);
        boolean large = ICogWheel.isLargeCog(state);
        if (block instanceof CasedCogwheelBlock cased) {
            Look look = Look.of(cased.inside());
            List<Part> parts = new ArrayList<>();
            parts.add(new Part(large ? look.bareLargeCogwheel : look.bareCogwheel, Direction.UP, up, false));
            if (state.getValue(EncasedCogwheelBlock.TOP_SHAFT)) {
                parts.add(new Part(look.halfShaft, Direction.SOUTH, up, large));
            }
            if (state.getValue(EncasedCogwheelBlock.BOTTOM_SHAFT)) {
                parts.add(new Part(look.halfShaft, Direction.SOUTH, up.getOpposite(), large));
            }
            return parts;
        }
        Look look = Look.of(block instanceof CasedShaftBlock cased ? cased.inside() : block);
        if (large) {
            return List.of(new Part(look.bareLargeCogwheel, Direction.UP, up, false), new Part(look.shaft, Direction.UP, up, true));
        }
        return List.of(new Part(ICogWheel.isSmallCog(state) ? look.cogwheel : look.shaft, Direction.UP, up, false));
    }

    /** Draws the parts where Flywheel can't. */
    private static final class Renderer<T extends KineticBlockEntity> extends KineticBlockEntityRenderer<T> {
        private Renderer(BlockEntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        protected void renderSafe(T entity, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            if (VisualizationManager.supportsVisualization(entity.getLevel())) {
                return;
            }
            BlockState state = entity.getBlockState();
            Axis axis = getRotationAxisOf(entity);
            for (Part part : parts(entity)) {
                SuperByteBuffer model = part.from == Direction.UP ? CachedBuffers.partialFacingVertical(part.model, state, part.to)
                        : CachedBuffers.partialFacing(part.model, state, part.to);
                float angle = getAngleForBe(entity, entity.getBlockPos(), axis);
                if (part.onLargeCogwheel) {
                    angle += (float) Math.toRadians(BracketedKineticBlockEntityRenderer.getShaftAngleOffset(axis, entity.getBlockPos())
                            - getRotationOffsetForPosition(entity, entity.getBlockPos(), axis));
                }
                kineticRotationTransform(model, entity, axis, angle, light).renderInto(pose, buffers.getBuffer(RenderType.solid()));
            }
        }
    }

    private static final class Visual<T extends KineticBlockEntity> extends SingleAxisRotatingVisual<T> {
        private final List<Part> parts;
        private final List<RotatingInstance> more = new ArrayList<>();

        private Visual(VisualizationContext context, T entity, float partialTick) {
            super(context, entity, partialTick, Models.partial(parts(entity).getFirst().model));
            parts = parts(entity).stream().skip(1).toList();
            for (Part part : parts) {
                RotatingInstance instance = instancerProvider().instancer(AllInstanceTypes.ROTATING, Models.partial(part.model)).createInstance();
                instance.rotateToFace(part.from, part.to).setPosition(getVisualPosition());
                more.add(instance);
            }
            turn();
        }

        private void turn() {
            for (int i = 0; i < parts.size(); i++) {
                RotatingInstance instance = more.get(i).setup(blockEntity);
                if (parts.get(i).onLargeCogwheel) {
                    instance.setRotationOffset(BracketedKineticBlockEntityRenderer.getShaftAngleOffset(rotationAxis(), pos));
                }
                instance.setChanged();
            }
        }

        @Override
        public void update(float partialTick) {
            super.update(partialTick);
            turn();
        }

        @Override
        public void updateLight(float partialTick) {
            super.updateLight(partialTick);
            relight(more.toArray(RotatingInstance[]::new));
        }

        @Override
        protected void _delete() {
            super._delete();
            more.forEach(RotatingInstance::delete);
        }

        @Override
        public void collectCrumblingInstances(Consumer<Instance> consumer) {
            super.collectCrumblingInstances(consumer);
            more.forEach(consumer);
        }
    }

    private static Stream<Supplier<? extends BlockEntityType<? extends KineticBlockEntity>>> entities() {
        return Stream.of(CookieKinetics.COGWHEEL_ENTITY, CookieKinetics.CASED_SHAFT_ENTITY, CookieKinetics.CASED_COGWHEEL_ENTITY);
    }

    private static <T extends KineticBlockEntity> void visualize(BlockEntityType<T> type) {
        SimpleBlockEntityVisualizer.builder(type).factory(Visual::new).skipVanillaRender(entity -> true).apply();
    }

    private static CTSpriteShiftEntry shift(AllCTTypes type, String texture) {
        return CTSpriteShifter.getCT(type, CreateCookieFactory.id("block/" + texture), CreateCookieFactory.id("block/" + texture + "_connected"));
    }

    private static CTSpriteShiftEntry shift(Casing casing) {
        return shift(AllCTTypes.OMNIDIRECTIONAL, casing.block().getId().getPath());
    }

    private static void connect(DeferredBlock<?> block, ConnectedTextureBehaviour behaviour) {
        CreateClient.MODEL_SWAPPER.getCustomBlockModels().register(block.getId(), model -> new CTModel(model, behaviour));
    }

    /** Create swaps these models in while the game loads its resources. */
    private static void swapModels() {
        for (DeferredBlock<?> block : List.of(CookieKinetics.CHOCOLATE_SHAFT, CookieKinetics.COOKIE_COGWHEEL, CookieKinetics.LARGE_COOKIE_COGWHEEL)) {
            CreateClient.MODEL_SWAPPER.getCustomBlockModels().register(block.getId(), BracketedKineticBlockModel::new);
        }
        for (Casing casing : CookieKinetics.CASINGS) {
            CTSpriteShiftEntry shift = shift(casing);
            String side = casing.block().getId().getPath().replace("_casing", "_encased_cogwheel_side");
            Couple<CTSpriteShiftEntry> sides = Couple.create(shift(AllCTTypes.VERTICAL, side), shift(AllCTTypes.HORIZONTAL, side));
            connect(casing.block(), new EncasedCTBehaviour(shift));
            casing.shafts().forEach(shaft -> connect(shaft, new EncasedCTBehaviour(shift)));
            casing.cogwheels().forEach(cogwheel -> connect(cogwheel, new EncasedCogCTBehaviour(shift, sides)));
            casing.largeCogwheels().forEach(cogwheel -> connect(cogwheel, new EncasedCogCTBehaviour(shift)));
        }
    }

    /** Which sides of a cased block look like the casing, and so grow together with it. */
    private static void connectCasings() {
        for (Casing casing : CookieKinetics.CASINGS) {
            CTSpriteShiftEntry shift = shift(casing);
            CreateClient.CASING_CONNECTIVITY.makeCasing(casing.block().get(), shift);
            casing.shafts().forEach(shaft -> CreateClient.CASING_CONNECTIVITY.make(shaft.get(), shift,
                    (state, side) -> side.getAxis() != state.getValue(CasedShaftBlock.AXIS)));
            casing.allCogwheels().forEach(cogwheel -> CreateClient.CASING_CONNECTIVITY.make(cogwheel.get(), shift, (state, side) ->
                    side.getAxis() == state.getValue(CasedCogwheelBlock.AXIS) && !state.getValue(side.getAxisDirection() == AxisDirection.POSITIVE
                            ? EncasedCogwheelBlock.TOP_SHAFT : EncasedCogwheelBlock.BOTTOM_SHAFT)));
        }
    }

    static void register(IEventBus modBus) {
        // The game only loads models that are asked for by now.
        Look.COOKIE.shaft();
        swapModels();
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            connectCasings();
            entities().forEach(entity -> visualize(entity.get()));
        }));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                entities().forEach(entity -> event.registerBlockEntityRenderer(entity.get(), Renderer::new)));
    }
}
