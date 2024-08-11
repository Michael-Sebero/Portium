package com.michaelsebero.portium.world.v118.terrain;

import com.michaelsebero.portium.world.v118.noise.Mth118;

import static com.michaelsebero.portium.world.v118.terrain.Spline118.CONTINENTS;
import static com.michaelsebero.portium.world.v118.terrain.Spline118.EROSION;
import static com.michaelsebero.portium.world.v118.terrain.Spline118.RIDGES;
import static com.michaelsebero.portium.world.v118.terrain.Spline118.WEIRDNESS;

/** 1.18.2's TerrainShaper for the (not amplified) overworld: offset, factor and jaggedness from the climate noises. */
public final class TerrainShaper118 {

    private static final float GLOBAL_OFFSET = -0.50375F;
    private final Spline118 offsetSampler;
    private final Spline118 factorSampler;
    private final Spline118 jaggednessSampler;

    public static final TerrainShaper118 OVERWORLD = overworld();

    private TerrainShaper118(Spline118 offset, Spline118 factor, Spline118 jaggedness) {
        this.offsetSampler = offset;
        this.factorSampler = factor;
        this.jaggednessSampler = jaggedness;
    }

    private static TerrainShaper118 overworld() {
        Spline118 s0 = buildErosionOffsetSpline(-0.15F, 0.0F, 0.0F, 0.1F, 0.0F, -0.03F, false, false);
        Spline118 s1 = buildErosionOffsetSpline(-0.1F, 0.03F, 0.1F, 0.1F, 0.01F, -0.03F, false, false);
        Spline118 s2 = buildErosionOffsetSpline(-0.1F, 0.03F, 0.1F, 0.7F, 0.01F, -0.03F, true, true);
        Spline118 s3 = buildErosionOffsetSpline(-0.05F, 0.03F, 0.1F, 1.0F, 0.01F, 0.01F, true, true);
        Spline118 offset = Spline118.builder(CONTINENTS).addPoint(-1.1F, 0.044F, 0.0F).addPoint(-1.02F, -0.2222F, 0.0F)
                .addPoint(-0.51F, -0.2222F, 0.0F).addPoint(-0.44F, -0.12F, 0.0F).addPoint(-0.18F, -0.12F, 0.0F).addPoint(-0.16F, s0, 0.0F)
                .addPoint(-0.15F, s0, 0.0F).addPoint(-0.1F, s1, 0.0F).addPoint(0.25F, s2, 0.0F).addPoint(1.0F, s3, 0.0F).build();
        Spline118 factor = Spline118.builder(CONTINENTS).addPoint(-0.19F, 3.95F, 0.0F).addPoint(-0.15F, getErosionFactor(6.25F, true), 0.0F)
                .addPoint(-0.1F, getErosionFactor(5.47F, true), 0.0F).addPoint(0.03F, getErosionFactor(5.08F, true), 0.0F)
                .addPoint(0.06F, getErosionFactor(4.69F, false), 0.0F).build();
        Spline118 jaggedness = Spline118.builder(CONTINENTS).addPoint(-0.11F, 0.0F, 0.0F)
                .addPoint(0.03F, buildErosionJaggednessSpline(1.0F, 0.5F, 0.0F, 0.0F), 0.0F)
                .addPoint(0.65F, buildErosionJaggednessSpline(1.0F, 1.0F, 1.0F, 0.0F), 0.0F).build();
        return new TerrainShaper118(offset, factor, jaggedness);
    }

    private static Spline118 buildErosionJaggednessSpline(float a, float b, float c, float d) {
        Spline118 s0 = buildRidgeJaggednessSpline(a, c);
        Spline118 s1 = buildRidgeJaggednessSpline(b, d);
        return Spline118.builder(EROSION).addPoint(-1.0F, s0, 0.0F).addPoint(-0.78F, s1, 0.0F).addPoint(-0.5775F, s1, 0.0F)
                .addPoint(-0.375F, 0.0F, 0.0F).build();
    }

    private static Spline118 buildRidgeJaggednessSpline(float high, float mid) {
        float f = peaksAndValleys(0.4F);
        float f1 = peaksAndValleys(0.56666666F);
        float f2 = (f + f1) / 2.0F;
        Spline118.Builder builder = Spline118.builder(RIDGES);
        builder.addPoint(f, 0.0F, 0.0F);
        if (mid > 0.0F) builder.addPoint(f2, buildWeirdnessJaggednessSpline(mid), 0.0F);
        else builder.addPoint(f2, 0.0F, 0.0F);
        if (high > 0.0F) builder.addPoint(1.0F, buildWeirdnessJaggednessSpline(high), 0.0F);
        else builder.addPoint(1.0F, 0.0F, 0.0F);
        return builder.build();
    }

    private static Spline118 buildWeirdnessJaggednessSpline(float magnitude) {
        return Spline118.builder(WEIRDNESS).addPoint(-0.01F, 0.63F * magnitude, 0.0F).addPoint(0.01F, 0.3F * magnitude, 0.0F).build();
    }

    private static Spline118 getErosionFactor(float value, boolean higherValues) {
        Spline118 s = Spline118.builder(WEIRDNESS).addPoint(-0.2F, 6.3F, 0.0F).addPoint(0.2F, value, 0.0F).build();
        Spline118.Builder builder = Spline118.builder(EROSION).addPoint(-0.6F, s, 0.0F)
                .addPoint(-0.5F, Spline118.builder(WEIRDNESS).addPoint(-0.05F, 6.3F, 0.0F).addPoint(0.05F, 2.67F, 0.0F).build(), 0.0F)
                .addPoint(-0.35F, s, 0.0F).addPoint(-0.25F, s, 0.0F)
                .addPoint(-0.1F, Spline118.builder(WEIRDNESS).addPoint(-0.05F, 2.67F, 0.0F).addPoint(0.05F, 6.3F, 0.0F).build(), 0.0F)
                .addPoint(0.03F, s, 0.0F);
        if (higherValues) {
            Spline118 s1 = Spline118.builder(WEIRDNESS).addPoint(0.0F, value, 0.0F).addPoint(0.1F, 0.625F, 0.0F).build();
            Spline118 s2 = Spline118.builder(RIDGES).addPoint(-0.9F, value, 0.0F).addPoint(-0.69F, s1, 0.0F).build();
            builder.addPoint(0.35F, value, 0.0F).addPoint(0.45F, s2, 0.0F).addPoint(0.55F, s2, 0.0F).addPoint(0.62F, value, 0.0F);
        } else {
            Spline118 s3 = Spline118.builder(RIDGES).addPoint(-0.7F, s, 0.0F).addPoint(-0.15F, 1.37F, 0.0F).build();
            Spline118 s4 = Spline118.builder(RIDGES).addPoint(0.45F, s, 0.0F).addPoint(0.7F, 1.56F, 0.0F).build();
            builder.addPoint(0.05F, s4, 0.0F).addPoint(0.4F, s4, 0.0F).addPoint(0.45F, s3, 0.0F).addPoint(0.55F, s3, 0.0F).addPoint(0.58F, value, 0.0F);
        }
        return builder.build();
    }

    private static float calculateSlope(float y1, float y2, float x1, float x2) {
        return (y2 - y1) / (x2 - x1);
    }

    private static Spline118 buildMountainRidgeSplineWithPoints(float magnitude, boolean useMaxSlope) {
        Spline118.Builder builder = Spline118.builder(RIDGES);
        float f2 = mountainContinentalness(-1.0F, magnitude, -0.7F);
        float f4 = mountainContinentalness(1.0F, magnitude, -0.7F);
        float f5 = calculateMountainRidgeZeroContinentalnessPoint(magnitude);
        if (-0.65F < f5 && f5 < 1.0F) {
            float f14 = mountainContinentalness(-0.65F, magnitude, -0.7F);
            float f9 = mountainContinentalness(-0.75F, magnitude, -0.7F);
            float f10 = calculateSlope(f2, f9, -1.0F, -0.75F);
            builder.addPoint(-1.0F, f2, f10);
            builder.addPoint(-0.75F, f9, 0.0F);
            builder.addPoint(-0.65F, f14, 0.0F);
            float f11 = mountainContinentalness(f5, magnitude, -0.7F);
            float f12 = calculateSlope(f11, f4, f5, 1.0F);
            builder.addPoint(f5 - 0.01F, f11, 0.0F);
            builder.addPoint(f5, f11, f12);
            builder.addPoint(1.0F, f4, f12);
        } else {
            float f7 = calculateSlope(f2, f4, -1.0F, 1.0F);
            if (useMaxSlope) {
                builder.addPoint(-1.0F, Math.max(0.2F, f2), 0.0F);
                builder.addPoint(0.0F, Mth118.lerp(0.5F, f2, f4), f7);
            } else {
                builder.addPoint(-1.0F, f2, f7);
            }
            builder.addPoint(1.0F, f4, f7);
        }
        return builder.build();
    }

    private static float mountainContinentalness(float ridge, float magnitude, float cutoff) {
        float f2 = 1.0F - (1.0F - magnitude) * 0.5F;
        float f3 = 0.5F * (1.0F - magnitude);
        float f4 = (ridge + 1.17F) * 0.46082947F;
        float f5 = f4 * f2 - f3;
        return ridge < cutoff ? Math.max(f5, -0.2222F) : Math.max(f5, 0.0F);
    }

    private static float calculateMountainRidgeZeroContinentalnessPoint(float magnitude) {
        float f2 = 1.0F - (1.0F - magnitude) * 0.5F;
        float f3 = 0.5F * (1.0F - magnitude);
        return f3 / (0.46082947F * f2) - 1.17F;
    }

    private static Spline118 buildErosionOffsetSpline(float a, float b, float c, float d, float e, float f, boolean extended, boolean useMaxSlope) {
        Spline118 s0 = buildMountainRidgeSplineWithPoints(Mth118.lerp(d, 0.6F, 1.5F), useMaxSlope);
        Spline118 s1 = buildMountainRidgeSplineWithPoints(Mth118.lerp(d, 0.6F, 1.0F), useMaxSlope);
        Spline118 s2 = buildMountainRidgeSplineWithPoints(d, useMaxSlope);
        Spline118 s3 = ridgeSpline(a - 0.15F, 0.5F * d, Mth118.lerp(0.5F, 0.5F, 0.5F) * d, 0.5F * d, 0.6F * d, 0.5F);
        Spline118 s4 = ridgeSpline(a, e * d, b * d, 0.5F * d, 0.6F * d, 0.5F);
        Spline118 s5 = ridgeSpline(a, e, e, b, c, 0.5F);
        Spline118 s6 = ridgeSpline(a, e, e, b, c, 0.5F);
        Spline118 s7 = Spline118.builder(RIDGES).addPoint(-1.0F, a, 0.0F).addPoint(-0.4F, s5, 0.0F).addPoint(0.0F, c + 0.07F, 0.0F).build();
        Spline118 s8 = ridgeSpline(-0.02F, f, f, b, c, 0.0F);
        Spline118.Builder builder = Spline118.builder(EROSION).addPoint(-0.85F, s0, 0.0F).addPoint(-0.7F, s1, 0.0F).addPoint(-0.4F, s2, 0.0F)
                .addPoint(-0.35F, s3, 0.0F).addPoint(-0.1F, s4, 0.0F).addPoint(0.2F, s5, 0.0F);
        if (extended) builder.addPoint(0.4F, s6, 0.0F).addPoint(0.45F, s7, 0.0F).addPoint(0.55F, s7, 0.0F).addPoint(0.58F, s6, 0.0F);
        builder.addPoint(0.7F, s8, 0.0F);
        return builder.build();
    }

    private static Spline118 ridgeSpline(float y1, float y2, float y3, float y4, float y5, float minSlope) {
        float f = Math.max(0.5F * (y2 - y1), minSlope);
        float f1 = 5.0F * (y3 - y2);
        return Spline118.builder(RIDGES).addPoint(-1.0F, y1, f).addPoint(-0.4F, y2, Math.min(f, f1)).addPoint(0.0F, y3, f1)
                .addPoint(0.4F, y4, 2.0F * (y4 - y3)).addPoint(1.0F, y5, 0.7F * (y5 - y4)).build();
    }

    public static float peaksAndValleys(float weirdness) {
        return -(Math.abs(Math.abs(weirdness) - 0.6666667F) - 0.33333334F) * 3.0F;
    }

    public static float[] makePoint(float continents, float erosion, float weirdness) {
        return new float[] {continents, erosion, peaksAndValleys(weirdness), weirdness};
    }

    public float offset(float[] point) {
        return this.offsetSampler.apply(point) + GLOBAL_OFFSET;
    }

    public float factor(float[] point) {
        return this.factorSampler.apply(point);
    }

    public float jaggedness(float[] point) {
        return this.jaggednessSampler.apply(point);
    }
}
