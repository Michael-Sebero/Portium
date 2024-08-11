package com.michaelsebero.portium.world.v120.feature;

import com.michaelsebero.portium.api.IWaterloggableBlock;
import com.michaelsebero.portium.block.bee.BlockBeehive;
import com.michaelsebero.portium.block.wild.BlockMangrovePropagule;
import com.michaelsebero.portium.entity.passive.bee.EntityBee;
import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumEntities;
import com.michaelsebero.portium.tile.TileEntityBeehive;
import com.michaelsebero.portium.world.v118.feature.AzaleaTree;
import com.michaelsebero.portium.world.waterlog.Waterlogging;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.BlockVine;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * 1.20.1's cherry and mangrove trees (TreeFeatures.CHERRY, CHERRY_BEES_005, MANGROVE and TALL_MANGROVE), ported from
 * TreeFeature and its placers: CherryTrunkPlacer and CherryFoliagePlacer; UpwardsBranchingTrunkPlacer,
 * RandomSpreadFoliagePlacer, MangroveRootPlacer, LeaveVineDecorator, AttachedToLeavesDecorator (hanging propagules)
 * and BeehiveDecorator. 1.12's leaves have no distance, so they are placed not to decay until something beside them
 * changes (BlockModernLeaves then looks for a log within 1.14's distance of 7).
 */
public final class Trees120 {

    /** Direction.Plane.HORIZONTAL's order. */
    private static final EnumFacing[] HORIZONTAL = {EnumFacing.NORTH, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.WEST};

    /** A tree being placed: where its logs, leaves, roots and decorations went. */
    private static final class Tree {
        final World world;
        final Random random;
        final int flags;
        final Set<BlockPos> logs = new LinkedHashSet<>();
        final Set<BlockPos> leaves = new LinkedHashSet<>();
        final Set<BlockPos> roots = new LinkedHashSet<>();

        Tree(World world, Random random, boolean worldGen) {
            this.world = world;
            this.random = random;
            this.flags = worldGen ? 2 : 3;
        }

        /** Sets a block; one of the blocks 1.20 waterlogs (roots, leaves, propagules) keeps the water it replaced. */
        void set(Set<BlockPos> into, BlockPos pos, IBlockState state) {
            if (into != null) into.add(pos.toImmutable());
            Block block = state.getBlock();
            boolean water = (block instanceof IWaterloggableBlock || block instanceof BlockLeaves) && Waterlogging.hasWater(this.world, pos);
            this.world.setBlockState(pos, state, this.flags);
            if (water && Waterlogging.canWaterlog(state)) {
                if (this.flags == 2) Waterlogging.setWaterloggedQuietly(this.world, pos);
                else Waterlogging.setWaterlogged(this.world, pos, true);
            }
        }

        boolean isAir(BlockPos pos) {
            return this.world.isAirBlock(pos);
        }
    }

    // ---- TreeFeature and TrunkPlacer ----

    /** TreeFeature.validTreePos: air or #replaceable_by_trees. */
    static boolean validTreePos(World world, BlockPos pos) {
        return AzaleaTree.validTreePos(world, pos);
    }

    /** #logs, for TrunkPlacer.isFree. */
    static boolean isLog(IBlockState state) {
        Block block = state.getBlock();
        if (block instanceof net.minecraft.block.BlockLog) return true;
        return block instanceof com.michaelsebero.portium.block.building.BlockPortiumLog && block != PortiumBlocks.MUDDY_MANGROVE_ROOTS
                && state.getMaterial() == net.minecraft.block.material.Material.WOOD;
    }

    /** #mangrove_logs_can_grow_through. */
    private static boolean mangroveLogsGrowThrough(IBlockState state) {
        Block block = state.getBlock();
        return block != Blocks.AIR && (block == PortiumBlocks.MUD || block == PortiumBlocks.MUDDY_MANGROVE_ROOTS || block == PortiumBlocks.MANGROVE_ROOTS
                || block == PortiumBlocks.MANGROVE_LEAVES || block == PortiumBlocks.WOODS_120.get("mangrove_log") || block == PortiumBlocks.MANGROVE_PROPAGULE
                || block == PortiumBlocks.MOSS_CARPET || block == Blocks.VINE);
    }

    /** #mangrove_roots_can_grow_through. */
    private static boolean mangroveRootsGrowThrough(IBlockState state) {
        Block block = state.getBlock();
        return block != Blocks.AIR && (block == PortiumBlocks.MUD || block == PortiumBlocks.MUDDY_MANGROVE_ROOTS || block == PortiumBlocks.MANGROVE_ROOTS
                || block == PortiumBlocks.MOSS_CARPET || block == Blocks.VINE || block == PortiumBlocks.MANGROVE_PROPAGULE || block == Blocks.SNOW_LAYER);
    }

    /** TreeFeature.getMaxFreeTreeHeight with TwoLayersFeatureSize(limit, lower, upper). */
    private static int maxFreeHeight(int height, BlockPos origin, int limit, int lower, int upper, Predicate<BlockPos> free) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int y = 0; y <= height + 1; y++) {
            int r = y < limit ? lower : upper;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (!free.test(at.setPos(origin.getX() + dx, origin.getY() + y, origin.getZ() + dz))) return y - 2;
                }
            }
        }
        return height;
    }

    /** TrunkPlacer.setDirtAt: grass, mycelium and anything not #dirt below the trunk become dirt. */
    private static void setDirtAt(Tree tree, BlockPos pos) {
        IBlockState state = tree.world.getBlockState(pos);
        Block block = state.getBlock();
        boolean dirt = com.michaelsebero.portium.block.caves.Tags117.dirt(state) && block != Blocks.GRASS && block != Blocks.MYCELIUM;
        if (!dirt) tree.set(null, pos, Blocks.DIRT.getDefaultState());
    }

    private static int uniform(Random random, int min, int max) {
        return min + random.nextInt(max - min + 1);
    }

    private static IBlockState leaves(Block block) {
        return block.getDefaultState().withProperty(BlockLeaves.CHECK_DECAY, false).withProperty(BlockLeaves.DECAYABLE, true);
    }

    /** FoliagePlacer.tryPlaceLeaf. */
    private static boolean tryPlaceLeaf(Tree tree, IBlockState leaves, BlockPos pos) {
        if (!validTreePos(tree.world, pos)) return false;
        tree.set(tree.leaves, pos, leaves);
        return true;
    }

    // ---- Cherry ----

    /** A cherry tree (CherryTreeGrower: with bees, 5%, when grown from a sapling near flowers). */
    public static boolean cherry(World world, Random random, BlockPos origin, boolean worldGen, boolean bees) {
        Block log = PortiumBlocks.WOODS_120.get("cherry_log");
        if (log == null || PortiumBlocks.CHERRY_LEAVES == null) return false;
        Tree tree = new Tree(world, random, worldGen);
        int height = 7 + random.nextInt(2) + random.nextInt(1);
        if (origin.getY() < 1 || origin.getY() + height + 1 > world.getHeight()) return false;
        int free = maxFreeHeight(height, origin, 1, 0, 2, pos -> validTreePos(world, pos) || isLog(world.getBlockState(pos)));
        if (free < height) return false;
        IBlockState leaves = leaves(PortiumBlocks.CHERRY_LEAVES);
        for (BlockPos attachment : cherryTrunk(tree, log.getDefaultState(), free, origin)) cherryFoliage(tree, leaves, attachment, 5, 4);
        if (tree.logs.isEmpty() && tree.leaves.isEmpty()) return false;
        if (bees) beehive(tree, 0.05F);
        return true;
    }

    /** CherryTrunkPlacer(7, 1, 0, branches 1-3, length 2-4, start -4..-3 from the top, end -1..0). */
    private static List<BlockPos> cherryTrunk(Tree tree, IBlockState log, int height, BlockPos origin) {
        Random random = tree.random;
        setDirtAt(tree, origin.down());
        int first = Math.max(0, height - 1 + uniform(random, -4, -3));
        int second = Math.max(0, height - 1 + uniform(random, -4, -4));
        if (second >= first) second++;
        int branches = 1 + random.nextInt(3);
        boolean three = branches == 3;
        boolean two = branches >= 2;
        int trunk = three ? height : two ? Math.max(first, second) + 1 : first + 1;
        for (int y = 0; y < trunk; y++) placeLog(tree, origin.up(y), log, s -> s, pos -> validTreePos(tree.world, pos));
        List<BlockPos> attachments = new ArrayList<>();
        if (three) attachments.add(origin.up(trunk));
        EnumFacing direction = HORIZONTAL[random.nextInt(4)];
        Function<IBlockState, IBlockState> sideways = s -> s.withProperty(BlockRotatedPillar.AXIS, direction.getAxis());
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        attachments.add(cherryBranch(tree, log, height, origin, sideways, direction, first, first < trunk - 1, at));
        if (two) attachments.add(cherryBranch(tree, log, height, origin, sideways, direction.getOpposite(), second, second < trunk - 1, at));
        return attachments;
    }

    private static BlockPos cherryBranch(Tree tree, IBlockState log, int height, BlockPos origin, Function<IBlockState, IBlockState> sideways,
                                         EnumFacing direction, int start, boolean trunkContinues, BlockPos.MutableBlockPos at) {
        Random random = tree.random;
        Predicate<BlockPos> valid = pos -> validTreePos(tree.world, pos);
        at.setPos(origin.getX(), origin.getY() + start, origin.getZ());
        int end = height - 1 + uniform(random, -1, 0);
        boolean longer = trunkContinues || end < start;
        int length = uniform(random, 2, 4) + (longer ? 1 : 0);
        BlockPos target = origin.offset(direction, length).up(end);
        for (int i = 0; i < (longer ? 2 : 1); i++) {
            at.move(direction);
            placeLog(tree, at, log, sideways, valid);
        }
        EnumFacing vertical = target.getY() > at.getY() ? EnumFacing.UP : EnumFacing.DOWN;
        while (true) {
            int distance = Math.abs(at.getX() - target.getX()) + Math.abs(at.getY() - target.getY()) + Math.abs(at.getZ() - target.getZ());
            if (distance == 0) return target.up();
            float chance = (float) Math.abs(target.getY() - at.getY()) / (float) distance;
            boolean up = random.nextFloat() < chance;
            at.move(up ? vertical : direction);
            placeLog(tree, at, log, up ? s -> s : sideways, valid);
        }
    }

    private static boolean placeLog(Tree tree, BlockPos pos, IBlockState log, Function<IBlockState, IBlockState> shape, Predicate<BlockPos> valid) {
        if (!valid.test(pos)) return false;
        tree.set(tree.logs, pos, shape.apply(log));
        return true;
    }

    /** CherryFoliagePlacer(radius 4, offset 0, height 5, wide bottom holes 25%, corner holes 50%, hanging 1/6 then 1/3). */
    private static void cherryFoliage(Tree tree, IBlockState leaves, BlockPos attachment, int foliageHeight, int foliageRadius) {
        int range = foliageRadius - 1;
        cherryRow(tree, leaves, attachment, range - 2, foliageHeight - 3);
        cherryRow(tree, leaves, attachment, range - 1, foliageHeight - 4);
        for (int y = foliageHeight - 5; y >= 0; y--) cherryRow(tree, leaves, attachment, range, y);
        cherryRowWithHanging(tree, leaves, attachment, range, -1, 1.0F / 6.0F, 1.0F / 3.0F);
        cherryRowWithHanging(tree, leaves, attachment, range - 1, -2, 1.0F / 6.0F, 1.0F / 3.0F);
    }

    /** CherryFoliagePlacer.shouldSkipLocation. */
    private static boolean cherrySkip(Random random, int dx, int y, int dz, int range) {
        if (y == -1 && (dx == range || dz == range) && random.nextFloat() < 0.25F) return true;
        boolean corner = dx == range && dz == range;
        if (range > 2) return corner || dx + dz > range * 2 - 2 && random.nextFloat() < 0.5F;
        return corner && random.nextFloat() < 0.5F;
    }

    /** FoliagePlacer.placeLeavesRow (single trunk). */
    private static void cherryRow(Tree tree, IBlockState leaves, BlockPos center, int range, int y) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dx = -range; dx <= range; dx++) {
            for (int dz = -range; dz <= range; dz++) {
                if (!cherrySkip(tree.random, Math.abs(dx), y, Math.abs(dz), range)) {
                    tryPlaceLeaf(tree, leaves, at.setPos(center.getX() + dx, center.getY() + y, center.getZ() + dz));
                }
            }
        }
    }

    /** FoliagePlacer.placeLeavesRowWithHangingLeavesBelow. */
    private static void cherryRowWithHanging(Tree tree, IBlockState leaves, BlockPos center, int range, int y, float chance, float extensionChance) {
        cherryRow(tree, leaves, center, range, y);
        BlockPos below = center.down();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (EnumFacing direction : HORIZONTAL) {
            EnumFacing clockwise = direction.rotateY();
            int j = range;
            at.setPos(center.getX(), center.getY() + y - 1, center.getZ());
            at.move(clockwise, j).move(direction, -range);
            for (int k = -range; k < range; k++) {
                at.move(EnumFacing.UP);
                boolean set = tree.leaves.contains(at);
                at.move(EnumFacing.DOWN);
                if (set && tryPlaceExtension(tree, leaves, chance, below, at)) {
                    at.move(EnumFacing.DOWN);
                    tryPlaceExtension(tree, leaves, extensionChance, below, at);
                    at.move(EnumFacing.UP);
                }
                at.move(direction);
            }
        }
    }

    private static boolean tryPlaceExtension(Tree tree, IBlockState leaves, float chance, BlockPos below, BlockPos pos) {
        int distance = Math.abs(pos.getX() - below.getX()) + Math.abs(pos.getY() - below.getY()) + Math.abs(pos.getZ() - below.getZ());
        if (distance >= 7) return false;
        return !(tree.random.nextFloat() > chance) && tryPlaceLeaf(tree, leaves, pos);
    }

    // ---- Mangrove ----

    /** MangroveTreeGrower(0.85): a tall mangrove 85% of the time. */
    public static boolean mangroveFromPropagule(World world, Random random, BlockPos origin) {
        return mangrove(world, random, origin, false, random.nextFloat() < 0.85F);
    }

    /** TreeFeatures.MANGROVE and TALL_MANGROVE. */
    public static boolean mangrove(World world, Random random, BlockPos origin, boolean worldGen, boolean tall) {
        Block logBlock = PortiumBlocks.WOODS_120.get("mangrove_log");
        if (logBlock == null || PortiumBlocks.MANGROVE_LEAVES == null || PortiumBlocks.MANGROVE_ROOTS == null) return false;
        Tree tree = new Tree(world, random, worldGen);
        int height = tall ? 4 + random.nextInt(2) + random.nextInt(10) : 2 + random.nextInt(2) + random.nextInt(5);
        BlockPos trunkOrigin = origin.up(tall ? uniform(random, 3, 7) : uniform(random, 1, 3));
        int bottom = Math.min(origin.getY(), trunkOrigin.getY());
        int top = Math.max(origin.getY(), trunkOrigin.getY()) + height + 1;
        if (bottom < 1 || top > world.getHeight()) return false;
        Predicate<BlockPos> valid = pos -> validTreePos(world, pos) || mangroveLogsGrowThrough(world.getBlockState(pos));
        int free = maxFreeHeight(height, trunkOrigin, tall ? 3 : 2, 0, 2, pos -> valid.test(pos) || isLog(world.getBlockState(pos)));
        if (free < height) return false;
        if (!mangroveRoots(tree, origin, trunkOrigin, tall)) return false;
        IBlockState log = logBlock.getDefaultState();
        IBlockState leaves = leaves(PortiumBlocks.MANGROVE_LEAVES);
        for (BlockPos attachment : mangroveTrunk(tree, log, free, trunkOrigin, tall, valid)) {
            // RandomSpreadFoliagePlacer(radius 3, offset 0, height 2, 70 tries).
            BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
            for (int i = 0; i < 70; i++) {
                int dx = random.nextInt(3) - random.nextInt(3);
                int dy = random.nextInt(2) - random.nextInt(2);
                int dz = random.nextInt(3) - random.nextInt(3);
                tryPlaceLeaf(tree, leaves, at.setPos(attachment.getX() + dx, attachment.getY() + dy, attachment.getZ() + dz));
            }
        }
        if (tree.logs.isEmpty() && tree.leaves.isEmpty()) return false;
        leaveVines(tree, 0.125F);
        hangingPropagules(tree);
        beehive(tree, 0.01F);
        return true;
    }

    /** UpwardsBranchingTrunkPlacer(2, 1, 4, steps 1-4, 50%, length 0-1) or, tall, (4, 1, 9, steps 1-6, ...). */
    private static List<BlockPos> mangroveTrunk(Tree tree, IBlockState log, int height, BlockPos origin, boolean tall, Predicate<BlockPos> valid) {
        Random random = tree.random;
        List<BlockPos> attachments = new ArrayList<>();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = 0; i < height; i++) {
            int y = origin.getY() + i;
            if (placeLog(tree, at.setPos(origin.getX(), y, origin.getZ()), log, s -> s, valid) && i < height - 1 && random.nextFloat() < 0.5F) {
                EnumFacing direction = HORIZONTAL[random.nextInt(4)];
                int length = uniform(random, 0, 1);
                int start = Math.max(0, length - uniform(random, 0, 1) - 1);
                int steps = tall ? uniform(random, 1, 6) : uniform(random, 1, 4);
                mangroveBranch(tree, log, height, attachments, at, y, direction, start, steps, valid);
            }
            if (i == height - 1) attachments.add(new BlockPos(origin.getX(), y + 1, origin.getZ()));
        }
        return attachments;
    }

    private static void mangroveBranch(Tree tree, IBlockState log, int height, List<BlockPos> attachments, BlockPos.MutableBlockPos at, int y,
                                       EnumFacing direction, int start, int steps, Predicate<BlockPos> valid) {
        int top = y + start;
        int x = at.getX();
        int z = at.getZ();
        for (int l = start; l < height && steps > 0; --steps) {
            if (l >= 1) {
                int ly = y + l;
                x += direction.getXOffset();
                z += direction.getZOffset();
                top = ly;
                if (placeLog(tree, at.setPos(x, ly, z), log, s -> s, valid)) top = ly + 1;
                attachments.add(at.toImmutable());
            }
            ++l;
        }
        if (top - y > 1) {
            BlockPos pos = new BlockPos(x, top, z);
            attachments.add(pos);
            attachments.add(pos.down(2));
        }
    }

    /** MangroveRootPlacer(trunk 1-3 up, or 3-7 tall; width 8, length 15, skew 20%; moss carpet above roots 50%). */
    private static boolean mangroveRoots(Tree tree, BlockPos origin, BlockPos trunk, boolean tall) {
        World world = tree.world;
        Predicate<BlockPos> canPlace = pos -> validTreePos(world, pos) || mangroveRootsGrowThrough(world.getBlockState(pos));
        for (BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(origin); at.getY() < trunk.getY(); at.move(EnumFacing.UP)) {
            if (!canPlace.test(at)) return false;
        }
        List<BlockPos> roots = new ArrayList<>();
        roots.add(trunk.down());
        for (EnumFacing direction : HORIZONTAL) {
            BlockPos side = trunk.offset(direction);
            List<BlockPos> branch = new ArrayList<>();
            if (!simulateRoots(tree, canPlace, side, direction, trunk, branch, 0)) return false;
            roots.addAll(branch);
            roots.add(side);
        }
        for (BlockPos root : roots) {
            IBlockState there = world.getBlockState(root);
            if (there.getBlock() != Blocks.AIR && (there.getBlock() == PortiumBlocks.MUD || there.getBlock() == PortiumBlocks.MUDDY_MANGROVE_ROOTS)) {
                tree.set(tree.roots, root, PortiumBlocks.MUDDY_MANGROVE_ROOTS.getDefaultState());
            } else if (canPlace.test(root)) {
                tree.set(tree.roots, root, PortiumBlocks.MANGROVE_ROOTS.getDefaultState());
                BlockPos above = root.up();
                if (tree.random.nextFloat() < 0.5F && world.isAirBlock(above) && PortiumBlocks.MOSS_CARPET != null) {
                    tree.set(tree.roots, above, PortiumBlocks.MOSS_CARPET.getDefaultState());
                }
            }
        }
        return true;
    }

    private static boolean simulateRoots(Tree tree, Predicate<BlockPos> canPlace, BlockPos pos, EnumFacing direction, BlockPos trunk, List<BlockPos> roots, int depth) {
        if (depth == 15 || roots.size() > 15) return false;
        for (BlockPos next : potentialRoots(tree.random, pos, direction, trunk)) {
            if (canPlace.test(next)) {
                roots.add(next);
                if (!simulateRoots(tree, canPlace, next, direction, trunk, roots, depth + 1)) return false;
            }
        }
        return true;
    }

    private static List<BlockPos> potentialRoots(Random random, BlockPos pos, EnumFacing direction, BlockPos trunk) {
        BlockPos below = pos.down();
        BlockPos side = pos.offset(direction);
        int distance = Math.abs(pos.getX() - trunk.getX()) + Math.abs(pos.getY() - trunk.getY()) + Math.abs(pos.getZ() - trunk.getZ());
        List<BlockPos> list = new ArrayList<>(2);
        if (distance > 5 && distance <= 8) {
            list.add(below);
            if (random.nextFloat() < 0.2F) list.add(side.down());
        } else if (distance > 8) {
            list.add(below);
        } else if (random.nextFloat() < 0.2F) {
            list.add(below);
        } else {
            list.add(random.nextBoolean() ? side : below);
        }
        return list;
    }

    // ---- Decorators ----

    private static List<BlockPos> byY(Set<BlockPos> set) {
        List<BlockPos> list = new ArrayList<>(set);
        list.sort(Comparator.comparingInt(BlockPos::getY));
        return list;
    }

    /** LeaveVineDecorator: vines hanging off the leaves' sides, up to five long. */
    private static void leaveVines(Tree tree, float probability) {
        for (BlockPos leaf : byY(tree.leaves)) {
            if (tree.random.nextFloat() < probability && tree.isAir(leaf.west())) hangingVine(tree, leaf.west(), BlockVine.EAST);
            if (tree.random.nextFloat() < probability && tree.isAir(leaf.east())) hangingVine(tree, leaf.east(), BlockVine.WEST);
            if (tree.random.nextFloat() < probability && tree.isAir(leaf.north())) hangingVine(tree, leaf.north(), BlockVine.SOUTH);
            if (tree.random.nextFloat() < probability && tree.isAir(leaf.south())) hangingVine(tree, leaf.south(), BlockVine.NORTH);
        }
    }

    private static void hangingVine(Tree tree, BlockPos pos, PropertyBool side) {
        IBlockState vine = Blocks.VINE.getDefaultState().withProperty(side, true);
        tree.set(null, pos, vine);
        int left = 4;
        for (BlockPos at = pos.down(); tree.isAir(at) && left > 0; --left) {
            tree.set(null, at, vine);
            at = at.down();
        }
    }

    /** AttachedToLeavesDecorator(14%, exclusion 1 across, 2 empty below): young propagules hanging under the leaves. */
    private static void hangingPropagules(Tree tree) {
        if (PortiumBlocks.MANGROVE_PROPAGULE == null) return;
        Set<BlockPos> excluded = new HashSet<>();
        List<BlockPos> leaves = byY(tree.leaves);
        Collections.shuffle(leaves, tree.random);
        for (BlockPos leaf : leaves) {
            tree.random.nextInt(1);
            BlockPos below = leaf.down();
            if (!excluded.contains(below) && tree.random.nextFloat() < 0.14F && tree.isAir(leaf.down()) && tree.isAir(leaf.down(2))) {
                for (BlockPos pos : BlockPos.getAllInBox(below.add(-1, 0, -1), below.add(1, 0, 1))) excluded.add(pos.toImmutable());
                tree.set(null, below, BlockMangrovePropagule.hanging(tree.random.nextInt(5)));
            }
        }
    }

    /** BeehiveDecorator: a bee nest beside the trunk under the lowest leaves, facing south, with 2-3 bees. */
    private static void beehive(Tree tree, float probability) {
        if (PortiumBlocks.BEE_NEST == null || tree.random.nextFloat() >= probability || tree.logs.isEmpty()) return;
        List<BlockPos> leaves = byY(tree.leaves);
        List<BlockPos> logs = byY(tree.logs);
        int y = !leaves.isEmpty() ? Math.max(leaves.get(0).getY() - 1, logs.get(0).getY() + 1)
                : Math.min(logs.get(0).getY() + 1 + tree.random.nextInt(3), logs.get(logs.size() - 1).getY());
        List<BlockPos> spots = new ArrayList<>();
        for (BlockPos log : logs) {
            if (log.getY() != y) continue;
            for (EnumFacing side : HORIZONTAL) {
                if (side != EnumFacing.NORTH) spots.add(log.offset(side));
            }
        }
        Collections.shuffle(spots, tree.random);
        for (BlockPos nest : spots) {
            if (!tree.isAir(nest) || !tree.isAir(nest.south())) continue;
            tree.set(null, nest, PortiumBlocks.BEE_NEST.getDefaultState().withProperty(BlockBeehive.FACING, EnumFacing.SOUTH));
            TileEntity tile = tree.world.getTileEntity(nest);
            if (tile instanceof TileEntityBeehive && PortiumEntities.isRegistered(EntityBee.class)) {
                int bees = 2 + tree.random.nextInt(2);
                for (int i = 0; i < bees; ++i) ((TileEntityBeehive) tile).tryEnterHive(new EntityBee(tree.world), false, tree.random.nextInt(599));
            }
            return;
        }
    }

    private Trees120() {}
}
