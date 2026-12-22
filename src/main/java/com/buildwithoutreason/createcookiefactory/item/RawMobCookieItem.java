package com.buildwithoutreason.createcookiefactory.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class RawMobCookieItem extends Item {
    public RawMobCookieItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return MobColors.name(stack, super.getName(stack), getDescriptionId());
    }
}
