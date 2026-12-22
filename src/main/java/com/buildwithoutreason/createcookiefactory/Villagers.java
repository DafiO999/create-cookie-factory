package com.buildwithoutreason.createcookiefactory;

import com.buildwithoutreason.createcookiefactory.item.CookieItems;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Villagers have opinions about cookies: they greet bakers and stare at whoever opens the jar. */
public final class Villagers {
    private static final double GREETING_RANGE = 5;
    private static final double STARING_RANGE = 12;
    private static final int GREETING_PAUSE = 1200;

    /** When each villager last greeted a baker. */
    private static final Map<Villager, Long> GREETINGS = new WeakHashMap<>();

    private Villagers() {}

    static void register(IEventBus gameBus) {
        gameBus.addListener(Villagers::greet);
    }

    private static void greet(PlayerTickEvent.Post event) {
        Player baker = event.getEntity();
        if (!(baker.level() instanceof ServerLevel level) || baker.tickCount % 20 != 0 || baker.isSpectator()
                || !baker.getItemBySlot(EquipmentSlot.HEAD).is(CookieItems.BAKERS_HAT)) {
            return;
        }
        long now = level.getGameTime();
        for (Villager villager : level.getEntitiesOfClass(Villager.class, baker.getBoundingBox().inflate(GREETING_RANGE))) {
            Long last = GREETINGS.get(villager);
            if (villager.isSleeping() || last != null && now - last < GREETING_PAUSE || !villager.hasLineOfSight(baker)) {
                continue;
            }
            GREETINGS.put(villager, now);
            lookAt(villager, baker);
            villager.playSound(SoundEvents.VILLAGER_YES, 1, villager.getVoicePitch());
            level.broadcastEntityEvent(villager, EntityEvent.VILLAGER_HAPPY);
        }
    }

    public static void stareAt(ServerLevel level, Player thief) {
        level.getEntitiesOfClass(Villager.class, thief.getBoundingBox().inflate(STARING_RANGE), villager -> !villager.isSleeping())
                .forEach(villager -> lookAt(villager, thief));
    }

    private static void lookAt(Villager villager, Player player) {
        villager.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(player, true));
    }
}
