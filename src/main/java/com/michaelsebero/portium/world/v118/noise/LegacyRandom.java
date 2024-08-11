package com.michaelsebero.portium.world.v118.noise;

/** 1.18's LegacyRandomSource: java.util.Random's generator, with 1.18's nextInt/nextDouble/positional forks. */
public final class LegacyRandom implements RandomSource118 {

    private long seed;
    private double nextNextGaussian;
    private boolean haveNextNextGaussian;

    public LegacyRandom(long seed) {
        this.setSeed(seed);
    }

    @Override
    public void setSeed(long seed) {
        this.seed = (seed ^ 25214903917L) & 281474976710655L;
        this.haveNextNextGaussian = false;
    }

    public int next(int bits) {
        this.seed = this.seed * 25214903917L + 11L & 281474976710655L;
        return (int) (this.seed >> 48 - bits);
    }

    @Override
    public RandomSource118 fork() {
        return new LegacyRandom(this.nextLong());
    }

    @Override
    public PositionalRandom forkPositional() {
        final long base = this.nextLong();
        return new PositionalRandom() {
            @Override
            public RandomSource118 at(int x, int y, int z) {
                return new LegacyRandom(Mth118.getSeed(x, y, z) ^ base);
            }

            @Override
            public RandomSource118 fromHashOf(String name) {
                return new LegacyRandom((long) name.hashCode() ^ base);
            }
        };
    }

    @Override
    public int nextInt() {
        return this.next(32);
    }

    @Override
    public int nextInt(int bound) {
        if (bound <= 0) throw new IllegalArgumentException("Bound must be positive");
        if ((bound & bound - 1) == 0) return (int) ((long) bound * (long) this.next(31) >> 31);
        int bits;
        int value;
        do {
            bits = this.next(31);
            value = bits % bound;
        } while (bits - value + (bound - 1) < 0);
        return value;
    }

    @Override
    public long nextLong() {
        int hi = this.next(32);
        int lo = this.next(32);
        return ((long) hi << 32) + (long) lo;
    }

    @Override
    public boolean nextBoolean() {
        return this.next(1) != 0;
    }

    @Override
    public float nextFloat() {
        return (float) this.next(24) * 5.9604645E-8F;
    }

    @Override
    public double nextDouble() {
        int hi = this.next(26);
        int lo = this.next(27);
        return (double) (((long) hi << 27) + (long) lo) * (double) 1.110223E-16F;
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
}
