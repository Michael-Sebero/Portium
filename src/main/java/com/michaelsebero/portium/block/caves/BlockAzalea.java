package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.world.v118.feature.AzaleaTree;
import net.minecraft.block.BlockBush;
import net.minecraft.block.IGrowable;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

/** Azalea and flowering azalea (1.17): bushes with a solid top that bone meal grows into azalea trees (45%). */
public class BlockAzalea extends BlockBush implements IGrowable {

    private static final AxisAlignedBB TOP = new AxisAlignedBB(0, 0.5, 0, 1, 1, 1);
    private static final AxisAlignedBB STEM = new AxisAlignedBB(6 / 16.0, 0, 6 / 16.0, 10 / 16.0, 0.5, 10 / 16.0);

    public BlockAzalea(SoundType sound) {
        super(Material.PLANTS);
        this.setSoundType(sound);
        this.setCreativeTab(CreativeTabs.DECORATIONS);
    }

    @Override
    protected boolean canSustainBush(IBlockState state) {
        return Tags117.azaleaGrowsOn(state) || state.getBlock() == Blocks.CLAY || state.getBlock() == Blocks.FARMLAND;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return FULL_BLOCK_AABB;
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return TOP;
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB box, List<AxisAlignedBB> boxes, @Nullable Entity entity,
                                      boolean actual) {
        addCollisionBoxToList(pos, box, boxes, TOP);
        addCollisionBoxToList(pos, box, boxes, STEM);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
        return !world.getBlockState(pos.up()).getMaterial().isLiquid();
    }

    @Override
    public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
        return random.nextFloat() < 0.45F;
    }

    @Override
    public void grow(World world, Random random, BlockPos pos, IBlockState state) {
        world.setBlockToAir(pos);
        if (!AzaleaTree.grow(world, random, pos)) world.setBlockState(pos, state, 4);
    }
}
