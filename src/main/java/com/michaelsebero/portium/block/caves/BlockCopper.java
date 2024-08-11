package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.init.PortiumSoundTypes;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

/** A full copper block (block of copper, cut copper) at one stage of weathering, waxed or not (1.17). */
public class BlockCopper extends Block implements Copper.Weathering {

    private final Copper.Age age;
    private final boolean waxed;

    public BlockCopper(Copper.Age age, boolean waxed) {
        super(Material.IRON, mapColor(age));
        this.age = age;
        this.waxed = waxed;
        this.setHardness(3.0F).setResistance(6.0F * 5.0F / 3.0F);
        this.setSoundType(PortiumSoundTypes.COPPER);
        this.setHarvestLevel("pickaxe", 1);
        this.setTickRandomly(!waxed);
        this.setCreativeTab(CreativeTabs.BUILDING_BLOCKS);
    }

    /** 1.17's colours on 1.12's map palette (weathered and oxidized are teals 1.12 doesn't have). */
    public static MapColor mapColor(Copper.Age age) {
        switch (age) {
            case EXPOSED: return MapColor.SILVER_STAINED_HARDENED_CLAY;
            case WEATHERED: return MapColor.CYAN;
            case OXIDIZED: return MapColor.DIAMOND;
            default: return MapColor.ADOBE;
        }
    }

    @Override
    public Copper.Age getAge() {
        return this.age;
    }

    @Override
    public boolean isWaxed() {
        return this.waxed;
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {}

    @Override
    public void randomTick(World world, BlockPos pos, IBlockState state, Random random) {
        Copper.randomTick(world, pos, state, random);
    }
}
