package com.buildwithoutreason.createcookiefactory.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

/** Feeds as much as both of its cookies and a little cream. */
public class SandwichItem extends CookieItem {
    private static final int CREAM_NUTRITION = 1;

    public SandwichItem(Properties properties) {
        super(properties, CookieEffect.SANDWICH, 0xDC8B42);
    }

    @Override
    protected FoodProperties baseFood(ItemStack stack, @Nullable LivingEntity eater) {
        int nutrition = CREAM_NUTRITION;
        for (ItemStack cookie : Sandwich.cookies(stack)) {
            FoodProperties food = cookie.getFoodProperties(eater);
            nutrition += food == null ? 0 : food.nutrition();
        }
        return food(nutrition, 1.6F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        List<ItemStack> cookies = Sandwich.cookies(stack);
        if (cookies.isEmpty()) {
            super.appendHoverText(stack, context, tooltip, flag);
        }
        cookies.reversed().forEach(cookie -> tooltip.add(cookie.getHoverName().copy().withStyle(ChatFormatting.GRAY)));
    }
}
