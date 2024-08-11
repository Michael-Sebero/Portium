package com.michaelsebero.portium.world.v118.noise;

/** The parts of 1.18's Mth its world generation uses, as 1.18 has them. */
public final class Mth118 {

    public static int floor(double value) {
        int i = (int) value;
        return value < i ? i - 1 : i;
    }

    public static long lfloor(double value) {
        long i = (long) value;
        return value < i ? i - 1L : i;
    }

    public static long getSeed(int x, int y, int z) {
        long i = (long) (x * 3129871) ^ (long) z * 116129781L ^ (long) y;
        i = i * i * 42317861L + i * 11L;
        return i >> 16;
    }

    public static double lerp(double delta, double start, double end) {
        return start + delta * (end - start);
    }

    public static float lerp(float delta, float start, float end) {
        return start + delta * (end - start);
    }

    public static double lerp2(double dx, double dy, double v00, double v10, double v01, double v11) {
        return lerp(dy, lerp(dx, v00, v10), lerp(dx, v01, v11));
    }

    public static double lerp3(double dx, double dy, double dz, double v000, double v100, double v010, double v110, double v001, double v101, double v011, double v111) {
        return lerp(dz, lerp2(dx, dy, v000, v100, v010, v110), lerp2(dx, dy, v001, v101, v011, v111));
    }

    public static double smoothstep(double t) {
        return t * t * t * (t * (t * 6.0D - 15.0D) + 10.0D);
    }

    public static double clampedLerp(double start, double end, double delta) {
        if (delta < 0.0D) return start;
        return delta > 1.0D ? end : lerp(delta, start, end);
    }

    public static double inverseLerp(double value, double start, double end) {
        return (value - start) / (end - start);
    }

    public static float inverseLerp(float value, float start, float end) {
        return (value - start) / (end - start);
    }

    public static double clampedMap(double value, double fromStart, double fromEnd, double toStart, double toEnd) {
        return clampedLerp(toStart, toEnd, inverseLerp(value, fromStart, fromEnd));
    }

    public static double map(double value, double fromStart, double fromEnd, double toStart, double toEnd) {
        return lerp(inverseLerp(value, fromStart, fromEnd), toStart, toEnd);
    }

    public static double clamp(double value, double min, double max) {
        return value < min ? min : Math.min(value, max);
    }

    public static float clamp(float value, float min, float max) {
        return value < min ? min : Math.min(value, max);
    }

    public static int clamp(int value, int min, int max) {
        return value < min ? min : Math.min(value, max);
    }

    public static double square(double value) {
        return value * value;
    }

    public static int quantize(double value, int step) {
        return floor(value / step) * step;
    }

    private Mth118() {}
}
