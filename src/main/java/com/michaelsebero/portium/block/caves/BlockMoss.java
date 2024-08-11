package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.init.PortiumSoundTypes;
import com.michaelsebero.portium.world.v118.feature.Features118;
import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

/** Moss block (1.17): bone meal spreads moss over the stone and dirt around it, with plants on it. */
public class BlockMoss extends Block implements IGrowable {

    public BlockMoss() {
        super(Material.GRASS, MapColor.GREEN);
        this.setHardness(0.1F);
        this.setSoundType(PortiumSoundTypes.MOSS);
        this.setHarvestLevel("hoe", 0);
        this.setCreativeTab(CreativeTabs.DECORATIONS);
    }

    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
        return world.isAirBlock(pos.up());
    }

    @Override
    public boolean canUseBonemeal(World world, Random random, BlockPos pos, IBlockState state) {
        return true;
    }

    @Override
    public void grow(World world, Random random, BlockPos pos, IBlockState state) {
        Features118.mossPatchBonemeal().place(world, random, pos.up());
    }
}
