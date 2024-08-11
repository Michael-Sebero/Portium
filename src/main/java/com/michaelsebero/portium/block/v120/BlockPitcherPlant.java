package com.michaelsebero.portium.block.v120;

import java.util.Random;

import net.minecraft.block.BlockBush;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** The pitcher plant (1.20): a two-block flower from a ripe pitcher crop; it drops itself from the lower half. */
public class BlockPitcherPlant extends BlockBush {

    public static final PropertyBool UPPER = PropertyBool.create("upper");

    public BlockPitcherPlant() {
        super(Material.PLANTS);
        this.setSoundType(SoundType.PLANT);
        this.setCreativeTab(CreativeTabs.DECORATIONS);
        this.setDefaultState(this.blockState.getBaseState().withProperty(UPPER, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, UPPER);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(UPPER, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(UPPER) ? 8 : 0;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return FULL_BLOCK_AABB;
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos) && world.isAirBlock(pos.up());
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        world.setBlockState(pos.up(), this.getDefaultState().withProperty(UPPER, true), 2);
    }

    @Override
    public boolean canBlockStay(World world, BlockPos pos, IBlockState state) {
        if (state.getBlock() != this) return super.canBlockStay(world, pos, state);
        if (state.getValue(UPPER)) {
            IBlockState below = world.getBlockState(pos.down());
            return below.getBlock() == this && !below.getValue(UPPER);
        }
        IBlockState above = world.getBlockState(pos.up());
        return super.canBlockStay(world, pos, state) && above.getBlock() == this && above.getValue(UPPER);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        BlockPos other = state.getValue(UPPER) ? pos.down() : pos.up();
        IBlockState otherState = world.getBlockState(other);
        if (otherState.getBlock() == this && otherState.getValue(UPPER) != state.getValue(UPPER)) world.setBlockState(other, Blocks.AIR.getDefaultState(), 3);
        super.breakBlock(world, pos, state);
    }

    @Override
    public void onBlockHarvested(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        // Broken at the top, the plant still drops (from its lower half) unless in creative.
        if (state.getValue(UPPER) && !player.capabilities.isCreativeMode && world.getBlockState(pos.down()).getBlock() == this) {
            this.dropBlockAsItem(world, pos.down(), world.getBlockState(pos.down()), 0);
        }
        super.onBlockHarvested(world, pos, state, player);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return state.getValue(UPPER) ? net.minecraft.init.Items.AIR : Item.getItemFromBlock(this);
    }

    @Override
    public EnumOffsetType getOffsetType() {
        return EnumOffsetType.NONE;
    }
}
