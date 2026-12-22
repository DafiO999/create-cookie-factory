package com.buildwithoutreason.createcookiefactory;

import com.buildwithoutreason.createcookiefactory.item.CookieComponents;
import com.buildwithoutreason.createcookiefactory.item.MobPower;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.api.equipment.potatoCannon.PotatoProjectileEntityHitAction;
import com.simibubi.create.api.registry.CreateRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** A mob cookie shot from a Potato Cannon uses its power on whoever it hits. */
public enum MobCookieHit implements PotatoProjectileEntityHitAction {
    INSTANCE;

    private static final MapCodec<MobCookieHit> CODEC = MapCodec.unit(INSTANCE);

    static void register(IEventBus modBus) {
        DeferredRegister<MapCodec<? extends PotatoProjectileEntityHitAction>> actions =
                DeferredRegister.create(CreateRegistries.POTATO_PROJECTILE_ENTITY_HIT_ACTION, CreateCookieFactory.MOD_ID);
        actions.register("mob_cookie", () -> CODEC);
        actions.register(modBus);
    }

    @Override
    public boolean execute(ItemStack projectile, EntityHitResult ray, Type type) {
        EntityType<?> mob = projectile.get(CookieComponents.MOB);
        MobPower power = mob == null ? null : MobPower.of(mob);
        if (power != null && ray.getEntity() instanceof LivingEntity target && target.level() instanceof ServerLevel level) {
            power.apply(level, target, null, 1);
        }
        return true;
    }

    @Override
    public MapCodec<? extends PotatoProjectileEntityHitAction> codec() {
        return CODEC;
    }
}
