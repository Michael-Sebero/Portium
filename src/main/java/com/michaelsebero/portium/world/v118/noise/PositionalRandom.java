package com.michaelsebero.portium.world.v118.noise;

/** 1.18's PositionalRandomFactory: a random source per block position or per name. */
public interface PositionalRandom {

    RandomSource118 at(int x, int y, int z);

    RandomSource118 fromHashOf(String name);
}
