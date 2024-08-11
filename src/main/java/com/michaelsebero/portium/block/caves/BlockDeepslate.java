package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.init.PortiumSoundTypes;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.util.EnumFacing;

import java.util.Random;
import java.util.function.Supplier;

/** Deepslate (1.17): stone that lies along an axis and breaks into cobbled deepslate (itself with silk touch). */
public class BlockDeepslate extends BlockRotatedPillar {

    private final Supplier<Block> cobbled;

    public BlockDeepslate(Supplier<Block> cobbled) {
        super(Material.ROCK, MapColor.BLACK);
        this.cobbled = cobbled;
        this.setHardness(3.0F).setResistance(6.0F * 5.0F / 3.0F);
        this.setSoundType(PortiumSoundTypes.DEEPSLATE);
        this.setHarvestLevel("pickaxe", 0);
        this.setCreativeTab(CreativeTabs.BUILDING_BLOCKS);
        this.setDefaultState(this.blockState.getBaseState().withProperty(AXIS, EnumFacing.Axis.Y));
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Item.getItemFromBlock(this.cobbled.get());
    }

    @Override
    public int damageDropped(IBlockState state) {
        return 0;
    }

    @Override
    protected net.minecraft.item.ItemStack getSilkTouchDrop(IBlockState state) {
        return new net.minecraft.item.ItemStack(this);
    }
}
