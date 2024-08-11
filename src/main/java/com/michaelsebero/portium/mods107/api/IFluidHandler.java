package com.michaelsebero.portium.mods107.api;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;

/** Forge 1.7.10's {@code IFluidHandler}: a tile that holds fluid, asked by side. */
public interface IFluidHandler {

    int fill(ForgeDirection from, FluidStack resource, boolean doFill);

    FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain);

    FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain);

    boolean canFill(ForgeDirection from, Fluid fluid);

    boolean canDrain(ForgeDirection from, Fluid fluid);

    FluidTankInfo[] getTankInfo(ForgeDirection from);
}
