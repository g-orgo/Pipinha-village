package com.pipinha.skybound.voidfog;

import java.util.Random;

/** Shape of the smoke: round puffs rolled into curls by many small whirls. It repeats on the three axes. */
final class SmokeNoise {
    static final int SIZE = 128;
    /** Whirls per axis. */
    private static final int WHIRLS = 6;
    private static final float WHIRL_RADIUS = 0.19F;
    private static final float TURNS = 11.0F;

    private SmokeNoise() {
    }

    /** One byte per voxel, x first, then y, then z. Takes a moment: not for the render thread. */
    static byte[] bake() {
        Random random = new Random(20261226L);
        float[] puffs = new float[SIZE * SIZE * SIZE];
        addPuffs(puffs, 5, 0.74F, random);
        addPuffs(puffs, 10, 0.20F, random);
        addPuffs(puffs, 21, 0.06F, random);
        return normalize(roll(puffs, random));
    }

    /** Distance to the closest of the scattered points, turned upside down. */
    private static void addPuffs(float[] out, int cells, float weight, Random random) {
        float[] points = new float[cells * cells * cells * 3];
        for (int i = 0; i < points.length; i++) {
            points[i] = random.nextFloat();
        }
        for (int z = 0, index = 0; z < SIZE; z++) {
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++, index++) {
                    float px = (float) x * cells / SIZE;
                    float py = (float) y * cells / SIZE;
                    float pz = (float) z * cells / SIZE;
                    float closest = 4.0F;
                    for (int k = 0; k < 27; k++) {
                        int cx = (int) px + k % 3 - 1;
                        int cy = (int) py + k / 3 % 3 - 1;
                        int cz = (int) pz + k / 9 - 1;
                        int point = 3 * cell(cx, cy, cz, cells);
                        float dx = cx + points[point] - px;
                        float dy = cy + points[point + 1] - py;
                        float dz = cz + points[point + 2] - pz;
                        closest = Math.min(closest, dx * dx + dy * dy + dz * dz);
                    }
                    out[index] += weight * (1.0F - (float) Math.sqrt(closest));
                }
            }
        }
    }

    /** Reads the puffs from where each whirl took them. */
    private static float[] roll(float[] puffs, Random random) {
        int count = WHIRLS * WHIRLS * WHIRLS;
        float[] whirls = new float[count * 7];
        for (int i = 0; i < whirls.length; i += 7) {
            for (int axis = 0; axis < 3; axis++) {
                whirls[i + axis] = random.nextFloat();
            }
            // Mostly lying axes, so the curls stand up and are seen from the side.
            double around = random.nextDouble() * Math.PI * 2.0;
            double up = (random.nextDouble() - 0.5) * 0.9;
            double flat = Math.sqrt(1.0 - up * up);
            whirls[i + 3] = (float) (Math.cos(around) * flat);
            whirls[i + 4] = (float) up;
            whirls[i + 5] = (float) (Math.sin(around) * flat);
            whirls[i + 6] = (random.nextBoolean() ? 1.0F : -1.0F) * TURNS * (0.6F + 0.4F * random.nextFloat());
        }
        float[] out = new float[puffs.length];
        for (int z = 0, index = 0; z < SIZE; z++) {
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++, index++) {
                    float px = (float) x / SIZE;
                    float py = (float) y / SIZE;
                    float pz = (float) z / SIZE;
                    float mx = 0.0F;
                    float my = 0.0F;
                    float mz = 0.0F;
                    for (int k = 0; k < 27; k++) {
                        int cx = (int) (px * WHIRLS) + k % 3 - 1;
                        int cy = (int) (py * WHIRLS) + k / 3 % 3 - 1;
                        int cz = (int) (pz * WHIRLS) + k / 9 - 1;
                        int whirl = 7 * cell(cx, cy, cz, WHIRLS);
                        float dx = px - (cx + whirls[whirl]) / WHIRLS;
                        float dy = py - (cy + whirls[whirl + 1]) / WHIRLS;
                        float dz = pz - (cz + whirls[whirl + 2]) / WHIRLS;
                        float reach = 1.0F - (float) Math.sqrt(dx * dx + dy * dy + dz * dz) / WHIRL_RADIUS;
                        if (reach <= 0.0F) {
                            continue;
                        }
                        float ax = whirls[whirl + 3];
                        float ay = whirls[whirl + 4];
                        float az = whirls[whirl + 5];
                        double angle = whirls[whirl + 6] * reach * reach;
                        float sin = (float) Math.sin(angle);
                        float cos = (float) Math.cos(angle) - 1.0F;
                        float along = (ax * dx + ay * dy + az * dz) * -cos;
                        mx += dx * cos + (ay * dz - az * dy) * sin + ax * along;
                        my += dy * cos + (az * dx - ax * dz) * sin + ay * along;
                        mz += dz * cos + (ax * dy - ay * dx) * sin + az * along;
                    }
                    out[index] = sample(puffs, (px + mx) * SIZE, (py + my) * SIZE, (pz + mz) * SIZE);
                }
            }
        }
        return out;
    }

    private static float sample(float[] values, float x, float y, float z) {
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);
        int z0 = (int) Math.floor(z);
        float result = 0.0F;
        for (int k = 0; k < 8; k++) {
            int dx = k & 1;
            int dy = k >> 1 & 1;
            int dz = k >> 2;
            float weight = Math.abs(1 - dx - (x - x0)) * Math.abs(1 - dy - (y - y0)) * Math.abs(1 - dz - (z - z0));
            result += weight * values[cell(x0 + dx, y0 + dy, z0 + dz, SIZE)];
        }
        return result;
    }

    private static int cell(int x, int y, int z, int size) {
        return Math.floorMod(x, size) + size * (Math.floorMod(y, size) + size * Math.floorMod(z, size));
    }

    /** Mean at the middle of the byte and three deviations to each end: the shader counts on both. */
    private static byte[] normalize(float[] values) {
        double sum = 0.0;
        double squares = 0.0;
        for (float value : values) {
            sum += value;
            squares += value * value;
        }
        double mean = sum / values.length;
        double deviation = Math.sqrt(squares / values.length - mean * mean);
        byte[] bytes = new byte[values.length];
        for (int i = 0; i < bytes.length; i++) {
            double value = 0.5 + (values[i] - mean) / (6.0 * deviation);
            bytes[i] = (byte) Math.round(255.0 * Math.min(1.0, Math.max(0.0, value)));
        }
        return bytes;
    }
}
