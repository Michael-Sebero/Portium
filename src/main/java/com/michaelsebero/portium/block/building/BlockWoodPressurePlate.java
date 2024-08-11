package com.michaelsebero.portium.block.building;

import net.minecraft.block.BlockPressurePlate;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.world.IBlockAccess;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nonnull;

/** Exposes the protected vanilla pressure plate constructor for the five new wood types (1.13). */
public class BlockWoodPressurePlate extends BlockPressurePlate {

    private final MapColor mapColor;

    public BlockWoodPressurePlate(MapColor mapColor) {
        super(Material.WOOD, Sensitivity.EVERYTHING);
        this.mapColor = mapColor;
        this.setHardness(0.5F);
        this.setSoundType(SoundType.WOOD);
    }

    @Nonnull
    @Override
    public MapColor getMapColor(IBlockState state, IBlockAccess world, BlockPos pos) {
        return this.mapColor;
    }

    /** 1.20's wood sets click with their own sounds (WoodSounds); 1.12's otherwise. */
    @Override
    protected void playClickOnSound(net.minecraft.world.World world, BlockPos pos) {
        WoodSounds.Set set = WoodSounds.of(this);
        if (set == null) super.playClickOnSound(world, pos);
        else world.playSound(null, pos, set.plateOn, net.minecraft.util.SoundCategory.BLOCKS, 0.3F, 0.8F);
    }

    @Override
    protected void playClickOffSound(net.minecraft.world.World world, BlockPos pos) {
        WoodSounds.Set set = WoodSounds.of(this);
        if (set == null) super.playClickOffSound(world, pos);
        else world.playSound(null, pos, set.plateOff, net.minecraft.util.SoundCategory.BLOCKS, 0.3F, 0.7F);
    }
}
