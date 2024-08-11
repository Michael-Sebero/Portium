package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.Srg;
import com.michaelsebero.portium.modern.adapter.IBlockPropertyHolder;
import com.michaelsebero.portium.modern.adapter.ModernBlocks;
import com.michaelsebero.portium.modern.mc.block.Block$Properties;
import com.michaelsebero.portium.modern.mc.state.StateContainer$Builder;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFence;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;

/**
 * What a 1.16 mod's fences are, made or extended: 1.12's (with Portium's additions to blocks) made from 1.16's
 * properties, and with 1.16's state container (a fence of a mod can have properties of its own, as Quark's hedges have).
 */
public class FenceBlock116 extends BlockFence implements com.michaelsebero.portium.api.IManyStateBlock {

    public FenceBlock116(Block$Properties properties) {
        super(properties.getMaterial(), properties.getMapColor());
        ((IBlockPropertyHolder) this).portium$applyBlockProperties(properties);
    }

    /** The fence's own four connections; a mod's fence adds to them. */
    @Srg("func_206840_a")
    protected void fillStateContainer(StateContainer$Builder<Block, IBlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        StateContainer$Builder<Block, IBlockState> builder = new StateContainer$Builder<>(this);
        fillStateContainer(builder);
        return builder.build();
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return com.michaelsebero.portium.api.IManyStateBlock.metaOf(state);
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState getStateFromMeta(int meta) {
        return com.michaelsebero.portium.api.IManyStateBlock.stateOf(this, meta);
    }
}
