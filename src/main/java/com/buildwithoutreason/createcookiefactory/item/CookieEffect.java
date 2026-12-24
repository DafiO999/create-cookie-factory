package com.buildwithoutreason.createcookiefactory.item;

import com.buildwithoutreason.createcookiefactory.CookieConfig;
import com.buildwithoutreason.createcookiefactory.effect.CookieMobEffects;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.Util;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** What eating a cookie does besides feeding. Runs on the server only. */
@FunctionalInterface
public interface CookieEffect {
    int FORTUNES = 24;

    /** @param boost how many times longer effects last: 2 for a dipped cookie, otherwise 1 */
    void eat(ItemStack cookie, ServerLevel level, LivingEntity eater, int boost);

    CookieEffect NONE = (cookie, level, eater, boost) -> {};
    CookieEffect CHARCOAL = (cookie, level, eater, boost) -> eater.removeEffect(MobEffects.POISON);
    CookieEffect HAUNTED = (cookie, level, eater, boost) -> {
        MobPower.give(eater, MobEffects.INVISIBILITY, 45 * boost);
        MobPower.give(eater, CookieMobEffects.HAUNTED, 45 * boost);
    };
    CookieEffect STICKY = (cookie, level, eater, boost) -> MobPower.give(eater, CookieMobEffects.STICKY, 60 * boost);
    CookieEffect CINDER = (cookie, level, eater, boost) -> {
        // Without the protection that follows, the cookie would only burn.
        if (CookieConfig.EFFECT_DURATION.get() > 0) {
            eater.hurt(level.damageSources().onFire(), 1);
            eater.igniteForSeconds(2);
        }
        MobPower.give(eater, MobEffects.FIRE_RESISTANCE, 60 * boost);
    };
    CookieEffect CARDBOARD = (cookie, level, eater, boost) -> MobPower.give(eater, CookieMobEffects.UNNOTICED, 60 * boost);
    CookieEffect REDSTONE = (cookie, level, eater, boost) -> MobPower.give(eater, CookieMobEffects.CHARGED, 30 * boost);
    CookieEffect STUDY = (cookie, level, eater, boost) -> ExperienceOrb.award(level, eater.position(), CookieConfig.STUDY_EXPERIENCE.get());
    CookieEffect FORTUNE = (cookie, level, eater, boost) -> {
        if (eater instanceof Player player) {
            Component written = cookie.get(CookieComponents.FORTUNE);
            Component fortune = written != null ? written
                    : Component.translatable("fortune.create_cookie_factory." + (1 + level.random.nextInt(FORTUNES)));
            player.sendSystemMessage(Component.translatable("fortune.create_cookie_factory", fortune)
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        }
    };
    CookieEffect CLOCKWORK = (cookie, level, eater, boost) -> {
        long time = level.getDayTime() % 24000;
        if (time < 6000) {
            MobPower.give(eater, MobEffects.DIG_SPEED, 120 * boost);
        } else if (time < 12000) {
            MobPower.give(eater, MobEffects.MOVEMENT_SPEED, 120 * boost);
        } else if (time < 18000) {
            MobPower.give(eater, MobEffects.NIGHT_VISION, 120 * boost);
        } else {
            MobPower.give(eater, MobEffects.DAMAGE_RESISTANCE, 120 * boost);
        }
    };
    CookieEffect MOB = (cookie, level, eater, boost) -> {
        EntityType<?> mob = cookie.get(CookieComponents.MOB);
        MobPower power = mob == null ? null : MobPower.of(mob);
        if (power != null) {
            power.apply(level, eater, eater, boost);
        }
    };
    CookieEffect SANDWICH = (cookie, level, eater, boost) ->
            Sandwich.cookies(cookie).forEach(inner -> CookieItem.applyEffect(inner, level, eater, boost));
    /** Study cookies are left out: crumbs would turn cheap cookies into experience. */
    List<Supplier<CookieEffect>> CRUMBS = List.of(() -> CHARCOAL, () -> HAUNTED, () -> STICKY, () -> CINDER, () -> CARDBOARD,
            () -> REDSTONE, () -> FORTUNE, () -> CLOCKWORK, () -> (cookie, level, eater, boost) ->
                    Util.getRandom(Resource.values(), level.random).effect().eat(cookie, level, eater, boost), () -> (cookie, level, eater, boost) ->
                    Util.getRandom(MobPower.values(), level.random).apply(level, eater, eater, boost));
    CookieEffect CRUMB = (cookie, level, eater, boost) ->
            Util.getRandom(CRUMBS, level.random).get().eat(cookie, level, eater, boost);
}
