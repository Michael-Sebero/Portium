package com.michaelsebero.portium.world.v118.noise;

/** 1.18's BlendedNoise: the pre-1.18 terrain noise (limit and main noises), which 1.18 keeps as part of its terrain. */
public final class BlendedNoise118 {

    private final PerlinNoise118 minLimitNoise;
    private final PerlinNoise118 maxLimitNoise;
    private final PerlinNoise118 mainNoise;
    private final double xzScale;
    private final double yScale;
    private final double xzMainScale;
    private final double yMainScale;
    private final int cellWidth;
    private final int cellHeight;
    private final double maxValue;

    /** For the overworld: sampling xz scale 1, y scale 1, xz factor 80, y factor 160; cells 4 wide, 8 high. */
    public BlendedNoise118(RandomSource118 random, double xzScale, double yScale, double xzFactor, double yFactor, int cellWidth, int cellHeight) {
        this.minLimitNoise = PerlinNoise118.createLegacyForBlendedNoise(random, -15, 0);
        this.maxLimitNoise = PerlinNoise118.createLegacyForBlendedNoise(random, -15, 0);
        this.mainNoise = PerlinNoise118.createLegacyForBlendedNoise(random, -7, 0);
        this.xzScale = 684.412D * xzScale;
        this.yScale = 684.412D * yScale;
        this.xzMainScale = this.xzScale / xzFactor;
        this.yMainScale = this.yScale / yFactor;
        this.cellWidth = cellWidth;
        this.cellHeight = cellHeight;
        this.maxValue = this.minLimitNoise.maxBrokenValue(this.yScale);
    }

    public double maxValue() {
        return this.maxValue;
    }

    public double compute(int blockX, int blockY, int blockZ) {
        int i = Math.floorDiv(blockX, this.cellWidth);
        int j = Math.floorDiv(blockY, this.cellHeight);
        int k = Math.floorDiv(blockZ, this.cellWidth);
        double min = 0.0D;
        double max = 0.0D;
        double main = 0.0D;
        double scale = 1.0D;
        for (int l = 0; l < 8; ++l) {
            ImprovedNoise118 noise = this.mainNoise.getOctaveNoise(l);
            if (noise != null) {
                main += noise.noise(PerlinNoise118.wrap(i * this.xzMainScale * scale), PerlinNoise118.wrap(j * this.yMainScale * scale),
                        PerlinNoise118.wrap(k * this.xzMainScale * scale), this.yMainScale * scale, j * this.yMainScale * scale) / scale;
            }
            scale /= 2.0D;
        }
        double blend = (main / 10.0D + 1.0D) / 2.0D;
        boolean onlyMax = blend >= 1.0D;
        boolean onlyMin = blend <= 0.0D;
        scale = 1.0D;
        for (int l = 0; l < 16; ++l) {
            double x = PerlinNoise118.wrap(i * this.xzScale * scale);
            double y = PerlinNoise118.wrap(j * this.yScale * scale);
            double z = PerlinNoise118.wrap(k * this.xzScale * scale);
            double ys = this.yScale * scale;
            if (!onlyMax) {
                ImprovedNoise118 noise = this.minLimitNoise.getOctaveNoise(l);
                if (noise != null) min += noise.noise(x, y, z, ys, j * ys) / scale;
            }
            if (!onlyMin) {
                ImprovedNoise118 noise = this.maxLimitNoise.getOctaveNoise(l);
                if (noise != null) max += noise.noise(x, y, z, ys, j * ys) / scale;
            }
            scale /= 2.0D;
        }
        return Mth118.clampedLerp(min / 512.0D, max / 512.0D, blend) / 128.0D;
    }
}
