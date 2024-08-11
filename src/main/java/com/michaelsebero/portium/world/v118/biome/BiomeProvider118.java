package com.michaelsebero.portium.world.v118.biome;

import com.michaelsebero.portium.init.PortiumBiomes;
import com.michaelsebero.portium.world.biome.Biome118;
import com.michaelsebero.portium.world.v116.noise.BiomeFuzz;
import com.michaelsebero.portium.world.v118.terrain.DensityFunction118;
import com.michaelsebero.portium.world.v118.terrain.NoiseRouter118;
import it.unimi.dsi.fastutil.longs.Long2IntLinkedOpenHashMap;
import net.minecraft.init.Biomes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeCache;
import net.minecraft.world.biome.BiomeProvider;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 1.18.2's Overworld biome source (MultiNoiseBiomeSource, its "overworld" preset): six climate values per 4x4x4 cell
 * pick a biome from OverworldBiomeBuilder's parameter list, and the cells are fuzzed per block as 1.18 does.
 *
 * <p>1.18's biomes are three-dimensional (lush and dripstone caves lie under other biomes); 1.12 keeps one biome per
 * column. A column takes the biome 1.18 gives it at its surface: the chunk generator, which knows the surface, writes
 * the chunk's biomes; before a chunk exists (structure placement, spawn search) the column's surface is estimated from
 * 1.18's preliminary surface level, or sea level where that lies below it. 1.18 ids go to 1.12's biomes (windswept
 * hills are extreme hills, and so on) or to the ones Portium registers. Heights here are 1.18's, -64 to 319.
 */
public class BiomeProvider118 extends BiomeProvider {

    private final NoiseRouter118 router;
    private final Climate118.ParameterList<String> parameters;
    private final Map<String, Biome> biomes = new HashMap<>();
    private final long hashedSeed;
    private final BiomeCache columns = new BiomeCache(this);
    private final Long2IntLinkedOpenHashMap surfaces = new Long2IntLinkedOpenHashMap();

    public BiomeProvider118(NoiseRouter118 router, long seed) {
        this(router, seed, false);
    }

    /** With v120, 1.20.1's biome list (OverworldBiomes118's 1.20.1 changes). */
    public BiomeProvider118(NoiseRouter118 router, long seed, boolean v120) {
        this.router = router;
        router.v120 = v120;
        this.hashedSeed = BiomeFuzz.hashSeed(seed);
        List<Climate118.ParameterPoint> points = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        new OverworldBiomes118(v120).addBiomes((point, biome) -> {
            points.add(point);
            ids.add(biome);
        });
        this.parameters = new Climate118.ParameterList<>(points, ids);
        for (String id : new java.util.HashSet<>(ids)) this.biomes.put(id, map(id));
    }

    public NoiseRouter118 router() {
        return this.router;
    }

    /** The 1.12 (or Portium) biome a 1.18 id generates as. */
    public Biome biome(String id) {
        Biome biome = this.biomes.get(id);
        return biome != null ? biome : Biomes.PLAINS;
    }

    /** Climate.Sampler.sample and the R-tree search: the 1.18 biome of the cell at quart position (qx, qy, qz). */
    public String cellId(int qx, int qy, int qz) {
        DensityFunction118.Context context = new DensityFunction118.Context(qx << 2, qy << 2, qz << 2);
        long[] target = Climate118.target(this.router.temperature.compute(context), this.router.humidity.compute(context),
                this.router.continents.compute(context), this.router.erosion.compute(context), this.router.depth.compute(context),
                this.router.ridges.compute(context));
        return this.parameters.findValue(target);
    }

    /** The 1.18 biome at a block (1.18's heights), fuzzed; {@code cells} memoizes cell lookups for one area. */
    public String idAt(int x, int y, int z, @Nullable Map<Long, String> cells) {
        return BiomeFuzz.biome(this.hashedSeed, x, y, z, (cx, cy, cz) -> {
            if (cells == null) return this.cellId(cx, cy, cz);
            long key = ((long) cx & 0x3FFFFFL) << 42 | ((long) cy & 0xFFFFFL) << 22 | (long) cz & 0x3FFFFFL;
            String id = cells.get(key);
            if (id == null) cells.put(key, id = this.cellId(cx, cy, cz));
            return id;
        });
    }

    /** A column's estimated surface (1.18's heights): its preliminary surface level, at least sea level. */
    public int estimatedSurface(int x, int z) {
        long key = (long) (x >> 2) & 0xFFFFFFFFL | ((long) (z >> 2) & 0xFFFFFFFFL) << 32;
        synchronized (this.surfaces) {
            if (this.surfaces.containsKey(key)) return this.surfaces.getAndMoveToFirst(key);
        }
        int level = Math.max(this.router.preliminarySurfaceLevel(x & ~3, z & ~3), NoiseRouter118.SEA_LEVEL);
        synchronized (this.surfaces) {
            this.surfaces.putAndMoveToFirst(key, level);
            if (this.surfaces.size() > 8192) this.surfaces.removeLastInt();
        }
        return level;
    }

    /** The biome of the cell column at quart (qx, qz), at its estimated surface. */
    public Biome cellBiome(int qx, int qz) {
        return this.biome(this.cellId(qx, this.estimatedSurface(qx << 2, qz << 2) >> 2, qz));
    }

    @Override
    public Biome[] getBiomesForGeneration(Biome[] biomes, int x, int z, int width, int height) {
        if (biomes == null || biomes.length < width * height) biomes = new Biome[width * height];
        for (int dz = 0; dz < height; dz++) {
            for (int dx = 0; dx < width; dx++) biomes[dx + dz * width] = this.cellBiome(x + dx, z + dz);
        }
        return biomes;
    }

    @Override
    public Biome[] getBiomes(@Nullable Biome[] listToReuse, int x, int z, int width, int length, boolean cacheFlag) {
        if (listToReuse == null || listToReuse.length < width * length) listToReuse = new Biome[width * length];
        if (cacheFlag && width == 16 && length == 16 && (x & 15) == 0 && (z & 15) == 0) {
            System.arraycopy(this.columns.getCachedBiomes(x, z), 0, listToReuse, 0, width * length);
            return listToReuse;
        }
        Map<Long, String> cells = new HashMap<>();
        for (int dz = 0; dz < length; dz++) {
            for (int dx = 0; dx < width; dx++) {
                int bx = x + dx;
                int bz = z + dz;
                listToReuse[dx + dz * width] = this.biome(this.idAt(bx, this.estimatedSurface(bx, bz), bz, cells));
            }
        }
        return listToReuse;
    }

    @Override
    public Biome getBiome(BlockPos pos, Biome defaultBiome) {
        return this.columns.getBiome(pos.getX(), pos.getZ(), defaultBiome);
    }

    @Override
    public void cleanupCache() {
        this.columns.cleanupCache();
        super.cleanupCache();
    }

    @Override
    public boolean areBiomesViable(int x, int z, int radius, List<Biome> allowed) {
        int fromX = (x - radius) >> 2;
        int fromZ = (z - radius) >> 2;
        int toX = (x + radius) >> 2;
        int toZ = (z + radius) >> 2;
        for (int qz = fromZ; qz <= toZ; qz++) {
            for (int qx = fromX; qx <= toX; qx++) {
                if (!allowed.contains(this.cellBiome(qx, qz))) return false;
            }
        }
        return true;
    }

    @Override
    @Nullable
    public BlockPos findBiomePosition(int x, int z, int range, List<Biome> biomes, Random random) {
        int fromX = (x - range) >> 2;
        int fromZ = (z - range) >> 2;
        int width = ((x + range) >> 2) - fromX + 1;
        int depth = ((z + range) >> 2) - fromZ + 1;
        BlockPos found = null;
        int matches = 0;
        for (int i = 0; i < width * depth; i++) {
            int qx = fromX + i % width;
            int qz = fromZ + i / width;
            // The spawn search covers some 16,000 cells: their biome at sea level, without estimating each surface.
            if (biomes.contains(this.biome(this.cellId(qx, NoiseRouter118.SEA_LEVEL >> 2, qz))) && (found == null || random.nextInt(matches + 1) == 0)) {
                found = new BlockPos(qx << 2, 0, qz << 2);
                matches++;
            }
        }
        return found;
    }

    private static Biome map(String id) {
        switch (id) {
            case "badlands": return Biomes.MESA;
            case "wooded_badlands": return Biomes.MESA_ROCK;
            case "eroded_badlands": return Biomes.MUTATED_MESA;
            case "bamboo_jungle": return or(PortiumBiomes.BAMBOO_JUNGLE, Biomes.JUNGLE);
            case "beach": return Biomes.BEACH;
            case "snowy_beach": return Biomes.COLD_BEACH;
            case "stony_shore": return Biomes.STONE_BEACH;
            case "birch_forest": return Biomes.BIRCH_FOREST;
            case "old_growth_birch_forest": return Biomes.MUTATED_BIRCH_FOREST;
            case "dark_forest": return Biomes.ROOFED_FOREST;
            case "desert": return Biomes.DESERT;
            case "flower_forest": return Biomes.MUTATED_FOREST;
            case "forest": return Biomes.FOREST;
            case "frozen_river": return Biomes.FROZEN_RIVER;
            case "river": return Biomes.RIVER;
            case "ice_spikes": return Biomes.MUTATED_ICE_FLATS;
            case "jungle": return Biomes.JUNGLE;
            case "sparse_jungle": return Biomes.JUNGLE_EDGE;
            case "mushroom_fields": return Biomes.MUSHROOM_ISLAND;
            case "ocean": return Biomes.OCEAN;
            case "deep_ocean": return Biomes.DEEP_OCEAN;
            case "warm_ocean": return or(PortiumBiomes.WARM_OCEAN, Biomes.OCEAN);
            case "lukewarm_ocean": return or(PortiumBiomes.LUKEWARM_OCEAN, Biomes.OCEAN);
            case "deep_lukewarm_ocean": return or(PortiumBiomes.DEEP_LUKEWARM_OCEAN, Biomes.DEEP_OCEAN);
            case "cold_ocean": return or(PortiumBiomes.COLD_OCEAN, Biomes.OCEAN);
            case "deep_cold_ocean": return or(PortiumBiomes.DEEP_COLD_OCEAN, Biomes.DEEP_OCEAN);
            case "frozen_ocean": return or(PortiumBiomes.FROZEN_OCEAN, Biomes.FROZEN_OCEAN);
            case "deep_frozen_ocean": return or(PortiumBiomes.DEEP_FROZEN_OCEAN, Biomes.DEEP_OCEAN);
            case "old_growth_pine_taiga": return Biomes.REDWOOD_TAIGA;
            case "old_growth_spruce_taiga": return Biomes.MUTATED_REDWOOD_TAIGA;
            case "plains": return Biomes.PLAINS;
            case "sunflower_plains": return Biomes.MUTATED_PLAINS;
            case "savanna": return Biomes.SAVANNA;
            case "savanna_plateau": return Biomes.SAVANNA_PLATEAU;
            case "windswept_savanna": return Biomes.MUTATED_SAVANNA;
            case "snowy_plains": return Biomes.ICE_PLAINS;
            case "snowy_taiga": return Biomes.COLD_TAIGA;
            case "swamp": return Biomes.SWAMPLAND;
            case "taiga": return Biomes.TAIGA;
            case "windswept_forest": return Biomes.EXTREME_HILLS_WITH_TREES;
            case "windswept_gravelly_hills": return Biomes.MUTATED_EXTREME_HILLS;
            case "windswept_hills": return Biomes.EXTREME_HILLS;
            case "meadow": return new118(Biome118.Kind.MEADOW, Biomes.PLAINS);
            case "grove": return new118(Biome118.Kind.GROVE, Biomes.COLD_TAIGA);
            case "snowy_slopes": return new118(Biome118.Kind.SNOWY_SLOPES, Biomes.ICE_MOUNTAINS);
            case "frozen_peaks": return new118(Biome118.Kind.FROZEN_PEAKS, Biomes.ICE_MOUNTAINS);
            case "jagged_peaks": return new118(Biome118.Kind.JAGGED_PEAKS, Biomes.ICE_MOUNTAINS);
            case "stony_peaks": return new118(Biome118.Kind.STONY_PEAKS, Biomes.EXTREME_HILLS);
            case "lush_caves": return new118(Biome118.Kind.LUSH_CAVES, Biomes.PLAINS);
            case "dripstone_caves": return new118(Biome118.Kind.DRIPSTONE_CAVES, Biomes.PLAINS);
            case "mangrove_swamp": return new118(Biome118.Kind.MANGROVE_SWAMP, Biomes.SWAMPLAND);
            case "cherry_grove": return new118(Biome118.Kind.CHERRY_GROVE, Biomes.PLAINS);
            case "deep_dark": return new118(Biome118.Kind.DEEP_DARK, Biomes.PLAINS);
            default: return Biomes.PLAINS;
        }
    }

    private static Biome new118(Biome118.Kind kind, Biome fallback) {
        return or(PortiumBiomes.BIOMES_118.get(kind), fallback);
    }

    private static Biome or(@Nullable Biome biome, Biome fallback) {
        return biome != null ? biome : fallback;
    }
}
