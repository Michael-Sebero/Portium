package com.michaelsebero.portium.block.sculk;

import java.util.Random;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * 1.19's SculkBehaviour: how a block takes the charge of a {@link SculkSpreader} cursor on it. Sculk and sculk veins
 * have their own; every other block uses {@link #DEFAULT}, which grows veins over its faces.
 */
public interface SculkBehaviour {

    SculkBehaviour DEFAULT = new SculkBehaviour() {
        @Override
        public boolean attemptSpreadVein(World world, BlockPos pos, IBlockState state, @Nullable Set<EnumFacing> facings, boolean worldGen) {
            if (facings == null) return BlockSculkVein.spreadAll(world.getBlockState(pos), world, pos, worldGen, true) > 0;
            if (!facings.isEmpty()) {
                return (state.getBlock().isAir(state, world, pos) || state.getMaterial() == net.minecraft.block.material.Material.WATER)
                        && BlockSculkVein.regrow(world, pos, facings);
            }
            return SculkBehaviour.super.attemptSpreadVein(world, pos, state, facings, worldGen);
        }

        @Override
        public int attemptUseCharge(SculkSpreader.ChargeCursor cursor, World world, BlockPos origin, Random random, SculkSpreader spreader, boolean spread) {
            return cursor.getDecayDelay() > 0 ? cursor.getCharge() : 0;
        }

        @Override
        public int updateDecayDelay(int delay) {
            return Math.max(delay - 1, 0);
        }
    };

    default int getSculkSpreadDelay() {
        return 1;
    }

    default void onDischarged(World world, IBlockState state, BlockPos pos, Random random) {}

    default boolean attemptSpreadVein(World world, BlockPos pos, IBlockState state, @Nullable Set<EnumFacing> facings, boolean worldGen) {
        return BlockSculkVein.spreadAll(state, world, pos, worldGen, false) > 0;
    }

    default boolean canChangeBlockStateOnSpread() {
        return true;
    }

    default int updateDecayDelay(int delay) {
        return 1;
    }

    int attemptUseCharge(SculkSpreader.ChargeCursor cursor, World world, BlockPos origin, Random random, SculkSpreader spreader, boolean spread);

    static SculkBehaviour of(IBlockState state) {
        return state.getBlock() instanceof SculkBehaviour ? (SculkBehaviour) state.getBlock() : DEFAULT;
    }
}
