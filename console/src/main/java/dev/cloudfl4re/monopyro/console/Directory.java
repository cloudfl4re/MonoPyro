package dev.cloudfl4re.monopyro.console;

import dev.cloudfl4re.monopyro.api.DeviceInfo;
import dev.cloudfl4re.monopyro.api.Tags;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

final class Directory {
    final Map<UUID, DeviceInfo> devices = new LinkedHashMap<>();
    final Map<String, Set<UUID>> groups = new LinkedHashMap<>();
    final List<DeviceInfo> sorted = new ArrayList<>();

    void begin(CompoundTag message) {
        devices.clear();
        groups.clear();
        for (var name : Tags.names(message, "groups")) groups.put(name, new LinkedHashSet<>());
    }

    void page(CompoundTag message) {
        for (var entry : message.getList("items", Tag.TAG_COMPOUND)) {
            var data = (CompoundTag) entry;
            var item = DeviceInfo.read(data);
            devices.put(item.id(), item);
            for (String group : Tags.names(data, "groups")) groups.get(group).add(item.id());
        }
    }

    void finish() {
        sorted.clear();
        sorted.addAll(devices.values());
        sorted.sort(Comparator.comparing(DeviceInfo::name).thenComparing(DeviceInfo::pos));
    }

    Set<UUID> members(Collection<String> names) {
        var selected = new LinkedHashSet<UUID>();
        for (var name : names) selected.addAll(groups.getOrDefault(name, Set.of()));
        return selected;
    }

    static String label(DeviceInfo item) {
        return I18n.get(item.kind().translationKey()) + " " + displayName(item);
    }

    static String displayName(DeviceInfo item) {
        return item.name().isBlank() ? item.id().toString().substring(0, 4).toUpperCase(java.util.Locale.ROOT) : item.name();
    }
}
