package com.buildwithoutreason.createcookiefactory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;

/** One JAR runs on every Create 6.0 release, so what changed between them is chosen when the game starts. */
public final class CreateVersion {
    private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, CreateCookieFactory.MOD_ID);

    private CreateVersion() {}

    public static void register(IEventBus modBus) {
        CONDITIONS.register("create_before", () -> Before.CODEC);
        CONDITIONS.register(modBus);
    }

    public static boolean isBefore(String version) {
        return ModList.get().getModContainerById("create").orElseThrow().getModInfo().getVersion().compareTo(new DefaultArtifactVersion(version)) < 0;
    }

    /** Lets pack.mcmeta add the recipes in the format of an earlier Create release. */
    private record Before(String version) implements ICondition {
        private static final MapCodec<Before> CODEC = Codec.STRING.fieldOf("version").xmap(Before::new, Before::version);

        @Override
        public boolean test(IContext context) {
            return isBefore(version);
        }

        @Override
        public MapCodec<? extends ICondition> codec() {
            return CODEC;
        }
    }
}
