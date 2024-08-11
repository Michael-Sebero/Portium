package com.michaelsebero.portium.world.v118.gen;

import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.world.v118.terrain.Blocks118;
import com.michaelsebero.portium.world.v118.terrain.NoiseChunk118;
import com.michaelsebero.portium.world.v118.terrain.NoiseRouter118;
import com.michaelsebero.portium.world.v118.surface.SurfaceSystem118;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.MathHelper;

import java.util.BitSet;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/**
 * 1.18.2's Overworld carvers (NoiseBasedChunkGenerator.applyCarvers with Carvers.CAVE, CAVE_EXTRA_UNDERGROUND and
 * CANYON, which every Overworld biome has): the old tunnels, rooms and ravines, run after the surface on the chunk's
 * terrain at 1.18's heights, filled by the chunk's aquifer (lava below y -56), from start chunks up to 8 chunks away.
 * The randoms are 1.18's (its legacy random is java.util.Random's); the carving mask is the chunk's.
 */
final class Carvers118 {

    private static final int MIN_Y = NoiseRouter118.MIN_Y;
    private static final int HEIGHT = NoiseRouter118.HEIGHT;
    private static final int LAVA_LEVEL = MIN_Y + 8;
    private static final float PI = (float) Math.PI;

    private final long seed;
    private final Set<Block> replaceable = new HashSet<>();

    Carvers118(long seed) {
        this.seed = seed;
        for (Block block : new Block[] {Blocks.WATER, Blocks.FLOWING_WATER, Blocks.STONE, Blocks.DIRT, Blocks.GRASS, Blocks.HARDENED_CLAY, Blocks.STAINED_HARDENED_CLAY,
                Blocks.SANDSTONE, Blocks.RED_SANDSTONE, Blocks.MYCELIUM, Blocks.SNOW_LAYER, Blocks.PACKED_ICE, Blocks.SAND, Blocks.GRAVEL, Blocks.IRON_ORE,
                PortiumBlocks.DEEPSLATE, PortiumBlocks.CALCITE, PortiumBlocks.TUFF}) {
            if (block != null) this.replaceable.add(block);
        }
        for (IBlockState state : new IBlockState[] {Blocks118.DEEPSLATE_IRON_ORE, Blocks118.RAW_IRON_BLOCK, Blocks118.COPPER_ORE, Blocks118.RAW_COPPER_BLOCK,
                Blocks118.get("deepslate_copper_ore", null)}) {
            if (state != null && state.getBlock() != Blocks.STONE) this.replaceable.add(state.getBlock());
        }
    }

    /** What one chunk's carving works on. */
    private final class Carving {
        final SurfaceSystem118.Column column;
        final NoiseChunk118 noise;
        final int chunkX;
        final int chunkZ;
        final int minX;
        final int minZ;
        final BitSet mask = new BitSet(16 * 16 * HEIGHT);

        Carving(SurfaceSystem118.Column column, NoiseChunk118 noise, int chunkX, int chunkZ) {
            this.column = column;
            this.noise = noise;
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
            this.minX = chunkX << 4;
            this.minZ = chunkZ << 4;
        }

        int midX() {
            return this.minX + 8;
        }

        int midZ() {
            return this.minZ + 8;
        }
    }

    private interface SkipChecker {
        boolean shouldSkip(double relX, double relY, double relZ, int y);
    }

    void carve(SurfaceSystem118.Column column, NoiseChunk118 noise, int chunkX, int chunkZ) {
        Carving carving = new Carving(column, noise, chunkX, chunkZ);
        Random random = new Random();
        for (int dx = -8; dx <= 8; ++dx) {
            for (int dz = -8; dz <= 8; ++dz) {
                int sx = chunkX + dx;
                int sz = chunkZ + dz;
                // The Overworld's carvers, in its order: cave, cave_extra_underground, canyon.
                setLargeFeatureSeed(random, this.seed, sx, sz);
                if (random.nextFloat() <= 0.15F) this.caves(carving, random, sx, sz, 180);
                setLargeFeatureSeed(random, this.seed + 1L, sx, sz);
                if (random.nextFloat() <= 0.07F) this.caves(carving, random, sx, sz, 47);
                setLargeFeatureSeed(random, this.seed + 2L, sx, sz);
                if (random.nextFloat() <= 0.01F) this.canyon(carving, random, sx, sz);
            }
        }
    }

    private static void setLargeFeatureSeed(Random random, long seed, int x, int z) {
        random.setSeed(seed);
        long a = random.nextLong();
        long b = random.nextLong();
        random.setSeed((long) x * a ^ (long) z * b ^ seed);
    }

    private static float between(Random random, float min, float max) {
        return random.nextFloat() * (max - min) + min;
    }

    // ---- CaveWorldCarver

    private void caves(Carving carving, Random random, int sx, int sz, int maxY) {
        int range = (4 * 2 - 1) * 16;
        int count = random.nextInt(random.nextInt(random.nextInt(15) + 1) + 1);
        for (int k = 0; k < count; ++k) {
            double x = (double) ((sx << 4) + random.nextInt(16));
            double y = (double) (random.nextInt(maxY - (MIN_Y + 8) + 1) + MIN_Y + 8);
            double z = (double) ((sz << 4) + random.nextInt(16));
            double horizontal = between(random, 0.7F, 1.4F);
            double vertical = between(random, 0.8F, 1.3F);
            double floor = between(random, -1.0F, -0.4F);
            SkipChecker skip = (rx, ry, rz, by) -> ry <= floor || rx * rx + ry * ry + rz * rz >= 1.0D;
            int tunnels = 1;
            if (random.nextInt(4) == 0) {
                double yScale = between(random, 0.1F, 0.9F);
                float radius = 1.0F + random.nextFloat() * 6.0F;
                double d0 = 1.5D + (double) (MathHelper.sin(PI / 2.0F) * radius);
                this.carveEllipsoid(carving, x + 1.0D, y, z, d0, d0 * yScale, skip);
                tunnels += random.nextInt(4);
            }
            for (int t = 0; t < tunnels; ++t) {
                float yaw = random.nextFloat() * (PI * 2.0F);
                float pitch = (random.nextFloat() - 0.5F) / 4.0F;
                float thickness = thickness(random);
                int branchCount = range - random.nextInt(range / 4);
                this.tunnel(carving, random.nextLong(), x, y, z, horizontal, vertical, thickness, yaw, pitch, 0, branchCount, 1.0D, skip);
            }
        }
    }

    private static float thickness(Random random) {
        float f = random.nextFloat() * 2.0F + random.nextFloat();
        if (random.nextInt(10) == 0) f *= random.nextFloat() * random.nextFloat() * 3.0F + 1.0F;
        return f;
    }

    private void tunnel(Carving carving, long seed, double x, double y, double z, double horizontal, double vertical, float thickness, float yaw,
            float pitch, int branchIndex, int branchCount, double ratio, SkipChecker skip) {
        Random random = new Random(seed);
        int split = random.nextInt(branchCount / 2) + branchCount / 4;
        boolean steep = random.nextInt(6) == 0;
        float yawChange = 0.0F;
        float pitchChange = 0.0F;
        for (int j = branchIndex; j < branchCount; ++j) {
            double d0 = 1.5D + (double) (MathHelper.sin(PI * (float) j / (float) branchCount) * thickness);
            double d1 = d0 * ratio;
            float cos = MathHelper.cos(pitch);
            x += (double) (MathHelper.cos(yaw) * cos);
            y += (double) MathHelper.sin(pitch);
            z += (double) (MathHelper.sin(yaw) * cos);
            pitch *= steep ? 0.92F : 0.7F;
            pitch += pitchChange * 0.1F;
            yaw += yawChange * 0.1F;
            pitchChange *= 0.9F;
            yawChange *= 0.75F;
            pitchChange += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 2.0F;
            yawChange += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 4.0F;
            if (j == split && thickness > 1.0F) {
                this.tunnel(carving, random.nextLong(), x, y, z, horizontal, vertical, random.nextFloat() * 0.5F + 0.5F, yaw - PI / 2.0F, pitch / 3.0F, j,
                        branchCount, 1.0D, skip);
                this.tunnel(carving, random.nextLong(), x, y, z, horizontal, vertical, random.nextFloat() * 0.5F + 0.5F, yaw + PI / 2.0F, pitch / 3.0F, j,
                        branchCount, 1.0D, skip);
                return;
            }
            if (random.nextInt(4) != 0) {
                if (!canReach(carving, x, z, j, branchCount, thickness)) return;
                this.carveEllipsoid(carving, x, y, z, d0 * horizontal, d1 * vertical, skip);
            }
        }
    }

    // ---- CanyonWorldCarver

    private void canyon(Carving carving, Random random, int sx, int sz) {
        int range = (4 * 2 - 1) * 16;
        double x = (double) ((sx << 4) + random.nextInt(16));
        int y = random.nextInt(67 - 10 + 1) + 10;
        double z = (double) ((sz << 4) + random.nextInt(16));
        float yaw = random.nextFloat() * (PI * 2.0F);
        float pitch = between(random, -0.125F, 0.125F);
        double yScale = 3.0D;
        // TrapezoidFloat.of(0, 6, 2).
        float thickness = 0.0F + random.nextFloat() * 4.0F + random.nextFloat() * 2.0F;
        int branchCount = (int) ((float) range * between(random, 0.75F, 1.0F));
        this.canyonCarve(carving, random.nextLong(), x, (double) y, z, thickness, yaw, pitch, 0, branchCount, yScale);
    }

    private void canyonCarve(Carving carving, long seed, double x, double y, double z, float thickness, float yaw, float pitch, int branchIndex,
            int branchCount, double yScale) {
        Random random = new Random(seed);
        float[] widths = new float[HEIGHT];
        float width = 1.0F;
        for (int j = 0; j < HEIGHT; ++j) {
            if (j == 0 || random.nextInt(3) == 0) width = 1.0F + random.nextFloat() * random.nextFloat();
            widths[j] = width * width;
        }
        SkipChecker skip = (rx, ry, rz, by) -> (rx * rx + rz * rz) * (double) widths[by - MIN_Y - 1] + ry * ry / 6.0D >= 1.0D;
        float yawChange = 0.0F;
        float pitchChange = 0.0F;
        for (int i = branchIndex; i < branchCount; ++i) {
            double d0 = 1.5D + (double) (MathHelper.sin((float) i * PI / (float) branchCount) * thickness);
            double d1 = d0 * yScale;
            d0 *= (double) between(random, 0.75F, 1.0F);
            float f = 1.0F - Math.abs(0.5F - (float) i / (float) branchCount) * 2.0F;
            float factor = 1.0F + 0.0F * f;
            d1 = (double) factor * d1 * (double) between(random, 0.75F, 1.0F);
            float cos = MathHelper.cos(pitch);
            float sin = MathHelper.sin(pitch);
            x += (double) (MathHelper.cos(yaw) * cos);
            y += (double) sin;
            z += (double) (MathHelper.sin(yaw) * cos);
            pitch *= 0.7F;
            pitch += pitchChange * 0.05F;
            yaw += yawChange * 0.05F;
            pitchChange *= 0.8F;
            yawChange *= 0.5F;
            pitchChange += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 2.0F;
            yawChange += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 4.0F;
            if (random.nextInt(4) != 0) {
                if (!canReach(carving, x, z, i, branchCount, thickness)) return;
                this.carveEllipsoid(carving, x, y, z, d0, d1, skip);
            }
        }
    }

    // ---- WorldCarver

    private static boolean canReach(Carving carving, double x, double z, int branchIndex, int branchCount, float thickness) {
        double dx = x - (double) carving.midX();
        double dz = z - (double) carving.midZ();
        double left = (double) (branchCount - branchIndex);
        double reach = (double) (thickness + 2.0F + 16.0F);
        return dx * dx + dz * dz - left * left <= reach * reach;
    }

    private void carveEllipsoid(Carving carving, double x, double y, double z, double horizontal, double vertical, SkipChecker skip) {
        double limit = 16.0D + horizontal * 2.0D;
        if (Math.abs(x - (double) carving.midX()) > limit || Math.abs(z - (double) carving.midZ()) > limit) return;
        int fromX = Math.max(MathHelper.floor(x - horizontal) - carving.minX - 1, 0);
        int toX = Math.min(MathHelper.floor(x + horizontal) - carving.minX, 15);
        int fromY = Math.max(MathHelper.floor(y - vertical) - 1, MIN_Y + 1);
        int toY = Math.min(MathHelper.floor(y + vertical) + 1, MIN_Y + HEIGHT - 1 - 7);
        int fromZ = Math.max(MathHelper.floor(z - horizontal) - carving.minZ - 1, 0);
        int toZ = Math.min(MathHelper.floor(z + horizontal) - carving.minZ, 15);
        for (int lx = fromX; lx <= toX; ++lx) {
            double rx = ((double) (carving.minX + lx) + 0.5D - x) / horizontal;
            for (int lz = fromZ; lz <= toZ; ++lz) {
                double rz = ((double) (carving.minZ + lz) + 0.5D - z) / horizontal;
                if (rx * rx + rz * rz >= 1.0D) continue;
                boolean reachedSurface = false;
                for (int by = toY; by > fromY; --by) {
                    double ry = ((double) by - 0.5D - y) / vertical;
                    if (skip.shouldSkip(rx, ry, rz, by)) continue;
                    int bit = (lx * 16 + lz) * HEIGHT + (by - MIN_Y);
                    if (carving.mask.get(bit)) continue;
                    carving.mask.set(bit);
                    reachedSurface = this.carveBlock(carving, lx, by, lz, reachedSurface);
                }
            }
        }
    }

    /** WorldCarver.carveBlock: returns whether the column has met grass or mycelium (to regrow it on dirt below). */
    private boolean carveBlock(Carving carving, int lx, int y, int lz, boolean reachedSurface) {
        IBlockState state = carving.column.get(lx, y, lz);
        Block block = state.getBlock();
        IBlockState top = null;
        if (block == Blocks.GRASS || block == Blocks.MYCELIUM) {
            reachedSurface = true;
            top = state;
        }
        if (!this.replaceable.contains(block)) return reachedSurface;
        IBlockState carved;
        boolean fluidUpdate = false;
        if (y <= LAVA_LEVEL) {
            carved = Blocks118.LAVA;
        } else {
            carved = carving.noise.carvedSubstance((carving.minX + lx), y, (carving.minZ + lz));
            if (carved == null) return reachedSurface;
            fluidUpdate = carving.noise.carvedFluidUpdate;
        }
        carving.column.set(lx, y, lz, carved);
        if (fluidUpdate && carved.getMaterial().isLiquid()) carving.noise.fluidUpdates.add(NoiseChunk118.pack(carving.minX + lx, y, carving.minZ + lz));
        if (reachedSurface && carving.column.get(lx, y - 1, lz).getBlock() == Blocks.DIRT && carving.column.get(lx, y - 1, lz) == Blocks.DIRT.getDefaultState()) {
            // topMaterial: the surface rule's top block for the dirt under the carved grass (grass, or mycelium).
            carving.column.set(lx, y - 1, lz, top != null ? top : Blocks.GRASS.getDefaultState());
        }
        return reachedSurface;
    }
}
