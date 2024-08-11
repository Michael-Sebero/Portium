package com.michaelsebero.portium.world.v118.feature;

import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * 1.18.2's VegetationPatchFeature (and its waterlogged variant): a patch of ground blocks on a floor or ceiling, with
 * vegetation on part of it. Used by moss's bone meal and by lush caves (moss, clay, clay pools).
 */
public final class VegetationPatch {

    public Predicate<IBlockState> replaceable;
    public Supplier<IBlockState> ground;
    /** Places vegetation at a position next to the patch (on its open side); may do nothing. */
    public BiPredicate<World, BlockPos> vegetation = (w, p) -> false;
    public boolean ceiling;
    public int depthMin = 1, depthMax = 1;
    public float extraBottomBlockChance;
    public int verticalRange = 5;
    public float vegetationChance;
    public int xzRadiusMin, xzRadiusMax;
    public float extraEdgeColumnChance;
    /** The waterlogged variant: the patch's surface becomes water pools. */
    public boolean waterlogged;
    public Random random;

    private int sample(Random random, int min, int max) {
        return min + random.nextInt(max - min + 1);
    }

    public boolean place(World world, Random random, BlockPos origin) {
        this.random = random;
        int rx = sample(random, this.xzRadiusMin, this.xzRadiusMax) + 1;
        int rz = sample(random, this.xzRadiusMin, this.xzRadiusMax) + 1;
        Set<BlockPos> ground = this.placeGround(world, random, origin, rx, rz);
        if (this.waterlogged) ground = this.flood(world, ground, rx, rz, origin);
        for (BlockPos pos : ground) {
            if (this.vegetationChance > 0.0F && random.nextFloat() < this.vegetationChance) {
                this.vegetation.test(world, this.waterlogged ? pos : pos.offset(this.surface().getOpposite()));
            }
        }
        return !ground.isEmpty();
    }

    private EnumFacing surface() {
        return this.ceiling ? EnumFacing.UP : EnumFacing.DOWN;
    }

    private Set<BlockPos> placeGround(World world, Random random, BlockPos origin, int rx, int rz) {
        EnumFacing direction = this.surface();
        EnumFacing back = direction.getOpposite();
        Set<BlockPos> set = new HashSet<>();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int i = -rx; i <= rx; i++) {
            boolean edgeX = i == -rx || i == rx;
            for (int j = -rz; j <= rz; j++) {
                boolean edgeZ = j == -rz || j == rz;
                boolean edge = edgeX || edgeZ;
                boolean corner = edgeX && edgeZ;
                boolean side = edge && !corner;
                if (corner || side && (this.extraEdgeColumnChance == 0.0F || random.nextFloat() > this.extraEdgeColumnChance)) continue;
                at.setPos(origin.getX() + i, origin.getY(), origin.getZ() + j);
                for (int k = 0; world.isAirBlock(at) && k < this.verticalRange; k++) at.move(direction);
                for (int k = 0; !world.isAirBlock(at) && k < this.verticalRange; k++) at.move(back);
                BlockPos below = at.offset(direction);
                IBlockState belowState = world.getBlockState(below);
                if (world.isAirBlock(at) && belowState.getBlockFaceShape(world, below, back) == BlockFaceShape.SOLID) {
                    int depth = sample(random, this.depthMin, this.depthMax)
                            + (this.extraBottomBlockChance > 0.0F && random.nextFloat() < this.extraBottomBlockChance ? 1 : 0);
                    if (this.placeGroundBlocks(world, new BlockPos.MutableBlockPos(below), depth, direction)) set.add(below.toImmutable());
                }
            }
        }
        return set;
    }

    private boolean placeGroundBlocks(World world, BlockPos.MutableBlockPos pos, int depth, EnumFacing direction) {
        for (int i = 0; i < depth; i++) {
            IBlockState state = this.ground.get();
            IBlockState there = world.getBlockState(pos);
            if (state.getBlock() != there.getBlock()) {
                if (!this.replaceable.test(there)) return i != 0;
                world.setBlockState(pos, state, 2);
                pos.move(direction);
            }
        }
        return true;
    }

    /** WaterloggedVegetationPatchFeature: ground cells with sturdy faces on every side but up become water. */
    private Set<BlockPos> flood(World world, Set<BlockPos> ground, int rx, int rz, BlockPos origin) {
        Set<BlockPos> water = new HashSet<>();
        for (BlockPos pos : ground) {
            boolean enclosed = true;
            for (EnumFacing side : new EnumFacing[] {EnumFacing.NORTH, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.DOWN}) {
                BlockPos next = pos.offset(side);
                if (world.getBlockState(next).getBlockFaceShape(world, next, side.getOpposite()) != BlockFaceShape.SOLID) {
                    enclosed = false;
                    break;
                }
            }
            if (enclosed) water.add(pos);
        }
        for (BlockPos pos : water) world.setBlockState(pos, Blocks.WATER.getDefaultState(), 2);
        return water;
    }
}
