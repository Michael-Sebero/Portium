package com.michaelsebero.portium.world.v118.terrain;

import com.michaelsebero.portium.world.v118.noise.BlendedNoise118;
import com.michaelsebero.portium.world.v118.noise.Mth118;
import com.michaelsebero.portium.world.v118.noise.NormalNoise118;

/**
 * 1.18.2's DensityFunction, without the codecs: a function of a block position. The caching markers of 1.18
 * (flat_cache, cache_2d, cache_once) cache by position; interpolated() reads the chunk's cell-corner values while a
 * {@link NoiseChunk118} fills blocks, as 1.18's NoiseChunk does. Blending and the beardifier are not ported (1.18 uses
 * them for old chunks next to new ones and for structure terrain adaptation), so blend_alpha is 1 and offset 0.
 */
public abstract class DensityFunction118 {

    /** A block position being sampled; {@code chunk} is set while a NoiseChunk interpolates. */
    public static final class Context {
        public int x;
        public int y;
        public int z;
        public NoiseChunk118 chunk;

        public Context() {}

        public Context(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public Context set(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
            return this;
        }
    }

    public abstract double compute(Context c);

    public abstract double minValue();

    public abstract double maxValue();

    public final double compute(int x, int y, int z) {
        return this.compute(new Context(x, y, z));
    }

    // ---- the DensityFunction defaults

    public DensityFunction118 clamp(double min, double max) {
        return new Clamp(this, min, max);
    }

    public DensityFunction118 abs() {
        return Mapped.create(Mapped.ABS, this);
    }

    public DensityFunction118 square() {
        return Mapped.create(Mapped.SQUARE, this);
    }

    public DensityFunction118 cube() {
        return Mapped.create(Mapped.CUBE, this);
    }

    public DensityFunction118 halfNegative() {
        return Mapped.create(Mapped.HALF_NEGATIVE, this);
    }

    public DensityFunction118 quarterNegative() {
        return Mapped.create(Mapped.QUARTER_NEGATIVE, this);
    }

    public DensityFunction118 squeeze() {
        return Mapped.create(Mapped.SQUEEZE, this);
    }

    // ---- DensityFunctions' factories

    public static DensityFunction118 constant(double value) {
        return new Constant(value);
    }

    public static final DensityFunction118 ZERO = new Constant(0.0D);

    public static DensityFunction118 add(DensityFunction118 a, DensityFunction118 b) {
        return Ap2.create(Ap2.ADD, a, b);
    }

    public static DensityFunction118 mul(DensityFunction118 a, DensityFunction118 b) {
        return Ap2.create(Ap2.MUL, a, b);
    }

    public static DensityFunction118 min(DensityFunction118 a, DensityFunction118 b) {
        return Ap2.create(Ap2.MIN, a, b);
    }

    public static DensityFunction118 max(DensityFunction118 a, DensityFunction118 b) {
        return Ap2.create(Ap2.MAX, a, b);
    }

    public static DensityFunction118 yClampedGradient(int fromY, int toY, double fromValue, double toValue) {
        return new YClampedGradient(fromY, toY, fromValue, toValue);
    }

    public static DensityFunction118 rangeChoice(DensityFunction118 input, double minInclusive, double maxExclusive, DensityFunction118 inRange, DensityFunction118 outOfRange) {
        return new RangeChoice(input, minInclusive, maxExclusive, inRange, outOfRange);
    }

    public static DensityFunction118 noise(NormalNoise118 noise, double xzScale, double yScale) {
        return new Noise(noise, xzScale, yScale);
    }

    /** 1.18's mappedNoise: the noise mapped from [-1, 1] to [from, to]. */
    public static DensityFunction118 mappedNoise(NormalNoise118 noise, double xzScale, double yScale, double from, double to) {
        double mid = (from + to) * 0.5D;
        double half = (to - from) * 0.5D;
        return add(constant(mid), mul(constant(half), new Noise(noise, xzScale, yScale)));
    }

    public static DensityFunction118 shiftedNoise2d(DensityFunction118 shiftX, DensityFunction118 shiftZ, double xzScale, NormalNoise118 noise) {
        return new ShiftedNoise(shiftX, ZERO, shiftZ, xzScale, 0.0D, noise);
    }

    public static DensityFunction118 flatCache(DensityFunction118 f) {
        return new FlatCache(f);
    }

    public static DensityFunction118 cache2d(DensityFunction118 f) {
        return new Cache2D(f);
    }

    public static DensityFunction118 cacheOnce(DensityFunction118 f) {
        return new CacheOnce(f);
    }

    // ---- the function types

    static final class Constant extends DensityFunction118 {
        final double value;

        Constant(double value) {
            this.value = value;
        }

        @Override
        public double compute(Context c) {
            return this.value;
        }

        @Override
        public double minValue() {
            return this.value;
        }

        @Override
        public double maxValue() {
            return this.value;
        }
    }

    static final class YClampedGradient extends DensityFunction118 {
        private final int fromY;
        private final int toY;
        private final double fromValue;
        private final double toValue;

        YClampedGradient(int fromY, int toY, double fromValue, double toValue) {
            this.fromY = fromY;
            this.toY = toY;
            this.fromValue = fromValue;
            this.toValue = toValue;
        }

        @Override
        public double compute(Context c) {
            return Mth118.clampedMap(c.y, this.fromY, this.toY, this.fromValue, this.toValue);
        }

        @Override
        public double minValue() {
            return Math.min(this.fromValue, this.toValue);
        }

        @Override
        public double maxValue() {
            return Math.max(this.fromValue, this.toValue);
        }
    }

    static final class Noise extends DensityFunction118 {
        private final NormalNoise118 noise;
        private final double xzScale;
        private final double yScale;

        Noise(NormalNoise118 noise, double xzScale, double yScale) {
            this.noise = noise;
            this.xzScale = xzScale;
            this.yScale = yScale;
        }

        @Override
        public double compute(Context c) {
            return this.noise.getValue(c.x * this.xzScale, c.y * this.yScale, c.z * this.xzScale);
        }

        @Override
        public double minValue() {
            return -this.maxValue();
        }

        @Override
        public double maxValue() {
            return this.noise.maxValue();
        }
    }

    /** shift_a (x, 0, z), shift_b (z, x, 0) and shift (x, y, z): an offset noise at a quarter of the scale, times 4. */
    public static final class Shift extends DensityFunction118 {
        public static final int A = 0;
        public static final int B = 1;
        public static final int XYZ = 2;
        private final NormalNoise118 noise;
        private final int kind;

        public Shift(NormalNoise118 noise, int kind) {
            this.noise = noise;
            this.kind = kind;
        }

        @Override
        public double compute(Context c) {
            switch (this.kind) {
                case A:
                    return this.noise.getValue(c.x * 0.25D, 0.0D, c.z * 0.25D) * 4.0D;
                case B:
                    return this.noise.getValue(c.z * 0.25D, c.x * 0.25D, 0.0D) * 4.0D;
                default:
                    return this.noise.getValue(c.x * 0.25D, c.y * 0.25D, c.z * 0.25D) * 4.0D;
            }
        }

        @Override
        public double minValue() {
            return -this.maxValue();
        }

        @Override
        public double maxValue() {
            return this.noise.maxValue() * 4.0D;
        }
    }

    static final class ShiftedNoise extends DensityFunction118 {
        private final DensityFunction118 shiftX;
        private final DensityFunction118 shiftY;
        private final DensityFunction118 shiftZ;
        private final double xzScale;
        private final double yScale;
        private final NormalNoise118 noise;

        ShiftedNoise(DensityFunction118 shiftX, DensityFunction118 shiftY, DensityFunction118 shiftZ, double xzScale, double yScale, NormalNoise118 noise) {
            this.shiftX = shiftX;
            this.shiftY = shiftY;
            this.shiftZ = shiftZ;
            this.xzScale = xzScale;
            this.yScale = yScale;
            this.noise = noise;
        }

        @Override
        public double compute(Context c) {
            double x = c.x * this.xzScale + this.shiftX.compute(c);
            double y = c.y * this.yScale + this.shiftY.compute(c);
            double z = c.z * this.xzScale + this.shiftZ.compute(c);
            return this.noise.getValue(x, y, z);
        }

        @Override
        public double minValue() {
            return -this.maxValue();
        }

        @Override
        public double maxValue() {
            return this.noise.maxValue();
        }
    }

    /** weird_scaled_sampler: noise sampled at a scale picked from the input (the spaghetti caves' rarity). */
    public static final class WeirdScaledSampler extends DensityFunction118 {
        public static final int TYPE1 = 1;
        public static final int TYPE2 = 2;
        private final DensityFunction118 input;
        private final NormalNoise118 noise;
        private final int type;

        public WeirdScaledSampler(DensityFunction118 input, NormalNoise118 noise, int type) {
            this.input = input;
            this.noise = noise;
            this.type = type;
        }

        @Override
        public double compute(Context c) {
            double v = this.input.compute(c);
            double rarity = this.type == TYPE1 ? spaghettiRarity3D(v) : spaghettiRarity2D(v);
            return rarity * Math.abs(this.noise.getValue(c.x / rarity, c.y / rarity, c.z / rarity));
        }

        static double spaghettiRarity2D(double v) {
            if (v < -0.75D) return 0.5D;
            if (v < -0.5D) return 0.75D;
            if (v < 0.5D) return 1.0D;
            return v < 0.75D ? 2.0D : 3.0D;
        }

        static double spaghettiRarity3D(double v) {
            if (v < -0.5D) return 0.75D;
            if (v < 0.0D) return 1.0D;
            return v < 0.5D ? 1.5D : 2.0D;
        }

        @Override
        public double minValue() {
            return 0.0D;
        }

        @Override
        public double maxValue() {
            return (this.type == TYPE1 ? 2.0D : 3.0D) * this.noise.maxValue();
        }
    }

    static final class RangeChoice extends DensityFunction118 {
        private final DensityFunction118 input;
        private final double minInclusive;
        private final double maxExclusive;
        private final DensityFunction118 inRange;
        private final DensityFunction118 outOfRange;

        RangeChoice(DensityFunction118 input, double minInclusive, double maxExclusive, DensityFunction118 inRange, DensityFunction118 outOfRange) {
            this.input = input;
            this.minInclusive = minInclusive;
            this.maxExclusive = maxExclusive;
            this.inRange = inRange;
            this.outOfRange = outOfRange;
        }

        @Override
        public double compute(Context c) {
            double v = this.input.compute(c);
            return v >= this.minInclusive && v < this.maxExclusive ? this.inRange.compute(c) : this.outOfRange.compute(c);
        }

        @Override
        public double minValue() {
            return Math.min(this.inRange.minValue(), this.outOfRange.minValue());
        }

        @Override
        public double maxValue() {
            return Math.max(this.inRange.maxValue(), this.outOfRange.maxValue());
        }
    }

    static final class Ap2 extends DensityFunction118 {
        static final int ADD = 0;
        static final int MUL = 1;
        static final int MIN = 2;
        static final int MAX = 3;
        private final int type;
        private final DensityFunction118 a;
        private final DensityFunction118 b;
        private final double minValue;
        private final double maxValue;

        private Ap2(int type, DensityFunction118 a, DensityFunction118 b, double minValue, double maxValue) {
            this.type = type;
            this.a = a;
            this.b = b;
            this.minValue = minValue;
            this.maxValue = maxValue;
        }

        static DensityFunction118 create(int type, DensityFunction118 a, DensityFunction118 b) {
            double aMin = a.minValue();
            double bMin = b.minValue();
            double aMax = a.maxValue();
            double bMax = b.maxValue();
            double min;
            double max;
            switch (type) {
                case ADD:
                    min = aMin + bMin;
                    max = aMax + bMax;
                    break;
                case MAX:
                    min = Math.max(aMin, bMin);
                    max = Math.max(aMax, bMax);
                    break;
                case MIN:
                    min = Math.min(aMin, bMin);
                    max = Math.min(aMax, bMax);
                    break;
                default:
                    min = aMin > 0.0D && bMin > 0.0D ? aMin * bMin : (aMax < 0.0D && bMax < 0.0D ? aMax * bMax : Math.min(aMin * bMax, aMax * bMin));
                    max = aMin > 0.0D && bMin > 0.0D ? aMax * bMax : (aMax < 0.0D && bMax < 0.0D ? aMin * bMin : Math.max(aMin * bMin, aMax * bMax));
                    break;
            }
            return new Ap2(type, a, b, min, max);
        }

        @Override
        public double compute(Context c) {
            double v = this.a.compute(c);
            switch (this.type) {
                case ADD:
                    return v + this.b.compute(c);
                case MAX:
                    return v > this.b.maxValue() ? v : Math.max(v, this.b.compute(c));
                case MIN:
                    return v < this.b.minValue() ? v : Math.min(v, this.b.compute(c));
                default:
                    return v == 0.0D ? 0.0D : v * this.b.compute(c);
            }
        }

        @Override
        public double minValue() {
            return this.minValue;
        }

        @Override
        public double maxValue() {
            return this.maxValue;
        }
    }

    static final class Mapped extends DensityFunction118 {
        static final int ABS = 0;
        static final int SQUARE = 1;
        static final int CUBE = 2;
        static final int HALF_NEGATIVE = 3;
        static final int QUARTER_NEGATIVE = 4;
        static final int SQUEEZE = 5;
        private final int type;
        private final DensityFunction118 input;
        private final double minValue;
        private final double maxValue;

        private Mapped(int type, DensityFunction118 input, double minValue, double maxValue) {
            this.type = type;
            this.input = input;
            this.minValue = minValue;
            this.maxValue = maxValue;
        }

        static Mapped create(int type, DensityFunction118 input) {
            double min = input.minValue();
            double tMin = transform(type, min);
            double tMax = transform(type, input.maxValue());
            return type != ABS && type != SQUARE ? new Mapped(type, input, tMin, tMax) : new Mapped(type, input, Math.max(0.0D, min), Math.max(tMin, tMax));
        }

        static double transform(int type, double v) {
            switch (type) {
                case ABS:
                    return Math.abs(v);
                case SQUARE:
                    return v * v;
                case CUBE:
                    return v * v * v;
                case HALF_NEGATIVE:
                    return v > 0.0D ? v : v * 0.5D;
                case QUARTER_NEGATIVE:
                    return v > 0.0D ? v : v * 0.25D;
                default:
                    double d = Mth118.clamp(v, -1.0D, 1.0D);
                    return d / 2.0D - d * d * d / 24.0D;
            }
        }

        @Override
        public double compute(Context c) {
            return transform(this.type, this.input.compute(c));
        }

        @Override
        public double minValue() {
            return this.minValue;
        }

        @Override
        public double maxValue() {
            return this.maxValue;
        }
    }

    static final class Clamp extends DensityFunction118 {
        private final DensityFunction118 input;
        private final double min;
        private final double max;

        Clamp(DensityFunction118 input, double min, double max) {
            this.input = input;
            this.min = min;
            this.max = max;
        }

        @Override
        public double compute(Context c) {
            return Mth118.clamp(this.input.compute(c), this.min, this.max);
        }

        @Override
        public double minValue() {
            return this.min;
        }

        @Override
        public double maxValue() {
            return this.max;
        }
    }

    /** The overworld's slide: towards -0.078125 over the top 2 cells (below the top 8) and 0.1171875 over the bottom 3. */
    static final class Slide extends DensityFunction118 {
        private final DensityFunction118 input;

        Slide(DensityFunction118 input) {
            this.input = input;
        }

        @Override
        public double compute(Context c) {
            return applySlide(this.input.compute(c), c.y);
        }

        static double applySlide(double density, double y) {
            // NoiseRouterData.applySlide with the overworld's NoiseSettings: cells 8 high, min cell -8, 48 cells.
            double cell = (double) ((int) y / 8 - -8);
            density = slide(-0.078125D, 2, 8, density, 48.0D - cell);
            return slide(0.1171875D, 3, 0, density, cell);
        }

        private static double slide(double target, int size, int offset, double density, double position) {
            if (size <= 0) return density;
            return Mth118.clampedLerp(target, density, (position - offset) / size);
        }

        @Override
        public double minValue() {
            return Math.min(this.input.minValue(), Math.min(0.1171875D, -0.078125D));
        }

        @Override
        public double maxValue() {
            return Math.max(this.input.maxValue(), Math.max(0.1171875D, -0.078125D));
        }
    }

    /** terrain_shaper_spline: offset, factor or jaggedness of the terrain shaper, clamped. */
    static final class TerrainShaperSpline extends DensityFunction118 {
        static final int OFFSET = 0;
        static final int FACTOR = 1;
        static final int JAGGEDNESS = 2;
        private final DensityFunction118 continentalness;
        private final DensityFunction118 erosion;
        private final DensityFunction118 weirdness;
        private final int type;
        private final double minValue;
        private final double maxValue;

        TerrainShaperSpline(DensityFunction118 continentalness, DensityFunction118 erosion, DensityFunction118 weirdness, int type, double minValue, double maxValue) {
            this.continentalness = continentalness;
            this.erosion = erosion;
            this.weirdness = weirdness;
            this.type = type;
            this.minValue = minValue;
            this.maxValue = maxValue;
        }

        @Override
        public double compute(Context c) {
            float[] point = TerrainShaper118.makePoint((float) this.continentalness.compute(c), (float) this.erosion.compute(c), (float) this.weirdness.compute(c));
            TerrainShaper118 shaper = TerrainShaper118.OVERWORLD;
            float v = this.type == OFFSET ? shaper.offset(point) : this.type == FACTOR ? shaper.factor(point) : shaper.jaggedness(point);
            return Mth118.clamp((double) v, this.minValue, this.maxValue);
        }

        @Override
        public double minValue() {
            return this.minValue;
        }

        @Override
        public double maxValue() {
            return this.maxValue;
        }
    }

    static final class Blended extends DensityFunction118 {
        private final BlendedNoise118 noise;

        Blended(BlendedNoise118 noise) {
            this.noise = noise;
        }

        @Override
        public double compute(Context c) {
            return this.noise.compute(c.x, c.y, c.z);
        }

        @Override
        public double minValue() {
            return -this.noise.maxValue();
        }

        @Override
        public double maxValue() {
            return this.noise.maxValue();
        }
    }

    // ---- the markers

    /** Wraps a function; min and max are the wrapped function's. */
    abstract static class Wrapper extends DensityFunction118 {
        final DensityFunction118 wrapped;

        Wrapper(DensityFunction118 wrapped) {
            this.wrapped = wrapped;
        }

        @Override
        public double minValue() {
            return this.wrapped.minValue();
        }

        @Override
        public double maxValue() {
            return this.wrapped.maxValue();
        }
    }

    /** A value with the position it is for, published whole so the caches need no locks. */
    private static final class Entry {
        final long key;
        final int y;
        final double value;

        Entry(long key, int y, double value) {
            this.key = key;
            this.y = y;
            this.value = value;
        }
    }

    private static int slot(long key, int y) {
        long h = key * -7046029254386353131L + y * 31L;
        return (int) (h ^ h >>> 32) & 1023;
    }

    private static long xz(int x, int z) {
        return (long) x & 4294967295L | ((long) z & 4294967295L) << 32;
    }

    /** flat_cache: the value at the quart position's corner, y 0, as 1.18's NoiseChunk fills it. */
    static final class FlatCache extends Wrapper {
        private final Entry[] cache = new Entry[1024];

        FlatCache(DensityFunction118 wrapped) {
            super(wrapped);
        }

        @Override
        public double compute(Context c) {
            int qx = c.x >> 2 << 2;
            int qz = c.z >> 2 << 2;
            long key = xz(qx, qz);
            int slot = slot(key, 0);
            Entry e = this.cache[slot];
            if (e != null && e.key == key) return e.value;
            double v = this.wrapped.compute(new Context(qx, 0, qz));
            this.cache[slot] = new Entry(key, 0, v);
            return v;
        }
    }

    static final class Cache2D extends Wrapper {
        private final Entry[] cache = new Entry[1024];

        Cache2D(DensityFunction118 wrapped) {
            super(wrapped);
        }

        @Override
        public double compute(Context c) {
            long key = xz(c.x, c.z);
            int slot = slot(key, 0);
            Entry e = this.cache[slot];
            if (e != null && e.key == key) return e.value;
            double v = this.wrapped.compute(c);
            this.cache[slot] = new Entry(key, 0, v);
            return v;
        }
    }

    static final class CacheOnce extends Wrapper {
        private final Entry[] cache = new Entry[1024];

        CacheOnce(DensityFunction118 wrapped) {
            super(wrapped);
        }

        @Override
        public double compute(Context c) {
            long key = xz(c.x, c.z);
            int slot = slot(key, c.y);
            Entry e = this.cache[slot];
            if (e != null && e.key == key && e.y == c.y) return e.value;
            double v = this.wrapped.compute(c);
            this.cache[slot] = new Entry(key, c.y, v);
            return v;
        }
    }

    /** interpolated: trilinear between the cell's corners while a NoiseChunk fills blocks; otherwise the function itself. */
    public static final class Interpolated extends Wrapper {
        final int index;

        Interpolated(DensityFunction118 wrapped, int index) {
            super(wrapped);
            this.index = index;
        }

        @Override
        public double compute(Context c) {
            NoiseChunk118 chunk = c.chunk;
            if (chunk != null && chunk.interpolating) return chunk.interpolated(this.index);
            return this.wrapped.compute(c);
        }

        public DensityFunction118 wrapped() {
            return this.wrapped;
        }
    }
}
