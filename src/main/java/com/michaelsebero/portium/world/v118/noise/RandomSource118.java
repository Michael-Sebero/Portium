package com.michaelsebero.portium.world.v118.noise;

/** 1.18's RandomSource: the random number source of its world generation. */
public interface RandomSource118 {

    RandomSource118 fork();

    PositionalRandom forkPositional();

    void setSeed(long seed);

    int nextInt();

    int nextInt(int bound);

    default int nextIntBetweenInclusive(int min, int max) {
        return this.nextInt(max - min + 1) + min;
    }

    long nextLong();

    boolean nextBoolean();

    float nextFloat();

    double nextDouble();

    double nextGaussian();

    default void consumeCount(int count) {
        for (int i = 0; i < count; ++i) this.nextInt();
    }
}
