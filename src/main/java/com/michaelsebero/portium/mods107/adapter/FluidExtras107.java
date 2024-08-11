package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fluids.BlockFluidBase;
import net.minecraftforge.fluids.BlockFluidFinite;
import net.minecraftforge.fluids.Fluid;

/**
 * Template (see TraitCopy107): what a copy of the block adapter for a fluid block adds. 1.7.10 mods' fluids keep
 * levels up to 15 whatever their quanta per block (Thaumcraft's finite fluids have 4), which 1.7.10 drew full;
 * 1.12's fluid renderer refuses a height over a block, so the quanta a level stands for is kept within the block's.
 */
public abstract class FluidExtras107 extends BlockFluidBase {

    protected FluidExtras107(Fluid fluid, Material material) {
        super(fluid, material);
    }

    /** 1.7.10's {@code canDisplace(world, x, y, z)}: the game fluid's by default. */
    public boolean canDisplace(IBlockAccess world, int x, int y, int z) {
        return super.canDisplace(world, new BlockPos(x, y, z));
    }

    /** 1.12's flow asks the mod's (Witchery's brews keep to their own). */
    @Override
    public boolean canDisplace(IBlockAccess world, BlockPos pos) {
        return canDisplace(world, pos.getX(), pos.getY(), pos.getZ());
    }

    /** 1.7.10's {@code displaceIfPossible(world, x, y, z)}: the game fluid's by default. */
    public boolean displaceIfPossible(net.minecraft.world.World world, int x, int y, int z) {
        return super.displaceIfPossible(world, new BlockPos(x, y, z));
    }

    @Override
    public boolean displaceIfPossible(net.minecraft.world.World world, BlockPos pos) {
        return displaceIfPossible(world, pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    public int getQuantaValue(IBlockAccess world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock().isAir(state, world, pos)) return 0;
        if (state.getBlock() != this) return -1;
        int level = state.getValue(LEVEL);
        int quanta = ((Object) this) instanceof BlockFluidFinite ? level + 1 : this.quantaPerBlock - level;
        return Math.max(0, Math.min(quanta, this.quantaPerBlock));
    }
}
