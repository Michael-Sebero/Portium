package com.michaelsebero.portium.world.v118.gen;

import com.michaelsebero.portium.block.caves.BlockBigDripleaf;
import com.michaelsebero.portium.block.caves.BlockCaveVines;
import com.michaelsebero.portium.block.caves.BlockPointedDripstone;
import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.world.v118.biome.BiomeProvider118;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import com.michaelsebero.portium.world.v118.feature.AzaleaTree;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.Random;

/**
 * The features of 1.18's two cave biomes, after its placed features: lush caves get moss floors and ceilings with
 * their plants, cave vines with glow berries, spore blossoms and clay pools with dripleaves; dripstone caves get
 * dripstone blocks and pointed dripstone. Counts are 1.18's; the shapes are 1.18's vegetation patches and dripstone
 * columns, simplified; large dripstone and rooted azalea trees are 1.18's features. The biome is 1.18's, in three
 * dimensions. Large features keep to the area population may touch.
 */
final class CaveFeatures118 {

    private final BiomeProvider118 biomes;
    /** The population area's corner (it is 32 blocks square). */
    private int areaX;
    private int areaZ;

    CaveFeatures118(BiomeProvider118 biomes) {
        this.biomes = biomes;
    }

    void generate(World world, Random random, int chunkX, int chunkZ) {
        int bx = (chunkX << 4) + 8;
        int bz = (chunkZ << 4) + 8;
        this.areaX = chunkX << 4;
        this.areaZ = chunkZ << 4;
        if (PortiumBlocks.GLOW_LICHEN != null) this.glowLichen(world, random, bx, bz);
        if (PortiumBlocks.MOSS_BLOCK == null && PortiumBlocks.DRIPSTONE_BLOCK == null) return;
        // Which cave biomes the chunk has, from a column of cells through its middle.
        int surface = this.biomes.estimatedSurface(bx + 8, bz + 8);
        boolean lush = false;
        boolean dripstone = false;
        boolean deepDark = false;
        for (int y = -60; y < surface; y += 12) {
            String id = this.biomes.cellId((bx + 8) >> 2, y >> 2, (bz + 8) >> 2);
            lush |= "lush_caves".equals(id);
            dripstone |= "dripstone_caves".equals(id);
            deepDark |= "deep_dark".equals(id);
        }
        if (deepDark && PortiumBlocks.SCULK != null) {
            this.sculkPatches(world, random, bx, bz);
            if (PortiumBlocks.SCULK_VEIN != null) this.sculkVeins(world, random, bx, bz);
        }
        if (lush && PortiumBlocks.MOSS_BLOCK != null) this.lush(world, random, bx, bz, surface);
        if (dripstone && PortiumBlocks.DRIPSTONE_BLOCK != null && PortiumBlocks.POINTED_DRIPSTONE != null) {
            this.largeDripstones(world, random, bx, bz, surface);
            this.dripstone(world, random, bx, bz, surface);
        }
        if (lush && PortiumBlocks.ROOTED_DIRT != null && PortiumBlocks.AZALEA_LEAVES != null) this.rootedAzaleas(world, random, bx, bz, surface);
    }

    /**
     * 1.18's glow_lichen: 104 to 157 tries a chunk from the bottom to y 256, at least 13 blocks under the ground's
     * surface, on the ceilings and walls of stone, deepslate, tuff, calcite and dripstone; half of it spreads once.
     */
    private void glowLichen(World world, Random random, int bx, int bz) {
        int tries = 104 + random.nextInt(157 - 104 + 1);
        EnumFacing[] valid = {EnumFacing.UP, EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.EAST, EnumFacing.WEST};
        for (int i = 0; i < tries; i++) {
            int x = bx + random.nextInt(16);
            int z = bz + random.nextInt(16);
            int y = random.nextInt(256 + 64 + 1);
            if (y > world.getHeight(x, z) - 13) continue;
            BlockPos origin = new BlockPos(x, y, z);
            if (!world.isAirBlock(origin)) continue;
            java.util.List<EnumFacing> directions = shuffled(valid, null, random);
            if (lichenAt(world, origin, directions, random)) continue;
            for (EnumFacing direction : directions) {
                java.util.List<EnumFacing> others = shuffled(valid, direction.getOpposite(), random);
                BlockPos pos = origin;
                for (int step = 0; step < 20; step++) {
                    pos = pos.offset(direction);
                    if (Math.abs(pos.getX() - bx - 8) > 13 || Math.abs(pos.getZ() - bz - 8) > 13) break;
                    IBlockState state = world.getBlockState(pos);
                    if (state.getMaterial() != Material.AIR && !(state.getBlock() instanceof com.michaelsebero.portium.block.caves.BlockGlowLichen)) break;
                    if (lichenAt(world, pos, others, random)) {
                        step = 99;
                        directions = java.util.Collections.emptyList();
                    }
                }
                if (directions.isEmpty()) break;
            }
        }
    }

    /**
     * 1.19's sculk_patch_deep_dark: 256 tries a chunk from the bottom to y 256, in the deep dark, each a world
     * generation spreader of ten 32-charges updated 64 times from an open place by a wall, then half the time a
     * catalyst there. Cursors stop 4 blocks inside the population area.
     */
    private void sculkPatches(World world, Random random, int bx, int bz) {
        for (int i = 0; i < 256; i++) {
            BlockPos origin = this.pick(random, bx, bz, 256, "deep_dark");
            if (origin == null || !canSculkSpreadFrom(world, origin)) continue;
            com.michaelsebero.portium.block.sculk.SculkSpreader spreader = com.michaelsebero.portium.block.sculk.SculkSpreader.createWorldGenSpreader(
                    this.areaX + 4, this.areaZ + 4, this.areaX + 27, this.areaZ + 27);
            for (int k = 0; k < 10; k++) spreader.addCursors(origin, 32);
            for (int l = 0; l < 64; l++) spreader.updateCursors(world, origin, random, true);
            spreader.clear();
            BlockPos below = origin.down();
            if (PortiumBlocks.SCULK_CATALYST != null && random.nextFloat() <= 0.5F && world.getBlockState(below).isFullCube()) {
                world.setBlockState(origin, PortiumBlocks.SCULK_CATALYST.getDefaultState(), 2);
            }
        }
    }

    private static boolean canSculkSpreadFrom(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof com.michaelsebero.portium.block.sculk.SculkBehaviour) return true;
        if (state.getMaterial() != Material.AIR && !(state.getMaterial() == Material.WATER && state.getBlock() instanceof net.minecraft.block.BlockLiquid
                && state.getValue(net.minecraft.block.BlockLiquid.LEVEL) == 0)) return false;
        for (EnumFacing facing : EnumFacing.values()) if (world.getBlockState(pos.offset(facing)).isFullCube()) return true;
        return false;
    }

    /**
     * 1.19's sculk_vein (a MultifaceGrowthFeature): 204 to 250 tries a chunk in the deep dark, on any face of stone,
     * deepslate, tuff, calcite and dripstone, searching 20 blocks, always spreading once.
     */
    private void sculkVeins(World world, Random random, int bx, int bz) {
        int tries = 204 + random.nextInt(250 - 204 + 1);
        for (int i = 0; i < tries; i++) {
            BlockPos origin = this.pick(random, bx, bz, 256, "deep_dark");
            if (origin == null || !world.isAirBlock(origin)) continue;
            java.util.List<EnumFacing> directions = shuffled(EnumFacing.values(), null, random);
            if (veinAt(world, origin, directions, random)) continue;
            for (EnumFacing direction : directions) {
                java.util.List<EnumFacing> others = shuffled(EnumFacing.values(), direction.getOpposite(), random);
                BlockPos pos = origin;
                boolean done = false;
                for (int step = 0; step < 20 && !done; step++) {
                    pos = pos.offset(direction);
                    if (Math.abs(pos.getX() - bx - 8) > 12 || Math.abs(pos.getZ() - bz - 8) > 12) break;
                    IBlockState state = world.getBlockState(pos);
                    if (state.getMaterial() != Material.AIR && !com.michaelsebero.portium.block.sculk.BlockSculkVein.isVein(state)) break;
                    done = veinAt(world, pos, others, random);
                }
                if (done) break;
            }
        }
    }

    private static boolean veinBase(IBlockState state) {
        Block block = state.getBlock();
        return block == Blocks.STONE || block == PortiumBlocks.DEEPSLATE || block == PortiumBlocks.TUFF || block == PortiumBlocks.CALCITE
                || block == PortiumBlocks.DRIPSTONE_BLOCK;
    }

    private static boolean veinAt(World world, BlockPos pos, java.util.List<EnumFacing> directions, Random random) {
        for (EnumFacing face : directions) {
            if (!veinBase(world.getBlockState(pos.offset(face)))) continue;
            if (!com.michaelsebero.portium.block.sculk.BlockSculkVein.addFace(world, pos, face, 2)) return false;
            com.michaelsebero.portium.block.sculk.BlockSculkVein.spreadFromRandomFace(world, pos, world.getBlockState(pos), random);
            return true;
        }
        return false;
    }

    private static java.util.List<EnumFacing> shuffled(EnumFacing[] valid, @Nullable EnumFacing except, Random random) {
        java.util.List<EnumFacing> list = new java.util.ArrayList<>();
        for (EnumFacing facing : valid) if (facing != except) list.add(facing);
        java.util.Collections.shuffle(list, random);
        return list;
    }

    private static boolean lichenBase(IBlockState state) {
        Block block = state.getBlock();
        return block == Blocks.STONE || block == PortiumBlocks.DEEPSLATE || block == PortiumBlocks.TUFF || block == PortiumBlocks.CALCITE
                || block == PortiumBlocks.DRIPSTONE_BLOCK;
    }

    private static boolean lichenAt(World world, BlockPos pos, java.util.List<EnumFacing> directions, Random random) {
        for (EnumFacing face : directions) {
            if (!lichenBase(world.getBlockState(pos.offset(face)))) continue;
            if (!com.michaelsebero.portium.block.caves.BlockGlowLichen.addFace(world, pos, face, 2)) return false;
            if (random.nextFloat() < 0.5F) {
                com.michaelsebero.portium.block.caves.BlockGlowLichen.spreadFromRandomFace(world, pos, world.getBlockState(pos), random);
            }
            return true;
        }
        return false;
    }

    /** A random place in the area below the surface (1.18's heights), if 1.18 puts it in the biome. */
    @Nullable
    private BlockPos.MutableBlockPos pick(Random random, int bx, int bz, int surface, String biome) {
        int x = bx + random.nextInt(16);
        int z = bz + random.nextInt(16);
        int y = -64 + random.nextInt(Math.max(1, Math.min(surface, 256) + 64));
        if (!biome.equals(this.biomes.cellId(x >> 2, y >> 2, z >> 2))) return null;
        return new BlockPos.MutableBlockPos(x, y + ChunkGenerator118.OFFSET, z);
    }

    private void lush(World world, Random random, int bx, int bz, int surface) {
        for (int i = 0; i < 125; i++) {
            BlockPos pos = this.pick(random, bx, bz, surface, "lush_caves");
            BlockPos floor = pos == null ? null : scan(world, pos, EnumFacing.DOWN, 12);
            if (floor != null) this.mossPatch(world, random, floor, EnumFacing.DOWN);
        }
        for (int i = 0; i < 125; i++) {
            BlockPos pos = this.pick(random, bx, bz, surface, "lush_caves");
            BlockPos ceiling = pos == null ? null : scan(world, pos, EnumFacing.UP, 12);
            if (ceiling != null) this.mossPatch(world, random, ceiling, EnumFacing.UP);
        }
        if (PortiumBlocks.CAVE_VINES != null) {
            for (int i = 0; i < 188; i++) {
                BlockPos pos = this.pick(random, bx, bz, surface, "lush_caves");
                BlockPos ceiling = pos == null ? null : scan(world, pos, EnumFacing.UP, 12);
                if (ceiling != null) caveVine(world, random, ceiling, 1 + random.nextInt(random.nextInt(19) + 1));
            }
        }
        if (PortiumBlocks.SPORE_BLOSSOM != null) {
            for (int i = 0; i < 25; i++) {
                BlockPos pos = this.pick(random, bx, bz, surface, "lush_caves");
                BlockPos ceiling = pos == null ? null : scan(world, pos, EnumFacing.UP, 12);
                if (ceiling != null) world.setBlockState(ceiling, PortiumBlocks.SPORE_BLOSSOM.getDefaultState(), 2);
            }
        }
        for (int i = 0; i < 62; i++) {
            BlockPos pos = this.pick(random, bx, bz, surface, "lush_caves");
            BlockPos floor = pos == null ? null : scan(world, pos, EnumFacing.DOWN, 12);
            if (floor != null) clayPool(world, random, floor);
        }
    }

    /** The air block next to a floor (DOWN) or ceiling (UP) within range of a place in the air, or null. */
    @Nullable
    private static BlockPos scan(World world, BlockPos from, EnumFacing direction, int range) {
        if (!world.isAirBlock(from)) return null;
        BlockPos pos = from;
        for (int i = 0; i < range; i++) {
            BlockPos next = pos.offset(direction);
            if (next.getY() < 1) return null;
            IBlockState state = world.getBlockState(next);
            if (state.getMaterial() == Material.AIR) {
                pos = next;
                continue;
            }
            return isBase(state) ? pos : null;
        }
        return null;
    }

    /** 1.18's moss_replaceable and base stone: stone, deepslate, tuff, dirt and the like. */
    private static boolean isBase(IBlockState state) {
        Block block = state.getBlock();
        Material material = state.getMaterial();
        if (block instanceof net.minecraft.block.BlockOre || block == Blocks.REDSTONE_ORE || block == Blocks.LIT_REDSTONE_ORE) return false;
        return block == Blocks.STONE || block == Blocks.DIRT || block == Blocks.GRASS || block == PortiumBlocks.DEEPSLATE || block == PortiumBlocks.TUFF
                || block == Blocks.GRAVEL || block == PortiumBlocks.MOSS_BLOCK || (material == Material.ROCK && block.getRegistryName() != null
                && block.getRegistryName().getPath().contains("deepslate") && !block.getRegistryName().getPath().contains("ore"));
    }

    /** VegetationPatchFeature: moss over the surface within 4 to 7 blocks, plants (or vines) on 80% of it. */
    private void mossPatch(World world, Random random, BlockPos at, EnumFacing side) {
        int rx = 4 + random.nextInt(4);
        int rz = 4 + random.nextInt(4);
        IBlockState moss = PortiumBlocks.MOSS_BLOCK.getDefaultState();
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dz = -rz; dz <= rz; dz++) {
                boolean edgeX = dx == -rx || dx == rx;
                boolean edgeZ = dz == -rz || dz == rz;
                if (edgeX && edgeZ) continue;
                if ((edgeX || edgeZ) && random.nextFloat() >= 0.3F) continue;
                BlockPos column = at.add(dx, 0, dz);
                BlockPos surface = null;
                for (int dy = 0; dy <= 5 && surface == null; dy++) {
                    for (int sign = 0; sign < 2 && surface == null; sign++) {
                        BlockPos p = column.up(sign == 0 ? dy : -dy);
                        if (world.isAirBlock(p) && isBase(world.getBlockState(p.offset(side)))) surface = p;
                    }
                }
                if (surface == null) continue;
                world.setBlockState(surface.offset(side), moss, 2);
                if (random.nextFloat() >= 0.8F) continue;
                if (side == EnumFacing.DOWN) floorPlant(world, random, surface);
                else if (PortiumBlocks.CAVE_VINES != null && random.nextFloat() < 0.08F) caveVine(world, random, surface, 1 + random.nextInt(4));
            }
        }
    }

    /** moss_vegetation: azalea 7, flowering azalea 4, moss carpet 25, grass 50, tall grass 10. */
    private static void floorPlant(World world, Random random, BlockPos pos) {
        int roll = random.nextInt(96);
        if (roll < 4 && PortiumBlocks.FLOWERING_AZALEA != null) world.setBlockState(pos, PortiumBlocks.FLOWERING_AZALEA.getDefaultState(), 2);
        else if (roll < 11 && PortiumBlocks.AZALEA != null) world.setBlockState(pos, PortiumBlocks.AZALEA.getDefaultState(), 2);
        else if (roll < 36 && PortiumBlocks.MOSS_CARPET != null) world.setBlockState(pos, PortiumBlocks.MOSS_CARPET.getDefaultState(), 2);
        else if (roll < 86) world.setBlockState(pos, Blocks.TALLGRASS.getDefaultState().withProperty(BlockTallGrass.TYPE, BlockTallGrass.EnumType.GRASS), 2);
        else if (world.isAirBlock(pos.up())) Blocks.DOUBLE_PLANT.placeAt(world, pos, BlockDoublePlant.EnumPlantType.GRASS, 2);
    }

    /** A cave vine hanging down from a ceiling, glow berries on 11% of it. */
    private static void caveVine(World world, Random random, BlockPos top, int length) {
        BlockPos pos = top;
        for (int i = 0; i < length; i++) {
            BlockPos below = pos.down();
            boolean last = i == length - 1 || !world.isAirBlock(below);
            Block block = last ? PortiumBlocks.CAVE_VINES : PortiumBlocks.CAVE_VINES_PLANT;
            if (block == null) return;
            IBlockState state = block.getDefaultState();
            if (state.getPropertyKeys().contains(BlockCaveVines.BERRIES)) state = state.withProperty(BlockCaveVines.BERRIES, random.nextFloat() < 0.11F);
            world.setBlockState(pos, state, 2);
            if (last) return;
            pos = below;
        }
    }

    /** lush_caves_clay: a small pool, clay around water, dripleaves on the clay. */
    private static void clayPool(World world, Random random, BlockPos at) {
        int r = 1 + random.nextInt(3);
        IBlockState clay = Blocks.CLAY.getDefaultState();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                BlockPos ground = at.add(dx, -1, dz);
                if (!isBase(world.getBlockState(ground)) || !world.isAirBlock(ground.up())) continue;
                boolean edge = Math.abs(dx) == r || Math.abs(dz) == r;
                boolean sealed = isBase(world.getBlockState(ground.down())) && (edge || allSolidAround(world, ground));
                if (!edge && sealed) {
                    world.setBlockState(ground.down(), clay, 2);
                    world.setBlockState(ground, Blocks.WATER.getDefaultState(), 2);
                } else {
                    world.setBlockState(ground, clay, 2);
                    if (random.nextFloat() < 0.1F) dripleaf(world, random, ground.up());
                }
            }
        }
    }

    private static boolean allSolidAround(World world, BlockPos pos) {
        for (EnumFacing facing : EnumFacing.Plane.HORIZONTAL) {
            IBlockState state = world.getBlockState(pos.offset(facing));
            if (!state.getMaterial().isSolid() && state.getMaterial() != Material.WATER) return false;
        }
        return true;
    }

    private static void dripleaf(World world, Random random, BlockPos pos) {
        EnumFacing facing = EnumFacing.Plane.HORIZONTAL.random(random);
        if (PortiumBlocks.BIG_DRIPLEAF != null && random.nextBoolean()) {
            BlockBigDripleaf.placeWithRandomHeight(world, random, pos, facing);
        } else if (PortiumBlocks.SMALL_DRIPLEAF != null && world.isAirBlock(pos.up())) {
            IBlockState lower = PortiumBlocks.SMALL_DRIPLEAF.getDefaultState();
            if (!lower.getPropertyKeys().contains(BlockDoublePlant.HALF)) return;
            world.setBlockState(pos, lower.withProperty(BlockDoublePlant.HALF, BlockDoublePlant.EnumBlockHalf.LOWER), 2);
            world.setBlockState(pos.up(), lower.withProperty(BlockDoublePlant.HALF, BlockDoublePlant.EnumBlockHalf.UPPER), 2);
        }
    }

    private void dripstone(World world, Random random, int bx, int bz, int surface) {
        // dripstone_cluster: 48 to 96 patches of dripstone blocks with columns; pointed_dripstone: 192 to 256 single columns.
        int clusters = 48 + random.nextInt(49);
        for (int i = 0; i < clusters; i++) {
            BlockPos pos = this.pick(random, bx, bz, surface, "dripstone_caves");
            if (pos == null) continue;
            int r = 2 + random.nextInt(4);
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dz * dz > r * r) continue;
                    BlockPos column = pos.add(dx, 0, dz);
                    BlockPos floor = scan(world, column, EnumFacing.DOWN, 12);
                    BlockPos ceiling = scan(world, column, EnumFacing.UP, 12);
                    if (floor != null) {
                        world.setBlockState(floor.down(), PortiumBlocks.DRIPSTONE_BLOCK.getDefaultState(), 2);
                        if (random.nextFloat() < 0.4F) pointed(world, floor, EnumFacing.UP, 1 + random.nextInt(4));
                    }
                    if (ceiling != null) {
                        world.setBlockState(ceiling.up(), PortiumBlocks.DRIPSTONE_BLOCK.getDefaultState(), 2);
                        if (random.nextFloat() < 0.4F) pointed(world, ceiling, EnumFacing.DOWN, 1 + random.nextInt(4));
                    }
                }
            }
        }
        int singles = 192 + random.nextInt(65);
        for (int i = 0; i < singles; i++) {
            BlockPos pos = this.pick(random, bx, bz, surface, "dripstone_caves");
            if (pos == null) continue;
            boolean up = random.nextBoolean();
            BlockPos at = scan(world, pos, up ? EnumFacing.UP : EnumFacing.DOWN, 12);
            if (at != null) pointed(world, at, up ? EnumFacing.DOWN : EnumFacing.UP, 1 + random.nextInt(3));
        }
    }

    /** A pointed dripstone column of the given length growing from {@code start} in {@code direction}. */
    private static void pointed(World world, BlockPos start, EnumFacing direction, int length) {
        int fit = 0;
        while (fit < length && world.isAirBlock(start.offset(direction, fit))) fit++;
        if (fit == 0) return;
        for (int i = 0; i < fit; i++) {
            int fromTip = fit - 1 - i;
            BlockPointedDripstone.Thickness thickness = fromTip == 0 ? BlockPointedDripstone.Thickness.TIP
                    : fromTip == 1 ? BlockPointedDripstone.Thickness.FRUSTUM
                    : i == 0 ? BlockPointedDripstone.Thickness.BASE : BlockPointedDripstone.Thickness.MIDDLE;
            world.setBlockState(start.offset(direction, i), PortiumBlocks.POINTED_DRIPSTONE.getDefaultState()
                    .withProperty(BlockPointedDripstone.TIP_DIRECTION, direction).withProperty(BlockPointedDripstone.THICKNESS, thickness), 2);
        }
    }

    private boolean inArea(BlockPos pos) {
        return pos.getX() >= this.areaX && pos.getX() < this.areaX + 32 && pos.getZ() >= this.areaZ && pos.getZ() < this.areaZ + 32 && pos.getY() > 0
                && pos.getY() < 511;
    }

    private IBlockState stateIn(World world, BlockPos pos) {
        return this.inArea(pos) ? world.getBlockState(pos) : Blocks.STONE.getDefaultState();
    }

    // ---- LargeDripstoneFeature (CaveFeatures.LARGE_DRIPSTONE, 10 to 48 a chunk in dripstone caves)

    private static boolean emptyOrWater(IBlockState state) {
        return state.getMaterial() == Material.AIR || state.getMaterial() == Material.WATER;
    }

    private static boolean emptyOrWaterOrLava(IBlockState state) {
        return state.getMaterial() == Material.AIR || state.getMaterial().isLiquid();
    }

    /** DripstoneUtils.isDripstoneBase: dripstone blocks and base stone (dripstone_replaceable_blocks). */
    private static boolean dripstoneBase(IBlockState state) {
        Block block = state.getBlock();
        return block == PortiumBlocks.DRIPSTONE_BLOCK || block == Blocks.STONE || block == PortiumBlocks.DEEPSLATE || block == PortiumBlocks.TUFF;
    }

    private static double dripstoneHeight(double radiusAt, double radius, double scale, double bluntness) {
        if (radiusAt < bluntness) radiusAt = bluntness;
        double d1 = radiusAt / radius * 0.384D;
        double d2 = 0.75D * Math.pow(d1, 1.3333333333333333D);
        double d3 = Math.pow(d1, 0.6666666666666666D);
        double d4 = 0.3333333333333333D * Math.log(d1);
        double d5 = scale * (d2 - d3 - d4);
        d5 = Math.max(d5, 0.0D);
        return d5 / 0.384D * radius;
    }

    private static float between(Random random, float min, float max) {
        return random.nextFloat() * (max - min) + min;
    }

    private void largeDripstones(World world, Random random, int bx, int bz, int surface) {
        int count = 10 + random.nextInt(48 - 10 + 1);
        for (int i = 0; i < count; i++) {
            BlockPos pos = this.pick(random, bx, bz, surface, "dripstone_caves");
            if (pos != null) this.largeDripstone(world, random, pos.toImmutable());
        }
    }

    private final class Wind {
        final int originY;
        final double windX;
        final double windZ;
        final boolean blowing;

        Wind(int originY, double windX, double windZ, boolean blowing) {
            this.originY = originY;
            this.windX = windX;
            this.windZ = windZ;
            this.blowing = blowing;
        }

        BlockPos offset(BlockPos pos) {
            if (!this.blowing) return pos;
            int i = this.originY - pos.getY();
            return new BlockPos(pos.getX() + this.windX * i, pos.getY(), pos.getZ() + this.windZ * i);
        }
    }

    private final class LargeDripstone {
        BlockPos root;
        final boolean pointingUp;
        int radius;
        final double bluntness;
        final double scale;

        LargeDripstone(BlockPos root, boolean pointingUp, int radius, double bluntness, double scale) {
            this.root = root;
            this.pointingUp = pointingUp;
            this.radius = radius;
            this.bluntness = bluntness;
            this.scale = scale;
        }

        int heightAt(float radiusAt) {
            return (int) dripstoneHeight(radiusAt, this.radius, this.scale, this.bluntness);
        }

        boolean suitableForWind() {
            return this.radius >= 4 && this.bluntness >= 0.6D;
        }

        boolean circleEmbedded(World world, BlockPos centre) {
            if (emptyOrWaterOrLava(stateIn(world, centre))) return false;
            float step = 6.0F / (float) this.radius;
            for (float angle = 0.0F; angle < (float) Math.PI * 2.0F; angle += step) {
                int x = (int) (MathHelper.cos(angle) * (float) this.radius);
                int z = (int) (MathHelper.sin(angle) * (float) this.radius);
                if (emptyOrWaterOrLava(stateIn(world, centre.add(x, 0, z)))) return false;
            }
            return true;
        }

        boolean moveBackUntilBaseIsInsideStone(World world, Wind wind) {
            while (this.radius > 1) {
                BlockPos at = this.root;
                int range = Math.min(10, this.heightAt(0.0F));
                for (int j = 0; j < range; ++j) {
                    if (stateIn(world, at).getMaterial() == Material.LAVA) return false;
                    if (this.circleEmbedded(world, wind.offset(at))) {
                        this.root = at;
                        return true;
                    }
                    at = at.offset(this.pointingUp ? EnumFacing.DOWN : EnumFacing.UP);
                }
                this.radius /= 2;
            }
            return false;
        }

        void place(World world, Random random, Wind wind) {
            for (int i = -this.radius; i <= this.radius; ++i) {
                for (int j = -this.radius; j <= this.radius; ++j) {
                    float distance = MathHelper.sqrt((float) (i * i + j * j));
                    if (distance > (float) this.radius) continue;
                    int height = this.heightAt(distance);
                    if (height <= 0) continue;
                    if ((double) random.nextFloat() < 0.2D) height = (int) ((float) height * between(random, 0.8F, 1.0F));
                    BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(this.root.add(i, 0, j));
                    boolean placed = false;
                    int limit = this.pointingUp && inArea(at) ? world.getHeight(at.getX(), at.getZ()) : Integer.MAX_VALUE;
                    for (int k = 0; k < height && at.getY() < limit; ++k) {
                        BlockPos pos = wind.offset(at);
                        if (!inArea(pos)) break;
                        IBlockState state = world.getBlockState(pos);
                        if (emptyOrWaterOrLava(state)) {
                            placed = true;
                            world.setBlockState(pos, PortiumBlocks.DRIPSTONE_BLOCK.getDefaultState(), 2);
                        } else if (placed && dripstoneBase(state)) {
                            break;
                        }
                        at.move(this.pointingUp ? EnumFacing.UP : EnumFacing.DOWN);
                    }
                }
            }
        }
    }

    private void largeDripstone(World world, Random random, BlockPos origin) {
        if (!emptyOrWater(stateIn(world, origin))) return;
        // Column.scan with range 30: the ceiling and floor of the space around the origin.
        int ceiling = Integer.MIN_VALUE;
        int floor = Integer.MIN_VALUE;
        BlockPos at = origin;
        for (int i = 1; i < 30 && emptyOrWater(stateIn(world, at)); ++i) at = at.up();
        if (dripstoneBase(stateIn(world, at)) || stateIn(world, at).getMaterial() == Material.LAVA) ceiling = at.getY();
        at = origin;
        for (int i = 1; i < 30 && emptyOrWater(stateIn(world, at)); ++i) at = at.down();
        if (dripstoneBase(stateIn(world, at)) || stateIn(world, at).getMaterial() == Material.LAVA) floor = at.getY();
        if (ceiling == Integer.MIN_VALUE || floor == Integer.MIN_VALUE) return;
        int height = ceiling - floor - 1;
        if (height < 4) return;
        int max = MathHelper.clamp((int) ((float) height * 0.33F), 3, 19);
        int radius = 3 + random.nextInt(max - 3 + 1);
        LargeDripstone stalactite = new LargeDripstone(new BlockPos(origin.getX(), ceiling - 1, origin.getZ()), false, radius,
                between(random, 0.3F, 0.9F), between(random, 0.4F, 2.0F));
        LargeDripstone stalagmite = new LargeDripstone(new BlockPos(origin.getX(), floor + 1, origin.getZ()), true, radius,
                between(random, 0.4F, 1.0F), between(random, 0.4F, 2.0F));
        Wind wind;
        if (stalactite.suitableForWind() && stalagmite.suitableForWind()) {
            float speed = between(random, 0.0F, 0.3F);
            float angle = between(random, 0.0F, (float) Math.PI);
            wind = new Wind(origin.getY(), MathHelper.cos(angle) * speed, MathHelper.sin(angle) * speed, true);
        } else {
            wind = new Wind(0, 0.0D, 0.0D, false);
        }
        boolean top = stalactite.moveBackUntilBaseIsInsideStone(world, wind);
        boolean bottom = stalagmite.moveBackUntilBaseIsInsideStone(world, wind);
        if (top) stalactite.place(world, random, wind);
        if (bottom) stalagmite.place(world, random, wind);
    }

    // ---- RootSystemFeature (CaveFeatures.ROOTED_AZALEA_TREE, 1 to 2 a chunk in lush caves)

    private void rootedAzaleas(World world, Random random, int bx, int bz, int surface) {
        int count = 1 + random.nextInt(2);
        for (int i = 0; i < count; i++) {
            BlockPos pos = this.pick(random, bx, bz, surface, "lush_caves");
            // EnvironmentScan up to 12 for a solid ceiling, then one below it.
            BlockPos ceiling = pos == null ? null : scanSolidUp(world, pos, 12);
            if (ceiling != null) this.rootSystem(world, random, ceiling);
        }
    }

    @Nullable
    private static BlockPos scanSolidUp(World world, BlockPos from, int range) {
        BlockPos pos = from;
        for (int i = 0; i < range; i++) {
            if (!world.isAirBlock(pos)) return null;
            BlockPos next = pos.up();
            if (next.getY() >= 511) return null;
            if (world.getBlockState(next).getMaterial().isSolid()) return pos;
            pos = next;
        }
        return null;
    }

    /** BlockTags.AZALEA_ROOT_REPLACEABLE: base stone, dirt, terracotta, sand, clay, gravel, snow. */
    private static boolean rootReplaceable(IBlockState state) {
        Block block = state.getBlock();
        return block == Blocks.STONE || block == PortiumBlocks.DEEPSLATE || block == PortiumBlocks.TUFF || block == Blocks.DIRT || block == Blocks.GRASS
                || block == Blocks.MYCELIUM || block == PortiumBlocks.ROOTED_DIRT || block == PortiumBlocks.MOSS_BLOCK || block == Blocks.HARDENED_CLAY
                || block == Blocks.STAINED_HARDENED_CLAY || block == Blocks.SAND || block == Blocks.CLAY || block == Blocks.GRAVEL || block == Blocks.SNOW;
    }

    /** BlockTags.AZALEA_GROWS_ON: dirt, sand, terracotta, snow. */
    private static boolean azaleaGrowsOn(IBlockState state) {
        Block block = state.getBlock();
        return block == Blocks.DIRT || block == Blocks.GRASS || block == Blocks.MYCELIUM || block == PortiumBlocks.ROOTED_DIRT || block == PortiumBlocks.MOSS_BLOCK
                || block == Blocks.SAND || block == Blocks.HARDENED_CLAY || block == Blocks.STAINED_HARDENED_CLAY || block == Blocks.SNOW;
    }

    private static boolean treeSpaceAllowed(IBlockState state, int height) {
        return state.getMaterial() == Material.AIR || height + 1 <= 2 && state.getMaterial() == Material.WATER;
    }

    private void rootSystem(World world, Random random, BlockPos origin) {
        if (!world.isAirBlock(origin)) return;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(origin);
        boolean grown = false;
        for (int i = 0; i < 100 && !grown; ++i) {
            at.move(EnumFacing.UP);
            if (at.getY() + 3 >= world.getHeight()) return;
            IBlockState here = world.getBlockState(at);
            boolean allowed = (here.getMaterial() == Material.AIR || here.getMaterial() == Material.WATER || here.getMaterial() == Material.LEAVES
                    || (here.getMaterial() == Material.PLANTS || here.getMaterial() == Material.VINE) && here.getBlock().isReplaceable(world, at))
                    && azaleaGrowsOn(world.getBlockState(at.down()));
            if (!allowed) continue;
            boolean space = true;
            for (int h = 1; h <= 3 && space; ++h) space = treeSpaceAllowed(world.getBlockState(at.up(h)), h);
            if (!space) continue;
            IBlockState below = world.getBlockState(at.down());
            if (below.getMaterial() == Material.LAVA || !below.getMaterial().isSolid()) return;
            // The tree's leaves reach 4 blocks out from the trunk, which may bend 2: keep it inside the area.
            if (!this.inArea(at.add(-6, 0, -6)) || !this.inArea(at.add(6, 0, 6))) return;
            if (!AzaleaTree.grow(world, random, at.toImmutable())) return;
            grown = true;
        }
        if (!grown) return;
        int topY = at.getY();
        for (int y = origin.getY(); y < topY; ++y) {
            for (int j = 0; j < 20; ++j) {
                BlockPos pos = new BlockPos(origin.getX() + random.nextInt(3) - random.nextInt(3), y, origin.getZ() + random.nextInt(3) - random.nextInt(3));
                if (this.inArea(pos) && rootReplaceable(world.getBlockState(pos))) {
                    world.setBlockState(pos, PortiumBlocks.ROOTED_DIRT.getDefaultState(), 2);
                }
            }
        }
        if (PortiumBlocks.HANGING_ROOTS == null) return;
        for (int k = 0; k < 20; ++k) {
            BlockPos pos = origin.add(random.nextInt(3) - random.nextInt(3), random.nextInt(2) - random.nextInt(2), random.nextInt(3) - random.nextInt(3));
            if (!this.inArea(pos) || !world.isAirBlock(pos)) continue;
            BlockPos above = pos.up();
            IBlockState ceiling = world.getBlockState(above);
            if (ceiling.isSideSolid(world, above, EnumFacing.DOWN) && PortiumBlocks.HANGING_ROOTS.canPlaceBlockAt(world, pos)) {
                world.setBlockState(pos, PortiumBlocks.HANGING_ROOTS.getDefaultState(), 2);
            }
        }
    }
}
