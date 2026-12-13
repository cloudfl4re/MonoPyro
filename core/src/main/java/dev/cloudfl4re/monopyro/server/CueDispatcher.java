package dev.cloudfl4re.monopyro.server;

import dev.cloudfl4re.monopyro.api.Settings;
import dev.cloudfl4re.monopyro.block.DeviceEntity;
import dev.cloudfl4re.monopyro.net.CueBatch;
import dev.cloudfl4re.monopyro.net.Shot;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.network.PacketDistributor;

public final class CueDispatcher {
    private static final double RANGE_SQUARED = 192 * 192;
    private final ServerLevel level;
    private final Set<UUID> fired = new HashSet<>();
    private final List<Shot> pending = new ArrayList<>();
    private int tick = -1;
    private long start;

    CueDispatcher(ServerLevel level) {
        this.level = level;
    }

    public boolean queue(DeviceEntity device, Settings settings) {
        int now = level.getServer().getTickCount();
        if (now != tick) {
            flush();
            fired.clear();
            start = level.getGameTime() + 2;
            tick = now;
        }
        if (device.isRemoved() || !fired.add(device.id())) return false;
        pending.add(new Shot(device.getBlockPos(), device.kind(), settings, level.random.nextLong()));
        return true;
    }

    void flush() {
        if (pending.isEmpty()) return;
        for (var player : level.players()) {
            List<Shot> batch = new ArrayList<>();
            for (Shot shot : pending) {
                if (shot.origin().distanceToSqr(player.position()) > RANGE_SQUARED) continue;
                batch.add(shot);
                if (batch.size() == CueBatch.LIMIT) {
                    PacketDistributor.sendToPlayer(player, new CueBatch(level.dimension().location(), start, List.copyOf(batch)));
                    batch.clear();
                }
            }
            if (!batch.isEmpty()) PacketDistributor.sendToPlayer(player, new CueBatch(level.dimension().location(), start, batch));
        }
        pending.clear();
    }
}
