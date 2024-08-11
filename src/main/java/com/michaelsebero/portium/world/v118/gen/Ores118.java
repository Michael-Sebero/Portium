package com.michaelsebero.portium.world.v118.gen;

import com.michaelsebero.portium.world.v118.biome.BiomeProvider118;
import com.michaelsebero.portium.world.v118.terrain.Blocks118;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSilverfish;
import net.minecraft.block.BlockStone;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Arrays;
import java.util.BitSet;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/**
 * 1.18.2's Overworld ores (OrePlacements and OreFeatures): their counts, height distributions and sizes, deepslate ores
 * where they replace deepslate or tuff, and the chance some ores have of being discarded where air touches them. They
 * stand in for 1.12's ores, which 1.18.2 generation turns off (see Generation118Events).
 */
final class Ores118 {

    private static final Set<String> EMERALD_BIOMES = new HashSet<>(Arrays.asList("windswept_hills", "windswept_gravelly_hills", "windswept_forest",
            "meadow", "grove", "snowy_slopes", "frozen_peaks", "jagged_peaks", "stony_peaks"));
    private static final Set<String> BADLANDS = new HashSet<>(Arrays.asList("badlands", "eroded_badlands", "wooded_badlands"));

    /** What an ore replaces. */
    private enum Target { NATURAL, PAIRED }

    private static final class Ore {
        final int count;
        final int rarity;
        final boolean triangle;
        final int min;
        final int max;
        final int size;
        final float discard;
        final Target target;
        final IBlockState stoneState;
        final IBlockState deepslateState;
        final Set<String> biomes;

        Ore(int count, int rarity, boolean triangle, int min, int max, int size, float discard, Target target, IBlockState stoneState,
                IBlockState deepslateState, Set<String> biomes) {
            this.count = count;
            this.rarity = rarity;
            this.triangle = triangle;
            this.min = min;
            this.max = max;
            this.size = size;
            this.discard = discard;
            this.target = target;
            this.stoneState = stoneState;
            this.deepslateState = deepslateState;
            this.biomes = biomes;
        }
    }

    private final BiomeProvider118 biomes;
    private final Ore[] ores;
    private final Ore copperLarge;
    private final Ore clay;

    Ores118(BiomeProvider118 biomes) {
        this.biomes = biomes;
        IBlockState granite = Blocks.STONE.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.GRANITE);
        IBlockState diorite = Blocks.STONE.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.DIORITE);
        IBlockState andesite = Blocks.STONE.getDefaultState().withProperty(BlockStone.VARIANT, BlockStone.EnumType.ANDESITE);
        IBlockState coal = Blocks.COAL_ORE.getDefaultState();
        IBlockState iron = Blocks.IRON_ORE.getDefaultState();
        IBlockState gold = Blocks.GOLD_ORE.getDefaultState();
        IBlockState redstone = Blocks.REDSTONE_ORE.getDefaultState();
        IBlockState diamond = Blocks.DIAMOND_ORE.getDefaultState();
        IBlockState lapis = Blocks.LAPIS_ORE.getDefaultState();
        IBlockState emerald = Blocks.EMERALD_ORE.getDefaultState();
        IBlockState infested = Blocks.MONSTER_EGG.getDefaultState().withProperty(BlockSilverfish.VARIANT, BlockSilverfish.EnumType.STONE);
        IBlockState copper = Blocks118.COPPER_ORE;
        IBlockState dCoal = Blocks118.get("deepslate_coal_ore", coal);
        IBlockState dIron = Blocks118.DEEPSLATE_IRON_ORE;
        IBlockState dGold = Blocks118.get("deepslate_gold_ore", gold);
        IBlockState dRedstone = Blocks118.get("deepslate_redstone_ore", redstone);
        IBlockState dDiamond = Blocks118.get("deepslate_diamond_ore", diamond);
        IBlockState dLapis = Blocks118.get("deepslate_lapis_ore", lapis);
        IBlockState dEmerald = Blocks118.get("deepslate_emerald_ore", emerald);
        IBlockState dCopper = Blocks118.get("deepslate_copper_ore", copper);
        IBlockState dInfested = Blocks118.get("infested_deepslate", null);
        IBlockState clayState = Blocks.CLAY.getDefaultState();
        int bottom = -64;
        int top = 319;
        this.ores = new Ore[] {
                natural(7, 0, false, 0, 160, 33, Blocks.DIRT.getDefaultState()),
                natural(14, 0, false, bottom, top, 33, Blocks.GRAVEL.getDefaultState()),
                natural(0, 6, false, 64, 128, 64, granite),
                natural(2, 0, false, 0, 60, 64, granite),
                natural(0, 6, false, 64, 128, 64, diorite),
                natural(2, 0, false, 0, 60, 64, diorite),
                natural(0, 6, false, 64, 128, 64, andesite),
                natural(2, 0, false, 0, 60, 64, andesite),
                natural(2, 0, false, bottom, 0, 64, Blocks118.TUFF),
                paired(30, false, 136, top, 17, 0.0F, coal, dCoal, null),
                paired(20, true, 0, 192, 17, 0.5F, coal, dCoal, null),
                paired(90, true, 80, 384, 9, 0.0F, iron, dIron, null),
                paired(10, true, -24, 56, 9, 0.0F, iron, dIron, null),
                paired(10, false, bottom, 72, 4, 0.0F, iron, dIron, null),
                paired(50, false, 32, 256, 9, 0.0F, gold, dGold, BADLANDS),
                paired(4, true, -64, 32, 9, 0.5F, gold, dGold, null),
                paired(-1, false, -64, -48, 9, 0.5F, gold, dGold, null),
                paired(4, false, bottom, 15, 8, 0.0F, redstone, dRedstone, null),
                paired(8, true, -96, -32, 8, 0.0F, redstone, dRedstone, null),
                paired(7, true, -144, 16, 4, 0.5F, diamond, dDiamond, null),
                new Ore(0, 9, true, -144, 16, 12, 0.7F, Target.PAIRED, diamond, dDiamond, null),
                paired(4, true, -144, 16, 8, 1.0F, diamond, dDiamond, null),
                paired(2, true, -32, 32, 7, 0.0F, lapis, dLapis, null),
                paired(4, false, bottom, 64, 7, 1.0F, lapis, dLapis, null),
                paired(14, false, bottom, 63, 9, 0.0F, infested, dInfested, EMERALD_BIOMES),
                paired(100, true, -16, 480, 3, 0.0F, emerald, dEmerald, EMERALD_BIOMES),
                paired(16, true, -16, 112, 10, 0.0F, copper, dCopper, null),
        };
        this.copperLarge = paired(16, true, -16, 112, 20, 0.0F, copper, dCopper, null);
        this.clay = natural(46, 0, false, bottom, 256, 33, clayState);
    }

    private static Ore natural(int count, int rarity, boolean triangle, int min, int max, int size, IBlockState state) {
        return new Ore(count, rarity, triangle, min, max, size, 0.0F, Target.NATURAL, state, state, null);
    }

    private static Ore paired(int count, boolean triangle, int min, int max, int size, float discard, IBlockState stone, IBlockState deepslate,
            Set<String> biomes) {
        return new Ore(count, 0, triangle, min, max, size, discard, Target.PAIRED, stone, deepslate, biomes);
    }

    /** The area population may touch without loading other chunks: the four chunks from (chunkX, chunkZ). */
    private int areaMinX;
    private int areaMinZ;

    void generate(World world, Random random, int chunkX, int chunkZ, int topY) {
        int bx = (chunkX << 4) + 8;
        int bz = (chunkZ << 4) + 8;
        this.areaMinX = chunkX << 4;
        this.areaMinZ = chunkZ << 4;
        // The cave biomes change two ores: dripstone caves have copper's large veins, lush caves clay.
        String centre = this.biomes.cellId((bx + 8) >> 2, (this.biomes.estimatedSurface(bx + 8, bz + 8) - 48) >> 2, (bz + 8) >> 2);
        boolean dripstone = "dripstone_caves".equals(centre);
        for (Ore ore : this.ores) {
            if (dripstone && ore.size == 10 && ore.stoneState == Blocks118.COPPER_ORE) this.place(world, random, this.copperLarge, bx, bz, topY);
            else this.place(world, random, ore, bx, bz, topY);
        }
        if ("lush_caves".equals(centre)) this.place(world, random, this.clay, bx, bz, topY);
    }

    private void place(World world, Random random, Ore ore, int bx, int bz, int topY) {
        int count;
        if (ore.rarity > 0) count = random.nextFloat() < 1.0F / (float) ore.rarity ? 1 : 0;
        else if (ore.count < 0) count = random.nextInt(2);
        else count = ore.count;
        for (int i = 0; i < count; i++) {
            int x = bx + random.nextInt(16);
            int z = bz + random.nextInt(16);
            int y;
            if (ore.triangle) {
                int range = ore.max - ore.min;
                int half = range / 2;
                y = ore.min + random.nextInt(range - half + 1) + random.nextInt(half + 1);
            } else {
                y = ore.min + random.nextInt(ore.max - ore.min + 1);
            }
            if (ore.biomes != null && !ore.biomes.contains(this.biomes.cellId(x >> 2, y >> 2, z >> 2))) continue;
            this.blob(world, random, ore, x, y + ChunkGenerator118.OFFSET, z, topY);
        }
    }

    /** OreFeature.place and doPlace (world heights). */
    private void blob(World world, Random random, Ore ore, int ox, int oy, int oz, int topY) {
        float angle = random.nextFloat() * (float) Math.PI;
        float spread = (float) ore.size / 8.0F;
        int radius = (int) Math.ceil(((float) ore.size / 16.0F * 2.0F + 1.0F) / 2.0F);
        double x0 = (double) ox + Math.sin(angle) * (double) spread;
        double x1 = (double) ox - Math.sin(angle) * (double) spread;
        double z0 = (double) oz + Math.cos(angle) * (double) spread;
        double z1 = (double) oz - Math.cos(angle) * (double) spread;
        double y0 = (double) (oy + random.nextInt(3) - 2);
        double y1 = (double) (oy + random.nextInt(3) - 2);
        int minX = ox - (int) Math.ceil(spread) - radius;
        int minY = oy - 2 - radius;
        int minZ = oz - (int) Math.ceil(spread) - radius;
        int width = 2 * ((int) Math.ceil(spread) + radius);
        int height = 2 * (2 + radius);
        int size = ore.size;
        double[] spheres = new double[size * 4];
        for (int k = 0; k < size; ++k) {
            float f = (float) k / (float) size;
            double sx = x0 + (x1 - x0) * f;
            double sy = y0 + (y1 - y0) * f;
            double sz = z0 + (z1 - z0) * f;
            double d3 = random.nextDouble() * (double) size / 16.0D;
            double r = ((double) ((float) Math.sin((float) Math.PI * f) + 1.0F) * d3 + 1.0D) / 2.0D;
            spheres[k * 4] = sx;
            spheres[k * 4 + 1] = sy;
            spheres[k * 4 + 2] = sz;
            spheres[k * 4 + 3] = r;
        }
        for (int a = 0; a < size - 1; ++a) {
            if (spheres[a * 4 + 3] <= 0.0D) continue;
            for (int b = a + 1; b < size; ++b) {
                if (spheres[b * 4 + 3] <= 0.0D) continue;
                double dx = spheres[a * 4] - spheres[b * 4];
                double dy = spheres[a * 4 + 1] - spheres[b * 4 + 1];
                double dz = spheres[a * 4 + 2] - spheres[b * 4 + 2];
                double dr = spheres[a * 4 + 3] - spheres[b * 4 + 3];
                if (dr * dr > dx * dx + dy * dy + dz * dz) {
                    if (dr > 0.0D) spheres[b * 4 + 3] = -1.0D;
                    else spheres[a * 4 + 3] = -1.0D;
                }
            }
        }
        BitSet done = new BitSet(width * height * width);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int k = 0; k < size; ++k) {
            double r = spheres[k * 4 + 3];
            if (r < 0.0D) continue;
            double sx = spheres[k * 4];
            double sy = spheres[k * 4 + 1];
            double sz = spheres[k * 4 + 2];
            int fromX = Math.max((int) Math.floor(sx - r), minX);
            int fromY = Math.max((int) Math.floor(sy - r), minY);
            int fromZ = Math.max((int) Math.floor(sz - r), minZ);
            int toX = Math.max((int) Math.floor(sx + r), fromX);
            int toY = Math.max((int) Math.floor(sy + r), fromY);
            int toZ = Math.max((int) Math.floor(sz + r), fromZ);
            for (int x = fromX; x <= toX; ++x) {
                double ddx = ((double) x + 0.5D - sx) / r;
                if (ddx * ddx >= 1.0D) continue;
                for (int y = fromY; y <= toY; ++y) {
                    double ddy = ((double) y + 0.5D - sy) / r;
                    if (ddx * ddx + ddy * ddy >= 1.0D) continue;
                    for (int z = fromZ; z <= toZ; ++z) {
                        double ddz = ((double) z + 0.5D - sz) / r;
                        if (ddx * ddx + ddy * ddy + ddz * ddz >= 1.0D || y < 0 || y >= topY || !this.inArea(x, z)) continue;
                        int index = x - minX + (y - minY) * width + (z - minZ) * width * height;
                        if (index < 0 || done.get(index)) continue;
                        done.set(index);
                        pos.setPos(x, y, z);
                        IBlockState replace = this.target(ore, world.getBlockState(pos));
                        if (replace == null) continue;
                        if (!skipAirCheck(random, ore.discard) && this.adjacentToAir(world, pos)) continue;
                        world.setBlockState(pos, replace, 2);
                    }
                }
            }
        }
    }

    /** The block an ore puts in place of one, or null where it doesn't replace it. */
    private IBlockState target(Ore ore, IBlockState state) {
        Block block = state.getBlock();
        boolean deepslate = state == Blocks118.DEEPSLATE || state == Blocks118.TUFF;
        if (ore.target == Target.NATURAL) {
            return block == Blocks.STONE || deepslate ? ore.stoneState : null;
        }
        if (block == Blocks.STONE) return ore.stoneState;
        return deepslate ? ore.deepslateState : null;
    }

    private static boolean skipAirCheck(Random random, float chance) {
        if (chance <= 0.0F) return true;
        if (chance >= 1.0F) return false;
        return random.nextFloat() >= chance;
    }

    /**
     * 1.18's blobs reach up to 13 blocks from a place 8 to 23 blocks into the area, past the 32 blocks 1.12 populates:
     * what lies outside stays as it is (writing or reading there would generate more chunks, which populate in turn).
     */
    private boolean inArea(int x, int z) {
        return x >= this.areaMinX && x < this.areaMinX + 32 && z >= this.areaMinZ && z < this.areaMinZ + 32;
    }

    private boolean adjacentToAir(World world, BlockPos pos) {
        for (net.minecraft.util.EnumFacing facing : net.minecraft.util.EnumFacing.values()) {
            BlockPos next = pos.offset(facing);
            if (this.inArea(next.getX(), next.getZ()) && world.isAirBlock(next)) return true;
        }
        return false;
    }
}
