package com.michaelsebero.portium.world.v118.terrain;

import com.michaelsebero.portium.world.v118.noise.Mth118;
import com.michaelsebero.portium.world.v118.noise.RandomSource118;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.block.state.IBlockState;

import java.util.Arrays;

/**
 * 1.18.2's NoiseChunk and its block state rules for one chunk: the interpolated functions' values at the cell corners,
 * trilinear interpolation between them, the aquifer (NoiseBasedAquifer) and the ore veins (OreVeinifier). Blocks are
 * written to a column buffer at 1.18's heights, {@code (x * 16 + z) * 384 + y + 64}.
 */
public final class NoiseChunk118 {

    public static final int HEIGHT = NoiseRouter118.HEIGHT;
    private static final int CELLS_XZ = 16 / NoiseRouter118.CELL_WIDTH;
    private static final int CELLS_Y = HEIGHT / NoiseRouter118.CELL_HEIGHT;
    private static final int MIN_CELL_Y = NoiseRouter118.MIN_Y / NoiseRouter118.CELL_HEIGHT;

    private final NoiseRouter118 router;
    final int minX;
    final int minZ;
    /** [interpolator][cell x corner][cell y corner][cell z corner]. */
    private final double[][][][] corners;
    boolean interpolating;
    private int cellX;
    private int cellY;
    private int cellZ;
    private double fx;
    private double fy;
    private double fz;
    private final Long2IntOpenHashMap preliminarySurface = new Long2IntOpenHashMap();
    private final Aquifer aquifer;
    /** Water and lava the aquifer placed next to other fluid levels, to be updated when the chunk is populated. */
    public final LongArrayList fluidUpdates = new LongArrayList();

    public NoiseChunk118(NoiseRouter118 router, int chunkX, int chunkZ) {
        this.router = router;
        this.minX = chunkX << 4;
        this.minZ = chunkZ << 4;
        this.preliminarySurface.defaultReturnValue(Integer.MIN_VALUE);
        int n = router.interpolators.size();
        this.corners = new double[n][CELLS_XZ + 1][CELLS_Y + 1][CELLS_XZ + 1];
        DensityFunction118.Context c = new DensityFunction118.Context();
        for (int i = 0; i < n; i++) {
            DensityFunction118 f = router.interpolators.get(i).wrapped();
            double[][][] values = this.corners[i];
            for (int cx = 0; cx <= CELLS_XZ; cx++) {
                for (int cz = 0; cz <= CELLS_XZ; cz++) {
                    for (int cy = 0; cy <= CELLS_Y; cy++) {
                        values[cx][cy][cz] = f.compute(c.set(this.minX + cx * NoiseRouter118.CELL_WIDTH, (cy + MIN_CELL_Y) * NoiseRouter118.CELL_HEIGHT,
                                this.minZ + cz * NoiseRouter118.CELL_WIDTH));
                    }
                }
            }
        }
        this.aquifer = new Aquifer(chunkX, chunkZ);
    }

    double interpolated(int index) {
        double[][][] v = this.corners[index];
        int x = this.cellX;
        int y = this.cellY;
        int z = this.cellZ;
        return Mth118.lerp3(this.fx, this.fy, this.fz, v[x][y][z], v[x + 1][y][z], v[x][y + 1][z], v[x + 1][y + 1][z], v[x][y][z + 1],
                v[x + 1][y][z + 1], v[x][y + 1][z + 1], v[x + 1][y + 1][z + 1]);
    }

    /** Fills the buffer: stone (null), water, lava, air and ore veins, as 1.18's doFill. Returns the buffer. */
    public IBlockState[] fill(IBlockState[] blocks) {
        DensityFunction118.Context c = new DensityFunction118.Context();
        c.chunk = this;
        this.interpolating = true;
        try {
            for (int lx = 0; lx < 16; lx++) {
                this.cellX = lx / NoiseRouter118.CELL_WIDTH;
                this.fx = (double) (lx % NoiseRouter118.CELL_WIDTH) / NoiseRouter118.CELL_WIDTH;
                for (int lz = 0; lz < 16; lz++) {
                    this.cellZ = lz / NoiseRouter118.CELL_WIDTH;
                    this.fz = (double) (lz % NoiseRouter118.CELL_WIDTH) / NoiseRouter118.CELL_WIDTH;
                    int column = (lx * 16 + lz) * HEIGHT;
                    for (int iy = HEIGHT - 1; iy >= 0; iy--) {
                        int y = iy + NoiseRouter118.MIN_Y;
                        this.cellY = iy / NoiseRouter118.CELL_HEIGHT;
                        this.fy = (double) (iy % NoiseRouter118.CELL_HEIGHT) / NoiseRouter118.CELL_HEIGHT;
                        c.set(this.minX + lx, y, this.minZ + lz);
                        double density = this.router.finalDensity.compute(c);
                        IBlockState state = this.aquifer.computeSubstance(c, density);
                        if (state == null) state = this.oreVein(c);
                        if (state == null) state = Blocks118.STONE;
                        blocks[column + iy] = state;
                        if (this.aquifer.shouldScheduleFluidUpdate && state != Blocks118.AIR && state.getMaterial().isLiquid()) {
                            this.fluidUpdates.add(pack(this.minX + lx, y, this.minZ + lz));
                        }
                    }
                }
            }
        } finally {
            this.interpolating = false;
        }
        return blocks;
    }

    /** Whether the last {@link #carvedSubstance} asked for a fluid update. */
    public boolean carvedFluidUpdate;

    /**
     * What a carver leaves at a block (WorldCarver.getCarveState above the lava level): the aquifer's substance at
     * density 0, air, water or lava, or null where the aquifer keeps a barrier.
     */
    public IBlockState carvedSubstance(int x, int y, int z) {
        DensityFunction118.Context c = new DensityFunction118.Context(x, y, z);
        IBlockState state = this.aquifer.computeSubstance(c, 0.0D);
        this.carvedFluidUpdate = this.aquifer.shouldScheduleFluidUpdate;
        return state;
    }

    /** OreVeinifier: copper with granite (y 0 to 50) where the toggle is positive, iron with tuff (-60 to -8) below. */
    private IBlockState oreVein(DensityFunction118.Context c) {
        double toggle = this.router.veinToggle.compute(c);
        int y = c.y;
        boolean copper = toggle > 0.0D;
        int minY = copper ? 0 : -60;
        int maxY = copper ? 50 : -8;
        double strength = Math.abs(toggle);
        int above = maxY - y;
        int below = y - minY;
        if (below < 0 || above < 0) return null;
        int edge = Math.min(above, below);
        double roundoff = Mth118.clampedMap(edge, 0.0D, 20.0D, -0.2D, 0.0D);
        if (strength + roundoff < (double) 0.4F) return null;
        RandomSource118 random = this.router.oreRandom.at(c.x, y, c.z);
        if (random.nextFloat() > 0.7F) return null;
        if (this.router.veinRidged.compute(c) >= 0.0D) return null;
        double richness = Mth118.clampedMap(strength, (double) 0.4F, (double) 0.6F, (double) 0.1F, (double) 0.3F);
        if ((double) random.nextFloat() < richness && this.router.veinGap.compute(c) > (double) -0.3F) {
            return random.nextFloat() < 0.02F ? (copper ? Blocks118.RAW_COPPER_BLOCK : Blocks118.RAW_IRON_BLOCK)
                    : (copper ? Blocks118.COPPER_ORE : Blocks118.DEEPSLATE_IRON_ORE);
        }
        return copper ? Blocks118.GRANITE : Blocks118.TUFF;
    }

    /** The preliminary surface level of the quart column holding the block (1.18's preliminarySurfaceLevel). */
    public int preliminarySurfaceLevel(int x, int z) {
        int qx = x >> 2;
        int qz = z >> 2;
        long key = (long) qx & 4294967295L | ((long) qz & 4294967295L) << 32;
        int level = this.preliminarySurface.get(key);
        if (level == Integer.MIN_VALUE) {
            level = this.router.preliminarySurfaceLevel(qx << 2, qz << 2);
            this.preliminarySurface.put(key, level);
        }
        return level;
    }

    /** 1.18's BlockPos.asLong. */
    public static long pack(int x, int y, int z) {
        return ((long) x & 67108863L) << 38 | ((long) y & 4095L) | ((long) z & 67108863L) << 12;
    }

    public static int unpackX(long packed) {
        return (int) (packed << 64 - 38 - 26 >> 64 - 26);
    }

    public static int unpackY(long packed) {
        return (int) (packed << 64 - 12 >> 64 - 12);
    }

    public static int unpackZ(long packed) {
        return (int) (packed << 64 - 12 - 26 >> 64 - 26);
    }

    /** 1.18's global fluid picker: lava below -54, water below sea level, air above. */
    private static final class FluidStatus {
        final int fluidLevel;
        final IBlockState fluidType;

        FluidStatus(int fluidLevel, IBlockState fluidType) {
            this.fluidLevel = fluidLevel;
            this.fluidType = fluidType;
        }

        IBlockState at(int y) {
            return y < this.fluidLevel ? this.fluidType : Blocks118.AIR;
        }
    }

    private static final FluidStatus LAVA_LEVEL = new FluidStatus(-54, Blocks118.LAVA);
    private static final FluidStatus SEA = new FluidStatus(NoiseRouter118.SEA_LEVEL, Blocks118.WATER);

    private static FluidStatus globalFluid(int y) {
        return y < Math.min(-54, NoiseRouter118.SEA_LEVEL) ? LAVA_LEVEL : SEA;
    }

    /** 1.18.2's NoiseBasedAquifer for this chunk. */
    private final class Aquifer {
        private final FluidStatus[] aquiferCache;
        private final long[] aquiferLocationCache;
        boolean shouldScheduleFluidUpdate;
        private final int minGridX;
        private final int minGridY;
        private final int minGridZ;
        private final int gridSizeX;
        private final int gridSizeZ;
        private final int[][] surfaceSampling = {{-2, -1}, {-1, -1}, {0, -1}, {1, -1}, {-3, 0}, {-2, 0}, {-1, 0}, {0, 0}, {1, 0}, {-2, 1}, {-1, 1}, {0, 1}, {1, 1}};
        private final double flowingUpdateSimilarity = similarity(100, 144);

        Aquifer(int chunkX, int chunkZ) {
            this.minGridX = Math.floorDiv(chunkX << 4, 16) - 1;
            int maxGridX = Math.floorDiv((chunkX << 4) + 15, 16) + 1;
            this.gridSizeX = maxGridX - this.minGridX + 1;
            this.minGridY = Math.floorDiv(NoiseRouter118.MIN_Y, 12) - 1;
            int maxGridY = Math.floorDiv(NoiseRouter118.MIN_Y + HEIGHT, 12) + 1;
            int sizeY = maxGridY - this.minGridY + 1;
            this.minGridZ = Math.floorDiv(chunkZ << 4, 16) - 1;
            int maxGridZ = Math.floorDiv((chunkZ << 4) + 15, 16) + 1;
            this.gridSizeZ = maxGridZ - this.minGridZ + 1;
            int size = this.gridSizeX * sizeY * this.gridSizeZ;
            this.aquiferCache = new FluidStatus[size];
            this.aquiferLocationCache = new long[size];
            Arrays.fill(this.aquiferLocationCache, Long.MAX_VALUE);
        }

        private int index(int x, int y, int z) {
            return ((y - this.minGridY) * this.gridSizeZ + z - this.minGridZ) * this.gridSizeX + x - this.minGridX;
        }

        IBlockState computeSubstance(DensityFunction118.Context c, double density) {
            int x = c.x;
            int y = c.y;
            int z = c.z;
            if (density > 0.0D) {
                this.shouldScheduleFluidUpdate = false;
                return null;
            }
            FluidStatus global = globalFluid(y);
            if (global.at(y) == Blocks118.LAVA) {
                this.shouldScheduleFluidUpdate = false;
                return Blocks118.LAVA;
            }
            int gx = Math.floorDiv(x - 5, 16);
            int gy = Math.floorDiv(y + 1, 12);
            int gz = Math.floorDiv(z - 5, 16);
            int d1 = Integer.MAX_VALUE;
            int d2 = Integer.MAX_VALUE;
            int d3 = Integer.MAX_VALUE;
            long p1 = 0L;
            long p2 = 0L;
            long p3 = 0L;
            for (int ox = 0; ox <= 1; ++ox) {
                for (int oy = -1; oy <= 1; ++oy) {
                    for (int oz = 0; oz <= 1; ++oz) {
                        int ax = gx + ox;
                        int ay = gy + oy;
                        int az = gz + oz;
                        int i = this.index(ax, ay, az);
                        long location = this.aquiferLocationCache[i];
                        if (location == Long.MAX_VALUE) {
                            RandomSource118 random = NoiseChunk118.this.router.aquiferRandom.at(ax, ay, az);
                            location = pack(ax * 16 + random.nextInt(10), ay * 12 + random.nextInt(9), az * 16 + random.nextInt(10));
                            this.aquiferLocationCache[i] = location;
                        }
                        int dx = unpackX(location) - x;
                        int dy = unpackY(location) - y;
                        int dz = unpackZ(location) - z;
                        int d = dx * dx + dy * dy + dz * dz;
                        if (d1 >= d) {
                            p3 = p2;
                            p2 = p1;
                            p1 = location;
                            d3 = d2;
                            d2 = d1;
                            d1 = d;
                        } else if (d2 >= d) {
                            p3 = p2;
                            p2 = location;
                            d3 = d2;
                            d2 = d;
                        } else if (d3 >= d) {
                            p3 = location;
                            d3 = d;
                        }
                    }
                }
            }
            FluidStatus s1 = this.status(p1);
            double sim12 = similarity(d1, d2);
            IBlockState state = s1.at(y);
            if (sim12 <= 0.0D) {
                this.shouldScheduleFluidUpdate = sim12 >= this.flowingUpdateSimilarity;
                return state;
            }
            if (state == Blocks118.WATER && globalFluid(y - 1).at(y - 1) == Blocks118.LAVA) {
                this.shouldScheduleFluidUpdate = true;
                return state;
            }
            double[] barrier = {Double.NaN};
            FluidStatus s2 = this.status(p2);
            double pressure12 = sim12 * this.calculatePressure(c, barrier, s1, s2);
            if (density + pressure12 > 0.0D) {
                this.shouldScheduleFluidUpdate = false;
                return null;
            }
            FluidStatus s3 = this.status(p3);
            double sim13 = similarity(d1, d3);
            if (sim13 > 0.0D) {
                double pressure13 = sim12 * sim13 * this.calculatePressure(c, barrier, s1, s3);
                if (density + pressure13 > 0.0D) {
                    this.shouldScheduleFluidUpdate = false;
                    return null;
                }
            }
            double sim23 = similarity(d2, d3);
            if (sim23 > 0.0D) {
                double pressure23 = sim12 * sim23 * this.calculatePressure(c, barrier, s2, s3);
                if (density + pressure23 > 0.0D) {
                    this.shouldScheduleFluidUpdate = false;
                    return null;
                }
            }
            this.shouldScheduleFluidUpdate = true;
            return state;
        }

        private double calculatePressure(DensityFunction118.Context c, double[] barrier, FluidStatus a, FluidStatus b) {
            int y = c.y;
            IBlockState sa = a.at(y);
            IBlockState sb = b.at(y);
            if (sa == Blocks118.LAVA && sb == Blocks118.WATER || sa == Blocks118.WATER && sb == Blocks118.LAVA) return 2.0D;
            int levelDiff = Math.abs(a.fluidLevel - b.fluidLevel);
            if (levelDiff == 0) return 0.0D;
            double mid = 0.5D * (double) (a.fluidLevel + b.fluidLevel);
            double offset = (double) y + 0.5D - mid;
            double half = (double) levelDiff / 2.0D;
            double d9 = half - Math.abs(offset);
            double gradient;
            if (offset > 0.0D) {
                double d = 0.0D + d9;
                gradient = d > 0.0D ? d / 1.5D : d / 2.5D;
            } else {
                double d = 3.0D + d9;
                gradient = d > 0.0D ? d / 3.0D : d / 10.0D;
            }
            double noise;
            if (gradient >= -2.0D && gradient <= 2.0D) {
                if (Double.isNaN(barrier[0])) barrier[0] = NoiseChunk118.this.router.barrierNoise.compute(c);
                noise = barrier[0];
            } else {
                noise = 0.0D;
            }
            return 2.0D * (noise + gradient);
        }

        private FluidStatus status(long location) {
            int x = unpackX(location);
            int y = unpackY(location);
            int z = unpackZ(location);
            int i = this.index(Math.floorDiv(x, 16), Math.floorDiv(y, 12), Math.floorDiv(z, 16));
            FluidStatus status = this.aquiferCache[i];
            if (status == null) {
                status = this.computeFluid(x, y, z);
                this.aquiferCache[i] = status;
            }
            return status;
        }

        private FluidStatus computeFluid(int x, int y, int z) {
            FluidStatus global = globalFluid(y);
            int lowestSurface = Integer.MAX_VALUE;
            int above = y + 12;
            int below = y - 12;
            boolean surfaceFluid = false;
            for (int[] offset : this.surfaceSampling) {
                int sx = x + (offset[0] << 4);
                int sz = z + (offset[1] << 4);
                int surface = NoiseChunk118.this.preliminarySurfaceLevel(sx, sz);
                int top = surface + 8;
                boolean center = offset[0] == 0 && offset[1] == 0;
                if (center && below > top) return global;
                boolean reaches = above > top;
                if (reaches || center) {
                    FluidStatus fluid = globalFluid(top);
                    if (fluid.at(top) != Blocks118.AIR) {
                        if (center) surfaceFluid = true;
                        if (reaches) return fluid;
                    }
                }
                lowestSurface = Math.min(lowestSurface, surface);
            }
            // 1.19: no flooding where erosion is under -0.225 and depth over 0.9 (OverworldBiomeBuilder.isDeepDarkRegion).
            if (NoiseChunk118.this.router.v120 && NoiseChunk118.this.router.erosion.compute(x, y, z) < (double) -0.225F
                    && NoiseChunk118.this.router.depth.compute(x, y, z) > (double) 0.9F) {
                return new FluidStatus(-32512, global.fluidType);
            }
            int depth = lowestSurface + 8 - y;
            double nearSurface = surfaceFluid ? Mth118.clampedMap((double) depth, 0.0D, 64.0D, 1.0D, 0.0D) : 0.0D;
            double floodedness = Mth118.clamp(NoiseChunk118.this.router.fluidLevelFloodednessNoise.compute(x, y, z), -1.0D, 1.0D);
            double floodedAbove = Mth118.map(nearSurface, 1.0D, 0.0D, -0.3D, 0.8D);
            if (floodedness > floodedAbove) return global;
            double emptyBelow = Mth118.map(nearSurface, 1.0D, 0.0D, -0.8D, 0.4D);
            if (floodedness <= emptyBelow) return new FluidStatus(-32512, global.fluidType); // DimensionType.WAY_BELOW_MIN_Y
            int gx = Math.floorDiv(x, 16);
            int gy = Math.floorDiv(y, 40);
            int gz = Math.floorDiv(z, 16);
            int centerY = gy * 40 + 20;
            double spread = NoiseChunk118.this.router.fluidLevelSpreadNoise.compute(gx, gy, gz) * 10.0D;
            int level = centerY + Mth118.quantize(spread, 3);
            int fluidLevel = Math.min(lowestSurface, level);
            if (level <= -10) {
                double lava = NoiseChunk118.this.router.lavaNoise.compute(Math.floorDiv(x, 64), Math.floorDiv(y, 40), Math.floorDiv(z, 64));
                if (Math.abs(lava) > 0.3D) return new FluidStatus(fluidLevel, Blocks118.LAVA);
            }
            return new FluidStatus(fluidLevel, global.fluidType);
        }
    }

    private static double similarity(int a, int b) {
        return 1.0D - (double) Math.abs(b - a) / 25.0D;
    }
}
