package com.michaelsebero.portium.diagnostics;

import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.world.WorldGeneration;
import com.michaelsebero.portium.world.v118.gen.ChunkGenerator118;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.world.DimensionType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.ChunkProviderServer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.TreeMap;
import java.util.function.BiConsumer;

/**
 * Worlds of 1.18.2 generation: the Overworld has 1.18's generator, and its terrain looks like 1.18's (bedrock at the
 * bottom, deepslate under y 64 = 1.18's 0, sea level 127, ground well above 1.12's), here and in chunks generated far
 * apart (ocean, plains, mountains), which also times generation.
 */
final class Terrain118Test {

    private static final Logger LOGGER = LogManager.getLogger("Portium");

    static void run(WorldServer world, BiConsumer<String, String> fail, BiConsumer<String, Integer> count) {
        if (world.provider.getDimensionType() != DimensionType.OVERWORLD || !WorldGeneration.is118(world)) return;
        if (!(((ChunkProviderServer) world.getChunkProvider()).chunkGenerator instanceof ChunkGenerator118)) {
            fail.accept("1.18 terrain", "a world of 1.18.2 generation has " + ((ChunkProviderServer) world.getChunkProvider()).chunkGenerator.getClass().getName());
            return;
        }
        if (world.getSeaLevel() != ChunkGenerator118.SEA_LEVEL) fail.accept("1.18 terrain", "sea level " + world.getSeaLevel());
        int spawnX = world.getSpawnPoint().getX() >> 4;
        int spawnZ = world.getSpawnPoint().getZ() >> 4;
        Stats near = new Stats();
        for (int cx = spawnX - 2; cx <= spawnX + 2; cx++) {
            for (int cz = spawnZ - 2; cz <= spawnZ + 2; cz++) near.add(world.getChunk(cx, cz));
        }
        // Far apart: 16 chunks on a 1200-block grid, newly generated.
        Stats far = new Stats();
        long start = System.nanoTime();
        int generated = 0;
        for (int i = 0; i < 16; i++) {
            int cx = spawnX + 75 * (i % 4 - 2) + 1000;
            int cz = spawnZ + 75 * (i / 4 - 2) + 1000;
            far.add(world.getChunk(cx, cz));
            generated++;
        }
        long perChunk = (System.nanoTime() - start) / 1_000_000L / generated;
        count.accept("1.18 terrain ms per chunk", (int) perChunk);
        for (Stats stats : new Stats[] {near, far}) {
            String where = stats == near ? "near spawn" : "far apart";
            if (stats.bedrockBottom < stats.columns) fail.accept("1.18 terrain", where + ": bedrock at y 0 in " + stats.bedrockBottom + " of " + stats.columns + " columns");
            if (PortiumBlocks.DEEPSLATE != null && stats.deepslate == 0) fail.accept("1.18 terrain", where + ": no deepslate under y 64");
            if (stats.stoneAboveDeepslateLine == 0) fail.accept("1.18 terrain", where + ": no stone above y 72");
            LOGGER.info("Server test: 1.18 terrain {}: columns {}, heights {} to {} (mean {}), above 256 {}, water at sea level {}, deepslate {}, "
                            + "cave air under y 100 {}, biomes {}", where, stats.columns, stats.minTop, stats.maxTop, stats.sumTop / Math.max(1, stats.columns),
                    stats.above256, stats.seaWater, stats.deepslate, stats.caveAir, stats.biomes);
        }
        // A peak: the highest ground 1.18's density gives on a 128-block grid 16 km across (from the world's origin),
        // generated, to see ground above y 256 (1.18's 192).
        ChunkGenerator118 generator = (ChunkGenerator118) ((ChunkProviderServer) world.getChunkProvider()).chunkGenerator;
        int bestX = 0;
        int bestZ = 0;
        int best = Integer.MIN_VALUE;
        for (int x = -8192; x <= 8192; x += 128) {
            for (int z = -8192; z <= 8192; z += 128) {
                for (int y = 316; y > best; y -= 4) {
                    if (generator.biomes().router().finalDensity.compute(x, y, z) > 0.0D) {
                        best = y;
                        bestX = x;
                        bestZ = z;
                        break;
                    }
                }
            }
        }
        Stats peak = new Stats();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) peak.add(world.getChunk((bestX >> 4) + dx, (bestZ >> 4) + dz));
        }
        LOGGER.info("Server test: 1.18 terrain peak at {} {}: ground by density {} (1.18), ground {} to {}, above 256 {}, biomes {}", bestX, bestZ, best,
                peak.minTop, peak.maxTop, peak.above256, peak.biomes);
        count.accept("1.18 terrain peak ground", peak.maxTop);
        if (best + ChunkGenerator118.OFFSET > 264 && peak.above256 == 0) {
            fail.accept("1.18 terrain", "peak at " + bestX + " " + bestZ + ": density says ground at " + best + " (1.18) but none above y 256");
        }
        long chunks = Math.max(1, ChunkGenerator118.CHUNKS.get());
        LOGGER.info("Server test: 1.18 generator so far: {} chunks, {} ms generating ({} per chunk), {} ms populating, {} height-only fills, {} fluid updates",
                chunks, ChunkGenerator118.GENERATE_NANOS.get() / 1_000_000L, ChunkGenerator118.GENERATE_NANOS.get() / 1_000_000L / chunks,
                ChunkGenerator118.POPULATE_NANOS.get() / 1_000_000L, ChunkGenerator118.HEIGHT_FILLS.get(), ChunkGenerator118.FLUID_UPDATES.get());
        count.accept("1.18 terrain fluid updates per chunk", (int) (ChunkGenerator118.FLUID_UPDATES.get() / chunks));
        count.accept("1.18 terrain highest ground", Math.max(near.maxTop, far.maxTop));
        count.accept("1.18 terrain biomes", far.biomes.size() + near.biomes.size());
        if (far.maxTop <= 140 && near.maxTop <= 140) fail.accept("1.18 terrain", "no ground above y 140 in " + (far.columns + near.columns) + " columns");
        if (far.seaWater + near.seaWater == 0) fail.accept("1.18 terrain", "no water at sea level (y 126) anywhere");
        lushCaves(world, generator, fail, count);
        if (WorldGeneration.is120(world)) {
            biome120(world, generator, "mangrove_swamp", fail, count, PortiumBlocks.MUD, PortiumBlocks.WOODS_120.get("mangrove_log"), PortiumBlocks.MANGROVE_ROOTS,
                    PortiumBlocks.MANGROVE_LEAVES, PortiumBlocks.MANGROVE_PROPAGULE, PortiumBlocks.MUDDY_MANGROVE_ROOTS);
            biome120(world, generator, "cherry_grove", fail, count, PortiumBlocks.WOODS_120.get("cherry_log"), PortiumBlocks.CHERRY_LEAVES, PortiumBlocks.PINK_PETALS);
            biome120(world, generator, "deep_dark", fail, count, PortiumBlocks.SCULK, PortiumBlocks.SCULK_VEIN, PortiumBlocks.SCULK_CATALYST, PortiumBlocks.SCULK_SENSOR,
                    PortiumBlocks.SCULK_SHRIEKER);
        }
        structure(world, "Monument", 90, fail, count); // y 103 up, its pillars reaching down to the floor
        structure(world, "Mansion", 124, fail, count);
        features(world, fail, count);
    }

    /** The nearest of a 1.12 structure 1.18 worlds place, generated around: its lowest block must be at least {@code minY}. */
    private static void structure(WorldServer world, String name, int minY, BiConsumer<String, String> fail, BiConsumer<String, Integer> count) {
        long started = System.nanoTime();
        BlockPos at = world.findNearestStructure(name, world.getSpawnPoint(), false);
        long searchMs = (System.nanoTime() - started) / 1_000_000L;
        if (at == null) {
            LOGGER.info("Server test: 1.18 {}: none found ({} ms)", name, searchMs);
            count.accept("1.18 " + name + " found", 0);
            return;
        }
        int cx = at.getX() >> 4;
        int cz = at.getZ() >> 4;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) world.getChunk(cx + dx, cz + dz);
        }
        int blocks = 0;
        int lowest = Integer.MAX_VALUE;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                Chunk chunk = world.getChunk(cx + dx, cz + dz);
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        for (int y = 1; y < 384; y++) {
                            net.minecraft.block.Block block = chunk.getBlockState(x, y, z).getBlock();
                            boolean ours = "Monument".equals(name) ? block == Blocks.PRISMARINE || block == Blocks.SEA_LANTERN
                                    : block == Blocks.PLANKS && chunk.getBlockState(x, y, z).getValue(net.minecraft.block.BlockPlanks.VARIANT)
                                    == net.minecraft.block.BlockPlanks.EnumType.DARK_OAK;
                            if (ours) {
                                blocks++;
                                lowest = Math.min(lowest, y);
                            }
                        }
                    }
                }
            }
        }
        LOGGER.info("Server test: 1.18 {} at {} (search {} ms): {} blocks, lowest y {}", name, at, searchMs, blocks, lowest);
        count.accept("1.18 " + name + " found", 1);
        count.accept("1.18 " + name + " blocks", blocks);
        if (blocks == 0) fail.accept("1.18 structures", name + " at " + at + " has no blocks");
        else if (lowest < minY) fail.accept("1.18 structures", name + " at " + at + " reaches down to y " + lowest + " (below " + minY + ")");
    }

    /** The nearest lush caves (by 1.18's 3D biome), generated: their features, and the axolotls their spawns offer. */
    private static void lushCaves(WorldServer world, ChunkGenerator118 generator, BiConsumer<String, String> fail, BiConsumer<String, Integer> count) {
        BlockPos found = null;
        search:
        for (int r = 0; r <= 4096; r += 64) {
            for (int x = -r; x <= r; x += 64) {
                for (int z = -r; z <= r; z += 64) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != r) continue;
                    for (int y = -32; y <= 32; y += 16) {
                        if ("lush_caves".equals(generator.biomes().cellId(x >> 2, y >> 2, z >> 2))) {
                            found = new BlockPos(x, y + ChunkGenerator118.OFFSET, z);
                            break search;
                        }
                    }
                }
            }
        }
        if (found == null) {
            LOGGER.info("Server test: 1.18 lush caves: none within 4 km");
            return;
        }
        int cx = found.getX() >> 4;
        int cz = found.getZ() >> 4;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) world.getChunk(cx + dx, cz + dz);
        }
        java.util.Map<String, Integer> blocks = new TreeMap<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Chunk chunk = world.getChunk(cx + dx, cz + dz);
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        for (int y = 1; y < 384; y++) {
                            net.minecraft.block.Block block = chunk.getBlockState(x, y, z).getBlock();
                            if (block == PortiumBlocks.MOSS_BLOCK || block == PortiumBlocks.ROOTED_DIRT || block == PortiumBlocks.HANGING_ROOTS
                                    || block == PortiumBlocks.CAVE_VINES || block == PortiumBlocks.SPORE_BLOSSOM || block == Blocks.CLAY) {
                                blocks.merge(block.getRegistryName().getPath(), 1, Integer::sum);
                            }
                        }
                    }
                }
            }
        }
        java.util.List<net.minecraft.world.biome.Biome.SpawnListEntry> spawns = net.minecraftforge.event.ForgeEventFactory.getPotentialSpawns(world,
                net.minecraft.entity.EnumCreatureType.WATER_CREATURE, found, new java.util.ArrayList<>());
        boolean axolotls = false;
        for (net.minecraft.world.biome.Biome.SpawnListEntry entry : spawns) axolotls |= entry.entityClass.getSimpleName().contains("Axolotl");
        LOGGER.info("Server test: 1.18 lush caves at {}: {}, water creatures there {}", found, blocks, spawns);
        count.accept("1.18 lush caves moss", blocks.getOrDefault("moss_block", 0));
        count.accept("1.18 lush caves rooted dirt", blocks.getOrDefault("rooted_dirt", 0));
        if (!axolotls) fail.accept("1.18 lush caves", "no axolotls among the water creatures at " + found);
        if (!blocks.containsKey("moss_block")) fail.accept("1.18 lush caves", "no moss around " + found);
    }

    /**
     * The nearest 1.20.1 surface biome {@code id} (by its climate cell), generated around: the 1.12 biome there must be
     * Portium's, and each of {@code expected} must be there (the first two at least 20 blocks, the rest at least one).
     */
    private static void biome120(WorldServer world, ChunkGenerator118 generator, String id, BiConsumer<String, String> fail, BiConsumer<String, Integer> count,
                                 net.minecraft.block.Block... expected) {
        String what = "1.20 " + id.replace('_', ' ');
        BlockPos found = null;
        search:
        for (int r = 0; r <= 8192; r += 64) {
            for (int x = -r; x <= r; x += 64) {
                for (int z = -r; z <= r; z += 64) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != r) continue;
                    int top = "deep_dark".equals(id) ? -52 : generator.biomes().estimatedSurface(x, z);
                    if (id.equals(generator.biomes().cellId(x >> 2, top >> 2, z >> 2))) {
                        found = new BlockPos(x, top + ChunkGenerator118.OFFSET, z);
                        break search;
                    }
                }
            }
        }
        if (found == null) {
            fail.accept(what, "none within 8 km");
            return;
        }
        int cx = found.getX() >> 4;
        int cz = found.getZ() >> 4;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) world.getChunk(cx + dx, cz + dz);
        }
        java.util.Map<net.minecraft.block.Block, Integer> blocks = new java.util.HashMap<>();
        java.util.Set<net.minecraft.block.Block> wanted = new java.util.HashSet<>(java.util.Arrays.asList(expected));
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                Chunk chunk = world.getChunk(cx + dx, cz + dz);
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        for (int y = 1; y < 384; y++) {
                            net.minecraft.block.Block block = chunk.getBlockState(x, y, z).getBlock();
                            if (wanted.contains(block)) blocks.merge(block, 1, Integer::sum);
                        }
                    }
                }
            }
        }
        net.minecraft.world.biome.Biome biome = world.getBiome(found);
        java.util.Map<String, Integer> named = new TreeMap<>();
        for (java.util.Map.Entry<net.minecraft.block.Block, Integer> e : blocks.entrySet()) named.put(e.getKey().getRegistryName().getPath(), e.getValue());
        LOGGER.info("Server test: {} at {} (1.12 biome {}): {}", what, found, biome.getRegistryName(), named);
        count.accept(what + " found", 1);
        if (!"deep_dark".equals(id) && (!(biome instanceof com.michaelsebero.portium.world.biome.Biome118)
                || !((com.michaelsebero.portium.world.biome.Biome118) biome).kind.name().equalsIgnoreCase(id))) {
            fail.accept(what, "the 1.12 biome at " + found + " is " + biome.getRegistryName());
        }
        for (int i = 0; i < expected.length; i++) {
            if (expected[i] == null) continue;
            int n = blocks.getOrDefault(expected[i], 0);
            count.accept(what + " " + expected[i].getRegistryName().getPath(), n);
            if (n < (i < 2 ? 20 : 1)) fail.accept(what, "only " + n + " " + expected[i].getRegistryName().getPath() + " around " + found);
        }
    }

    /** The cave and height features, counted in every populated chunk loaded. */
    private static void features(WorldServer world, BiConsumer<String, String> fail, BiConsumer<String, Integer> count) {
        java.util.Map<String, Integer> found = new TreeMap<>();
        int chunks = 0;
        for (Chunk chunk : new java.util.ArrayList<>(world.getChunkProvider().getLoadedChunks())) {
            if (!chunk.isTerrainPopulated()) continue;
            chunks++;
            for (net.minecraft.world.chunk.storage.ExtendedBlockStorage storage : chunk.getBlockStorageArray()) {
                if (storage == null || storage.isEmpty()) continue;
                for (int y = 0; y < 16; y++) {
                    int worldY = storage.getYLocation() + y;
                    for (int x = 0; x < 16; x++) {
                        for (int z = 0; z < 16; z++) {
                            net.minecraft.block.Block block = storage.get(x, y, z).getBlock();
                            String key = null;
                            if (block == Blocks.AIR || block == Blocks.STONE) continue;
                            if (block == PortiumBlocks.BUDDING_AMETHYST) key = "budding amethyst";
                            else if (block == PortiumBlocks.AMETHYST_BLOCK) key = "amethyst";
                            else if (block == PortiumBlocks.CALCITE) key = "calcite";
                            else if (block == PortiumBlocks.GLOW_LICHEN) key = "glow lichen";
                            else if (block == PortiumBlocks.DRIPSTONE_BLOCK) key = "dripstone block";
                            else if (block == PortiumBlocks.POINTED_DRIPSTONE) key = "pointed dripstone";
                            else if (block == PortiumBlocks.ROOTED_DIRT) key = "rooted dirt";
                            else if (block == PortiumBlocks.HANGING_ROOTS) key = "hanging roots";
                            else if (block == PortiumBlocks.AZALEA_LEAVES || block == PortiumBlocks.FLOWERING_AZALEA_LEAVES) key = "azalea leaves";
                            else if ((block == Blocks.LOG || block == Blocks.LOG2) && worldY >= 256) key = "logs above 256";
                            else if (block == Blocks.LAVA && worldY <= ChunkGenerator118.OFFSET - 55) key = "lava under -55";
                            if (key != null) found.merge(key, 1, Integer::sum);
                        }
                    }
                }
            }
        }
        LOGGER.info("Server test: 1.18 features in {} populated chunks: {}", chunks, found);
        count.accept("1.18 features populated chunks", chunks);
        for (java.util.Map.Entry<String, Integer> entry : found.entrySet()) count.accept("1.18 features " + entry.getKey(), entry.getValue());
        if (chunks >= 100) {
            if (!found.containsKey("glow lichen")) fail.accept("1.18 features", "no glow lichen in " + chunks + " chunks");
            if (!found.containsKey("calcite")) fail.accept("1.18 features", "no geodes (calcite) in " + chunks + " chunks");
        }
    }

    private static final class Stats {
        int columns;
        int bedrockBottom;
        int deepslate;
        int stoneAboveDeepslateLine;
        int minTop = Integer.MAX_VALUE;
        int maxTop;
        long sumTop;
        int above256;
        int seaWater;
        int caveAir;
        final TreeMap<String, Integer> biomes = new TreeMap<>();

        void add(Chunk chunk) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    this.columns++;
                    if (chunk.getBlockState(x, 0, z).getBlock() == Blocks.BEDROCK) this.bedrockBottom++;
                    int top = 0;
                    for (int y = 400; y > 0; y--) {
                        IBlockState state = chunk.getBlockState(x, y, z);
                        if (state.getMaterial() != Material.AIR && state.getMaterial() != Material.WATER && state.getMaterial() != Material.LEAVES
                                && state.getMaterial() != Material.WOOD && state.getMaterial() != Material.PLANTS && state.getMaterial() != Material.VINE
                                && state.getMaterial() != Material.SNOW) {
                            top = y;
                            break;
                        }
                    }
                    this.minTop = Math.min(this.minTop, top);
                    this.maxTop = Math.max(this.maxTop, top);
                    this.sumTop += top;
                    if (top >= 256) this.above256++;
                    if (chunk.getBlockState(x, ChunkGenerator118.SEA_LEVEL - 1, z).getMaterial() == Material.WATER) this.seaWater++;
                    for (int y = 1; y < 64; y += 3) {
                        if (chunk.getBlockState(x, y, z).getBlock() == PortiumBlocks.DEEPSLATE) this.deepslate++;
                    }
                    for (int y = 1; y < Math.min(100, top); y += 3) {
                        if (chunk.getBlockState(x, y, z).getMaterial() == Material.AIR) this.caveAir++;
                    }
                    Block above = chunk.getBlockState(x, 80, z).getBlock();
                    if (above == Blocks.STONE) this.stoneAboveDeepslateLine++;
                }
            }
            Biome biome = chunk.getBiome(new net.minecraft.util.math.BlockPos(chunk.x << 4 | 8, 0, chunk.z << 4 | 8), chunk.getWorld().getBiomeProvider());
            this.biomes.merge(biome.getRegistryName() == null ? "?" : biome.getRegistryName().getPath(), 1, Integer::sum);
        }
    }

    private Terrain118Test() {}
}
