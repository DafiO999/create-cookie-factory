package com.buildwithoutreason.createcookiefactory.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import org.jetbrains.annotations.Nullable;

/** Names and colors mob cookies after their mob. Colors come from the spawn egg, so mobs from other mods work too. */
public final class MobColors {
    private MobColors() {}

    /** Plain cookie colors for mobs without a spawn egg, and for recipe pages that show no mob. */
    public static int of(@Nullable EntityType<?> mob, int layer) {
        SpawnEggItem egg = mob == null ? null : SpawnEggItem.byId(mob);
        return egg != null ? egg.getColor(layer) & 0xFFFFFF : layer == 0 ? 0xDC8B42 : 0xB97335;
    }

    static Component name(ItemStack stack, Component plain, String key) {
        EntityType<?> mob = stack.get(CookieComponents.MOB);
        return mob == null ? plain : Component.translatable(key + ".named", mob.getDescription());
    }
}
