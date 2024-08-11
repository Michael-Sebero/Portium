package com.michaelsebero.portium.world.v118.gen;

import com.michaelsebero.portium.block.caves.BlockAmethystCluster;
import com.michaelsebero.portium.world.v118.noise.LegacyRandom;
import com.michaelsebero.portium.world.v118.noise.NormalNoise118;
import com.michaelsebero.portium.world.v118.terrain.Blocks118;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 1.18.2's amethyst geodes (GeodeFeature with CaveFeatures.AMETHYST_GEODE, placed once in 24 chunks from 6 above the
 * bottom to y 30): smooth basalt, calcite, amethyst with budding amethyst, a hollow, often a crack, and buds and
 * clusters on the budding blocks. Kept to the area population may touch (as Ores118).
 */
final class Geodes118 {

    private static final EnumFacing[] DIRECTIONS = EnumFacing.values();
    private final NormalNoise118 noise;
    private final IBlockState amethyst = Blocks118.get("amethyst_block", null);
    private final IBlockState budding = Blocks118.get("budding_amethyst", null);
    private final IBlockState calcite = Blocks118.CALCITE;
    private final IBlockState basalt = Blocks118.get("smooth_basalt", null);
    private final IBlockState[] buds;

    Geodes118(long seed) {
        this.noise = NormalNoise118.create(new LegacyRandom(seed), new NormalNoise118.Parameters(-4, 1.0D));
        List<IBlockState> list = new ArrayList<>();
        for (String id : new String[] {"small_amethyst_bud", "medium_amethyst_bud", "large_amethyst_bud", "amethyst_cluster"}) {
            IBlockState state = Blocks118.get(id, null);
            if (state != null) list.add(state);
        }
        this.buds = list.toArray(new IBlockState[0]);
    }

    void generate(World world, Random random, int chunkX, int chunkZ, int topY) {
        if (this.amethyst == null || this.budding == null || this.basalt == null || random.nextInt(24) != 0) return;
        int areaX = chunkX << 4;
        int areaZ = chunkZ << 4;
        // 1.18 spreads it over the chunk; here over the middle of the area, so more of the geode fits in it.
        BlockPos origin = new BlockPos(areaX + 12 + random.nextInt(8), -58 + random.nextInt(30 - -58 + 1) + ChunkGenerator118.OFFSET,
                areaZ + 12 + random.nextInt(8));
        this.place(world, random, origin, areaX, areaZ);
    }

    private static boolean inArea(BlockPos pos, int areaX, int areaZ) {
        return pos.getX() >= areaX && pos.getX() < areaX + 32 && pos.getZ() >= areaZ && pos.getZ() < areaZ + 32 && pos.getY() > 0;
    }

    private static int uniform(Random random, int min, int max) {
        return min + random.nextInt(max - min + 1);
    }

    /** Mth.fastInvSqrt (double). */
    private static double fastInvSqrt(double value) {
        double half = 0.5D * value;
        long bits = Double.doubleToRawLongBits(value);
        bits = 6910469410427058090L - (bits >> 1);
        value = Double.longBitsToDouble(bits);
        return value * (1.5D - half * value * value);
    }

    private static double distSqr(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dy = a.getY() - b.getY();
        double dz = a.getZ() - b.getZ();
        return dx * dx + dy * dy + dz * dz;
    }

    /** GEODE_INVALID_BLOCKS: bedrock, water, lava, ice. */
    private static boolean invalid(IBlockState state) {
        Block block = state.getBlock();
        return state.getMaterial() == Material.AIR || block == Blocks.BEDROCK || state.getMaterial().isLiquid() || block == Blocks.ICE
                || block == Blocks.PACKED_ICE;
    }

    /** FEATURES_CANNOT_REPLACE: bedrock, spawners, chests, end portal frames. */
    private static boolean replaceable(IBlockState state) {
        Block block = state.getBlock();
        return block != Blocks.BEDROCK && block != Blocks.MOB_SPAWNER && block != Blocks.CHEST && block != Blocks.END_PORTAL_FRAME;
    }

    private void set(World world, BlockPos pos, IBlockState state, int areaX, int areaZ) {
        if (inArea(pos, areaX, areaZ) && replaceable(world.getBlockState(pos))) world.setBlockState(pos, state, 2);
    }

    private void place(World world, Random random, BlockPos origin, int areaX, int areaZ) {
        int points = uniform(random, 3, 4);
        double d0 = (double) points / 6.0D;
        double filling = 1.0D / Math.sqrt(1.7D);
        double inner = 1.0D / Math.sqrt(2.2D + d0);
        double middle = 1.0D / Math.sqrt(3.2D + d0);
        double outer = 1.0D / Math.sqrt(4.2D + d0);
        double crackSize = 1.0D / Math.sqrt(2.0D + random.nextDouble() / 2.0D + (points > 3 ? d0 : 0.0D));
        boolean crack = (double) random.nextFloat() < 0.95D;
        int invalid = 0;
        List<BlockPos> centres = new ArrayList<>();
        List<Integer> offsets = new ArrayList<>();
        for (int i = 0; i < points; ++i) {
            BlockPos point = origin.add(uniform(random, 4, 6), uniform(random, 4, 6), uniform(random, 4, 6));
            IBlockState state = inArea(point, areaX, areaZ) ? world.getBlockState(point) : Blocks.STONE.getDefaultState();
            if (invalid(state) && ++invalid > 1) return;
            centres.add(point);
            offsets.add(uniform(random, 1, 2));
        }
        List<BlockPos> cracks = new ArrayList<>();
        if (crack) {
            int side = random.nextInt(4);
            int far = points * 2 + 1;
            int cx = side == 0 || side == 2 ? far : 0;
            int cz = side == 1 || side == 2 ? far : 0;
            cracks.add(origin.add(cx, 7, cz));
            cracks.add(origin.add(cx, 5, cz));
            cracks.add(origin.add(cx, 1, cz));
        }
        List<BlockPos> budSpots = new ArrayList<>();
        for (BlockPos pos : BlockPos.getAllInBoxMutable(origin.add(-16, -16, -16), origin.add(16, 16, 16))) {
            double n = this.noise.getValue(pos.getX(), pos.getY(), pos.getZ()) * 0.05D;
            double shell = 0.0D;
            double fracture = 0.0D;
            for (int i = 0; i < centres.size(); i++) shell += fastInvSqrt(distSqr(pos, centres.get(i)) + (double) offsets.get(i)) + n;
            for (BlockPos c : cracks) fracture += fastInvSqrt(distSqr(pos, c) + 2.0D) + n;
            if (shell < outer) continue;
            BlockPos at = pos.toImmutable();
            if (crack && fracture >= crackSize && shell < filling) {
                this.set(world, at, Blocks.AIR.getDefaultState(), areaX, areaZ);
            } else if (shell >= filling) {
                this.set(world, at, Blocks.AIR.getDefaultState(), areaX, areaZ);
            } else if (shell >= inner) {
                boolean alternate = (double) random.nextFloat() < 0.083D;
                this.set(world, at, alternate ? this.budding : this.amethyst, areaX, areaZ);
                if (alternate && (double) random.nextFloat() < 0.35D) budSpots.add(at);
            } else if (shell >= middle) {
                this.set(world, at, this.calcite, areaX, areaZ);
            } else {
                this.set(world, at, this.basalt, areaX, areaZ);
            }
        }
        if (this.buds.length == 0) return;
        for (BlockPos spot : budSpots) {
            IBlockState bud = this.buds[random.nextInt(this.buds.length)];
            for (EnumFacing facing : DIRECTIONS) {
                if (bud.getPropertyKeys().contains(BlockAmethystCluster.FACING)) bud = bud.withProperty(BlockAmethystCluster.FACING, facing);
                BlockPos next = spot.offset(facing);
                if (inArea(next, areaX, areaZ) && world.isAirBlock(next)) {
                    this.set(world, next, bud, areaX, areaZ);
                    break;
                }
            }
        }
    }
}
