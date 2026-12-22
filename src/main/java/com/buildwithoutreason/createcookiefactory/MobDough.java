package com.buildwithoutreason.createcookiefactory;

import com.buildwithoutreason.createcookiefactory.item.CookieItems;
import com.buildwithoutreason.createcookiefactory.item.MobPower;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Cookie dough used on a mob takes the mob's shape. An event rather than an item method, because villagers, horses and
 * other mobs answer a click themselves before the item gets a turn. Deployers fire the same event.
 */
public final class MobDough {
    public static final int COOKIES_PER_DOUGH = 4;

    private MobDough() {}

    static void register(IEventBus gameBus) {
        gameBus.addListener(MobDough::interact);
    }

    private static void interact(PlayerInteractEvent.EntityInteract event) {
        ItemStack dough = event.getItemStack();
        if (!dough.is(CookieItems.COOKIE_DOUGH) || !CookieConfig.MOB_COOKIES.get() || !(whole(event.getTarget()) instanceof Mob mob) || !canShape(mob)) {
            return;
        }
        if (!event.getLevel().isClientSide) {
            ItemStack cookies = CookieItems.ofMob(CookieItems.RAW_MOB_COOKIE.get(), mob.getType());
            cookies.setCount(COOKIES_PER_DOUGH);
            dough.consume(1, event.getEntity());
            event.getEntity().getInventory().placeItemBackInInventory(cookies);
            event.getLevel().playSound(null, mob, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.8F, 1.2F);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        event.setCanceled(true);
    }

    /** The Ender Dragon is clicked by its parts. */
    private static Entity whole(Entity target) {
        return target instanceof PartEntity<?> part ? part.getParent() : target;
    }

    private static boolean canShape(LivingEntity mob) {
        return mob.isAlive() && !mob.getType().is(MobPower.NO_COOKIES);
    }
}
