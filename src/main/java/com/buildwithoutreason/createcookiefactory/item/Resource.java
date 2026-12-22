package com.buildwithoutreason.createcookiefactory.item;

import com.buildwithoutreason.createcookiefactory.CookieConfig;
import com.buildwithoutreason.createcookiefactory.effect.CookieMobEffects;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

/** Resources that a Deployer presses into dough. Each makes a raw cookie and a finished one; redstone has its own items. */
public enum Resource {
    COAL(0x3B3836, gives(MobEffects.MOVEMENT_SPEED, 60)),
    IRON(0xD8D8D8, gives(MobEffects.DAMAGE_RESISTANCE, 45)),
    COPPER(0xE07B53, Resource::strikeLightning),
    GOLD(0xF9D849, gives(MobEffects.ABSORPTION, 90)),
    ZINC(0xB7CBB9, (cookie, level, eater, boost) -> List.copyOf(eater.getActiveEffects()).stream()
            .map(MobEffectInstance::getEffect)
            .filter(effect -> effect.value().getCategory() == MobEffectCategory.HARMFUL)
            .forEach(eater::removeEffect)),
    BRASS(0xE8B75A, gives(CookieMobEffects.STRIDING, 90)),
    ANDESITE(0x9FA39A, CookieEffect.NONE),
    LAPIS(0x2F56C4, gives(MobEffects.LUCK, 180)),
    QUARTZ(0xEDE6DC, gives(CookieMobEffects.REACHING, 90)),
    AMETHYST(0xA678E8, (cookie, level, eater, boost) ->
            MobPower.monsters(level, eater, eater, 24).forEach(mob -> MobPower.give(mob, MobEffects.GLOWING, 20 * boost))),
    PRISMARINE(0x8FD0BE, gives(MobEffects.WATER_BREATHING, 120)),
    GLOWSTONE(0xFFD37A, gives(CookieMobEffects.RADIANT, 90)),
    EMERALD(0x2FCB66, gives(MobEffects.HERO_OF_THE_VILLAGE, 180)),
    DIAMOND(0x5DE3DC, (cookie, level, eater, boost) -> MobPower.give(eater, MobEffects.DIG_SPEED, 90 * boost, 1)),
    OBSIDIAN(0x4B3A6B, gives(CookieMobEffects.BLASTPROOF, 90)),
    NETHERITE(0x5A4A4C, (cookie, level, eater, boost) -> {
        MobPower.give(eater, CookieMobEffects.UNSHAKABLE, 180 * boost);
        MobPower.give(eater, MobEffects.FIRE_RESISTANCE, 180 * boost);
    });

    private static final double LIGHTNING_RANGE = 16;
    private static final int LIGHTNING_DAMAGE = 5;

    private final int color;
    private final CookieEffect effect;

    Resource(int color, CookieEffect effect) {
        this.color = color;
        this.effect = effect;
    }

    private static CookieEffect gives(Holder<MobEffect> effect, int seconds) {
        return (cookie, level, eater, boost) -> MobPower.give(eater, effect, seconds * boost);
    }

    /** The bolt is for show, so it sets nothing on fire. */
    private static void strikeLightning(Object cookie, ServerLevel level, LivingEntity eater, int boost) {
        if (!CookieConfig.LIGHTNING.get()) {
            return;
        }
        MobPower.monsters(level, eater, eater, LIGHTNING_RANGE).stream()
                .min(Comparator.comparingDouble(eater::distanceToSqr)).ifPresent(monster -> {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                    if (bolt != null) {
                        bolt.moveTo(monster.position());
                        bolt.setVisualOnly(true);
                        level.addFreshEntity(bolt);
                    }
                    monster.hurt(level.damageSources().lightningBolt(), LIGHTNING_DAMAGE * boost);
                });
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    CookieEffect effect() {
        return effect;
    }

    private Item.Properties properties() {
        return this == NETHERITE ? new Item.Properties().fireResistant() : new Item.Properties();
    }

    Item raw() {
        return new Item(properties());
    }

    /** Andesite has no effect, but it sits in the stomach like a stone. */
    Item cookie() {
        return new CookieItem(properties().food(this == ANDESITE ? CookieItem.food(6, 3.2F) : CookieItem.food(2, 1.6F)), effect, color);
    }
}
