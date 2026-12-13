package dev.cloudfl4re.monopyro.server;

import dev.cloudfl4re.monopyro.api.Tags;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

final class StageData extends SavedData {
    final Map<String, Set<UUID>> groups = new LinkedHashMap<>();
    final Map<Integer, Desk> desks = new LinkedHashMap<>();

    static StageData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(StageData::new, StageData::load), "monopyro_stage");
    }

    private static StageData load(CompoundTag tag, HolderLookup.Provider provider) {
        var data = new StageData();
        var groups = tag.getCompound("groups");
        for (var name : new TreeSet<>(groups.getAllKeys())) data.groups.put(name, Tags.ids(groups, name));
        for (Tag value : tag.getList("desks", Tag.TAG_COMPOUND)) {
            var desk = Desk.load((CompoundTag) value);
            data.desks.put(desk.slot(), desk);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CompoundTag saved = new CompoundTag();
        groups.forEach((name, members) -> saved.put(name, Tags.ids(members)));
        tag.put("groups", saved);
        ListTag layouts = new ListTag();
        for (Desk desk : desks.values()) layouts.add(desk.saved());
        tag.put("desks", layouts);
        return tag;
    }
}
