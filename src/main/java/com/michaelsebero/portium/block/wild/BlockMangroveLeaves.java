package com.michaelsebero.portium.block.wild;

import net.minecraft.block.IGrowable;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

/** Mangrove leaves (1.19): no sapling; bone meal hangs a new propagule under them (MangroveLeavesBlock). */
public class BlockMangroveLeaves extends BlockModernLeaves implements IGrowable {

    public BlockMangroveLeaves(SoundType sound) {
        super(() -> null, sound);
    }

    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
        return world.isAirBlock(pos.down());
    }

    @Override
    public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
        return true;
    }

    @Override
    public void grow(World world, Random random, BlockPos pos, IBlockState state) {
        world.setBlockState(pos.down(), BlockMangrovePropagule.hanging(0), 2);
    }
}
