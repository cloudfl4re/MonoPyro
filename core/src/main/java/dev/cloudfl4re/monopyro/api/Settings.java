package dev.cloudfl4re.monopyro.api;

import java.util.HexFormat;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

public record Settings(float length, float yaw, float tilt, int ticks, float diameter, int color, BurstShape shape,
                       float width, int dissipationTicks) {
    public static Settings defaults(DeviceKind kind) {
        return new Settings(kind.defaultLength, 0, 0, kind == DeviceKind.SMOKE ? 12 : 8, 20, -1, BurstShape.RANDOM, 2.4f, 30);
    }

    public String value(Parameter key) {
        return switch (key) {
            case LENGTH -> Parameter.format(length);
            case YAW -> Parameter.format(yaw);
            case TILT -> Parameter.format(tilt);
            case DURATION -> Parameter.format(ticks / 20.0);
            case DIAMETER -> Parameter.format(diameter);
            case WIDTH -> Parameter.format(width);
            case DISSIPATION -> Parameter.format(dissipationTicks / 20.0);
            case COLOR -> color < 0 ? "random" : HexFormat.of().withUpperCase().toHexDigits(color, 6);
            case SHAPE -> shape.id();
        };
    }

    public Settings patch(DeviceKind kind, CompoundTag changes) {
        Settings next = this;
        for (String name : changes.getAllKeys()) {
            Parameter p = Parameter.valueOf(name.toUpperCase(Locale.ROOT));
            if (!p.applies(kind)) continue;
            String value = p.normalize(kind, changes.getString(name));
            next = next.replace(p, value);
        }
        return next;
    }

    private Settings replace(Parameter p, String value) {
        return new Settings(
                p == Parameter.LENGTH ? Float.parseFloat(value) : length,
                p == Parameter.YAW ? Float.parseFloat(value) : yaw,
                p == Parameter.TILT ? Float.parseFloat(value) : tilt,
                p == Parameter.DURATION ? Math.round(Float.parseFloat(value) * 20) : ticks,
                p == Parameter.DIAMETER ? Float.parseFloat(value) : diameter,
                p == Parameter.COLOR ? (value.equals("random") ? -1 : Integer.parseInt(value, 16)) : color,
                p == Parameter.SHAPE ? BurstShape.valueOf(value.toUpperCase(Locale.ROOT)) : shape,
                p == Parameter.WIDTH ? Float.parseFloat(value) : width,
                p == Parameter.DISSIPATION ? Math.round(Float.parseFloat(value) * 20) : dissipationTicks);
    }

    public CompoundTag tag(DeviceKind kind) {
        CompoundTag tag = new CompoundTag();
        for (Parameter p : Parameter.values()) if (p.applies(kind)) tag.putString(p.key(), value(p));
        return tag;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeFloat(length).writeFloat(yaw).writeFloat(tilt).writeByte(ticks).writeFloat(diameter).writeInt(color);
        buf.writeEnum(shape);
        buf.writeFloat(width).writeByte(dissipationTicks);
    }

    public static Settings read(FriendlyByteBuf buf) {
        return new Settings(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readUnsignedByte(),
                buf.readFloat(), buf.readInt(), buf.readEnum(BurstShape.class), buf.readFloat(), buf.readUnsignedByte());
    }
}
