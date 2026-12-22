package com.buildwithoutreason.createcookiefactory.client;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.block.CookieHolderBlockEntity;
import com.buildwithoutreason.createcookiefactory.item.CookieComponents;
import com.buildwithoutreason.createcookiefactory.item.CookieItems;
import com.buildwithoutreason.createcookiefactory.item.MobPower;
import com.buildwithoutreason.createcookiefactory.item.Sandwich;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.jetbrains.annotations.Nullable;

/** What a cookie monocle reveals: the cookie in a mob, the cookies in a block, and the message in a fortune cookie. */
final class Monocle {
    private static final double RANGE = 16;
    private static final int LINE_HEIGHT = 11;

    private Monocle() {}

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent event) ->
                event.registerAbove(VanillaGuiLayers.CROSSHAIR, CreateCookieFactory.id("cookie_monocle"), Monocle::render));
        NeoForge.EVENT_BUS.addListener(Monocle::tooltip);
    }

    private static boolean isWorn(@Nullable Player player) {
        return player != null && player.getItemBySlot(EquipmentSlot.HEAD).is(CookieItems.COOKIE_MONOCLE);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || !isWorn(minecraft.player) || !minecraft.options.getCameraType().isFirstPerson()) {
            return;
        }
        List<Component> lines = look(minecraft, minecraft.player, delta.getGameTimeDeltaPartialTick(true));
        int y = graphics.guiHeight() / 2 + 14;
        for (Component line : lines) {
            graphics.drawCenteredString(minecraft.font, line, graphics.guiWidth() / 2, y, 0xFFFFFF);
            y += LINE_HEIGHT;
        }
    }

    private static List<Component> look(Minecraft minecraft, Player player, float partialTick) {
        if (minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && player.level().getBlockEntity(hit.getBlockPos()) instanceof CookieHolderBlockEntity holder) {
            return inside(holder.cookies(), player);
        }
        Vec3 eyes = player.getEyePosition(partialTick);
        Vec3 reach = player.getViewVector(partialTick).scale(RANGE);
        // Walls hide mobs from the monocle too.
        double seen = player.pick(RANGE, partialTick, false).getLocation().distanceToSqr(eyes);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eyes, eyes.add(reach),
                player.getBoundingBox().expandTowards(reach).inflate(1), entity -> !entity.isSpectator() && entity.isPickable(), seen);
        Entity target = hit == null ? null : hit.getEntity() instanceof PartEntity<?> part ? part.getParent() : hit.getEntity();
        if (!(target instanceof Mob) || target.isInvisibleTo(player) || target.getType().is(MobPower.NO_COOKIES)) {
            return List.of();
        }
        return describe(CookieItems.ofMob(CookieItems.MOB_COOKIE.get(), target.getType()), player);
    }

    private static List<Component> inside(List<ItemStack> cookies, Player player) {
        if (cookies.size() == 1 && cookies.getFirst().getCount() == 1) {
            return describe(cookies.getFirst(), player);
        }
        List<Component> lines = new ArrayList<>();
        for (ItemStack cookie : cookies) {
            lines.add(Component.translatable("monocle.create_cookie_factory.count", cookie.getCount(), cookie.getHoverName()));
        }
        return lines;
    }

    /** Its name, then what its tooltip and the monocle say about it. */
    private static List<Component> describe(ItemStack cookie, Player player) {
        List<Component> lines = new ArrayList<>(List.of(cookie.getHoverName()));
        cookie.getItem().appendHoverText(cookie, Item.TooltipContext.of(player.level()), lines, TooltipFlag.NORMAL);
        lines.addAll(secrets(cookie));
        return lines;
    }

    private static void tooltip(ItemTooltipEvent event) {
        if (isWorn(event.getEntity())) {
            event.getToolTip().addAll(Math.min(1, event.getToolTip().size()), secrets(event.getItemStack()));
        }
    }

    private static List<Component> secrets(ItemStack cookie) {
        List<Component> lines = new ArrayList<>();
        for (ItemStack inner : Sandwich.cookies(cookie)) {
            lines.addAll(secrets(inner));
        }
        if (cookie.is(CookieItems.FORTUNE_COOKIE) || cookie.is(CookieItems.RAW_FORTUNE_COOKIE)) {
            Component message = cookie.get(CookieComponents.FORTUNE);
            lines.add((message != null ? Component.translatable("monocle.create_cookie_factory.fortune", message)
                    : Component.translatable("monocle.create_cookie_factory.no_fortune")).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        }
        return lines;
    }
}
