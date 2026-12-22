package com.buildwithoutreason.createcookiefactory.block;

import java.util.Locale;
import net.minecraft.world.level.material.MapColor;

/** The flavors of a gumdrop lamp. */
public enum Gumdrop {
    RED(MapColor.COLOR_RED),
    ORANGE(MapColor.COLOR_ORANGE),
    YELLOW(MapColor.COLOR_YELLOW),
    GREEN(MapColor.COLOR_LIGHT_GREEN),
    PURPLE(MapColor.COLOR_PURPLE);

    final MapColor mapColor;

    Gumdrop(MapColor mapColor) {
        this.mapColor = mapColor;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT) + "_gumdrop_lamp";
    }
}
