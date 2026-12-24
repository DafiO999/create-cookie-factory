package com.buildwithoutreason.createcookiefactory.item;

import com.buildwithoutreason.createcookiefactory.CookieConfig;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** A finished cookie: food with an effect, a color for sandwiches, and maybe a chocolate coat or a taste of milk. */
public class CookieItem extends Item {
    private static final int CHOCOLATE_NUTRITION = 2;
    private static final int DIPPED_BOOST = 2;
    private static final int MILK_NUTRITION = 1;

    private final CookieEffect effect;
    private final int color;

    public CookieItem(Properties properties, CookieEffect effect, int color) {
        super(properties);
        this.effect = effect;
        this.color = color;
    }

    public static FoodProperties food(int nutrition, float eatSeconds) {
        return new FoodProperties(nutrition, nutrition * 0.2F, true, eatSeconds, Optional.empty(), List.of());
    }

    public static boolean isDipped(ItemStack stack) {
        return stack.has(CookieComponents.DIPPED) || stack.is(CookieItems.DIPPED_COOKIE);
    }

    public static boolean isDunked(ItemStack stack) {
        return stack.has(CookieComponents.DUNKED) || stack.is(CookieItems.DUNKED_COOKIE);
    }

    /** The same cookie after a moment in milk. */
    public static ItemStack dunk(ItemStack cookie) {
        if (cookie.is(Items.COOKIE)) {
            return cookie.transmuteCopy(CookieItems.DUNKED_COOKIE);
        }
        ItemStack dunked = cookie.copy();
        dunked.set(CookieComponents.DUNKED, Unit.INSTANCE);
        if (!(cookie.getItem() instanceof CookieItem)) {
            tellOnStack(dunked, "item.create_cookie_factory.dunked", MILK_NUTRITION, 0.5F, 1);
        }
        return dunked;
    }

    /** The color a cookie shows inside a sandwich. */
    public static int color(ItemStack stack) {
        if (isDipped(stack)) {
            return 0x5E3618;
        }
        EntityType<?> mob = stack.get(CookieComponents.MOB);
        if (mob != null) {
            return MobColors.of(mob, 0);
        }
        return stack.getItem() instanceof CookieItem cookie ? cookie.color : 0xDC8B42;
    }

    static void applyEffect(ItemStack stack, ServerLevel level, LivingEntity eater, int boost) {
        if (stack.getItem() instanceof CookieItem cookie) {
            cookie.effect.eat(stack, level, eater, isDipped(stack) ? Math.max(boost, DIPPED_BOOST) : boost);
            return;
        }
        FoodProperties food = stack.getFoodProperties(eater);
        if (food != null) {
            // A coat already made the effects last longer: see tellOnStack.
            food.effects().stream().filter(effect -> eater.getRandom().nextFloat() < effect.probability())
                    .forEach(effect -> eater.addEffect(effect.effect()));
        }
    }

    /** The same cookie in a coat of chocolate. */
    static ItemStack dip(ItemStack cookie) {
        if (cookie.is(Items.COOKIE)) {
            return cookie.transmuteCopy(CookieItems.DIPPED_COOKIE);
        }
        ItemStack dipped = cookie.copy();
        dipped.set(CookieComponents.DIPPED, Unit.INSTANCE);
        if (!(cookie.getItem() instanceof CookieItem)) {
            tellOnStack(dipped, "item.create_cookie_factory.dipped", CHOCOLATE_NUTRITION, 1, DIPPED_BOOST);
        }
        return dipped;
    }

    /** Cookies of other mods know nothing about chocolate and milk, so the stack itself has to change its name, food and effects. */
    private static void tellOnStack(ItemStack cookie, String name, int extraNutrition, float eating, int boost) {
        Component old = cookie.get(DataComponents.ITEM_NAME);
        cookie.set(DataComponents.ITEM_NAME, Component.translatable(name, old != null ? old : cookie.getItem().getName(cookie)));
        FoodProperties food = cookie.get(DataComponents.FOOD);
        if (food != null) {
            cookie.set(DataComponents.FOOD, new FoodProperties(food.nutrition() + extraNutrition, food.saturation(), food.canAlwaysEat(),
                    food.eatSeconds() * eating, food.usingConvertsTo(), food.effects().stream().map(effect -> longer(effect, boost)).toList()));
        }
    }

    private static FoodProperties.PossibleEffect longer(FoodProperties.PossibleEffect possible, int boost) {
        MobEffectInstance effect = possible.effect();
        MobEffectInstance longer = new MobEffectInstance(effect.getEffect(), effect.mapDuration(ticks -> ticks * boost),
                effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon());
        return new FoodProperties.PossibleEffect(() -> longer, possible.probability());
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        ItemStack eaten = stack.copyWithCount(1);
        ItemStack left = super.finishUsingItem(stack, level, eater);
        if (level instanceof ServerLevel serverLevel) {
            applyEffect(eaten, serverLevel, eater, 1);
        }
        return left;
    }

    @Override
    public FoodProperties getFoodProperties(ItemStack stack, @Nullable LivingEntity eater) {
        FoodProperties food = baseFood(stack, eater);
        if (food == null) {
            return null;
        }
        int extra = (stack.has(CookieComponents.DIPPED) ? CHOCOLATE_NUTRITION : 0) + (stack.has(CookieComponents.DUNKED) ? MILK_NUTRITION : 0);
        return extra == 0 ? food : food(food.nutrition() + extra, stack.has(CookieComponents.DUNKED) ? food.eatSeconds() / 2 : food.eatSeconds());
    }

    @Nullable
    protected FoodProperties baseFood(ItemStack stack, @Nullable LivingEntity eater) {
        return super.getFoodProperties(stack, eater);
    }

    @Override
    public Component getName(ItemStack stack) {
        Component name = MobColors.name(stack, super.getName(stack), getDescriptionId());
        if (stack.has(CookieComponents.DIPPED)) {
            name = Component.translatable("item.create_cookie_factory.dipped", name);
        }
        return stack.has(CookieComponents.DUNKED) ? Component.translatable("item.create_cookie_factory.dunked", name) : name;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (!CookieConfig.showsDescriptions()) {
            return;
        }
        EntityType<?> mob = stack.get(CookieComponents.MOB);
        MobPower power = mob == null ? null : MobPower.of(mob);
        if (power != null) {
            tooltip.add(line("mob_power.create_cookie_factory." + power.id()));
        } else if (mob == null) {
            tooltip.add(line(getDescriptionId() + ".tooltip"));
        }
    }

    protected static Component line(String key) {
        return Component.translatable(key).withStyle(ChatFormatting.GRAY);
    }
}
