package dev.cloudfl4re.monopyro.client;

import net.minecraft.world.phys.Vec3;

final class PyroPool {
    static final int MAX_PARTICLES = 16384;
    static final int MAX_TRAILS = 3072;
    static final int MAX_TRAIL_POINTS = 36;

    final byte[] layer = new byte[MAX_PARTICLES];
    final float[] px = new float[MAX_PARTICLES];
    final float[] py = new float[MAX_PARTICLES];
    final float[] pz = new float[MAX_PARTICLES];
    final float[] prevX = new float[MAX_PARTICLES];
    final float[] prevY = new float[MAX_PARTICLES];
    final float[] prevZ = new float[MAX_PARTICLES];
    final float[] vx = new float[MAX_PARTICLES];
    final float[] vy = new float[MAX_PARTICLES];
    final float[] vz = new float[MAX_PARTICLES];
    final float[] size = new float[MAX_PARTICLES];
    final float[] cosRot = new float[MAX_PARTICLES];
    final float[] sinRot = new float[MAX_PARTICLES];
    final float[] age = new float[MAX_PARTICLES];
    final float[] maxAge = new float[MAX_PARTICLES];
    final float[] r = new float[MAX_PARTICLES];
    final float[] g = new float[MAX_PARTICLES];
    final float[] b = new float[MAX_PARTICLES];
    final float[] a = new float[MAX_PARTICLES];
    final float[] seed = new float[MAX_PARTICLES];
    final int[] order = new int[MAX_PARTICLES];
    final int[] trailSlot = new int[MAX_PARTICLES];
    int count;
    private int nextOrder;

    final float[] trailX = new float[MAX_TRAILS * MAX_TRAIL_POINTS];
    final float[] trailY = new float[MAX_TRAILS * MAX_TRAIL_POINTS];
    final float[] trailZ = new float[MAX_TRAILS * MAX_TRAIL_POINTS];
    final float[] trailBorn = new float[MAX_TRAILS * MAX_TRAIL_POINTS];
    final int[] trailHead = new int[MAX_TRAILS];
    final int[] trailLen = new int[MAX_TRAILS];
    final float[] trailR = new float[MAX_TRAILS];
    final float[] trailG = new float[MAX_TRAILS];
    final float[] trailB = new float[MAX_TRAILS];
    final float[] trailA = new float[MAX_TRAILS];
    final float[] trailWidth = new float[MAX_TRAILS];
    final float[] trailLife = new float[MAX_TRAILS];
    final float[] trailMinDistSq = new float[MAX_TRAILS];
    final int[] trailParent = new int[MAX_TRAILS];
    int trailCount;

    double anchorX;
    double anchorY;
    double anchorZ;
    boolean hasAnchor;
    float simTick;

    private final ParticleBudget budget;

    PyroPool(ParticleBudget budget) {
        this.budget = budget;
    }

    int liveCount() {
        return count + trailCount;
    }

    boolean isEmpty() {
        return count == 0 && trailCount == 0;
    }

    void clear() {
        count = 0;
        trailCount = 0;
        nextOrder = 0;
        hasAnchor = false;
        simTick = 0f;
    }

    void emit(ParticleLayer kind, Vec3 origin, Vec3 localPos, Vec3 velocity, double particleSize, double life,
              int rgb, double intensity, double alpha, long rawSeed) {
        if (count >= MAX_PARTICLES || !budget.reserve(kind)) return;
        if (!hasAnchor) {
            anchorX = origin.x;
            anchorY = origin.y;
            anchorZ = origin.z;
            hasAnchor = true;
        }
        int i = count++;
        float wx = (float) (origin.x + localPos.x - anchorX);
        float wy = (float) (origin.y + localPos.y - anchorY);
        float wz = (float) (origin.z + localPos.z - anchorZ);
        float vxf = (float) velocity.x;
        float vyf = (float) velocity.y;
        float vzf = (float) velocity.z;
        layer[i] = (byte) kind.ordinal();
        prevX[i] = wx;
        prevY[i] = wy;
        prevZ[i] = wz;
        px[i] = wx + vxf;
        py[i] = wy + vyf;
        pz[i] = wz + vzf;
        vx[i] = vxf;
        vy[i] = vyf;
        vz[i] = vzf;
        size[i] = (float) particleSize;
        double rad = ((rawSeed >>> 40) * (Math.TAU / 16777216.0));
        cosRot[i] = (float) Math.cos(rad);
        sinRot[i] = (float) Math.sin(rad);
        age[i] = 0f;
        float lifeTicks = Math.max(1f, (float) life);
        maxAge[i] = lifeTicks;
        float red = ((rgb >> 16) & 255) / 255f;
        float green = ((rgb >> 8) & 255) / 255f;
        float blue = (rgb & 255) / 255f;
        if (kind.colorGamma != 1.0f) {
            red = (float) Math.pow(red, kind.colorGamma);
            green = (float) Math.pow(green, kind.colorGamma);
            blue = (float) Math.pow(blue, kind.colorGamma);
        }
        float gain = (float) intensity;
        r[i] = red * gain;
        g[i] = green * gain;
        b[i] = blue * gain;
        a[i] = (float) alpha;
        seed[i] = ((rawSeed >>> 16) & 0xFFFF) / 65535f;
        order[i] = nextOrder++;
        if (kind.trail && trailCount < MAX_TRAILS) {
            int t = trailCount++;
            trailSlot[i] = t;
            trailParent[t] = i;
            trailR[t] = r[i];
            trailG[t] = g[i];
            trailB[t] = b[i];
            trailA[t] = a[i];
            trailWidth[t] = (float) particleSize;
            trailLife[t] = Math.max(2f, lifeTicks * kind.trailLifeRatio);
            trailMinDistSq[t] = kind.trailMinDist * kind.trailMinDist;
            trailHead[t] = 0;
            trailLen[t] = 1;
            int base = t * MAX_TRAIL_POINTS;
            trailX[base] = wx;
            trailY[base] = wy;
            trailZ[base] = wz;
            trailBorn[base] = simTick;
        } else {
            trailSlot[i] = -1;
        }
    }

    void tick() {
        if (isEmpty()) {
            hasAnchor = false;
            return;
        }
        simTick += 1f;
        float now = simTick;

        int i = 0;
        while (i < count) {
            float nextAge = age[i] + 1f;
            age[i] = nextAge;
            if (nextAge >= maxAge[i]) {
                int ts = trailSlot[i];
                if (ts >= 0) {
                    appendTrailPoint(ts, px[i], py[i], pz[i], now, true);
                    trailParent[ts] = -1;
                }
                removeParticle(i);
                continue;
            }
            float curX = px[i];
            float curY = py[i];
            float curZ = pz[i];
            prevX[i] = curX;
            prevY[i] = curY;
            prevZ[i] = curZ;
            int ts = trailSlot[i];
            if (ts >= 0) {
                appendTrailPoint(ts, curX, curY, curZ, now, false);
            }
            ParticleLayer kind = ParticleLayer.VALUES[layer[i]];
            if (kind.physics) {
                vy[i] -= kind.gravityPerTick;
                float fr = kind.friction;
                vx[i] *= fr;
                vy[i] *= fr;
                vz[i] *= fr;
            }
            float nx = curX + vx[i];
            float ny = curY + vy[i];
            float nz = curZ + vz[i];
            if (kind.noise) {
                float freq = kind.noiseFreq;
                float scroll = now * kind.noiseSpeed * 0.05f;
                float sx, sy, sz;
                float amp = kind.noiseAmp * 0.22f;
                if (kind.coherentNoise) {
                    float jitter = (seed[i] - 0.5f) * 0.18f;
                    sx = curX * freq + jitter;
                    sy = curY * freq - scroll + jitter;
                    sz = curZ * freq - jitter;
                    if (kind.rampNoise) {
                        float lifeFrac = Math.clamp(nextAge / maxAge[i], 0f, 1f);
                        float u = Math.clamp((lifeFrac - 0.14f) / 0.58f, 0f, 1f);
                        amp *= u * u * (3f - 2f * u);
                    }
                } else {
                    float phase = seed[i] * 31.7f;
                    sx = curX * freq + phase;
                    sy = curY * freq - scroll;
                    sz = curZ * freq + phase * 0.73f;
                }
                nx += signedNoise3(sx, sy, sz) * amp;
                ny += signedNoise3(sx + 17.3f, sy + 9.1f, sz + 5.7f) * (amp * kind.noiseVert);
                nz += signedNoise3(sx + 31.1f, sy + 23.4f, sz + 13.9f) * amp;
            }
            px[i] = nx;
            py[i] = ny;
            pz[i] = nz;
            i++;
        }

        int t = 0;
        while (t < trailCount) {
            int len = trailLen[t];
            int head = trailHead[t];
            float life = trailLife[t];
            int base = t * MAX_TRAIL_POINTS;
            while (len > 0) {
                int oldest = (head - len + 1 + MAX_TRAIL_POINTS) % MAX_TRAIL_POINTS;
                if (now - trailBorn[base + oldest] > life) {
                    len--;
                } else {
                    break;
                }
            }
            trailLen[t] = len;
            if (trailParent[t] < 0 && len <= 1) {
                removeTrail(t);
                continue;
            }
            t++;
        }

        if (isEmpty()) {
            hasAnchor = false;
        }
    }

    private void appendTrailPoint(int t, float x, float y, float z, float now, boolean force) {
        int base = t * MAX_TRAIL_POINTS;
        int head = trailHead[t];
        int len = trailLen[t];
        if (!force && len > 0) {
            float dx = x - trailX[base + head];
            float dy = y - trailY[base + head];
            float dz = z - trailZ[base + head];
            if (dx * dx + dy * dy + dz * dz < trailMinDistSq[t]) return;
        }
        int next = (head + 1) % MAX_TRAIL_POINTS;
        trailX[base + next] = x;
        trailY[base + next] = y;
        trailZ[base + next] = z;
        trailBorn[base + next] = now;
        trailHead[t] = next;
        if (len < MAX_TRAIL_POINTS) trailLen[t] = len + 1;
    }

    private void removeParticle(int i) {
        int last = --count;
        if (i == last) return;
        layer[i] = layer[last];
        px[i] = px[last];
        py[i] = py[last];
        pz[i] = pz[last];
        prevX[i] = prevX[last];
        prevY[i] = prevY[last];
        prevZ[i] = prevZ[last];
        vx[i] = vx[last];
        vy[i] = vy[last];
        vz[i] = vz[last];
        size[i] = size[last];
        cosRot[i] = cosRot[last];
        sinRot[i] = sinRot[last];
        age[i] = age[last];
        maxAge[i] = maxAge[last];
        r[i] = r[last];
        g[i] = g[last];
        b[i] = b[last];
        a[i] = a[last];
        seed[i] = seed[last];
        order[i] = order[last];
        int movedTrail = trailSlot[last];
        trailSlot[i] = movedTrail;
        if (movedTrail >= 0) {
            trailParent[movedTrail] = i;
        }
    }

    private void removeTrail(int t) {
        int last = --trailCount;
        if (t == last) return;
        int dstBase = t * MAX_TRAIL_POINTS;
        int srcBase = last * MAX_TRAIL_POINTS;
        System.arraycopy(trailX, srcBase, trailX, dstBase, MAX_TRAIL_POINTS);
        System.arraycopy(trailY, srcBase, trailY, dstBase, MAX_TRAIL_POINTS);
        System.arraycopy(trailZ, srcBase, trailZ, dstBase, MAX_TRAIL_POINTS);
        System.arraycopy(trailBorn, srcBase, trailBorn, dstBase, MAX_TRAIL_POINTS);
        trailHead[t] = trailHead[last];
        trailLen[t] = trailLen[last];
        trailR[t] = trailR[last];
        trailG[t] = trailG[last];
        trailB[t] = trailB[last];
        trailA[t] = trailA[last];
        trailWidth[t] = trailWidth[last];
        trailLife[t] = trailLife[last];
        trailMinDistSq[t] = trailMinDistSq[last];
        int parent = trailParent[last];
        trailParent[t] = parent;
        if (parent >= 0) {
            trailSlot[parent] = t;
        }
    }

    private static float signedNoise3(float x, float y, float z) {
        int xi = (int) Math.floor(x);
        int yi = (int) Math.floor(y);
        int zi = (int) Math.floor(z);
        float fx = x - xi;
        float fy = y - yi;
        float fz = z - zi;
        float ux = fx * fx * (3f - 2f * fx);
        float uy = fy * fy * (3f - 2f * fy);
        float uz = fz * fz * (3f - 2f * fz);
        float c000 = hash3(xi, yi, zi);
        float c100 = hash3(xi + 1, yi, zi);
        float c010 = hash3(xi, yi + 1, zi);
        float c110 = hash3(xi + 1, yi + 1, zi);
        float c001 = hash3(xi, yi, zi + 1);
        float c101 = hash3(xi + 1, yi, zi + 1);
        float c011 = hash3(xi, yi + 1, zi + 1);
        float c111 = hash3(xi + 1, yi + 1, zi + 1);
        float x00 = c000 + (c100 - c000) * ux;
        float x10 = c010 + (c110 - c010) * ux;
        float x01 = c001 + (c101 - c001) * ux;
        float x11 = c011 + (c111 - c011) * ux;
        float y0 = x00 + (x10 - x00) * uy;
        float y1 = x01 + (x11 - x01) * uy;
        return (y0 + (y1 - y0) * uz) * 2f - 1f;
    }

    private static float hash3(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 2147483647;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0x00ffffff) / 16777215f;
    }
}
