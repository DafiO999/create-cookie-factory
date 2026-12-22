package com.buildwithoutreason.createcookiefactory.client;

import com.buildwithoutreason.createcookiefactory.block.CookieFrameBlockEntity;
import com.buildwithoutreason.createcookiefactory.block.CookieHolderBlockEntity;
import com.buildwithoutreason.createcookiefactory.block.TallGlassBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

/** Draws the cookies inside a block. */
abstract class CookieHolderRenderer<T extends CookieHolderBlockEntity> implements BlockEntityRenderer<T> {
    private final ItemRenderer items;

    CookieHolderRenderer(BlockEntityRendererProvider.Context context) {
        items = context.getItemRenderer();
    }

    abstract void draw(T holder, List<ItemStack> cookies, float time, PoseStack pose, MultiBufferSource buffers, int light, int overlay);

    @Override
    public void render(T holder, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        List<ItemStack> cookies = holder.cookies();
        if (!cookies.isEmpty() && holder.getLevel() != null) {
            pose.pushPose();
            // Offset by position, so neighbors don't move in step.
            float time = Math.floorMod(holder.getLevel().getGameTime() + holder.getBlockPos().asLong() * 31, 24000L) + partialTick;
            draw(holder, cookies, time, pose, buffers, light, overlay);
            pose.popPose();
        }
    }

    final void cookie(T holder, ItemStack cookie, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        items.renderStatic(cookie, ItemDisplayContext.FIXED, light, overlay, pose, buffers, holder.getLevel(), 0);
    }

    static final class Stand extends CookieHolderRenderer<CookieHolderBlockEntity> {
        Stand(BlockEntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        void draw(CookieHolderBlockEntity stand, List<ItemStack> cookies, float time, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            pose.translate(0.5, 0.59 + Mth.sin(time * 0.05F) * 0.015, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(time * 1.5F % 360));
            pose.scale(0.5F, 0.5F, 0.5F);
            cookie(stand, cookies.getFirst(), pose, buffers, light, overlay);
        }
    }

    /** A pile that grows with the number of cookies, each stack showing its share. */
    static final class Jar extends CookieHolderRenderer<CookieHolderBlockEntity> {
        private static final int LOOSE = 8;
        private static final int PILE = 16;
        private static final int CAPACITY = CookieHolderBlockEntity.JAR_SLOTS * 64;

        Jar(BlockEntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        void draw(CookieHolderBlockEntity jar, List<ItemStack> cookies, float time, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            int total = cookies.stream().mapToInt(ItemStack::getCount).sum();
            int shown = Math.min(total, LOOSE + Mth.positiveCeilDiv(Math.max(total - LOOSE, 0) * (PILE - LOOSE), CAPACITY - LOOSE));
            for (int i = 0; i < shown; i++) {
                pose.pushPose();
                pose.translate(0.5 + Mth.sin(i * 2.4F) * 0.07, 0.095 + i * 0.038, 0.5 + Mth.cos(i * 2.4F) * 0.07);
                pose.mulPose(Axis.YP.rotationDegrees(i * 137));
                pose.mulPose(Axis.XP.rotationDegrees(90 + Mth.sin(i * 5) * 5));
                pose.scale(0.58F, 0.58F, 0.58F);
                cookie(jar, at(cookies, i * total / shown), pose, buffers, light, overlay);
                pose.popPose();
            }
        }

        private static ItemStack at(List<ItemStack> cookies, int index) {
            for (ItemStack cookie : cookies) {
                index -= cookie.getCount();
                if (index < 0) {
                    return cookie;
                }
            }
            return cookies.getLast();
        }
    }

    static final class Frame extends CookieHolderRenderer<CookieFrameBlockEntity> {
        private static final float TEXT_SCALE = 0.0075F;
        private static final float PLAQUE_WIDTH = 0.78F;
        private static final int INK = 0x3A2408;

        private final Font font;

        Frame(BlockEntityRendererProvider.Context context) {
            super(context);
            font = context.getFont();
        }

        @Override
        void draw(CookieFrameBlockEntity frame, List<ItemStack> cookies, float time, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            Direction facing = frame.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
            pose.translate(0.5, 0, 0.5);
            // From here on, the viewer is at positive z and the wall at -0.5.
            pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
            pose.pushPose();
            pose.translate(0, 0.625, -0.41);
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.scale(0.55F, 0.55F, 0.55F);
            cookie(frame, cookies.getFirst(), pose, buffers, light, overlay);
            pose.popPose();
            pose.translate(0, 0, -0.5 + 1.52 / 16);
            line(frame.title(), 0.195F, pose, buffers, light);
            line(cookies.getFirst().getHoverName(), 0.115F, pose, buffers, light);
        }

        private void line(Component text, float top, PoseStack pose, MultiBufferSource buffers, int light) {
            int width = Math.max(font.width(text), 1);
            float scale = Math.min(TEXT_SCALE, PLAQUE_WIDTH / width);
            pose.pushPose();
            pose.translate(0, top - (TEXT_SCALE - scale) * font.lineHeight / 2, 0);
            pose.scale(scale, -scale, scale);
            font.drawInBatch(text, -width / 2F, 0, INK, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, light);
            pose.popPose();
        }

        @Override
        public int getViewDistance() {
            return 32;
        }
    }

    /** Bobs in the milk, then lies at the bottom with only its edge showing. */
    static final class Glass extends CookieHolderRenderer<TallGlassBlockEntity> {
        Glass(BlockEntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        void draw(TallGlassBlockEntity glass, List<ItemStack> cookies, float time, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            boolean sunk = glass.hasSunk();
            pose.translate(0.5, sunk ? 0.5 : 0.76 + Mth.sin(time * 0.25F) * 0.025, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(45));
            pose.mulPose(Axis.ZP.rotationDegrees(sunk ? 25 : 8));
            pose.scale(0.42F, 0.42F, 0.42F);
            cookie(glass, cookies.getFirst(), pose, buffers, light, overlay);
        }
    }
}
