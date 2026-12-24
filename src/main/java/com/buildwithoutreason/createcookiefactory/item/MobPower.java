package com.buildwithoutreason.createcookiefactory.item;

import com.buildwithoutreason.createcookiefactory.CookieConfig;
import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.effect.CookieMobEffects;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** What a mob cookie does when eaten. An entity type tag per power says which mobs have it, so data packs can add more. */
public enum MobPower {
    EXPLOSIVE, MILKY, FEATHERY, TELEPORTING, CLIMBING, BOUNCY, TRADING, SENSING, AQUATIC, GRACEFUL, OCEANIC, FIREPROOF, SWIFT,
    LEAPING, SEEING, STRONG, STURDY, HEALING, FILLING, DIGGING, VENOMOUS, WITHERING, FREEZING, ROARING, COLLECTING, MAGIC, FLOATING;

    public static final TagKey<EntityType<?>> NO_COOKIES = tag("no_mob_cookies");
    private static final double SENSE_RANGE = 24;
    private static final double HARM_RANGE = 8;
    private static final double COLLECT_RANGE = 12;
    private static final int SNACK = 3; // Food points on top of the cookie's own.
    private static final List<Holder<MobEffect>> BREWS = List.of(MobEffects.MOVEMENT_SPEED, MobEffects.DAMAGE_BOOST, MobEffects.JUMP,
            MobEffects.REGENERATION, MobEffects.FIRE_RESISTANCE, MobEffects.WATER_BREATHING, MobEffects.NIGHT_VISION, MobEffects.INVISIBILITY);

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
            case EXPLOSIVE -> {
                if (CookieConfig.EXPLOSIONS.get()) {
                    level.explode(safe, target.getX(), target.getY(0.5), target.getZ(), 1.5F * boost, false, Level.ExplosionInteraction.NONE);
                }
            }
            case MILKY -> target.removeAllEffects();
            case FEATHERY -> give(target, MobEffects.SLOW_FALLING, 45 * boost);
            case TELEPORTING -> {
                if (CookieConfig.TELEPORTING.get()) {
                    teleport(level, target);
                }
            }
            case CLIMBING -> give(target, CookieMobEffects.CLIMBING, 45 * boost);
            case BOUNCY -> give(target, CookieMobEffects.BOUNCY, 45 * boost);
            case TRADING -> give(target, MobEffects.HERO_OF_THE_VILLAGE, 120 * boost);
            case SENSING -> {
                give(target, MobEffects.DARKNESS, 10);
                for (Mob mob : level.getEntitiesOfClass(Mob.class, target.getBoundingBox().inflate(SENSE_RANGE), mob -> mob != target)) {
                    give(mob, MobEffects.GLOWING, 15 * boost);
                }
            }
            case AQUATIC -> give(target, MobEffects.WATER_BREATHING, 90 * boost);
            case GRACEFUL -> give(target, MobEffects.DOLPHINS_GRACE, 60 * boost);
            case OCEANIC -> give(target, MobEffects.CONDUIT_POWER, 60 * boost);
            case FIREPROOF -> give(target, MobEffects.FIRE_RESISTANCE, 45 * boost);
            case SWIFT -> give(target, MobEffects.MOVEMENT_SPEED, 45 * boost);
            case LEAPING -> give(target, MobEffects.JUMP, 45 * boost, 1);
            case SEEING -> give(target, MobEffects.NIGHT_VISION, 90 * boost);
            case STRONG -> give(target, MobEffects.DAMAGE_BOOST, 30 * boost);
            case STURDY -> give(target, MobEffects.DAMAGE_RESISTANCE, 30 * boost);
            case HEALING -> give(target, MobEffects.REGENERATION, 10 * boost);
            case FILLING -> {
                if (target instanceof Player player) {
                    player.getFoodData().eat(SNACK * boost, 0.6F);
                }
            }
            case DIGGING -> give(target, MobEffects.DIG_SPEED, 45 * boost);
            case VENOMOUS -> give(target, MobEffects.POISON, 5 * boost);
            case WITHERING -> monsters(level, target, safe, HARM_RANGE).forEach(mob -> give(mob, MobEffects.WITHER, 8 * boost));
            case FREEZING -> monsters(level, target, safe, HARM_RANGE).forEach(mob -> give(mob, MobEffects.MOVEMENT_SLOWDOWN, 15 * boost, 2));
            case ROARING -> {
                level.playSound(null, target.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS);
                monsters(level, target, safe, HARM_RANGE).forEach(mob ->
                        mob.knockback(1.5 * boost, target.getX() - mob.getX(), target.getZ() - mob.getZ()));
            }
            case COLLECTING -> level.getEntitiesOfClass(ItemEntity.class, target.getBoundingBox().inflate(COLLECT_RANGE * boost))
                    .forEach(item -> item.teleportTo(target.getX(), target.getY(), target.getZ()));
            case MAGIC -> give(target, Util.getRandom(BREWS, level.random), 30 * boost);
            case FLOATING -> give(target, MobEffects.LEVITATION, 5 * boost);
        }
    }

    /** Hostile mobs around someone, and the target itself unless it is safe: pets and villagers are never harmed. */
    static List<LivingEntity> monsters(ServerLevel level, LivingEntity target, @Nullable Entity safe, double range) {
        return level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(range),
                entity -> entity != safe && entity.isAlive() && (entity instanceof Enemy || entity == target));
    }

    static void give(LivingEntity target, Holder<MobEffect> effect, int seconds) {
        give(target, effect, seconds, 0);
    }

    static void give(LivingEntity target, Holder<MobEffect> effect, int seconds, int amplifier) {
        int ticks = (int) (seconds * 20 * CookieConfig.EFFECT_DURATION.get());
        if (ticks > 0) {
            target.addEffect(new MobEffectInstance(effect, ticks, amplifier));
        }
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
