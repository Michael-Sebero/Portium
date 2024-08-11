package com.michaelsebero.portium.block.caves;

import com.michaelsebero.portium.block.IProjectileHitBlock;
import com.michaelsebero.portium.init.PortiumSoundTypes;
import com.michaelsebero.portium.init.PortiumSounds;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/** Block of amethyst (1.17): chimes when a projectile hits it. */
public class BlockAmethyst extends Block implements IProjectileHitBlock {

    public BlockAmethyst() {
        super(Material.ROCK, MapColor.PURPLE);
        this.setHardness(1.5F).setResistance(1.5F * 5.0F / 3.0F);
        this.setSoundType(PortiumSoundTypes.AMETHYST);
        this.setHarvestLevel("pickaxe", 0);
        this.setCreativeTab(CreativeTabs.BUILDING_BLOCKS);
    }

    @Override
    public void onProjectileHit(World world, IBlockState state, RayTraceResult hit, Entity projectile, @Nullable Entity shooter) {
        BlockPos pos = hit.getBlockPos();
        if (pos == null || world.isRemote) return;
        world.playSound(null, pos, PortiumSoundTypes.AMETHYST.getHitSound(), SoundCategory.BLOCKS, 1.0F, 0.5F + world.rand.nextFloat() * 1.2F);
        world.playSound(null, pos, PortiumSounds.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 1.0F, 0.5F + world.rand.nextFloat() * 1.2F);
    }
}
