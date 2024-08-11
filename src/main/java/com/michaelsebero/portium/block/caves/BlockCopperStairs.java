package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.block.building.BlockPortiumStairs;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

/** Cut copper stairs at one stage of weathering, waxed or not (1.17). */
public class BlockCopperStairs extends BlockPortiumStairs implements Copper.Weathering {

    private final BlockCopper base;

    public BlockCopperStairs(BlockCopper base) {
        super(base.getDefaultState());
        this.base = base;
        this.setTickRandomly(!base.isWaxed());
        this.setHarvestLevel("pickaxe", 1);
    }

    @Override
    public Copper.Age getAge() {
        return this.base.getAge();
    }

    @Override
    public boolean isWaxed() {
        return this.base.isWaxed();
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {}

    @Override
    public void randomTick(World world, BlockPos pos, IBlockState state, Random random) {
        Copper.randomTick(world, pos, state, random);
    }
}
