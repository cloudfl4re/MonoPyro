package dev.cloudfl4re.monopyro.api;

public enum DeviceKind {
    FLAME("flame_jet", 10, 1, 20, 6),
    FIREWORK("firework_launcher", 13, 8, 96, 32),
    SMOKE("smoke_jet", 12, 2, 24, 10);

    public final String id;
    public final int blockHeight;
    public final int minLength;
    public final int maxLength;
    public final int defaultLength;

    DeviceKind(String id, int blockHeight, int minLength, int maxLength, int defaultLength) {
        this.id = id;
        this.blockHeight = blockHeight;
        this.minLength = minLength;
        this.maxLength = maxLength;
        this.defaultLength = defaultLength;
    }

    public double outlet() {
        return switch (this) {
            case FLAME -> .64;
            case FIREWORK -> .83;
            case SMOKE -> .765625;
        };
    }

    public String translationKey() {
        return "block.monopyro." + id;
    }
}
