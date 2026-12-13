package dev.cloudfl4re.monopyro.api;

import java.util.Locale;
import java.util.Set;

public enum Parameter {
    LENGTH(1, 96, .1),
    YAW(0, 360, 1),
    TILT(0, 60, 1),
    DURATION(.1, 2, .05, DeviceKind.FLAME, DeviceKind.SMOKE),
    DIAMETER(4, 48, .5, DeviceKind.FIREWORK),
    COLOR(0, 0, 0),
    SHAPE(0, 0, 0, DeviceKind.FIREWORK),
    WIDTH(.8, 6, .1, DeviceKind.SMOKE),
    DISSIPATION(.5, 3, .05, DeviceKind.SMOKE);

    private final Set<DeviceKind> kinds;
    public final double step;
    private final double minimum;
    private final double maximum;

    Parameter(double minimum, double maximum, double step, DeviceKind... kinds) {
        this.kinds = Set.of(kinds);
        this.step = step;
        this.minimum = minimum;
        this.maximum = maximum;
    }

    public boolean applies(DeviceKind device) {
        return kinds.isEmpty() || kinds.contains(device);
    }

    public double min(DeviceKind device) {
        return this == LENGTH ? device.minLength : minimum;
    }

    public double max(DeviceKind device) {
        return this == LENGTH ? device.maxLength : maximum;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String normalize(DeviceKind device, String value) {
        return normalize(value, min(device), max(device));
    }

    public String normalizeDraft(String value) {
        return normalize(value, minimum, maximum);
    }

    public String normalize(String value, double min, double max) {
        String raw = value.strip().toLowerCase(Locale.ROOT);
        if (this == SHAPE) return BurstShape.valueOf(raw.toUpperCase(Locale.ROOT)).id();
        if (this == COLOR) {
            if (raw.equals("random")) return raw;
            if (raw.startsWith("#")) raw = raw.substring(1);
            if (!raw.matches("[0-9a-f]{6}")) throw new IllegalArgumentException();
            return raw.toUpperCase(Locale.ROOT);
        }
        double n = Double.parseDouble(raw);
        if (!Double.isFinite(n) || n < min || n > max) throw new IllegalArgumentException();
        return format(Math.round(n / step) * step);
    }

    public static String format(double n) {
        return java.math.BigDecimal.valueOf(Math.round(n * 100) / 100.0).stripTrailingZeros().toPlainString();
    }
}
