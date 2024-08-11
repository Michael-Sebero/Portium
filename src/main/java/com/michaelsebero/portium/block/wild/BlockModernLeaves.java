package com.michaelsebero.portium.block.wild;

import com.michaelsebero.portium.block.caves.BlockAzaleaLeaves;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.item.Item;

import java.util.Random;
import java.util.function.Supplier;

/**
 * Leaves of 1.19 and 1.20's trees: mangrove leaves (tinted like foliage, no sapling: propagules grow under them) and
 * cherry leaves (their own pink, dropping cherry saplings). Decay, sticks, shears and fire as other leaves.
 */
public class BlockModernLeaves extends BlockAzaleaLeaves {

    private final Supplier<Block> sapling;

    public BlockModernLeaves(Supplier<Block> sapling, SoundType sound) {
        super(sapling);
        this.sapling = sapling;
        this.setSoundType(sound);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        Block block = this.sapling.get();
        return block == null ? Items.AIR : Item.getItemFromBlock(block);
    }

    @Override
    protected int getSaplingDropChance(IBlockState state) {
        return this.sapling.get() == null ? Integer.MAX_VALUE : super.getSaplingDropChance(state);
    }

    /**
     * 1.14's leaf distance instead of 1.12's 4-block search: leaves stay while a log is within 6 steps through
     * leaves (distance 7 decays), as 1.20's cherry and mangrove canopies need.
     */
    @Override
    public void updateTick(net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos, IBlockState state, Random random) {
        if (world.isRemote || !state.getValue(CHECK_DECAY) || !state.getValue(DECAYABLE)) return;
        if (logWithin(world, pos, 6)) {
            world.setBlockState(pos, state.withProperty(CHECK_DECAY, false), 4);
        } else {
            this.dropBlockAsItem(world, pos, state, 0);
            world.setBlockToAir(pos);
        }
    }

    static boolean logWithin(net.minecraft.world.World world, net.minecraft.util.math.BlockPos start, int steps) {
        java.util.Set<net.minecraft.util.math.BlockPos> seen = new java.util.HashSet<>();
        java.util.List<net.minecraft.util.math.BlockPos> layer = new java.util.ArrayList<>();
        layer.add(start);
        seen.add(start);
        for (int step = 1; step <= steps && !layer.isEmpty(); step++) {
            java.util.List<net.minecraft.util.math.BlockPos> next = new java.util.ArrayList<>();
            for (net.minecraft.util.math.BlockPos pos : layer) {
                for (net.minecraft.util.EnumFacing side : net.minecraft.util.EnumFacing.values()) {
                    net.minecraft.util.math.BlockPos at = pos.offset(side);
                    if (!seen.add(at) || !world.isBlockLoaded(at)) continue;
                    IBlockState there = world.getBlockState(at);
                    if (there.getBlock().canSustainLeaves(there, world, at)) return true;
                    if (there.getBlock().isLeaves(there, world, at)) next.add(at);
                }
            }
            layer = next;
        }
        return false;
    }
}
