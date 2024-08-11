package com.michaelsebero.portium.block.wild;

import com.michaelsebero.portium.block.caves.Tags117;
import net.minecraft.block.BlockBush;
import net.minecraft.block.IGrowable;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.event.terraingen.TerrainGen;

import java.util.Random;

/**
 * 1.20's SaplingBlock for its new trees (the cherry sapling; the mangrove propagule extends it): two growth stages,
 * a random tick in 7 in light 9 or more, bone meal 45%, and the tree from a {@link Grower}.
 */
public class BlockModernSapling extends BlockBush implements IGrowable {

    public static final PropertyInteger STAGE = PropertyInteger.create("stage", 0, 1);
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(2 / 16.0, 0, 2 / 16.0, 14 / 16.0, 12 / 16.0, 14 / 16.0);

    /** Grows the tree at pos (the sapling already removed); false if there was no room. */
    public interface Grower {
        boolean grow(World world, Random random, BlockPos pos);
    }

    private final Grower grower;

    public BlockModernSapling(Grower grower, SoundType sound) {
        this.grower = grower;
        this.setSoundType(sound);
        this.setHardness(0.0F);
        this.setCreativeTab(CreativeTabs.DECORATIONS);
        this.setDefaultState(this.createDefaultState());
    }

    protected IBlockState createDefaultState() {
        return this.blockState.getBaseState().withProperty(STAGE, 0);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, STAGE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(STAGE, meta & 1);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(STAGE);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    /** BushBlock.mayPlaceOn for saplings: #dirt or farmland. */
    @Override
    protected boolean canSustainBush(IBlockState state) {
        return Tags117.dirt(state) || state.getBlock() == Blocks.FARMLAND;
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        super.updateTick(world, pos, state, random);
        if (world.isRemote || world.getBlockState(pos).getBlock() != this) return;
        if (!world.isAreaLoaded(pos, 1)) return;
        if (world.getLightFromNeighbors(pos.up()) >= 9 && random.nextInt(7) == 0) this.advanceTree(world, pos, state, random);
    }

    public void advanceTree(World world, BlockPos pos, IBlockState state, Random random) {
        if (state.getValue(STAGE) == 0) {
            world.setBlockState(pos, state.cycleProperty(STAGE), 4);
            return;
        }
        if (!TerrainGen.saplingGrowTree(world, random, pos)) return;
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 4);
        if (!this.grower.grow(world, random, pos)) world.setBlockState(pos, state, 4);
    }

    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
        return true;
    }

    @Override
    public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
        return world.rand.nextFloat() < 0.45F;
    }

    @Override
    public void grow(World world, Random random, BlockPos pos, IBlockState state) {
        this.advanceTree(world, pos, state, random);
    }
}
