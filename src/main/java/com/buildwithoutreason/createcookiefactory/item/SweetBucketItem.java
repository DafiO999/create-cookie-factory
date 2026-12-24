package com.buildwithoutreason.createcookiefactory.item;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.capability.wrappers.FluidBucketWrapper;
import org.jetbrains.annotations.Nullable;

/** A bucket for tanks and machines only: its fluid has no block, so pouring it out would leave a hole in water. */
final class SweetBucketItem extends BucketItem {
    SweetBucketItem(Fluid fluid, Properties properties) {
        super(fluid, properties);
    }

    /** NeoForge does this for plain buckets, but not for their subclasses. */
    static void register(IEventBus modBus) {
        modBus.addListener((RegisterCapabilitiesEvent event) -> event.registerItem(Capabilities.FluidHandler.ITEM,
                (bucket, context) -> new FluidBucketWrapper(bucket), CookieItems.CREAM_BUCKET, CookieItems.COOKIE_MILK_BUCKET));
    }

    @Override
    public boolean emptyContents(@Nullable Player player, Level level, BlockPos pos, @Nullable BlockHitResult hit, @Nullable ItemStack bucket) {
        return false;
    }
}
