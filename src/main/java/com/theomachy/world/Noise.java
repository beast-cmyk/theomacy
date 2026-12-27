package com.theomachy.world;

import net.minecraft.util.Mth;

/** Plain smooth noise, the same everywhere for the same numbers. */
final class Noise {
    static double hash(int x, int y, int z, int seed) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177 + seed * 974634777;
        h = (h ^ h >>> 13) * 1274126177;
        h ^= h >>> 16;
        return (h & 0x7fffffff) / (double) 0x7fffffff;
    }

    private static double ease(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    /** From 0 to 1. */
    static double flat(double x, double z, int seed) {
        int i = Mth.floor(x), k = Mth.floor(z);
        double u = ease(x - i), w = ease(z - k);
        return Mth.lerp(w, Mth.lerp(u, hash(i, 0, k, seed), hash(i + 1, 0, k, seed)), Mth.lerp(u, hash(i, 0, k + 1, seed), hash(i + 1, 0, k + 1, seed)));
    }

    static double solid(double x, double y, double z, int seed) {
        int i = Mth.floor(x), j = Mth.floor(y), k = Mth.floor(z);
        double u = ease(x - i), v = ease(y - j), w = ease(z - k);
        double a = Mth.lerp(u, hash(i, j, k, seed), hash(i + 1, j, k, seed)), b = Mth.lerp(u, hash(i, j + 1, k, seed), hash(i + 1, j + 1, k, seed));
        double c = Mth.lerp(u, hash(i, j, k + 1, seed), hash(i + 1, j, k + 1, seed)), d = Mth.lerp(u, hash(i, j + 1, k + 1, seed), hash(i + 1, j + 1, k + 1, seed));
        return Mth.lerp(w, Mth.lerp(v, a, b), Mth.lerp(v, c, d));
    }

    /** Hills on hills, from 0 to 1. */
    static double hills(double x, double z, int octaves, int seed) {
        double n = 0, a = 0.5, all = 0;
        for (int i = 0; i < octaves; i++) {
            n += flat(x, z, seed + i * 31) * a;
            all += a;
            a *= 0.5;
            x *= 2.03;
            z *= 2.03;
        }
        return n / all;
    }

    private Noise() {
    }
}
