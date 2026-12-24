package com.buildwithoutreason.createcookiefactory.effect;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import com.buildwithoutreason.createcookiefactory.block.AuraBlock;
import com.buildwithoutreason.createcookiefactory.item.CookieItems;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Movement runs on both sides: the client moves its own player, and the server forgives the fall. */
public final class EffectEvents {
    private static final double SLIDE_SPEED = -0.06;
    private static final double CLIMB_SPEED = 0.2;
    private static final double BOUNCE = 0.8;
    private static final float SOFT_LANDING = 1.5F;
    private static final double FORGET_RANGE = 24;
    private static final int CRUMB_INTERVAL = 6;
    private static final TagKey<Block> CRUMBLY = TagKey.create(Registries.BLOCK, CreateCookieFactory.id("crumbly"));

    /** Players about to bounce, client side. Landing stops all vertical speed, so the bounce waits for the end of the tick. */
    private static final Map<Player, Double> BOUNCES = new WeakHashMap<>();

    private EffectEvents() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(EffectEvents::tick);
        gameBus.addListener(EffectEvents::land);
        gameBus.addListener(EffectEvents::target);
        gameBus.addListener(EffectEvents::look);
        gameBus.addListener(EffectEvents::hurt);
    }

    private static void tick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            Double bounce = BOUNCES.remove(player);
            if (bounce != null) {
                Vec3 motion = player.getDeltaMovement();
                player.setDeltaMovement(motion.x, bounce, motion.z);
                player.hasImpulse = true;
            }
        }
        boolean climbing = player.hasEffect(CookieMobEffects.CLIMBING);
        // Climbing also has to lift off the ground; sliding only happens in the air.
        boolean moves = climbing && player.horizontalCollision || !player.onGround();
        if (moves && (climbing || player.hasEffect(CookieMobEffects.STICKY)) && !player.getAbilities().flying
                && !player.isSpectator() && !player.isInWater() && touchesWall(player)) {
            Vec3 motion = player.getDeltaMovement();
            if (climbing && player.isShiftKeyDown()) {
                player.setDeltaMovement(motion.x, Math.max(motion.y, 0), motion.z);
            } else if (climbing && player.horizontalCollision) {
                player.setDeltaMovement(motion.x, CLIMB_SPEED, motion.z);
            } else if (motion.y < SLIDE_SPEED) {
                player.setDeltaMovement(motion.x, SLIDE_SPEED, motion.z);
            }
            player.resetFallDistance();
        }
        if (player.level() instanceof ServerLevel level) {
            AuraBlock.surround(level, player);
            dropCrumbs(level, player);
            if (player.tickCount % 10 == 0 && isHidden(player)) {
                level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(FORGET_RANGE), mob -> mob.getTarget() == player)
                        .forEach(EffectEvents::forget);
            }
        }
    }

    /** Piglins, wardens and the like keep their target in memory instead. */
    private static void forget(Mob mob) {
        mob.setTarget(null);
        mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
    }

    /** Walking over cookie blocks wears off a few crumbs. */
    private static void dropCrumbs(ServerLevel level, Player player) {
        if (player.tickCount % CRUMB_INTERVAL == 0 && player.onGround() && player.getKnownMovement().horizontalDistanceSqr() > 0.001
                && player.getBlockStateOn().is(CRUMBLY)) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(CookieItems.COOKIE_CRUMBS.get())),
                    player.getX(), player.getY() + 0.1, player.getZ(), 3, 0.2, 0, 0.2, 0.05);
        }
    }

    private static boolean touchesWall(Player player) {
        AABB box = player.getBoundingBox();
        return !player.level().noCollision(player, box.inflate(0.06, 0, 0.06).setMinY(box.minY + 0.1));
    }

    private static void land(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.hasEffect(CookieMobEffects.BOUNCY)) {
            return;
        }
        event.setDamageMultiplier(0);
        double speed = -entity.getDeltaMovement().y * BOUNCE;
        if (entity instanceof Player player && player.level().isClientSide && event.getDistance() > SOFT_LANDING
                && !player.isShiftKeyDown() && speed > 0) {
            BOUNCES.put(player, speed);
        }
    }

    private static void hurt(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypeTags.IS_EXPLOSION) && event.getEntity().hasEffect(CookieMobEffects.BLASTPROOF)) {
            event.setCanceled(true);
        }
    }

    private static boolean isHidden(LivingEntity entity) {
        return entity.isCrouching() && entity.hasEffect(CookieMobEffects.UNNOTICED);
    }

    private static void target(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target != null && isHidden(target)) {
            event.setCanceled(true);
        }
    }

    private static void look(LivingEvent.LivingVisibilityEvent event) {
        if (isHidden(event.getEntity())) {
            event.modifyVisibility(0);
        }
    }
}
