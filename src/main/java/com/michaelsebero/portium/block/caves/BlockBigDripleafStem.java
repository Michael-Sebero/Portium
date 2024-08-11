package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumSoundTypes;
import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.Random;

/** Big dripleaf stem (1.17): the stalk under a big dripleaf; drops the dripleaf; bone meal grows the leaf at its top. */
public class BlockBigDripleafStem extends Block implements IGrowable {

    public BlockBigDripleafStem() {
        super(Material.PLANTS);
        this.setHardness(0.1F);
        this.setSoundType(PortiumSoundTypes.BIG_DRIPLEAF);
        this.setDefaultState(this.blockState.getBaseState().withProperty(BlockBigDripleaf.FACING, EnumFacing.NORTH));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, BlockBigDripleaf.FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(BlockBigDripleaf.FACING, EnumFacing.byHorizontalIndex(meta & 3));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(BlockBigDripleaf.FACING).getHorizontalIndex();
    }

    public static void place(World world, BlockPos pos, EnumFacing facing) {
        world.setBlockState(pos, PortiumBlocks.BIG_DRIPLEAF_STEM.getDefaultState().withProperty(BlockBigDripleaf.FACING, facing), 3);
    }

    private static boolean canStay(IBlockAccess world, BlockPos pos) {
        IBlockState below = world.getBlockState(pos.down());
        IBlockState above = world.getBlockState(pos.up());
        return (below.getBlock() == PortiumBlocks.BIG_DRIPLEAF_STEM || Tags117.bigDripleafPlaceable(below))
                && (above.getBlock() == PortiumBlocks.BIG_DRIPLEAF_STEM || above.getBlock() == PortiumBlocks.BIG_DRIPLEAF);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        if (!canStay(world, pos)) world.destroyBlock(pos, true);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Item.getItemFromBlock(PortiumBlocks.BIG_DRIPLEAF);
    }

    @Override
    public int damageDropped(IBlockState state) {
        return 0;
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
        return new ItemStack(PortiumBlocks.BIG_DRIPLEAF);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        switch (state.getValue(BlockBigDripleaf.FACING)) {
            case SOUTH: return new AxisAlignedBB(5 / 16.0, 0, 1 / 16.0, 11 / 16.0, 1, 7 / 16.0);
            case EAST: return new AxisAlignedBB(1 / 16.0, 0, 5 / 16.0, 7 / 16.0, 1, 11 / 16.0);
            case WEST: return new AxisAlignedBB(9 / 16.0, 0, 5 / 16.0, 15 / 16.0, 1, 11 / 16.0);
            default: return new AxisAlignedBB(5 / 16.0, 0, 9 / 16.0, 11 / 16.0, 1, 15 / 16.0);
        }
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isPassable(IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    /** The leaf at the top of this stem's column. */
    @Nullable
    private static BlockPos leaf(World world, BlockPos pos) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(pos);
        while (world.getBlockState(at).getBlock() == PortiumBlocks.BIG_DRIPLEAF_STEM) at.move(EnumFacing.UP);
        return world.getBlockState(at).getBlock() == PortiumBlocks.BIG_DRIPLEAF ? at.toImmutable() : null;
    }

    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
        BlockPos leaf = leaf(world, pos);
        return leaf != null && ((BlockBigDripleaf) PortiumBlocks.BIG_DRIPLEAF).canGrow(world, leaf, world.getBlockState(leaf), isClient);
    }

    @Override
    public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
        return true;
    }

    @Override
    public void grow(World world, Random random, BlockPos pos, IBlockState state) {
        BlockPos leaf = leaf(world, pos);
        if (leaf != null) ((BlockBigDripleaf) PortiumBlocks.BIG_DRIPLEAF).grow(world, random, leaf, world.getBlockState(leaf));
    }
}
