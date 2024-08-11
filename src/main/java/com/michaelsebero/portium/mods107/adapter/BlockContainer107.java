package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** What a 1.7.10 mod's tile-entity blocks extend: {@link Block107} that makes its tile entity by {@code createNewTileEntity(world, meta)}. */
public abstract class BlockContainer107 extends Block107 implements ITileEntityProvider {

    protected BlockContainer107(Material material) {
        super(material);
    }

    @Override
    public boolean func_149716_u() {
        return true;
    }


    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        super.breakBlock(world, pos, state);
        world.removeTileEntity(pos);
    }

    @Override
    public boolean eventReceived(IBlockState state, World world, BlockPos pos, int id, int param) {
        super.eventReceived(state, world, pos, id, param);
        TileEntity te = world.getTileEntity(pos);
        return te != null && te.receiveClientEvent(id, param);
    }
}
