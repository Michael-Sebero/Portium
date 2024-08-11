package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumSoundTypes;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBush;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.IShearable;

import java.util.Random;

/**
 * Small dripleaf (1.17): a two-block plant on clay or moss (or on dirt under water); dropped only to shears; bone
 * meal turns it into a big dripleaf column 2-5 high.
 */
public class BlockSmallDripleaf extends BlockBush implements IGrowable, IShearable {

    public static final PropertyEnum<BlockDoublePlant.EnumBlockHalf> HALF = BlockDoublePlant.HALF;

    public BlockSmallDripleaf() {
        super(Material.PLANTS);
        this.setSoundType(PortiumSoundTypes.SMALL_DRIPLEAF);
        this.setCreativeTab(CreativeTabs.DECORATIONS);
        this.setDefaultState(this.blockState.getBaseState().withProperty(HALF, BlockDoublePlant.EnumBlockHalf.LOWER)
                .withProperty(BlockBigDripleaf.FACING, EnumFacing.NORTH));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, HALF, BlockBigDripleaf.FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(BlockBigDripleaf.FACING, EnumFacing.byHorizontalIndex(meta & 3))
                .withProperty(HALF, (meta & 4) != 0 ? BlockDoublePlant.EnumBlockHalf.UPPER : BlockDoublePlant.EnumBlockHalf.LOWER);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(BlockBigDripleaf.FACING).getHorizontalIndex() | (state.getValue(HALF) == BlockDoublePlant.EnumBlockHalf.UPPER ? 4 : 0);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return new AxisAlignedBB(2 / 16.0, 0, 2 / 16.0, 14 / 16.0, 13 / 16.0, 14 / 16.0);
    }

    private static boolean mayPlaceOn(World world, BlockPos pos, IBlockState ground) {
        if (Tags117.smallDripleafPlaceable(ground)) return true;
        IBlockState here = world.getBlockState(pos);
        boolean underWater = here.getBlock() == Blocks.WATER && here.getValue(net.minecraft.block.BlockLiquid.LEVEL) == 0;
        return underWater && (Tags117.dirt(ground) || ground.getBlock() == Blocks.FARMLAND);
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return pos.getY() < world.getHeight() - 1 && mayPlaceOn(world, pos, world.getBlockState(pos.down()))
                && (world.isAirBlock(pos) || world.getBlockState(pos).getBlock() == Blocks.WATER) && world.isAirBlock(pos.up());
    }

    @Override
    public boolean canBlockStay(World world, BlockPos pos, IBlockState state) {
        if (state.getBlock() != this) return true;
        if (state.getValue(HALF) == BlockDoublePlant.EnumBlockHalf.UPPER) return world.getBlockState(pos.down()).getBlock() == this;
        IBlockState up = world.getBlockState(pos.up());
        return up.getBlock() == this && (Tags117.smallDripleafPlaceable(world.getBlockState(pos.down())) || Tags117.dirt(world.getBlockState(pos.down())));
    }

    @Override
    protected void checkAndDropBlock(World world, BlockPos pos, IBlockState state) {
        if (!this.canBlockStay(world, pos, state)) {
            boolean upper = state.getValue(HALF) == BlockDoublePlant.EnumBlockHalf.UPPER;
            BlockPos other = upper ? pos.down() : pos.up();
            world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
            if (world.getBlockState(other).getBlock() == this) world.setBlockState(other, Blocks.AIR.getDefaultState(), 3);
        }
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer) {
        return this.getDefaultState().withProperty(BlockBigDripleaf.FACING, placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        world.setBlockState(pos.up(), state.withProperty(HALF, BlockDoublePlant.EnumBlockHalf.UPPER), 2);
    }

    /** Places both halves facing {@code facing}. */
    public static void place(World world, BlockPos pos, EnumFacing facing, int flags) {
        IBlockState lower = PortiumBlocks.SMALL_DRIPLEAF.getDefaultState().withProperty(BlockBigDripleaf.FACING, facing);
        world.setBlockState(pos, lower, flags);
        world.setBlockState(pos.up(), lower.withProperty(HALF, BlockDoublePlant.EnumBlockHalf.UPPER), flags);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Items.AIR;
    }

    @Override
    public boolean isShearable(ItemStack item, IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    public NonNullList<ItemStack> onSheared(ItemStack item, IBlockAccess world, BlockPos pos, int fortune) {
        return NonNullList.withSize(1, new ItemStack(this));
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
        BlockPos lower = state.getValue(HALF) == BlockDoublePlant.EnumBlockHalf.UPPER ? pos.down() : pos;
        EnumFacing facing = state.getValue(BlockBigDripleaf.FACING);
        world.setBlockState(lower.up(), Blocks.AIR.getDefaultState(), 2);
        world.setBlockState(lower, Blocks.AIR.getDefaultState(), 2);
        BlockBigDripleaf.placeWithRandomHeight(world, random, lower, facing);
    }
}
