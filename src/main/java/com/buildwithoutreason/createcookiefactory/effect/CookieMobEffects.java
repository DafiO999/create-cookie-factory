package com.buildwithoutreason.createcookiefactory.effect;

import com.buildwithoutreason.createcookiefactory.CreateCookieFactory;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Effects that vanilla doesn't have. {@link EffectEvents} does the work for all but Haunted. */
public final class CookieMobEffects {
    private static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, CreateCookieFactory.MOD_ID);

    public static final DeferredHolder<MobEffect, MobEffect> HAUNTED =
            EFFECTS.register("haunted", () -> new Haunted(MobEffectCategory.NEUTRAL, 0x6FC7C9));
    public static final DeferredHolder<MobEffect, MobEffect> STICKY = simple("sticky", 0xF0A92E);
    public static final DeferredHolder<MobEffect, MobEffect> CLIMBING = simple("climbing", 0x5A4A42);
    public static final DeferredHolder<MobEffect, MobEffect> BOUNCY = simple("bouncy", 0x6CC25A);
    public static final DeferredHolder<MobEffect, MobEffect> UNNOTICED = simple("unnoticed", 0xB58A5E);
    public static final DeferredHolder<MobEffect, MobEffect> CHARGED = simple("charged", 0xE02818);
    public static final DeferredHolder<MobEffect, MobEffect> RADIANT = simple("radiant", 0xFFD37A);
    public static final DeferredHolder<MobEffect, MobEffect> BLASTPROOF = simple("blastproof", 0x4B3A6B);
    /** Walks straight up full blocks. */
    public static final DeferredHolder<MobEffect, MobEffect> STRIDING =
            attributes("striding", 0xE8B75A, Map.of(Attributes.STEP_HEIGHT, 0.5));
    public static final DeferredHolder<MobEffect, MobEffect> REACHING =
            attributes("reaching", 0xEDE6DC, Map.of(Attributes.BLOCK_INTERACTION_RANGE, 2.0, Attributes.ENTITY_INTERACTION_RANGE, 2.0));
    public static final DeferredHolder<MobEffect, MobEffect> UNSHAKABLE =
            attributes("unshakable", 0x5A4A4C, Map.of(Attributes.KNOCKBACK_RESISTANCE, 1.0));

    private CookieMobEffects() {}

    private static DeferredHolder<MobEffect, MobEffect> attributes(String id, int color, Map<Holder<Attribute>, Double> bonuses) {
        return EFFECTS.register(id, () -> {
            MobEffect effect = new Plain(MobEffectCategory.BENEFICIAL, color);
            bonuses.forEach((attribute, bonus) -> effect.addAttributeModifier(attribute, CreateCookieFactory.id("effect." + id), bonus,
                    AttributeModifier.Operation.ADD_VALUE));
            return effect;
        });
    }

    private static DeferredHolder<MobEffect, MobEffect> simple(String id, int color) {
        return EFFECTS.register(id, () -> new Plain(MobEffectCategory.BENEFICIAL, color));
    }

    public static void register(IEventBus modBus) {
        EFFECTS.register(modBus);
    }

    private static class Plain extends MobEffect {
        Plain(MobEffectCategory category, int color) {
            super(category, color);
        }
    }

    /** Ghostly footsteps that give an invisible player away. */
    private static final class Haunted extends Plain {
        Haunted(MobEffectCategory category, int color) {
            super(category, color);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return duration % 12 == 0;
        }

        @Override
        public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity.level() instanceof ServerLevel level && entity.onGround()
                    && entity.getKnownMovement().horizontalDistanceSqr() > 1.0E-4) {
                level.playSound(null, entity.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F,
                        0.8F + level.random.nextFloat() * 0.4F);
                level.sendParticles(ParticleTypes.SOUL, entity.getX(), entity.getY() + 0.1, entity.getZ(), 1, 0.1, 0, 0.1, 0.01);
            }
            return true;
        }
    }
}
