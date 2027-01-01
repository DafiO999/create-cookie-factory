package com.buildwithoutreason.createcookiefactory.client;

import com.buildwithoutreason.createcookiefactory.block.CookieBlocks;
import com.buildwithoutreason.createcookiefactory.block.CookieJarBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.math.Transformation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.QuadTransformers;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

/** A Cookie Jar with its cookies inside. They only have to be drawn again when the pile changes, not in every frame. */
final class CookieJarModel extends BakedModelWrapper<BakedModel> {
    private static final ChunkRenderTypeSet COOKIES = ChunkRenderTypeSet.of(RenderType.cutout());

    private CookieJarModel(BakedModel jar) {
        super(jar);
    }

    static void wrap(ModelEvent.ModifyBakingResult event) {
        for (BlockState state : CookieBlocks.COOKIE_JAR.get().getStateDefinition().getPossibleStates()) {
            event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(state), (location, jar) -> new CookieJarModel(jar));
        }
    }

    private static List<ItemStack> pile(ModelData data) {
        List<ItemStack> pile = data.get(CookieJarBlockEntity.PILE);
        return pile == null ? List.of() : pile;
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        ChunkRenderTypeSet jar = super.getRenderTypes(state, random, data);
        return pile(data).isEmpty() ? jar : ChunkRenderTypeSet.union(jar, COOKIES);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random, ModelData data,
            @Nullable RenderType type) {
        List<ItemStack> pile = pile(data);
        boolean jar = type == null || state == null || super.getRenderTypes(state, random, data).contains(type);
        List<BakedQuad> quads = jar ? super.getQuads(state, side, random, data, type) : List.of();
        if (pile.isEmpty() || side != null || type != RenderType.cutout()) {
            return quads;
        }
        List<BakedQuad> all = new ArrayList<>(quads);
        for (int i = 0; i < pile.size(); i++) {
            cookie(pile.get(i), i, random, all);
        }
        return all;
    }

    private static void cookie(ItemStack cookie, int i, RandomSource random, List<BakedQuad> quads) {
        PoseStack pose = new PoseStack();
        pose.translate(0.5 + Mth.sin(i * 2.4F) * 0.07, 0.095 + i * 0.038, 0.5 + Mth.cos(i * 2.4F) * 0.07);
        pose.mulPose(Axis.YP.rotationDegrees(i * 137));
        pose.mulPose(Axis.XP.rotationDegrees(90 + Mth.sin(i * 5) * 5));
        pose.scale(0.58F, 0.58F, 0.58F);
        Minecraft minecraft = Minecraft.getInstance();
        BakedModel model = minecraft.getItemRenderer().getModel(cookie, null, null, 0).applyTransform(ItemDisplayContext.FIXED, pose, false);
        pose.translate(-0.5, -0.5, -0.5);
        Transformation place = new Transformation(pose.last().pose());
        IQuadTransformer move = QuadTransformers.applying(place);
        for (BakedModel layer : model.getRenderPasses(cookie, true)) {
            for (Direction side : Direction.values()) {
                layer.getQuads(null, side, random).forEach(quad -> quads.add(placed(quad, cookie, place, move)));
            }
            layer.getQuads(null, null, random).forEach(quad -> quads.add(placed(quad, cookie, place, move)));
        }
    }

    private static BakedQuad placed(BakedQuad quad, ItemStack cookie, Transformation place, IQuadTransformer move) {
        var normal = quad.getDirection().step();
        place.transformNormal(normal);
        // Blocks have tints of their own, so the cookie's goes straight into the colors.
        BakedQuad placed = new BakedQuad(quad.getVertices().clone(), -1, Direction.getNearest(normal.x, normal.y, normal.z),
                quad.getSprite(), quad.isShade(), false);
        move.processInPlace(placed);
        if (quad.isTinted()) {
            QuadTransformers.applyingColor(Minecraft.getInstance().getItemColors().getColor(cookie, quad.getTintIndex())).processInPlace(placed);
        }
        return placed;
    }
}
