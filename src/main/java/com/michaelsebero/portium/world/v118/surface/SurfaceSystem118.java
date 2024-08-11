package com.michaelsebero.portium.world.v118.surface;

import com.michaelsebero.portium.world.v118.noise.Mth118;
import com.michaelsebero.portium.world.v118.noise.NormalNoise118;
import com.michaelsebero.portium.world.v118.noise.Noises118;
import com.michaelsebero.portium.world.v118.noise.PositionalRandom;
import com.michaelsebero.portium.world.v118.noise.RandomSource118;
import com.michaelsebero.portium.world.v118.terrain.NoiseChunk118;
import com.michaelsebero.portium.world.v118.terrain.NoiseRouter118;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 1.18.2's SurfaceSystem for the overworld: surface rules over each column, badlands bands, eroded badlands and icebergs. */
public final class SurfaceSystem118 {

    /** A chunk's blocks at 1.18's heights. */
    public interface Column {
        IBlockState get(int localX, int y, int localZ);

        void set(int localX, int y, int localZ, IBlockState state);

        /** WORLD_SURFACE_WG: one above the highest block that isn't air. */
        int surfaceHeight(int localX, int localZ);
    }

    /** The 1.18 biome id at a block (with 1.18's fuzzy zoom). */
    public interface BiomeGetter {
        String biome(int x, int y, int z);
    }

    /** Whether a biome is cold enough to snow at a block (1.18's height-adjusted temperature). */
    public interface Temperature {
        boolean coldEnoughToSnow(String biome, int x, int y, int z);
    }

    private static final SurfaceBlocks118 B = SurfaceRuleData118.B;
    private final NoiseRouter118 router;
    private final PositionalRandom randomFactory;
    private final IBlockState[] clayBands;
    private final NormalNoise118 clayBandsOffsetNoise;
    private final NormalNoise118 badlandsPillarNoise;
    private final NormalNoise118 badlandsPillarRoofNoise;
    private final NormalNoise118 badlandsSurfaceNoise;
    private final NormalNoise118 icebergPillarNoise;
    private final NormalNoise118 icebergPillarRoofNoise;
    private final NormalNoise118 icebergSurfaceNoise;
    private final NormalNoise118 surfaceNoise;
    private final NormalNoise118 surfaceSecondaryNoise;
    private final Map<String, PositionalRandom> positionalRandoms = new ConcurrentHashMap<>();
    private final Temperature temperature;
    private final SurfaceRules118.RuleSource rules = SurfaceRuleData118.overworld();

    public SurfaceSystem118(NoiseRouter118 router, Temperature temperature) {
        this.router = router;
        this.temperature = temperature;
        // 1.18 seeds the surface from a factory like the router's own: new XoroshiroRandomSource(seed).forkPositional().
        this.randomFactory = router.positional();
        this.clayBandsOffsetNoise = router.sharedNoise(Noises118.CLAY_BANDS_OFFSET);
        this.clayBands = generateBands(this.randomFactory.fromHashOf("minecraft:clay_bands"));
        this.surfaceNoise = router.sharedNoise(Noises118.SURFACE);
        this.surfaceSecondaryNoise = router.sharedNoise(Noises118.SURFACE_SECONDARY);
        this.badlandsPillarNoise = router.sharedNoise(Noises118.BADLANDS_PILLAR);
        this.badlandsPillarRoofNoise = router.sharedNoise(Noises118.BADLANDS_PILLAR_ROOF);
        this.badlandsSurfaceNoise = router.sharedNoise(Noises118.BADLANDS_SURFACE);
        this.icebergPillarNoise = router.sharedNoise(Noises118.ICEBERG_PILLAR);
        this.icebergPillarRoofNoise = router.sharedNoise(Noises118.ICEBERG_PILLAR_ROOF);
        this.icebergSurfaceNoise = router.sharedNoise(Noises118.ICEBERG_SURFACE);
    }

    NormalNoise118 noise(Noises118.Key key) {
        return this.router.sharedNoise(key);
    }

    PositionalRandom randomFactory(String name) {
        return this.positionalRandoms.computeIfAbsent(name, n -> this.randomFactory.fromHashOf("minecraft:" + n).forkPositional());
    }

    boolean coldEnoughToSnow(String biome, int x, int y, int z) {
        return this.temperature.coldEnoughToSnow(biome, x, y, z);
    }

    int getSurfaceDepth(int x, int z) {
        double d = this.surfaceNoise.getValue(x, 0.0D, z);
        return (int) (d * 2.75D + 3.0D + this.randomFactory.at(x, 0, z).nextDouble() * 0.25D);
    }

    double getSurfaceSecondary(int x, int z) {
        return this.surfaceSecondaryNoise.getValue(x, 0.0D, z);
    }

    IBlockState getBand(int x, int y, int z) {
        int offset = (int) Math.round(this.clayBandsOffsetNoise.getValue(x, 0.0D, z) * 4.0D);
        return this.clayBands[(y + offset + this.clayBands.length) % this.clayBands.length];
    }

    private static boolean isAir(IBlockState state) {
        return state.getMaterial() == Material.AIR;
    }

    private static boolean isFluid(IBlockState state) {
        return state.getMaterial().isLiquid();
    }

    /** SurfaceSystem.buildSurface over one chunk. */
    public void buildSurface(Column column, NoiseChunk118 noiseChunk, BiomeGetter biomes, int chunkX, int chunkZ) {
        SurfaceRules118.Context context = new SurfaceRules118.Context(this, noiseChunk, column, biomes);
        SurfaceRules118.SurfaceRule rule = this.rules.apply(context);
        int minX = chunkX << 4;
        int minZ = chunkZ << 4;
        int bottom = NoiseRouter118.MIN_Y;
        for (int lx = 0; lx < 16; ++lx) {
            for (int lz = 0; lz < 16; ++lz) {
                int x = minX + lx;
                int z = minZ + lz;
                int top = column.surfaceHeight(lx, lz) + 1;
                String surfaceBiome = biomes.biome(x, top, z);
                if ("eroded_badlands".equals(surfaceBiome)) this.erodedBadlandsExtension(column, lx, lz, x, z, top);
                int start = column.surfaceHeight(lx, lz) + 1;
                context.updateXZ(x, z);
                int stoneDepthAbove = 0;
                int waterHeight = Integer.MIN_VALUE;
                int stoneBottom = Integer.MAX_VALUE;
                for (int y = start; y >= bottom; --y) {
                    IBlockState state = y >= bottom + NoiseRouter118.HEIGHT ? B.AIR : column.get(lx, y, lz);
                    if (isAir(state)) {
                        stoneDepthAbove = 0;
                        waterHeight = Integer.MIN_VALUE;
                    } else if (isFluid(state)) {
                        if (waterHeight == Integer.MIN_VALUE) waterHeight = y + 1;
                    } else {
                        if (stoneBottom >= y) {
                            stoneBottom = -32512;
                            for (int below = y - 1; below >= bottom - 1; --below) {
                                IBlockState s = below < bottom ? B.AIR : column.get(lx, below, lz);
                                if (isAir(s) || isFluid(s)) {
                                    stoneBottom = below + 1;
                                    break;
                                }
                            }
                        }
                        ++stoneDepthAbove;
                        int stoneDepthBelow = y - stoneBottom + 1;
                        context.updateY(stoneDepthAbove, stoneDepthBelow, waterHeight, x, y, z);
                        if (state == B.STONE) {
                            IBlockState replaced = rule.tryApply(x, y, z);
                            if (replaced != null) column.set(lx, y, lz, replaced);
                        }
                    }
                }
                if ("frozen_ocean".equals(surfaceBiome) || "deep_frozen_ocean".equals(surfaceBiome)) {
                    this.frozenOceanExtension(context.getMinSurfaceLevel(), column, lx, lz, x, z, top);
                }
            }
        }
    }

    private void erodedBadlandsExtension(Column column, int lx, int lz, int x, int z, int top) {
        double height = Math.min(Math.abs(this.badlandsSurfaceNoise.getValue(x, 0.0D, z) * 8.25D),
                this.badlandsPillarNoise.getValue(x * 0.2D, 0.0D, z * 0.2D) * 15.0D);
        if (height <= 0.0D) return;
        double roof = Math.abs(this.badlandsPillarRoofNoise.getValue(x * 0.75D, 0.0D, z * 0.75D) * 1.5D);
        double pillarTop = 64.0D + Math.min(height * height * 2.5D, Math.ceil(roof * 50.0D) + 24.0D);
        int pillar = Mth118.floor(pillarTop);
        if (top > pillar) return;
        for (int y = pillar; y >= NoiseRouter118.MIN_Y; --y) {
            IBlockState state = column.get(lx, y, lz);
            if (state.getBlock() == B.STONE.getBlock()) break;
            if (state.getMaterial() == Material.WATER) return;
        }
        for (int y = pillar; y >= NoiseRouter118.MIN_Y && isAir(column.get(lx, y, lz)); --y) column.set(lx, y, lz, B.STONE);
    }

    private void frozenOceanExtension(int minSurfaceLevel, Column column, int lx, int lz, int x, int z, int top) {
        double height = Math.min(Math.abs(this.icebergSurfaceNoise.getValue(x, 0.0D, z) * 8.25D),
                this.icebergPillarNoise.getValue(x * 1.28D, 0.0D, z * 1.28D) * 15.0D);
        if (height <= 1.8D) return;
        double roof = Math.abs(this.icebergPillarRoofNoise.getValue(x * 1.17D, 0.0D, z * 1.17D) * 1.5D);
        double above = Math.min(height * height * 1.2D, Math.ceil(roof * 40.0D) + 14.0D);
        // shouldMeltFrozenOceanIcebergSlightly: the frozen ocean's temperature modifier at sea level (not ported: never melts).
        double below;
        int seaLevel = NoiseRouter118.SEA_LEVEL;
        if (above > 2.0D) {
            below = (double) seaLevel - above - 7.0D;
            above += seaLevel;
        } else {
            above = 0.0D;
            below = 0.0D;
        }
        double topLimit = above;
        RandomSource118 random = this.randomFactory.at(x, 0, z);
        int snowLayers = 2 + random.nextInt(4);
        int snowFrom = seaLevel + 18 + random.nextInt(10);
        int snow = 0;
        for (int y = Math.max(top, (int) above + 1); y >= minSurfaceLevel; --y) {
            IBlockState state = column.get(lx, y, lz);
            if (isAir(state) && y < (int) topLimit && random.nextDouble() > 0.01D
                    || state.getMaterial() == Material.WATER && y > (int) below && y < seaLevel && below != 0.0D && random.nextDouble() > 0.15D) {
                if (snow <= snowLayers && y > snowFrom) {
                    column.set(lx, y, lz, B.SNOW_BLOCK);
                    ++snow;
                } else {
                    column.set(lx, y, lz, B.PACKED_ICE);
                }
            }
        }
    }

    private static IBlockState[] generateBands(RandomSource118 random) {
        IBlockState[] bands = new IBlockState[192];
        Arrays.fill(bands, B.TERRACOTTA);
        for (int k = 0; k < bands.length; ++k) {
            k += random.nextInt(5) + 1;
            if (k < bands.length) bands[k] = B.ORANGE_TERRACOTTA;
        }
        makeBands(random, bands, 1, B.YELLOW_TERRACOTTA);
        makeBands(random, bands, 2, B.BROWN_TERRACOTTA);
        makeBands(random, bands, 1, B.RED_TERRACOTTA);
        int whites = random.nextIntBetweenInclusive(9, 15);
        int i = 0;
        for (int j = 0; i < whites && j < bands.length; j += random.nextInt(16) + 4) {
            bands[j] = B.WHITE_TERRACOTTA;
            if (j - 1 > 0 && random.nextBoolean()) bands[j - 1] = B.LIGHT_GRAY_TERRACOTTA;
            if (j + 1 < bands.length && random.nextBoolean()) bands[j + 1] = B.LIGHT_GRAY_TERRACOTTA;
            ++i;
        }
        return bands;
    }

    private static void makeBands(RandomSource118 random, IBlockState[] bands, int minSize, IBlockState state) {
        int count = random.nextIntBetweenInclusive(6, 15);
        for (int j = 0; j < count; ++j) {
            int size = minSize + random.nextInt(3);
            int start = random.nextInt(bands.length);
            for (int i = 0; start + i < bands.length && i < size; ++i) bands[start + i] = state;
        }
    }
}
