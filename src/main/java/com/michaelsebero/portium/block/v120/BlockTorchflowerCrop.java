package com.michaelsebero.portium.block.v120;

import java.util.Random;
import java.util.function.Supplier;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** TorchflowerCropBlock: two stages from a seed (a third of random ticks skipped), then a torchflower. */
public class BlockTorchflowerCrop extends BlockCrops {

    public static final PropertyInteger AGE = PropertyInteger.create("age", 0, 1);
    private static final AxisAlignedBB[] SHAPES = {new AxisAlignedBB(5 / 16.0, 0, 5 / 16.0, 11 / 16.0, 6 / 16.0, 11 / 16.0),
            new AxisAlignedBB(5 / 16.0, 0, 5 / 16.0, 11 / 16.0, 10 / 16.0, 11 / 16.0)};

    private final Supplier<Block> flower;
    private final Supplier<Item> seeds;

    public BlockTorchflowerCrop(Supplier<Block> flower, Supplier<Item> seeds) {
        this.flower = flower;
        this.seeds = seeds;
    }

    @Override
    protected PropertyInteger getAgeProperty() {
        return AGE;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, AGE);
    }

    @Override
    public int getMaxAge() {
        return 2;
    }

    @Override
    public IBlockState withAge(int age) {
        return age >= 2 ? this.flower.get().getDefaultState() : this.getDefaultState().withProperty(AGE, age);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(AGE, meta & 1);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(AGE);
    }

    @Override
    protected int getBonemealAgeIncrease(World world) {
        return 1;
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (random.nextInt(3) != 0) super.updateTick(world, pos, state, random);
        else this.checkAndDropBlock(world, pos, state);
    }

    @Override
    protected Item getSeed() {
        return this.seeds.get();
    }

    @Override
    protected Item getCrop() {
        return this.seeds.get();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPES[state.getValue(AGE)];
    }
}
