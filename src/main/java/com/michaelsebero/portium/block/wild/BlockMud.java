package com.michaelsebero.portium.block.wild;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/**
 * Mud (1.19): dirt you sink two pixels into (MudBlock's 14-high collision), full to the eye and to light. Made by
 * pouring a water bottle on dirt; dries into clay above pointed dripstone.
 */
public class BlockMud extends Block {

    private static final AxisAlignedBB COLLISION = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 14.0D / 16.0D, 1.0D);

    public BlockMud(SoundType sound) {
        super(Material.GROUND, MapColor.CYAN_STAINED_HARDENED_CLAY);
        this.setHardness(0.5F);
        this.setSoundType(sound);
        this.setHarvestLevel("shovel", 0);
        this.setCreativeTab(CreativeTabs.BUILDING_BLOCKS);
    }

    @Nullable
    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return COLLISION;
    }

    @Override
    public boolean isNormalCube(IBlockState state, IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    public boolean isSideSolid(IBlockState state, IBlockAccess world, BlockPos pos, net.minecraft.util.EnumFacing side) {
        return true;
    }

    @Override
    public boolean canSustainPlant(IBlockState state, IBlockAccess world, BlockPos pos, net.minecraft.util.EnumFacing direction,
            net.minecraftforge.common.IPlantable plantable) {
        // 1.19's dirt tag: what grows on dirt grows on mud (saplings, flowers, sugar cane by water, bamboo).
        net.minecraftforge.common.EnumPlantType type = plantable.getPlantType(world, pos.offset(direction));
        if (type == net.minecraftforge.common.EnumPlantType.Plains) return true;
        if (type != net.minecraftforge.common.EnumPlantType.Beach) return false;
        for (net.minecraft.util.EnumFacing side : net.minecraft.util.EnumFacing.Plane.HORIZONTAL) {
            if (world.getBlockState(pos.offset(side)).getMaterial() == Material.WATER) return true;
        }
        return false;
    }
}
