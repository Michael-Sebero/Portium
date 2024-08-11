package com.michaelsebero.portium.mods107.api;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

/** Forge 1.7.10's {@code FluidContainerRegistry}, answered by 1.12's item fluid handlers (what a container is is the item's). */
public final class FluidContainerRegistry {

    public static final int BUCKET_VOLUME = 1000;

    /** 1.7.10's {@code EMPTY_BUCKET}. */
    public static final ItemStack EMPTY_BUCKET = new ItemStack(net.minecraft.init.Items.BUCKET);

    public static boolean registerFluidContainer(FluidStack fluid, ItemStack filled, ItemStack empty) {
        return true;
    }

    public static FluidStack getFluidForFilledItem(ItemStack container) {
        return container == null || container.isEmpty() ? null : FluidUtil.getFluidContained(container);
    }

    public static boolean isContainer(ItemStack stack) {
        return stack != null && !stack.isEmpty() && FluidUtil.getFluidHandler(stack.copy()) != null;
    }

    public static boolean isFilledContainer(ItemStack stack) {
        FluidStack fluid = getFluidForFilledItem(stack);
        return fluid != null && fluid.amount > 0;
    }

    public static boolean isEmptyContainer(ItemStack stack) {
        return isContainer(stack) && !isFilledContainer(stack);
    }

    public static ItemStack fillFluidContainer(FluidStack fluid, ItemStack empty) {
        if (fluid == null || empty == null || empty.isEmpty()) return null;
        ItemStack one = empty.copy();
        one.setCount(1);
        IFluidHandlerItem handler = FluidUtil.getFluidHandler(one);
        if (handler == null || handler.fill(fluid.copy(), true) <= 0) return null;
        return handler.getContainer();
    }

    public static FluidContainerData[] getRegisteredFluidContainerData() {
        return new FluidContainerData[0];
    }

    public static boolean registerFluidContainer(FluidContainerData data) {
        return true;
    }

    /** Forge 1.7.10's {@code FluidContainerRegistry.FluidContainerData}. */
    public static class FluidContainerData {
        public final FluidStack fluid;
        public final ItemStack filledContainer;
        public final ItemStack emptyContainer;

        public FluidContainerData(FluidStack fluid, ItemStack filled, ItemStack empty) {
            this.fluid = fluid;
            this.filledContainer = filled;
            this.emptyContainer = empty;
        }

        public FluidContainerData(FluidStack fluid, ItemStack filled, ItemStack empty, boolean nullEmpty) {
            this(fluid, filled, empty);
        }
    }

    private FluidContainerRegistry() {}
}
