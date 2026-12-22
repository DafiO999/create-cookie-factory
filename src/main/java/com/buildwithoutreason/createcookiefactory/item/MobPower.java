package com.buildwithoutreason.createcookiefactory.item;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.effect.CookieMobEffects;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** What a mob cookie does when eaten. An entity type tag per power says which mobs have it, so data packs can add more. */
public enum MobPower {
    EXPLOSIVE, MILKY, FEATHERY, TELEPORTING, CLIMBING, BOUNCY, TRADING, SENSING;

    public static final TagKey<EntityType<?>> NO_COOKIES = tag("no_mob_cookies");
    private static final double SENSE_RANGE = 24;

    private final TagKey<EntityType<?>> mobs = tag("mob_cookies/" + id());

    private static TagKey<EntityType<?>> tag(String path) {
        return TagKey.create(Registries.ENTITY_TYPE, CreateCookieFactory.id(path));
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Nullable
    public static MobPower of(EntityType<?> mob) {
        for (MobPower power : values()) {
            if (mob.is(power.mobs)) {
                return power;
            }
        }
        return null;
    }

    /** @param safe an entity the explosion leaves alone, usually the one who ate the cookie */
    public void apply(ServerLevel level, LivingEntity target, @Nullable Entity safe, int boost) {
        switch (this) {
            case EXPLOSIVE -> level.explode(safe, target.getX(), target.getY(0.5), target.getZ(), 1.5F * boost,
                    false, Level.ExplosionInteraction.NONE);
            case MILKY -> target.removeAllEffects();
            case FEATHERY -> give(target, MobEffects.SLOW_FALLING, 45 * boost);
            case TELEPORTING -> teleport(level, target);
            case CLIMBING -> give(target, CookieMobEffects.CLIMBING, 45 * boost);
            case BOUNCY -> give(target, CookieMobEffects.BOUNCY, 45 * boost);
            case TRADING -> give(target, MobEffects.HERO_OF_THE_VILLAGE, 120 * boost);
            case SENSING -> {
                give(target, MobEffects.DARKNESS, 10);
                for (Mob mob : level.getEntitiesOfClass(Mob.class, target.getBoundingBox().inflate(SENSE_RANGE), mob -> mob != target)) {
                    give(mob, MobEffects.GLOWING, 15 * boost);
                }
            }
        }
    }

    static void give(LivingEntity target, Holder<MobEffect> effect, int seconds) {
        target.addEffect(new MobEffectInstance(effect, seconds * 20));
    }

    /** The same hop as chorus fruit. */
    private static void teleport(ServerLevel level, LivingEntity target) {
        for (int attempt = 0; attempt < 16; attempt++) {
            double x = target.getX() + (target.getRandom().nextDouble() - 0.5) * 16;
            double y = Mth.clamp(target.getY() + target.getRandom().nextInt(16) - 8,
                    level.getMinBuildHeight(), level.getMinBuildHeight() + level.getLogicalHeight() - 1);
            double z = target.getZ() + (target.getRandom().nextDouble() - 0.5) * 16;
            target.stopRiding();
            if (target.randomTeleport(x, y, z, true)) {
                level.playSound(null, target.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS);
                target.resetFallDistance();
                return;
            }
        }
    }
}
