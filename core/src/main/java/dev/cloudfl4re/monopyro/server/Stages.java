package dev.cloudfl4re.monopyro.server;

import dev.cloudfl4re.monopyro.block.DeviceEntity;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

public final class Stages {
    private static final Map<ServerLevel, Stage> ACTIVE = new IdentityHashMap<>();

    public static Stage of(ServerLevel level) {
        return ACTIVE.computeIfAbsent(level, Stage::new);
    }

    public static void detach(ServerLevel level, DeviceEntity device) {
        var stage = ACTIVE.get(level);
        if (stage != null) stage.unloaded(device);
    }

    public static void afterTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            var stage = ACTIVE.get(level);
            if (stage != null) stage.tick();
        }
    }

    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) ACTIVE.remove(level);
    }

    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity().level() instanceof ServerLevel) {
            for (var stage : ACTIVE.values()) stage.desks().leave(event.getEntity().getUUID());
        }
    }

    public static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity().level() instanceof ServerLevel) {
            for (var entry : ACTIVE.entrySet()) {
                if (entry.getKey().dimension().equals(event.getFrom())) entry.getValue().desks().leave(event.getEntity().getUUID());
            }
        }
    }

    private Stages() {}
}
