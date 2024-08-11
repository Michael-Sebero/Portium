package com.michaelsebero.portium.world.v118.gen;

import com.michaelsebero.extendedbuildheight.api.BuildHeight;
import com.michaelsebero.portium.world.biome.Biome118;
import com.michaelsebero.portium.world.gen.jigsaw.JigsawStructures;
import com.michaelsebero.portium.world.v118.biome.BiomeProvider118;
import com.michaelsebero.portium.world.v118.surface.SurfaceSystem118;
import com.michaelsebero.portium.world.v118.terrain.Blocks118;
import com.michaelsebero.portium.world.v118.terrain.NoiseChunk118;
import com.michaelsebero.portium.world.v118.terrain.NoiseRouter118;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldEntitySpawner;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.feature.WorldGenDungeons;
import net.minecraft.world.gen.feature.WorldGenLakes;
import net.minecraft.world.gen.structure.ComponentScatteredFeaturePieces;
import net.minecraft.world.gen.structure.MapGenMineshaft;
import net.minecraft.world.gen.structure.MapGenScatteredFeature;
import net.minecraft.world.gen.structure.MapGenStronghold;
import net.minecraft.world.gen.structure.MapGenStructure;
import net.minecraft.world.gen.structure.MapGenVillage;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.terraingen.InitMapGenEvent;
import net.minecraftforge.event.terraingen.PopulateChunkEvent;
import net.minecraftforge.event.terraingen.TerrainGen;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 1.18.2's Overworld for worlds of 1.18.2 generation (NoiseBasedChunkGenerator with the "overworld" noise settings):
 * the noise router's terrain, aquifers and ore veins, then 1.18's surface rules, written straight into the chunk's
 * sections since 1.12's chunk primer is only 256 tall.
 *
 * <p>1.18's world runs from y -64 to 319; Extended Build Height has no negative heights, so it is generated 64 blocks
 * up, y 0 to 383, and sea level is 127. Population puts 1.12's structures (mineshafts, strongholds, temples; Portium's
 * jigsaw villages and outposts), 1.12's biome decoration with 1.18's ores in place of 1.12's, 1.18's lava lakes and
 * monster rooms, lush caves and dripstone caves, and the fluids the aquifers left next to air.
 */
public class ChunkGenerator118 implements IChunkGenerator {

    /** How far 1.18's heights are raised: world y = 1.18 y + OFFSET. */
    public static final int OFFSET = -NoiseRouter118.MIN_Y;
    public static final int SEA_LEVEL = NoiseRouter118.SEA_LEVEL + OFFSET;
    private static final int HEIGHT = NoiseRouter118.HEIGHT;
    /** MapGenStructure's generate takes a primer it never writes to. */
    private static final ChunkPrimer UNUSED_PRIMER = new ChunkPrimer();

    private final World world;
    private final long seed;
    private final boolean mapFeatures;
    private final BiomeProvider118 biomes;
    private final NoiseRouter118 router;
    private final SurfaceSystem118 surface;
    private final Ores118 ores;
    private final CaveFeatures118 caveFeatures;
    private final Geodes118 geodes;
    private final Carvers118 carvers;
    private final Random rand;
    /** The world's height above OFFSET that 1.18's terrain may fill (384 with Extended Build Height's default 512). */
    private final int topY;
    private final Long2ObjectOpenHashMap<long[]> pendingFluids = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectLinkedOpenHashMap<int[]> heights = new Long2ObjectLinkedOpenHashMap<>();
    /** Counts for the server test: chunks generated, terrain filled only for heights, fluid updates scheduled. */
    public static final java.util.concurrent.atomic.AtomicLong CHUNKS = new java.util.concurrent.atomic.AtomicLong();
    public static final java.util.concurrent.atomic.AtomicLong HEIGHT_FILLS = new java.util.concurrent.atomic.AtomicLong();
    public static final java.util.concurrent.atomic.AtomicLong FLUID_UPDATES = new java.util.concurrent.atomic.AtomicLong();
    public static final java.util.concurrent.atomic.AtomicLong GENERATE_NANOS = new java.util.concurrent.atomic.AtomicLong();
    public static final java.util.concurrent.atomic.AtomicLong POPULATE_NANOS = new java.util.concurrent.atomic.AtomicLong();
    private MapGenStronghold stronghold = new MapGenStronghold();
    private MapGenVillage village = new MapGenVillage();
    private MapGenMineshaft mineshaft = new MapGenMineshaft();
    private MapGenScatteredFeature scattered = new Scattered();
    private net.minecraft.world.gen.structure.StructureOceanMonument monument = new Structures118.Monument();
    private net.minecraft.world.gen.structure.WoodlandMansion mansion = new Structures118.Mansion(this);

    public ChunkGenerator118(World world, long seed, boolean mapFeatures, BiomeProvider118 biomes) {
        this.world = world;
        this.seed = seed;
        this.mapFeatures = mapFeatures;
        this.biomes = biomes;
        this.router = biomes.router();
        this.surface = new SurfaceSystem118(this.router, this::coldEnoughToSnow);
        this.ores = new Ores118(biomes);
        this.caveFeatures = new CaveFeatures118(biomes);
        this.geodes = new Geodes118(seed);
        this.carvers = new Carvers118(seed);
        this.rand = new Random(seed);
        this.topY = Math.min(BuildHeight.getBuildHeight(world), OFFSET + HEIGHT);
        world.setSeaLevel(SEA_LEVEL);
        this.stronghold = (MapGenStronghold) TerrainGen.getModdedMapGen(this.stronghold, InitMapGenEvent.EventType.STRONGHOLD);
        this.village = (MapGenVillage) TerrainGen.getModdedMapGen(this.village, InitMapGenEvent.EventType.VILLAGE);
        this.mineshaft = (MapGenMineshaft) TerrainGen.getModdedMapGen(this.mineshaft, InitMapGenEvent.EventType.MINESHAFT);
        this.scattered = (MapGenScatteredFeature) TerrainGen.getModdedMapGen(this.scattered, InitMapGenEvent.EventType.SCATTERED_FEATURE);
        this.monument = (net.minecraft.world.gen.structure.StructureOceanMonument) TerrainGen.getModdedMapGen(this.monument, InitMapGenEvent.EventType.OCEAN_MONUMENT);
        this.mansion = (net.minecraft.world.gen.structure.WoodlandMansion) TerrainGen.getModdedMapGen(this.mansion, InitMapGenEvent.EventType.WOODLAND_MANSION);
    }

    public BiomeProvider118 biomes() {
        return this.biomes;
    }

    private boolean coldEnoughToSnow(String id, int x, int y, int z) {
        Biome biome = this.biomes.biome(id);
        return Biome118.temperature118(biome.getTemperature(new BlockPos(x, 0, z)), x, y, z) < 0.15F;
    }

    /** The terrain of one chunk, 1.18's heights, (lx * 16 + lz) * 384 + (y + 64), and the column heights it ends with. */
    private final class Terrain implements SurfaceSystem118.Column {
        final IBlockState[] blocks = new IBlockState[16 * 16 * HEIGHT];
        /** Per column (lx * 16 + lz): the highest block that isn't air (1.18's heights), MIN_Y - 1 for none. */
        final int[] top = new int[256];
        final NoiseChunk118 noise;

        Terrain(int chunkX, int chunkZ) {
            this.noise = new NoiseChunk118(ChunkGenerator118.this.router, chunkX, chunkZ);
            this.noise.fill(this.blocks);
            for (int column = 0; column < 256; column++) {
                int y = HEIGHT - 1;
                while (y >= 0 && this.blocks[column * HEIGHT + y] == Blocks118.AIR) y--;
                this.top[column] = y + NoiseRouter118.MIN_Y;
            }
        }

        @Override
        public IBlockState get(int lx, int y, int lz) {
            int iy = y - NoiseRouter118.MIN_Y;
            return iy < 0 || iy >= HEIGHT ? Blocks118.AIR : this.blocks[(lx * 16 + lz) * HEIGHT + iy];
        }

        @Override
        public void set(int lx, int y, int lz, IBlockState state) {
            int iy = y - NoiseRouter118.MIN_Y;
            if (iy < 0 || iy >= HEIGHT) return;
            int column = lx * 16 + lz;
            this.blocks[column * HEIGHT + iy] = state;
            if (state.getMaterial() != Material.AIR) {
                if (y > this.top[column]) this.top[column] = y;
            } else if (y == this.top[column]) {
                int t = iy - 1;
                while (t >= 0 && this.blocks[column * HEIGHT + t].getMaterial() == Material.AIR) t--;
                this.top[column] = t + NoiseRouter118.MIN_Y;
            }
        }

        @Override
        public int surfaceHeight(int lx, int lz) {
            return this.top[lx * 16 + lz];
        }
    }

    @Override
    public Chunk generateChunk(int x, int z) {
        long started = System.nanoTime();
        try {
            return this.generate(x, z);
        } finally {
            CHUNKS.incrementAndGet();
            GENERATE_NANOS.addAndGet(System.nanoTime() - started);
        }
    }

    private Chunk generate(int x, int z) {
        this.rand.setSeed((long) x * 341873128712L + (long) z * 132897987541L);
        Terrain terrain = new Terrain(x, z);
        // Structures are laid out by the terrain's heights before it's fitted around them (as surfaceHeights gives them).
        this.rememberHeights(x, z, terrain);
        if (this.mapFeatures) this.fit(terrain, x, z);
        Map<Long, String> cells = new HashMap<>();
        this.surface.buildSurface(terrain, terrain.noise, (bx, by, bz) -> this.biomes.idAt(bx, by, bz, cells), x, z);
        this.carvers.carve(terrain, terrain.noise, x, z);
        if (this.mapFeatures) {
            if (!JigsawStructures.replacesVillages(this.world)) this.village.generate(this.world, x, z, UNUSED_PRIMER);
            this.mineshaft.generate(this.world, x, z, UNUSED_PRIMER);
            this.stronghold.generate(this.world, x, z, UNUSED_PRIMER);
            this.scattered.generate(this.world, x, z, UNUSED_PRIMER);
            this.monument.generate(this.world, x, z, UNUSED_PRIMER);
            this.mansion.generate(this.world, x, z, UNUSED_PRIMER);
        }
        Chunk chunk = new Chunk(this.world, x, z);
        ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
        boolean skylight = this.world.provider.hasSkyLight();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int column = (lx * 16 + lz) * HEIGHT;
                for (int iy = 0; iy < HEIGHT; iy++) {
                    IBlockState state = terrain.blocks[column + iy];
                    if (state.getMaterial() == Material.AIR) continue;
                    int y = iy;
                    if (y >= this.topY || (y >> 4) >= sections.length) continue;
                    ExtendedBlockStorage section = sections[y >> 4];
                    if (section == Chunk.NULL_BLOCK_STORAGE) sections[y >> 4] = section = new ExtendedBlockStorage(y & ~15, skylight);
                    section.set(lx, y & 15, lz, state);
                }
            }
        }
        // A column's biome: 1.18's at its surface.
        byte[] ids = chunk.getBiomeArray();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int bx = (x << 4) + lx;
                int bz = (z << 4) + lz;
                int surfaceY = Math.max(terrain.top[lx * 16 + lz], NoiseRouter118.MIN_Y) + 1;
                ids[lz << 4 | lx] = (byte) Biome.getIdForBiome(this.biomes.biome(this.biomes.idAt(bx, surfaceY, bz, cells)));
            }
        }
        if (!terrain.noise.fluidUpdates.isEmpty()) {
            synchronized (this.pendingFluids) {
                this.pendingFluids.put(ChunkPos.asLong(x, z), terrain.noise.fluidUpdates.toLongArray());
            }
        }
        chunk.generateSkylightMap();
        chunk.resetRelightChecks();
        return chunk;
    }

    private void rememberHeights(int x, int z, Terrain terrain) {
        int[] columns = new int[256];
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int top = terrain.top[lx * 16 + lz];
                IBlockState state = terrain.get(lx, top, lz);
                columns[lz << 4 | lx] = top + OFFSET + 1 | (state.getMaterial() == Material.WATER ? WATER : 0);
            }
        }
        synchronized (this.heights) {
            this.heights.putAndMoveToFirst(ChunkPos.asLong(x, z), columns);
            if (this.heights.size() > 1024) this.heights.removeLast();
        }
    }

    /** 1.18+'s beardifier: the terrain makes room for jigsaw structures (JigsawStructures.fitTerrain118). */
    private void fit(Terrain terrain, int chunkX, int chunkZ) {
        List<net.minecraft.world.gen.structure.StructureBoundingBox> boxes = JigsawStructures.terrainFitNear118(this.world, chunkX, chunkZ);
        if (com.michaelsebero.portium.world.WorldGeneration.is120(this.world)) {
            // 1.20.1 buries strongholds (terrain_adaptation "bury", ground level delta 0): caves around their rooms fill.
            // generate() records the starts within 8 chunks, which this chunk's pieces come from.
            this.stronghold.generate(this.world, chunkX, chunkZ, UNUSED_PRIMER);
            int minX = chunkX << 4, minZ = chunkZ << 4;
            net.minecraft.world.gen.structure.StructureBoundingBox area = new net.minecraft.world.gen.structure.StructureBoundingBox(minX - 12, 0, minZ - 12,
                    minX + 27, HEIGHT, minZ + 27);
            for (net.minecraft.world.gen.structure.StructureStart start
                    : ((com.michaelsebero.portium.mixin.accessor.MapGenStructureAccessor) this.stronghold).portium$getStructureMap().values()) {
                if (!start.isSizeableStructure() || !start.getBoundingBox().intersectsWith(area)) continue;
                if (boxes.isEmpty()) boxes = new ArrayList<>();
                for (net.minecraft.world.gen.structure.StructureComponent piece : start.getComponents()) {
                    if (piece.getBoundingBox().intersectsWith(area)) {
                        boxes.add(new JigsawStructures.FitBox(piece.getBoundingBox(), 0, JigsawStructures.BURY));
                    }
                }
            }
        }
        if (boxes.isEmpty()) return;
        JigsawStructures.fitTerrain118(terrain.blocks, HEIGHT, chunkX, chunkZ, boxes, Blocks118.STONE, Blocks118.WATER, SEA_LEVEL);
        for (int column = 0; column < 256; column++) {
            int y = HEIGHT - 1;
            while (y >= 0 && terrain.blocks[column * HEIGHT + y] == Blocks118.AIR) y--;
            terrain.top[column] = y + NoiseRouter118.MIN_Y;
        }
    }

    /**
     * The heights after the terrain is fitted around structures, as the chunk is generated (same format as
     * {@link #surfaceHeights}): what terrain-matching pieces (streets) follow. Not remembered.
     */
    /** Tests: a chunk's blocks after the fit, before its surface and carvers ({@code [(lx * 16 + lz) * height + y]}, world y). */
    public IBlockState[] fittedTerrain(int chunkX, int chunkZ) {
        Terrain terrain = new Terrain(chunkX, chunkZ);
        if (this.mapFeatures) this.fit(terrain, chunkX, chunkZ);
        return terrain.blocks;
    }

    public static int terrainHeight() {
        return HEIGHT;
    }

    public int[] fittedSurfaceHeights(int chunkX, int chunkZ) {
        Terrain terrain = new Terrain(chunkX, chunkZ);
        if (this.mapFeatures) this.fit(terrain, chunkX, chunkZ);
        int[] columns = new int[256];
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int top = terrain.top[lx * 16 + lz];
                IBlockState state = terrain.get(lx, top, lz);
                columns[lz << 4 | lx] = top + OFFSET + 1 | (state.getMaterial() == Material.WATER ? WATER : 0);
            }
        }
        return columns;
    }

    /** Marks a column height of {@link #surfaceHeights} whose top block is water. */
    public static final int WATER = 1 << 16;

    /**
     * The terrain's heights in a chunk (world heights: one above the top block, | WATER where that is water), z << 4 | x,
     * whether or not the chunk exists; for placing structures before their chunks are generated.
     */
    public int[] surfaceHeights(int chunkX, int chunkZ) {
        long key = ChunkPos.asLong(chunkX, chunkZ);
        synchronized (this.heights) {
            int[] known = this.heights.get(key);
            if (known != null) return known;
        }
        HEIGHT_FILLS.incrementAndGet();
        Terrain terrain = new Terrain(chunkX, chunkZ);
        this.rememberHeights(chunkX, chunkZ, terrain);
        synchronized (this.heights) {
            return this.heights.get(key);
        }
    }

    @Override
    public void populate(int x, int z) {
        long started = System.nanoTime();
        // EBH shows population the vanilla height (256) so old generators keep their output; 1.18's land reaches
        // y 319 there (383 here), and 1.12's trees and features check world.getHeight(): this world's population sees
        // its full height.
        boolean vanillaHeight = com.michaelsebero.extendedbuildheight.core.Heights.advertised(this.world)
                != com.michaelsebero.extendedbuildheight.core.Heights.of(this.world);
        if (vanillaHeight) com.michaelsebero.extendedbuildheight.core.Heights.endPopulation();
        try {
            this.decorate(x, z);
        } finally {
            if (vanillaHeight) com.michaelsebero.extendedbuildheight.core.Heights.beginPopulation();
            POPULATE_NANOS.addAndGet(System.nanoTime() - started);
        }
    }

    private void decorate(int x, int z) {
        BlockFalling.fallInstantly = true;
        int bx = x * 16;
        int bz = z * 16;
        BlockPos corner = new BlockPos(bx, 0, bz);
        Biome biome = this.world.getBiome(corner.add(16, 0, 16));
        this.rand.setSeed(this.world.getSeed());
        long a = this.rand.nextLong() / 2L * 2L + 1L;
        long b = this.rand.nextLong() / 2L * 2L + 1L;
        this.rand.setSeed((long) x * a + (long) z * b ^ this.world.getSeed());
        boolean village = false;
        ChunkPos chunkPos = new ChunkPos(x, z);
        ForgeEventFactory.onChunkPopulate(true, this, this.world, this.rand, x, z, false);
        if (this.mapFeatures) {
            this.mineshaft.generateStructure(this.world, this.rand, chunkPos);
            if (!JigsawStructures.replacesVillages(this.world)) village = this.village.generateStructure(this.world, this.rand, chunkPos);
            this.stronghold.generateStructure(this.world, this.rand, chunkPos);
            this.scattered.generateStructure(this.world, this.rand, chunkPos);
            this.monument.generateStructure(this.world, this.rand, chunkPos);
            this.mansion.generateStructure(this.world, this.rand, chunkPos);
        }
        this.updateFluids(x, z);
        // 1.18's lava lakes: underground (one chunk in 9, anywhere up to the top) and on the surface (one in 200).
        if (!village && TerrainGen.populate(this, this.world, this.rand, x, z, village, PopulateChunkEvent.Populate.EventType.LAVA)) {
            if (this.rand.nextInt(9) == 0) {
                int y = OFFSET + this.rand.nextInt(Math.max(1, this.topY - OFFSET));
                new WorldGenLakes(Blocks.LAVA).generate(this.world, this.rand, corner.add(this.rand.nextInt(16) + 8, y, this.rand.nextInt(16) + 8));
            }
            if (this.rand.nextInt(200) == 0) {
                BlockPos top = this.world.getHeight(corner.add(this.rand.nextInt(16) + 8, 0, this.rand.nextInt(16) + 8));
                new WorldGenLakes(Blocks.LAVA).generate(this.world, this.rand, top);
            }
        }
        // 1.18's monster rooms: 10 tries from y 0 to the top, 4 deep ones from -58 to -1.
        if (TerrainGen.populate(this, this.world, this.rand, x, z, village, PopulateChunkEvent.Populate.EventType.DUNGEON)) {
            for (int i = 0; i < 14; i++) {
                int y = i < 10 ? OFFSET + this.rand.nextInt(Math.max(1, this.topY - OFFSET)) : OFFSET - 58 + this.rand.nextInt(58);
                new WorldGenDungeons().generate(this.world, this.rand, corner.add(this.rand.nextInt(16) + 8, y, this.rand.nextInt(16) + 8));
            }
        }
        this.geodes.generate(this.world, this.rand, x, z, this.topY);
        this.ores.generate(this.world, this.rand, x, z, this.topY);
        this.caveFeatures.generate(this.world, this.rand, x, z);
        biome.decorate(this.world, this.rand, corner);
        if (TerrainGen.populate(this, this.world, this.rand, x, z, village, PopulateChunkEvent.Populate.EventType.ANIMALS)) {
            WorldEntitySpawner.performWorldGenSpawning(this.world, biome, bx + 8, bz + 8, 16, 16, this.rand);
        }
        BlockPos centre = corner.add(8, 0, 8);
        if (TerrainGen.populate(this, this.world, this.rand, x, z, village, PopulateChunkEvent.Populate.EventType.ICE)) {
            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    BlockPos above = this.world.getPrecipitationHeight(centre.add(dx, 0, dz));
                    BlockPos below = above.down();
                    if (this.world.canBlockFreezeWater(below)) this.world.setBlockState(below, Blocks.ICE.getDefaultState(), 2);
                    if (this.world.canSnowAt(above, true)) this.world.setBlockState(above, Blocks.SNOW_LAYER.getDefaultState(), 2);
                }
            }
        }
        ForgeEventFactory.onChunkPopulate(false, this, this.world, this.rand, x, z, village);
        BlockFalling.fallInstantly = false;
    }

    /** The aquifers' fluids next to air (1.18's post-processing): they start flowing once their chunk is populated. */
    private void updateFluids(int x, int z) {
        long[] fluids;
        synchronized (this.pendingFluids) {
            fluids = this.pendingFluids.remove(ChunkPos.asLong(x, z));
        }
        if (fluids == null) return;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (long packed : fluids) {
            pos.setPos(NoiseChunk118.unpackX(packed), NoiseChunk118.unpackY(packed) + OFFSET, NoiseChunk118.unpackZ(packed));
            IBlockState state = this.world.getBlockState(pos);
            if (!(state.getBlock() instanceof BlockLiquid)) continue;
            // 1.18 ticks every marked fluid once, which does nothing where it can't spread; 1.12 only needs the ones
            // that can (air below or beside), and only looks beside where that chunk is loaded.
            if (!this.canFlow(pos)) continue;
            Material material = state.getMaterial();
            BlockLiquid flowing = BlockLiquid.getFlowingBlock(material);
            this.world.setBlockState(pos, flowing.getDefaultState().withProperty(BlockLiquid.LEVEL, state.getValue(BlockLiquid.LEVEL)), 2);
            this.world.scheduleUpdate(pos.toImmutable(), flowing, flowing.tickRate(this.world));
            FLUID_UPDATES.incrementAndGet();
        }
    }

    private boolean canFlow(BlockPos pos) {
        if (this.world.isAirBlock(pos.down())) return true;
        for (net.minecraft.util.EnumFacing facing : net.minecraft.util.EnumFacing.Plane.HORIZONTAL) {
            BlockPos next = pos.offset(facing);
            if (this.world.isBlockLoaded(next) && this.world.isAirBlock(next)) return true;
        }
        return false;
    }

    @Override
    public boolean generateStructures(Chunk chunk, int x, int z) {
        return false;
    }

    @Override
    public List<Biome.SpawnListEntry> getPossibleCreatures(EnumCreatureType type, BlockPos pos) {
        Biome biome = this.world.getBiome(pos);
        if (this.mapFeatures && type == EnumCreatureType.MONSTER && this.scattered.isSwampHut(pos)) return this.scattered.getMonsters();
        if (this.mapFeatures && type == EnumCreatureType.MONSTER && this.monument.isPositionInStructure(this.world, pos)) return this.monument.getMonsters();
        return biome.getSpawnableList(type);
    }

    @Override
    public boolean isInsideStructure(World world, String structureName, BlockPos pos) {
        if (!this.mapFeatures) return false;
        if (JigsawStructures.isOurs(structureName)) return JigsawStructures.isInside(world, structureName, pos);
        MapGenStructure structure = this.structure(structureName);
        return structure != null && structure.isInsideStructure(pos);
    }

    @Nullable
    @Override
    public BlockPos getNearestStructurePos(World world, String structureName, BlockPos position, boolean findUnexplored) {
        if (!this.mapFeatures) return null;
        if (JigsawStructures.isOurs(structureName)) return JigsawStructures.findNearest(world, structureName, position);
        MapGenStructure structure = this.structure(structureName);
        return structure != null ? structure.getNearestStructurePos(world, position, findUnexplored) : null;
    }

    @Nullable
    private MapGenStructure structure(String name) {
        switch (name) {
            case "Stronghold": return this.stronghold;
            case "Mineshaft": return this.mineshaft;
            case "Temple": return this.scattered;
            case "Monument": return this.monument;
            case "Mansion": return this.mansion;
            case "Village": return JigsawStructures.replacesVillages(this.world) ? null : this.village;
            default: return null;
        }
    }

    @Override
    public void recreateStructures(Chunk chunk, int x, int z) {
        if (!this.mapFeatures) return;
        if (!JigsawStructures.replacesVillages(this.world)) this.village.generate(this.world, x, z, UNUSED_PRIMER);
        this.mineshaft.generate(this.world, x, z, UNUSED_PRIMER);
        this.stronghold.generate(this.world, x, z, UNUSED_PRIMER);
        this.scattered.generate(this.world, x, z, UNUSED_PRIMER);
        this.monument.generate(this.world, x, z, UNUSED_PRIMER);
        this.mansion.generate(this.world, x, z, UNUSED_PRIMER);
    }

    /**
     * 1.12's temples, huts and igloos. Desert temples are the one kind 1.12 builds at a fixed height (y 64, its
     * deserts' ground); here they are raised to the ground of 1.18's terrain under their middle.
     */
    private final class Scattered extends MapGenScatteredFeature {

        @Override
        protected StructureStart getStructureStart(int chunkX, int chunkZ) {
            StructureStart start = super.getStructureStart(chunkX, chunkZ);
            for (StructureComponent component : start.getComponents()) {
                if (component instanceof ComponentScatteredFeaturePieces.DesertPyramid && component.getBoundingBox().minY == 64) {
                    int[] heights = ChunkGenerator118.this.surfaceHeights(chunkX, chunkZ);
                    int ground = heights[8 << 4 | 8] & (WATER - 1);
                    int dy = ground - 2 - 64;
                    component.offset(0, dy, 0);
                    start.getBoundingBox().offset(0, dy, 0);
                }
            }
            return start;
        }
    }
}
