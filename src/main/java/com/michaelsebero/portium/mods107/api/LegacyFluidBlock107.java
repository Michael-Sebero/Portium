package com.michaelsebero.portium.mods107.api;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidBlock;

/** Forge 1.7.10's {@code IFluidBlock} (by x, y, z), which mods' fluid blocks implement (Witchery's brews): 1.12's from it. */
public interface LegacyFluidBlock107 extends IFluidBlock {

    FluidStack drain(World world, int x, int y, int z, boolean doDrain);

    boolean canDrain(World world, int x, int y, int z);

    float getFilledPercentage(World world, int x, int y, int z);

    @Override
    default FluidStack drain(World world, BlockPos pos, boolean doDrain) {
        return drain(world, pos.getX(), pos.getY(), pos.getZ(), doDrain);
    }

    @Override
    default boolean canDrain(World world, BlockPos pos) {
        return canDrain(world, pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    default float getFilledPercentage(World world, BlockPos pos) {
        return getFilledPercentage(world, pos.getX(), pos.getY(), pos.getZ());
    }

    /** 1.12's placing of fluid by the block (1.7.10 had none): nothing placed. */
    @Override
    default int place(World world, BlockPos pos, FluidStack fluid, boolean doPlace) {
        return 0;
    }
}
