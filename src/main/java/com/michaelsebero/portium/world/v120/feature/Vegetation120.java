package com.michaelsebero.portium.world.v120.feature;

import com.michaelsebero.portium.block.caves.Tags117;
import com.michaelsebero.portium.block.wild.BlockPinkPetals;
import com.michaelsebero.portium.init.PortiumBlocks;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

/**
 * The vegetation 1.20.1 gives its mangrove swamps and cherry groves, beyond what 1.12's decorator does for them (grass,
 * dead bushes, lily pads, clay): VegetationPlacements.TREES_MANGROVE (25 tries, water up to 5 deep, 85% tall),
 * MiscOverworldPlacements.DISK_GRASS (mud into grass or dirt), TREES_CHERRY (10, 10% an 11th, dry ground, bees 5%) and
 * FLOWER_CHERRY (5 or 10 patches of 96 pink petals by the biome info noise). Positions are 1.12's population area.
 */
public final class Vegetation120 {

    /** Heightmap OCEAN_FLOOR: above the highest block that blocks movement (water, air and plants don't). */
    static int oceanFloor(World world, int x, int z) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, world.getHeight(x, z), z);
        while (at.getY() > 0 && !world.getBlockState(at).getMaterial().blocksMovement()) at.move(EnumFacing.DOWN);
        return at.getY() + 1;
    }

    /** Heightmap WORLD_SURFACE: above the highest block that isn't air (water counts). */
    static int surface(World world, int x, int z) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, world.getHeight(x, z), z);
        while (at.getY() > 0 && world.isAirBlock(at)) at.move(EnumFacing.DOWN);
        return at.getY() + 1;
    }

    private static boolean saplingSoil(IBlockState state) {
        return Tags117.dirt(state) || state.getBlock() == Blocks.FARMLAND;
    }

    public static void mangroveSwamp(World world, Random random, BlockPos corner) {
        if (PortiumBlocks.MUD != null) diskGrass(world, random, corner);
        if (PortiumBlocks.MANGROVE_PROPAGULE == null) return;
        for (int i = 0; i < 25; i++) {
            int x = corner.getX() + 8 + random.nextInt(16);
            int z = corner.getZ() + 8 + random.nextInt(16);
            int floor = oceanFloor(world, x, z);
            if (surface(world, x, z) - floor > 5) continue;
            BlockPos pos = new BlockPos(x, floor, z);
            IBlockState below = world.getBlockState(pos.down());
            if (!saplingSoil(below) && below.getBlock() != Blocks.CLAY) continue;
            Trees120.mangrove(world, random, pos, true, random.nextFloat() < 0.85F);
        }
    }

    /** DISK_GRASS: radius 2-6, 2 up and down, on mud: grass where open to the air, dirt under water or blocks. */
    private static void diskGrass(World world, Random random, BlockPos corner) {
        int x = corner.getX() + 8 + random.nextInt(16);
        int z = corner.getZ() + 8 + random.nextInt(16);
        BlockPos center = new BlockPos(x, oceanFloor(world, x, z) - 1, z);
        if (world.getBlockState(center).getBlock() != PortiumBlocks.MUD) return;
        int radius = 2 + random.nextInt(5);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) continue;
                for (int dy = 2; dy >= -2; dy--) {
                    BlockPos pos = center.add(dx, dy, dz);
                    IBlockState state = world.getBlockState(pos);
                    if (state.getBlock() != PortiumBlocks.MUD && !(state.getBlock() == Blocks.DIRT && state == Blocks.DIRT.getDefaultState())) continue;
                    IBlockState above = world.getBlockState(pos.up());
                    boolean covered = above.isSideSolid(world, pos.up(), EnumFacing.DOWN) || above.getMaterial() == Material.WATER;
                    world.setBlockState(pos, covered ? Blocks.DIRT.getDefaultState() : Blocks.GRASS.getDefaultState(), 2);
                }
            }
        }
    }

    /** {@code noise} is Biome.GRASS_COLOR_NOISE at the corner over 200 (1.20's BIOME_INFO_NOISE is the same seed, 2345). */
    public static void cherryGrove(World world, Random random, BlockPos corner, double noise) {
        if (PortiumBlocks.PINK_PETALS != null) {
            int patches = noise < -0.8D ? 5 : 10;
            for (int i = 0; i < patches; i++) {
                int x = corner.getX() + 8 + random.nextInt(16);
                int z = corner.getZ() + 8 + random.nextInt(16);
                petals(world, random, world.getHeight(new BlockPos(x, 0, z)));
            }
        }
        if (PortiumBlocks.CHERRY_SAPLING == null) return;
        int trees = 10 + (random.nextFloat() < 0.1F ? 1 : 0);
        for (int i = 0; i < trees; i++) {
            int x = corner.getX() + 8 + random.nextInt(16);
            int z = corner.getZ() + 8 + random.nextInt(16);
            int floor = oceanFloor(world, x, z);
            if (surface(world, x, z) != floor) continue;
            BlockPos pos = new BlockPos(x, floor, z);
            if (!saplingSoil(world.getBlockState(pos.down()))) continue;
            Trees120.cherry(world, random, pos, true, true);
        }
    }

    /** FLOWER_CHERRY: a patch of 96 tries 6 across and 2 up or down, pink petals of 1-4 any way round where empty. */
    private static void petals(World world, Random random, BlockPos center) {
        for (int i = 0; i < 96; i++) {
            BlockPos pos = center.add(random.nextInt(7) - random.nextInt(7), random.nextInt(3) - random.nextInt(3), random.nextInt(7) - random.nextInt(7));
            int amount = 1 + random.nextInt(4);
            EnumFacing facing = EnumFacing.byHorizontalIndex(random.nextInt(4));
            if (!world.isAirBlock(pos)) continue;
            IBlockState state = PortiumBlocks.PINK_PETALS.getDefaultState().withProperty(BlockPinkPetals.AMOUNT, amount).withProperty(BlockPinkPetals.FACING, facing);
            if (((BlockPinkPetals) PortiumBlocks.PINK_PETALS).canBlockStay(world, pos, state)) world.setBlockState(pos, state, 2);
        }
    }

    private Vegetation120() {}
}
