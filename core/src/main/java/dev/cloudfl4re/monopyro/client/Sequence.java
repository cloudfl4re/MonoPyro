package dev.cloudfl4re.monopyro.client;

import dev.cloudfl4re.monopyro.api.Settings;
import dev.cloudfl4re.monopyro.net.Shot;
import java.util.SplittableRandom;
import net.minecraft.world.phys.Vec3;

abstract class Sequence {
    final Shot shot;
    final Settings settings;
    final int detail;
    final PyroPool pool;
    final Vec3 origin;
    final Vec3 axis;
    final Vec3 side;
    final Vec3 transverse;
    final SplittableRandom random;
    private int age;

    Sequence(Shot shot, int detail, PyroPool pool) {
        this.shot = shot;
        this.pool = pool;
        this.detail = detail;
        this.origin = shot.origin();
        settings = shot.settings();
        random = new SplittableRandom(shot.seed());
        double yaw = Math.toRadians(settings.yaw()), tilt = Math.toRadians(settings.tilt());
        axis = new Vec3(-Math.sin(yaw) * Math.sin(tilt), Math.cos(tilt), Math.cos(yaw) * Math.sin(tilt));
        side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        transverse = side.cross(axis);
    }

    void emit(ParticleLayer layer, Vec3 localPos, Vec3 velocity, double size, double life,
              int rgb, double intensity, double alpha, long seed) {
        pool.emit(layer, origin, localPos, velocity, size, life, rgb, intensity, alpha, seed);
    }

    Vec3 radial(double angle) {
        return side.scale(Math.cos(angle)).add(transverse.scale(Math.sin(angle)));
    }

    static int mix(int a, int b, double amount) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int x = a >> shift & 255, y = b >> shift & 255;
            result |= (int) (x + (y - x) * amount) << shift;
        }
        return result;
    }

    boolean advance() {
        if (!frame(age)) return false;
        return ++age <= 180;
    }

    abstract boolean frame(int age);
}
