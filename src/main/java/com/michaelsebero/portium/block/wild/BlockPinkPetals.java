package com.michaelsebero.portium.block.wild;

import com.michaelsebero.portium.block.caves.Tags117;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.IGrowable;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.NonNullList;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Random;

/**
 * Pink petals (1.20): a flower bed of one to four petal clusters, turned the way it was placed. Placing petals on
 * petals adds a cluster (Pink119 handles the click); bone meal adds one, or drops a petal when there are four.
 */
public class BlockPinkPetals extends BlockBush implements IGrowable {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;
    public static final PropertyInteger AMOUNT = PropertyInteger.create("flower_amount", 1, 4);
    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0, 0, 0, 1, 3 / 16.0, 1);

    public BlockPinkPetals(SoundType sound) {
        this.setSoundType(sound);
        this.setHardness(0.0F);
        this.setCreativeTab(CreativeTabs.DECORATIONS);
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(AMOUNT, 1));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, AMOUNT);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3)).withProperty(AMOUNT, 1 + (meta >> 2 & 3));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex() | (state.getValue(AMOUNT) - 1) << 2;
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state.withProperty(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state.withRotation(mirror.toRotation(state.getValue(FACING)));
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta, EntityLivingBase placer) {
        return this.getDefaultState().withProperty(FACING, placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    /** BushBlock.mayPlaceOn: #dirt or farmland. */
    @Override
    protected boolean canSustainBush(IBlockState state) {
        return Tags117.dirt(state) || state.getBlock() == Blocks.FARMLAND;
    }

    /** One petal item per cluster (createPetalsDrops). */
    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        drops.add(new ItemStack(this, state.getValue(AMOUNT)));
    }

    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
        return true;
    }

    @Override
    public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
        return true;
    }

    @Override
    public void grow(World world, Random random, BlockPos pos, IBlockState state) {
        int amount = state.getValue(AMOUNT);
        if (amount < 4) world.setBlockState(pos, state.withProperty(AMOUNT, amount + 1), 2);
        else spawnAsEntity(world, pos, new ItemStack(this));
    }
}
