package dev.cloudfl4re.monopyro.server;

import dev.cloudfl4re.monopyro.api.Settings;
import dev.cloudfl4re.monopyro.block.DeviceEntity;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

public final class Stage {
    private final ServerLevel level;
    private final StageData data;
    private final CueDispatcher cues;
    private final DeskService desks;
    private final Map<UUID, DeviceEntity> loaded = new LinkedHashMap<>();
    private final Map<BlockPos, UUID> positions = new HashMap<>();

    Stage(ServerLevel level) {
        this.level = level;
        data = StageData.get(level);
        cues = new CueDispatcher(level);
        desks = new DeskService(this, data, level);
    }

    public CueDispatcher cues() { return cues; }
    public DeskService desks() { return desks; }
    public Set<String> groups() { return data.groups.keySet(); }
    Collection<DeviceEntity> devices() { return loaded.values(); }

    public void loaded(DeviceEntity device) {
        var old = loaded.get(device.id());
        if (old != null && !old.getBlockPos().equals(device.getBlockPos())) device.reidentify();
        var replaced = positions.put(device.getBlockPos(), device.id());
        if (replaced != null && !replaced.equals(device.id())) loaded.remove(replaced);
        loaded.put(device.id(), device);
        desks.directoryChanged();
    }

    public void changed(DeviceEntity device) {
        if (loaded.get(device.id()) == device) desks.directoryChanged();
    }

    void unloaded(DeviceEntity device) {
        if (loaded.remove(device.id(), device)) {
            positions.remove(device.getBlockPos(), device.id());
            desks.directoryChanged();
        }
    }

    public void removed(DeviceEntity device) {
        for (var members : data.groups.values()) {
            if (members.remove(device.id())) data.setDirty();
        }
        unloaded(device);
    }

    public DeviceEntity at(BlockPos pos) {
        var device = lookup(pos);
        if (device == null) throw new StageError("missing");
        return device;
    }

    private DeviceEntity lookup(BlockPos pos) {
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk != null && chunk.getBlockEntity(pos) instanceof DeviceEntity device && !device.isRemoved()) {
            if (loaded.get(device.id()) != device) loaded(device);
            return device;
        }
        return null;
    }

    public List<DeviceEntity> select(Collection<UUID> ids) {
        List<DeviceEntity> devices = new ArrayList<>();
        for (UUID id : ids) {
            var device = loaded.get(id);
            if (device != null && lookup(device.getBlockPos()) == device) devices.add(device);
        }
        if (devices.isEmpty()) throw new StageError("empty");
        return devices;
    }

    public List<DeviceEntity> area(BlockPos a, BlockPos b) {
        BlockPos lo = BlockPos.min(a, b), hi = BlockPos.max(a, b);
        var ids = new LinkedHashSet<UUID>();
        positions.forEach((pos, id) -> {
            if (pos.getX() >= lo.getX() && pos.getX() <= hi.getX() && pos.getY() >= lo.getY() && pos.getY() <= hi.getY()
                    && pos.getZ() >= lo.getZ() && pos.getZ() <= hi.getZ()) ids.add(id);
        });
        return select(ids);
    }

    public List<DeviceEntity> inGroups(Collection<String> names) {
        var ids = new LinkedHashSet<UUID>();
        for (String name : names) ids.addAll(members(name));
        return select(ids);
    }

    private Set<UUID> members(String name) {
        var set = data.groups.get(name);
        if (set == null) throw new StageError("unknown_group");
        return set;
    }

    public int group(String action, String name, Collection<DeviceEntity> devices) {
        if (!name.matches("[\\p{L}\\p{N}_.-]{1,24}")) throw new StageError("group_name");
        if (action.equals("area") && !data.groups.containsKey(name)) group("create", name, List.of());
        int affected = 0;
        switch (action) {
            case "create" -> {
                if (data.groups.size() >= 256) throw new StageError("group_limit");
                if (data.groups.putIfAbsent(name, new LinkedHashSet<>()) != null) throw new StageError("exists");
                affected = 1;
            }
            case "delete" -> {
                if (data.groups.remove(name) == null) throw new StageError("unknown_group");
                affected = 1;
            }
            case "add", "area", "remove" -> {
                var set = members(name);
                for (var device : devices) {
                    if (action.equals("remove") ? set.remove(device.id()) : set.add(device.id())) affected++;
                }
            }
            default -> throw new StageError("invalid");
        }
        if (affected > 0) {
            data.setDirty();
            desks.directoryChanged();
        }
        return affected;
    }

    public int rename(Collection<DeviceEntity> devices, String label) {
        if (label.length() > 32 || label.chars().anyMatch(Character::isISOControl)) throw new StageError("name");
        for (var device : devices) device.configure(label.strip(), device.settings());
        return devices.size();
    }

    public int operate(String action, Collection<DeviceEntity> devices, CompoundTag patch) {
        Map<DeviceEntity, Settings> prepared = new LinkedHashMap<>();
        try {
            for (var device : devices) {
                Settings settings = device.settings();
                if (!action.equals("fire")) settings = settings.patch(device.kind(), patch);
                prepared.put(device, settings);
            }
        } catch (IllegalArgumentException e) {
            throw new StageError("parameter");
        }
        int count = 0;
        for (var entry : prepared.entrySet()) {
            var device = entry.getKey();
            if (action.equals("save")) {
                if (!device.settings().equals(entry.getValue())) {
                    device.configure(device.name(), entry.getValue());
                    count++;
                }
            } else if (cues.queue(device, entry.getValue())) count++;
        }
        return count;
    }

    void tick() {
        cues.flush();
        desks.tick();
    }
}
