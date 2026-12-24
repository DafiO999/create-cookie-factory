package com.buildwithoutreason.createcookiefactory;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

/** Gameplay settings belong to the server and reach every player on it. Display settings are each player's own. */
public final class CookieConfig {
    private static final ModConfigSpec.Builder SERVER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.Builder CLIENT = new ModConfigSpec.Builder();

    public static final DoubleValue EFFECT_DURATION = SERVER
            .comment("How long cookie effects last. 2 is twice as long, and 0 turns them off.")
            .defineInRange("effectDuration", 1.0, 0.0, 10.0);
    public static final IntValue STUDY_EXPERIENCE = SERVER
            .comment("How much experience a Study Cookie gives. The nugget pressed into it is worth 3.")
            .defineInRange("studyExperience", 3, 0, 100);
    public static final IntValue GIANT_COOKIE_FOOD = SERVER
            .comment("How much hunger one slice of a Giant Cookie fills. 2 is one drumstick.")
            .defineInRange("giantCookieFood", 6, 0, 20);
    public static final BooleanValue MOB_COOKIES = SERVER
            .comment("Whether players and Deployers can shape cookie dough on mobs.")
            .define("mobCookies", true);
    public static final BooleanValue EXPLOSIONS = SERVER
            .comment("Whether Creeper Cookies explode. The blast never breaks blocks.")
            .define("explosions", true);
    public static final BooleanValue LIGHTNING = SERVER
            .comment("Whether Copper Cookies call down lightning.")
            .define("lightning", true);
    public static final BooleanValue TELEPORTING = SERVER
            .comment("Whether Enderman Cookies and the like teleport whoever eats them.")
            .define("teleporting", true);

    public static final BooleanValue DESCRIPTIONS = CLIENT
            .comment("Whether cookies say what they do when you point at them.")
            .define("descriptions", true);

    private static final ModConfigSpec CLIENT_SPEC = CLIENT.build();

    private CookieConfig() {}

    /** Dedicated servers never load display settings, but other mods may read tooltips there. */
    public static boolean showsDescriptions() {
        return CLIENT_SPEC.isLoaded() ? DESCRIPTIONS.get() : DESCRIPTIONS.getDefault();
    }

    static void register(ModContainer mod) {
        mod.registerConfig(ModConfig.Type.SERVER, SERVER.build());
        mod.registerConfig(ModConfig.Type.CLIENT, CLIENT_SPEC);
    }
}
