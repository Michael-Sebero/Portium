package com.michaelsebero.portium.world.v118.terrain;

import com.michaelsebero.portium.world.v118.noise.BlendedNoise118;
import com.michaelsebero.portium.world.v118.noise.NormalNoise118;
import com.michaelsebero.portium.world.v118.noise.Noises118;
import com.michaelsebero.portium.world.v118.noise.PositionalRandom;
import com.michaelsebero.portium.world.v118.noise.XoroshiroRandom;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.michaelsebero.portium.world.v118.terrain.DensityFunction118.*;

/**
 * 1.18.2's overworld noise router (NoiseRouterData.overworldWithNewCaves and createNoiseRouter), built for one seed.
 * All y values are 1.18's (-64 to 320); the generator moves them up onto Extended Build Height's world.
 */
public final class NoiseRouter118 {

    public static final int MIN_Y = -64;
    public static final int HEIGHT = 384;
    public static final int CELL_WIDTH = 4;
    public static final int CELL_HEIGHT = 8;
    public static final int SEA_LEVEL = 63;

    public final DensityFunction118 barrierNoise;
    public final DensityFunction118 fluidLevelFloodednessNoise;
    public final DensityFunction118 fluidLevelSpreadNoise;
    public final DensityFunction118 lavaNoise;
    public final PositionalRandom aquiferRandom;
    public final PositionalRandom oreRandom;
    public final DensityFunction118 temperature;
    public final DensityFunction118 humidity;
    public final DensityFunction118 continents;
    public final DensityFunction118 erosion;
    public final DensityFunction118 depth;
    /** 1.20.1 generation: aquifers leave the deep dark's region dry (Aquifer.computeFluid's isDeepDarkRegion). */
    public boolean v120;
    public final DensityFunction118 ridges;
    public final DensityFunction118 initialDensityWithoutJaggedness;
    public final DensityFunction118 finalDensity;
    public final DensityFunction118 veinToggle;
    public final DensityFunction118 veinRidged;
    public final DensityFunction118 veinGap;
    /** The interpolated functions, by index, whose cell corners a NoiseChunk fills. */
    final List<Interpolated> interpolators = new ArrayList<>();

    private final PositionalRandom random;
    private final Map<String, NormalNoise118> noises = new HashMap<>();

    public NoiseRouter118(long seed) {
        this.random = new XoroshiroRandom(seed).forkPositional();
        // DimensionType.MIN_Y * 2 to MAX_Y * 2: the block y.
        DensityFunction118 y = yClampedGradient(-4064, 4062, -4064.0D, 4062.0D);
        DensityFunction118 shiftX = flatCache(cache2d(new Shift(this.n(Noises118.SHIFT), Shift.A)));
        DensityFunction118 shiftZ = flatCache(cache2d(new Shift(this.n(Noises118.SHIFT), Shift.B)));
        DensityFunction118 base3d = new Blended(new BlendedNoise118(this.random.fromHashOf("minecraft:terrain"), 1.0D, 1.0D, 80.0D, 160.0D, 4, 8));
        DensityFunction118 continents = flatCache(shiftedNoise2d(shiftX, shiftZ, 0.25D, this.n(Noises118.CONTINENTALNESS)));
        DensityFunction118 erosion = flatCache(shiftedNoise2d(shiftX, shiftZ, 0.25D, this.n(Noises118.EROSION)));
        DensityFunction118 ridges = flatCache(shiftedNoise2d(shiftX, shiftZ, 0.25D, this.n(Noises118.RIDGE)));
        DensityFunction118 jagged = noise(this.n(Noises118.JAGGED), 1500.0D, 0.0D);
        DensityFunction118 offset = spline(continents, erosion, ridges, TerrainShaperSpline.OFFSET, -0.81D, 2.5D);
        DensityFunction118 factor = spline(continents, erosion, ridges, TerrainShaperSpline.FACTOR, 0.0D, 8.0D);
        DensityFunction118 depth = add(yClampedGradient(-64, 320, 1.5D, -1.5D), offset);
        DensityFunction118 slopedCheese = this.slopedCheese(continents, erosion, ridges, factor, depth, jagged, base3d);

        DensityFunction118 spaghettiRoughness = cacheOnce(mul(mappedNoise(this.n(Noises118.SPAGHETTI_ROUGHNESS_MODULATOR), 1.0D, 1.0D, 0.0D, -0.1D),
                add(noise(this.n(Noises118.SPAGHETTI_ROUGHNESS), 1.0D, 1.0D).abs(), constant(-0.4D))));
        DensityFunction118 spaghetti2dThickness = cacheOnce(mappedNoise(this.n(Noises118.SPAGHETTI_2D_THICKNESS), 2.0D, 1.0D, -0.6D, -1.3D));
        DensityFunction118 spaghetti2d = this.spaghetti2D(spaghetti2dThickness);
        DensityFunction118 entrances = this.entrances(spaghettiRoughness);
        DensityFunction118 noodle = this.noodle(y);
        DensityFunction118 pillars = this.pillars();

        this.barrierNoise = noise(this.n(Noises118.AQUIFER_BARRIER), 1.0D, 0.5D);
        this.fluidLevelFloodednessNoise = noise(this.n(Noises118.AQUIFER_FLUID_LEVEL_FLOODEDNESS), 1.0D, 0.67D);
        this.fluidLevelSpreadNoise = noise(this.n(Noises118.AQUIFER_FLUID_LEVEL_SPREAD), 1.0D, 0.7142857142857143D);
        this.lavaNoise = noise(this.n(Noises118.AQUIFER_LAVA), 1.0D, 1.0D);
        this.temperature = shiftedNoise2d(shiftX, shiftZ, 0.25D, this.n(Noises118.TEMPERATURE));
        this.humidity = shiftedNoise2d(shiftX, shiftZ, 0.25D, this.n(Noises118.VEGETATION));
        this.continents = continents;
        this.erosion = erosion;
        this.depth = depth;
        this.ridges = ridges;
        this.initialDensityWithoutJaggedness = noiseGradientDensity(cache2d(factor), depth);
        DensityFunction118 surfaceCaves = min(slopedCheese, mul(constant(5.0D), entrances));
        DensityFunction118 terrain = rangeChoice(slopedCheese, -1000000.0D, 1.5625D, surfaceCaves,
                this.underground(slopedCheese, spaghetti2d, spaghettiRoughness, entrances, pillars));
        this.finalDensity = min(this.postProcess(terrain), noodle);
        // Ore veins: copper from 0 to 50, iron from -60 to -8.
        this.veinToggle = this.yLimitedInterpolatable(y, noise(this.n(Noises118.ORE_VEININESS), 1.5D, 1.5D), -60, 50, 0);
        DensityFunction118 veinA = this.yLimitedInterpolatable(y, noise(this.n(Noises118.ORE_VEIN_A), 4.0D, 4.0D), -60, 50, 0).abs();
        DensityFunction118 veinB = this.yLimitedInterpolatable(y, noise(this.n(Noises118.ORE_VEIN_B), 4.0D, 4.0D), -60, 50, 0).abs();
        this.veinRidged = add(constant((double) -0.08F), max(veinA, veinB));
        this.veinGap = noise(this.n(Noises118.ORE_GAP), 1.0D, 1.0D);
        this.aquiferRandom = this.random.fromHashOf("minecraft:aquifer").forkPositional();
        this.oreRandom = this.random.fromHashOf("minecraft:ore").forkPositional();
    }

    /** Each noise once: 1.18 seeds every occurrence of a noise from its id, so they are all alike. */
    private NormalNoise118 n(Noises118.Key key) {
        return this.noises.computeIfAbsent(key.id, id -> Noises118.instantiate(this.random, key));
    }

    /** A noise of this seed, shared with the surface rules (1.18's SurfaceSystem seeds from the same factory). */
    public NormalNoise118 sharedNoise(Noises118.Key key) {
        return this.n(key);
    }

    public PositionalRandom positional() {
        return this.random;
    }

    private Interpolated interpolated(DensityFunction118 f) {
        Interpolated interpolated = new Interpolated(f, this.interpolators.size());
        this.interpolators.add(interpolated);
        return interpolated;
    }

    private static DensityFunction118 spline(DensityFunction118 c, DensityFunction118 e, DensityFunction118 r, int type, double min, double max) {
        // splineWithBlending without blending: blend_alpha is 1, so the lerp is the spline.
        return flatCache(cache2d(new TerrainShaperSpline(c, e, r, type, min, max)));
    }

    private static DensityFunction118 noiseGradientDensity(DensityFunction118 factor, DensityFunction118 depth) {
        return mul(constant(4.0D), mul(depth, factor).quarterNegative());
    }

    private DensityFunction118 slopedCheese(DensityFunction118 continents, DensityFunction118 erosion, DensityFunction118 ridges, DensityFunction118 factor,
            DensityFunction118 depth, DensityFunction118 jagged, DensityFunction118 base3d) {
        DensityFunction118 jaggedness = spline(continents, erosion, ridges, TerrainShaperSpline.JAGGEDNESS, 0.0D, 1.28D);
        DensityFunction118 jaggedDepth = mul(jaggedness, jagged.halfNegative());
        return add(noiseGradientDensity(factor, add(depth, jaggedDepth)), base3d);
    }

    private DensityFunction118 entrances(DensityFunction118 spaghettiRoughness) {
        DensityFunction118 rarity = cacheOnce(noise(this.n(Noises118.SPAGHETTI_3D_RARITY), 2.0D, 1.0D));
        DensityFunction118 thickness = mappedNoise(this.n(Noises118.SPAGHETTI_3D_THICKNESS), 1.0D, 1.0D, -0.065D, -0.088D);
        DensityFunction118 s1 = new WeirdScaledSampler(rarity, this.n(Noises118.SPAGHETTI_3D_1), WeirdScaledSampler.TYPE1);
        DensityFunction118 s2 = new WeirdScaledSampler(rarity, this.n(Noises118.SPAGHETTI_3D_2), WeirdScaledSampler.TYPE1);
        DensityFunction118 spaghetti3d = add(max(s1, s2), thickness).clamp(-1.0D, 1.0D);
        DensityFunction118 entrance = noise(this.n(Noises118.CAVE_ENTRANCE), 0.75D, 0.5D);
        DensityFunction118 entranceShape = add(add(entrance, constant(0.37D)), yClampedGradient(-10, 30, 0.3D, 0.0D));
        return cacheOnce(min(entranceShape, add(spaghettiRoughness, spaghetti3d)));
    }

    private DensityFunction118 noodle(DensityFunction118 y) {
        DensityFunction118 toggle = this.yLimitedInterpolatable(y, noise(this.n(Noises118.NOODLE), 1.0D, 1.0D), -60, 320, -1);
        DensityFunction118 thickness = this.yLimitedInterpolatable(y, mappedNoise(this.n(Noises118.NOODLE_THICKNESS), 1.0D, 1.0D, -0.05D, -0.1D), -60, 320, 0);
        DensityFunction118 ridgeA = this.yLimitedInterpolatable(y, noise(this.n(Noises118.NOODLE_RIDGE_A), 2.6666666666666665D, 2.6666666666666665D), -60, 320, 0);
        DensityFunction118 ridgeB = this.yLimitedInterpolatable(y, noise(this.n(Noises118.NOODLE_RIDGE_B), 2.6666666666666665D, 2.6666666666666665D), -60, 320, 0);
        DensityFunction118 ridged = mul(constant(1.5D), max(ridgeA.abs(), ridgeB.abs()));
        return rangeChoice(toggle, -1000000.0D, 0.0D, constant(64.0D), add(thickness, ridged));
    }

    private DensityFunction118 pillars() {
        DensityFunction118 pillar = noise(this.n(Noises118.PILLAR), 25.0D, 0.3D);
        DensityFunction118 rareness = mappedNoise(this.n(Noises118.PILLAR_RARENESS), 1.0D, 1.0D, 0.0D, -2.0D);
        DensityFunction118 thickness = mappedNoise(this.n(Noises118.PILLAR_THICKNESS), 1.0D, 1.0D, 0.0D, 1.1D);
        DensityFunction118 shape = add(mul(pillar, constant(2.0D)), rareness);
        return cacheOnce(mul(shape, thickness.cube()));
    }

    private DensityFunction118 spaghetti2D(DensityFunction118 thicknessModulator) {
        DensityFunction118 modulator = noise(this.n(Noises118.SPAGHETTI_2D_MODULATOR), 2.0D, 1.0D);
        DensityFunction118 sampler = new WeirdScaledSampler(modulator, this.n(Noises118.SPAGHETTI_2D), WeirdScaledSampler.TYPE2);
        DensityFunction118 elevation = mappedNoise(this.n(Noises118.SPAGHETTI_2D_ELEVATION), 1.0D, 0.0D, (double) Math.floorDiv(-64, 8), 8.0D);
        DensityFunction118 level = add(elevation, yClampedGradient(-64, 320, 8.0D, -40.0D)).abs();
        DensityFunction118 levelShape = add(level, thicknessModulator).cube();
        DensityFunction118 tube = add(sampler, mul(constant(0.083D), thicknessModulator));
        return max(tube, levelShape).clamp(-1.0D, 1.0D);
    }

    private DensityFunction118 underground(DensityFunction118 slopedCheese, DensityFunction118 spaghetti2d, DensityFunction118 spaghettiRoughness,
            DensityFunction118 entrances, DensityFunction118 pillars) {
        DensityFunction118 layer = noise(this.n(Noises118.CAVE_LAYER), 1.0D, 8.0D);
        DensityFunction118 layerShape = mul(constant(4.0D), layer.square());
        DensityFunction118 cheese = noise(this.n(Noises118.CAVE_CHEESE), 1.0D, 0.6666666666666666D);
        DensityFunction118 cheeseShape = add(add(constant(0.27D), cheese).clamp(-1.0D, 1.0D),
                add(constant(1.5D), mul(constant(-0.64D), slopedCheese)).clamp(0.0D, 0.5D));
        DensityFunction118 caverns = add(layerShape, cheeseShape);
        DensityFunction118 caves = min(min(caverns, entrances), add(spaghetti2d, spaghettiRoughness));
        DensityFunction118 pillarShape = rangeChoice(pillars, -1000000.0D, 0.03D, constant(-1000000.0D), pillars);
        return max(caves, pillarShape);
    }

    private DensityFunction118 postProcess(DensityFunction118 density) {
        DensityFunction118 slid = new Slide(density);
        return mul(this.interpolated(slid), constant(0.64D)).squeeze();
    }

    private DensityFunction118 yLimitedInterpolatable(DensityFunction118 y, DensityFunction118 f, int minY, int maxY, int outside) {
        return this.interpolated(rangeChoice(y, (double) minY, (double) (maxY + 1), f, constant((double) outside)));
    }

    /** NoiseRouterData.computePreliminarySurfaceLevelScanning: the highest cell corner of positive density without jaggedness. */
    public int preliminarySurfaceLevel(int x, int z) {
        Context c = new Context(x, 0, z);
        for (int cell = -8 + 48; cell >= -8; --cell) {
            int y = cell * 8;
            double d = this.initialDensityWithoutJaggedness.compute(c.set(x, y, z)) + -0.703125D;
            d = Math.max(-64.0D, Math.min(64.0D, d));
            d = Slide.applySlide(d, (double) y);
            if (d > 0.390625D) return y;
        }
        return Integer.MAX_VALUE;
    }
}
