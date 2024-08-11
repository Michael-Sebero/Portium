package com.michaelsebero.portium.world.v118.noise;

import java.util.SortedSet;
import java.util.TreeSet;

/** 1.18's PerlinNoise: octaves of improved noise, seeded per octave by name ("octave_N") or (legacy) in sequence. */
public final class PerlinNoise118 {

    private final ImprovedNoise118[] noiseLevels;
    private final int firstOctave;
    private final double[] amplitudes;
    private final double lowestFreqValueFactor;
    private final double lowestFreqInputFactor;
    private final double maxValue;

    /** The legacy (sequentially seeded) form BlendedNoise uses, for octaves {@code from..to}. */
    public static PerlinNoise118 createLegacyForBlendedNoise(RandomSource118 random, int from, int to) {
        SortedSet<Integer> octaves = new TreeSet<>();
        for (int i = from; i <= to; i++) octaves.add(i);
        int first = -octaves.first();
        int last = octaves.last();
        double[] amplitudes = new double[first + last + 1];
        for (int octave : octaves) amplitudes[octave + first] = 1.0D;
        return new PerlinNoise118(random, -first, amplitudes, false);
    }

    public static PerlinNoise118 create(RandomSource118 random, int firstOctave, double[] amplitudes) {
        return new PerlinNoise118(random, firstOctave, amplitudes, true);
    }

    private PerlinNoise118(RandomSource118 random, int firstOctave, double[] amplitudes, boolean positional) {
        this.firstOctave = firstOctave;
        this.amplitudes = amplitudes;
        int count = amplitudes.length;
        int j = -firstOctave;
        this.noiseLevels = new ImprovedNoise118[count];
        if (positional) {
            PositionalRandom factory = random.forkPositional();
            for (int k = 0; k < count; ++k) {
                if (amplitudes[k] != 0.0D) this.noiseLevels[k] = new ImprovedNoise118(factory.fromHashOf("octave_" + (firstOctave + k)));
            }
        } else {
            ImprovedNoise118 zeroth = new ImprovedNoise118(random);
            if (j >= 0 && j < count && amplitudes[j] != 0.0D) this.noiseLevels[j] = zeroth;
            for (int i = j - 1; i >= 0; --i) {
                if (i < count && amplitudes[i] != 0.0D) this.noiseLevels[i] = new ImprovedNoise118(random);
                else random.consumeCount(262);
            }
            if (j < count - 1) throw new IllegalArgumentException("Positive octaves are temporarily disabled");
        }
        this.lowestFreqInputFactor = Math.pow(2.0D, (double) (-j));
        this.lowestFreqValueFactor = Math.pow(2.0D, (double) (count - 1)) / (Math.pow(2.0D, (double) count) - 1.0D);
        this.maxValue = this.edgeValue(2.0D);
    }

    public double maxValue() {
        return this.maxValue;
    }

    public double getValue(double x, double y, double z) {
        double value = 0.0D;
        double input = this.lowestFreqInputFactor;
        double factor = this.lowestFreqValueFactor;
        for (int i = 0; i < this.noiseLevels.length; ++i) {
            ImprovedNoise118 noise = this.noiseLevels[i];
            if (noise != null) value += this.amplitudes[i] * noise.noise(wrap(x * input), wrap(y * input), wrap(z * input), 0.0D, 0.0D) * factor;
            input *= 2.0D;
            factor /= 2.0D;
        }
        return value;
    }

    public double maxBrokenValue(double yScale) {
        return this.edgeValue(yScale + 2.0D);
    }

    private double edgeValue(double edge) {
        double value = 0.0D;
        double factor = this.lowestFreqValueFactor;
        for (int i = 0; i < this.noiseLevels.length; ++i) {
            if (this.noiseLevels[i] != null) value += this.amplitudes[i] * edge * factor;
            factor /= 2.0D;
        }
        return value;
    }

    public ImprovedNoise118 getOctaveNoise(int octave) {
        return this.noiseLevels[this.noiseLevels.length - 1 - octave];
    }

    public static double wrap(double value) {
        return value - (double) Mth118.lfloor(value / 3.3554432E7D + 0.5D) * 3.3554432E7D;
    }
}
