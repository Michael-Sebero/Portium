package com.michaelsebero.portium.world.v118.noise;

import com.google.common.hash.Hashing;
import com.google.common.primitives.Longs;

import java.nio.charset.StandardCharsets;

/** 1.18's XoroshiroRandomSource (Xoroshiro128++), the random source of its world generation. */
public final class XoroshiroRandom implements RandomSource118 {

    private long seedLo;
    private long seedHi;
    private double nextNextGaussian;
    private boolean haveNextNextGaussian;

    public XoroshiroRandom(long seed) {
        this.setSeed(seed);
    }

    public XoroshiroRandom(long seedLo, long seedHi) {
        this.init(seedLo, seedHi);
    }

    private void init(long lo, long hi) {
        this.seedLo = lo;
        this.seedHi = hi;
        if ((this.seedLo | this.seedHi) == 0L) {
            this.seedLo = RandomSupport118.GOLDEN_RATIO_64;
            this.seedHi = RandomSupport118.SILVER_RATIO_64;
        }
    }

    @Override
    public void setSeed(long seed) {
        long[] seed128 = RandomSupport118.upgradeSeedTo128bit(seed);
        this.init(seed128[0], seed128[1]);
        this.haveNextNextGaussian = false;
    }

    @Override
    public long nextLong() {
        long lo = this.seedLo;
        long hi = this.seedHi;
        long result = Long.rotateLeft(lo + hi, 17) + lo;
        hi ^= lo;
        this.seedLo = Long.rotateLeft(lo, 49) ^ hi ^ hi << 21;
        this.seedHi = Long.rotateLeft(hi, 28);
        return result;
    }

    @Override
    public RandomSource118 fork() {
        return new XoroshiroRandom(this.nextLong(), this.nextLong());
    }

    @Override
    public PositionalRandom forkPositional() {
        return new Positional(this.nextLong(), this.nextLong());
    }

    @Override
    public int nextInt() {
        return (int) this.nextLong();
    }

    @Override
    public int nextInt(int bound) {
        if (bound <= 0) throw new IllegalArgumentException("Bound must be positive");
        long r = Integer.toUnsignedLong(this.nextInt());
        long m = r * (long) bound;
        long low = m & 4294967295L;
        if (low < (long) bound) {
            for (int threshold = Integer.remainderUnsigned(~bound + 1, bound); low < (long) threshold; low = m & 4294967295L) {
                r = Integer.toUnsignedLong(this.nextInt());
                m = r * (long) bound;
            }
        }
        return (int) (m >> 32);
    }

    @Override
    public boolean nextBoolean() {
        return (this.nextLong() & 1L) != 0L;
    }

    @Override
    public float nextFloat() {
        return (float) this.nextBits(24) * 5.9604645E-8F;
    }

    @Override
    public double nextDouble() {
        return (double) this.nextBits(53) * (double) 1.110223E-16F;
    }

    @Override
    public double nextGaussian() {
        if (this.haveNextNextGaussian) {
            this.haveNextNextGaussian = false;
            return this.nextNextGaussian;
        }
        while (true) {
            double a = 2.0D * this.nextDouble() - 1.0D;
            double b = 2.0D * this.nextDouble() - 1.0D;
            double s = a * a + b * b;
            if (s < 1.0D && s != 0.0D) {
                double m = Math.sqrt(-2.0D * Math.log(s) / s);
                this.nextNextGaussian = b * m;
                this.haveNextNextGaussian = true;
                return a * m;
            }
        }
    }

    @Override
    public void consumeCount(int count) {
        for (int i = 0; i < count; ++i) this.nextLong();
    }

    private long nextBits(int bits) {
        return this.nextLong() >>> 64 - bits;
    }

    /** 1.18's XoroshiroPositionalRandomFactory. */
    public static final class Positional implements PositionalRandom {

        private final long seedLo;
        private final long seedHi;

        public Positional(long seedLo, long seedHi) {
            this.seedLo = seedLo;
            this.seedHi = seedHi;
        }

        @Override
        public RandomSource118 at(int x, int y, int z) {
            return new XoroshiroRandom(Mth118.getSeed(x, y, z) ^ this.seedLo, this.seedHi);
        }

        @Override
        @SuppressWarnings("deprecation")
        public RandomSource118 fromHashOf(String name) {
            byte[] b = Hashing.md5().hashString(name, StandardCharsets.UTF_8).asBytes();
            long lo = Longs.fromBytes(b[0], b[1], b[2], b[3], b[4], b[5], b[6], b[7]);
            long hi = Longs.fromBytes(b[8], b[9], b[10], b[11], b[12], b[13], b[14], b[15]);
            return new XoroshiroRandom(lo ^ this.seedLo, hi ^ this.seedHi);
        }
    }
}
