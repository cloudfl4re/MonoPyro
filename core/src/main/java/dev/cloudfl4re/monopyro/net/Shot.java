package dev.cloudfl4re.monopyro.net;

import dev.cloudfl4re.monopyro.api.DeviceKind;
import dev.cloudfl4re.monopyro.api.Settings;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

public record Shot(BlockPos pos, DeviceKind kind, Settings settings, long seed) {
    public Vec3 origin() {
        return Vec3.atBottomCenterOf(pos).add(0, kind.outlet(), 0);
    }

    void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeEnum(kind);
        settings.write(buf);
        buf.writeLong(seed);
    }

    static Shot read(FriendlyByteBuf buf) {
        return new Shot(buf.readBlockPos(), buf.readEnum(DeviceKind.class), Settings.read(buf), buf.readLong());
    }
}
