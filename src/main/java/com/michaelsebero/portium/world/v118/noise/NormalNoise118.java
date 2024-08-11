package com.michaelsebero.portium.world.v118.noise;

/** 1.18's NormalNoise: two Perlin noises, the second at a slightly higher frequency, scaled to a deviation of 1/3. */
public final class NormalNoise118 {

    private static final double INPUT_FACTOR = 1.0181268882175227D;
    private final double valueFactor;
    private final PerlinNoise118 first;
    private final PerlinNoise118 second;
    private final double maxValue;

    /** Noise parameters: the first octave and the octaves' amplitudes (1.18's NoiseParameters). */
    public static final class Parameters {
        public final int firstOctave;
        public final double[] amplitudes;

        public Parameters(int firstOctave, double... amplitudes) {
            this.firstOctave = firstOctave;
            this.amplitudes = amplitudes;
        }
    }

    public static NormalNoise118 create(RandomSource118 random, Parameters parameters) {
        return new NormalNoise118(random, parameters);
    }

    private NormalNoise118(RandomSource118 random, Parameters parameters) {
        this.first = PerlinNoise118.create(random, parameters.firstOctave, parameters.amplitudes);
        this.second = PerlinNoise118.create(random, parameters.firstOctave, parameters.amplitudes);
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (int i = 0; i < parameters.amplitudes.length; i++) {
            if (parameters.amplitudes[i] != 0.0D) {
                min = Math.min(min, i);
                max = Math.max(max, i);
            }
        }
        this.valueFactor = 0.16666666666666666D / expectedDeviation(max - min);
        this.maxValue = (this.first.maxValue() + this.second.maxValue()) * this.valueFactor;
    }

    private static double expectedDeviation(int octaves) {
        return 0.1D * (1.0D + 1.0D / (double) (octaves + 1));
    }

    public double maxValue() {
        return this.maxValue;
    }

    public double getValue(double x, double y, double z) {
        double x2 = x * INPUT_FACTOR;
        double y2 = y * INPUT_FACTOR;
        double z2 = z * INPUT_FACTOR;
        return (this.first.getValue(x, y, z) + this.second.getValue(x2, y2, z2)) * this.valueFactor;
    }
}
