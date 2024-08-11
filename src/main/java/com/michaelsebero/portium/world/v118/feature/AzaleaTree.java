package com.michaelsebero.portium.world.v118.feature;

import com.michaelsebero.portium.init.PortiumBlocks;
import net.minecraft.block.BlockLeaves;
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
 * 1.18.2's azalea tree: an oak trunk 4-6 high that bends one way near the top (BendingTrunkPlacer 4, 2, 0, 3,
 * bend 1-2), leaves scattered around the bend (RandomSpreadFoliagePlacer radius 3, height 2, 50 tries), three azalea
 * leaves to one flowering, and rooted dirt under the trunk.
 */
public final class AzaleaTree {

    /** TreeFeature.validTreePos: air, leaves, plants that can be replaced, water. */
    public static boolean validTreePos(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        Material material = state.getMaterial();
        return state.getBlock().isAir(state, world, pos) || material == Material.LEAVES || material == Material.WATER
                || (material == Material.VINE || material == Material.PLANTS) && state.getBlock().isReplaceable(world, pos);
    }

    public static boolean grow(World world, Random random, BlockPos pos) {
        int height = 4 + random.nextInt(3);
        if (pos.getY() < 1 || pos.getY() + height + 2 > world.getHeight()) return false;
        // TwoLayersFeatureSize(1, 0, 1): the trunk's column free, and a 3x3 above the first block.
        for (int y = 0; y <= height + 1; y++) {
            int r = y < 1 ? 0 : 1;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos at = pos.add(dx, y, dz);
                    if (!at.equals(pos) && !validTreePos(world, at)) {
                        if (y == 0) return false;
                        if (y < height) return false;
                    }
                }
            }
        }
        world.setBlockState(pos.down(), PortiumBlocks.ROOTED_DIRT.getDefaultState(), 2);
        IBlockState log = Blocks.LOG.getDefaultState();
        EnumFacing direction = EnumFacing.HORIZONTALS[random.nextInt(4)];
        List<BlockPos> foliage = new ArrayList<>();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(pos);
        int top = height - 1;
        for (int j = 0; j <= top; j++) {
            if (j + 1 >= top + random.nextInt(2)) at.move(direction);
            if (validTreePos(world, at) || at.equals(pos)) world.setBlockState(at, log, 2);
            if (j >= 3) foliage.add(at.toImmutable());
            at.move(EnumFacing.UP);
        }
        int bend = 1 + random.nextInt(2);
        for (int k = 0; k <= bend; k++) {
            if (validTreePos(world, at)) world.setBlockState(at, log, 2);
            foliage.add(at.toImmutable());
            at.move(direction);
        }
        for (BlockPos attachment : foliage) {
            for (int i = 0; i < 50; i++) {
                BlockPos leaf = attachment.add(random.nextInt(3) - random.nextInt(3), random.nextInt(2) - random.nextInt(2), random.nextInt(3) - random.nextInt(3));
                if (validTreePos(world, leaf) && world.getBlockState(leaf).getMaterial() != Material.LEAVES) {
                    IBlockState leaves = (random.nextInt(4) == 0 ? PortiumBlocks.FLOWERING_AZALEA_LEAVES : PortiumBlocks.AZALEA_LEAVES).getDefaultState()
                            .withProperty(BlockLeaves.CHECK_DECAY, false);
                    world.setBlockState(leaf, leaves, 2);
                }
            }
        }
        return true;
    }

    private AzaleaTree() {}
}
