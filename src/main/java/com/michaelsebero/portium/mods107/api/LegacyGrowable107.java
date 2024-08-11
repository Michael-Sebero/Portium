package com.michaelsebero.portium.mods107.api;

import net.minecraft.block.IGrowable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

/** 1.7.10's {@code IGrowable} (by x, y, z), which mods' crops and saplings implement (Witchery's): 1.12's from it. */
public interface LegacyGrowable107 extends IGrowable {

    boolean func_149851_a(World world, int x, int y, int z, boolean client);

    boolean func_149852_a(World world, Random random, int x, int y, int z);

    void func_149853_b(World world, Random random, int x, int y, int z);

    @Override
    default boolean canGrow(World world, BlockPos pos, IBlockState state, boolean client) {
        return func_149851_a(world, pos.getX(), pos.getY(), pos.getZ(), client);
    }

    @Override
    default boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
        return func_149852_a(world, random, pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    default void grow(World world, Random random, BlockPos pos, IBlockState state) {
        func_149853_b(world, random, pos.getX(), pos.getY(), pos.getZ());
    }
}
