package com.buildwithoutreason.createcookiefactory.recipe;

import net.minecraft.world.item.ItemStack;

/** A recipe whose result keeps what is stored in the input, such as the mob of a mob cookie. */
public interface KeepsContents {
    ItemStack resultFor(ItemStack input);

    static ItemStack copy(ItemStack input, ItemStack result) {
        ItemStack out = result.copy();
        out.applyComponents(input.getComponentsPatch());
        return out;
    }
}
