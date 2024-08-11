package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.material.Material;
import com.michaelsebero.portium.mods107.api.IIcon;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Template (see TraitCopy107): what a copy of the block adapter for a 1.7.10 rotated pillar (logs) adds. Its state is
 * 1.7.10's metadata (type and axis bits together, which its own icons and drops read), not 1.12's axis property, so
 * 1.12's pillar methods that set the axis are left out: rotations leave it as it is (1.7.10 had none).
 */
public abstract class PillarExtras107 extends BlockRotatedPillar {

    protected PillarExtras107(Material material) {
        super(material);
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state;
    }

    @Override
    public boolean rotateBlock(World world, BlockPos pos, EnumFacing axis) {
        return false;
    }

    /**
     * 1.7.10's {@code getIcon(side, meta)} of a rotated pillar: the type is the low two bits, the axis the next two
     * (0 up, 4 east-west, 8 north-south); the ends of the axis show the top icon, the rest the side's.
     */
    public IIcon func_149691_a(int side, int meta) {
        int axis = meta & 12, type = meta & 3;
        boolean end = axis == 0 && (side == 0 || side == 1) || axis == 4 && (side == 4 || side == 5) || axis == 8 && (side == 2 || side == 3);
        return end ? func_150161_d(type) : func_150163_b(type);
    }

    /** {@code getSideIcon(type)} and {@code getTopIcon(type)}: the mod's. */
    protected IIcon func_150163_b(int type) {
        return null;
    }

    protected IIcon func_150161_d(int type) {
        return null;
    }

    /** {@code onBlockPlaced(...)}: the axis of the side clicked, with the item's type. */
    public int func_149660_a(World world, int x, int y, int z, int side, float hx, float hy, float hz, int meta) {
        int type = meta & 3;
        return side == 2 || side == 3 ? type | 8 : side == 4 || side == 5 ? type | 4 : type;
    }

    /** {@code damageDropped(meta)}: the type alone (the mod's, if it has one). */
    public int func_149692_a(int meta) {
        return meta & 3;
    }
}
