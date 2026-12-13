package dev.cloudfl4re.monopyro.block;

import dev.cloudfl4re.monopyro.api.DeviceKind;
import dev.cloudfl4re.monopyro.api.Settings;
import dev.cloudfl4re.monopyro.server.Stages;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class DeviceEntity extends BlockEntity {
    private UUID id = UUID.randomUUID();
    private String name = "";
    private final DeviceKind kind;
    private Settings settings;

    public DeviceEntity(BlockPos pos, BlockState state) {
        super(StageBlocks.DEVICE.get(), pos, state);
        kind = ((DeviceBlock) state.getBlock()).kind();
        settings = Settings.defaults(kind);
    }

    public DeviceKind kind() { return kind; }
    public UUID id() { return id; }
    public String name() { return name; }
    public Settings settings() { return settings; }

    public void reidentify() {
        id = UUID.randomUUID();
        setChanged();
    }

    public void configure(String label, Settings settings) {
        this.name = label;
        this.settings = settings;
        setChanged();
        if (level instanceof ServerLevel server) Stages.of(server).changed(this);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        if (tag.hasUUID("DeviceId")) id = tag.getUUID("DeviceId");
        name = tag.getString("Name");
        settings = Settings.defaults(kind).patch(kind, tag.getCompound("Settings"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.putUUID("DeviceId", id);
        tag.putString("Name", name);
        tag.put("Settings", settings.tag(kind));
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) Stages.of(server).loaded(this);
    }

    @Override
    public void onChunkUnloaded() {
        detach();
        super.onChunkUnloaded();
    }

    @Override
    public void setRemoved() {
        detach();
        super.setRemoved();
    }

    private void detach() {
        if (level instanceof ServerLevel server) Stages.detach(server, this);
    }
}
