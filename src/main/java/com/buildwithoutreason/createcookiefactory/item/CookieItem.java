package com.buildwithoutreason.createcookiefactory.item;

import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** A finished cookie: food with an effect, a color for sandwiches, and maybe a chocolate coat. */
public class CookieItem extends Item {
    private static final int CHOCOLATE_NUTRITION = 2;
    private static final int DIPPED_BOOST = 2;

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
        }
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
        return food != null && stack.has(CookieComponents.DIPPED) ? food(food.nutrition() + CHOCOLATE_NUTRITION, food.eatSeconds()) : food;
    }

    @Nullable
    protected FoodProperties baseFood(ItemStack stack, @Nullable LivingEntity eater) {
        return super.getFoodProperties(stack, eater);
    }

    @Override
    public Component getName(ItemStack stack) {
        Component name = MobColors.name(stack, super.getName(stack), getDescriptionId());
        return stack.has(CookieComponents.DIPPED) ? Component.translatable("item.create_cookie_factory.dipped", name) : name;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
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
