package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.adapter.IBlockPropertyHolder;
import com.michaelsebero.portium.modern.mc.block.Block$Properties;
import net.minecraft.block.BlockTrapDoor;

/**
 * What a 1.16 mod's trapdoors are, made or extended: 1.12's (with Portium's additions to blocks) made from 1.16's
 * properties.
 */
public class TrapDoorBlock116 extends BlockTrapDoor {

    public TrapDoorBlock116(Block$Properties properties) {
        super(properties.getMaterial());
        ((IBlockPropertyHolder) this).portium$applyBlockProperties(properties);
        // 1.16's trapdoor starts unpowered and dry (a property's first value is true).
        setDefaultState(getDefaultState().withProperty(com.michaelsebero.portium.mods116.shim.BlockShims116.powered(), false)
                .withProperty(com.michaelsebero.portium.mods116.shim.BlockShims116.waterlogged(), false));
    }

    /**
     * 1.16's trapdoor properties (1.12's three, and POWERED and WATERLOGGED, which 1.16 code reads), and a mod's own
     * (Supplementaries' netherite trapdoor adds LAVALOGGED). Only 1.12's three are saved, as 1.12 saves its trapdoors.
     */
    @com.michaelsebero.portium.modern.Srg("func_206840_a")
    protected void fillStateContainer(com.michaelsebero.portium.modern.mc.state.StateContainer$Builder<net.minecraft.block.Block, net.minecraft.block.state.IBlockState> builder) {
        builder.add(FACING, OPEN, HALF, com.michaelsebero.portium.mods116.shim.BlockShims116.powered(),
                com.michaelsebero.portium.mods116.shim.BlockShims116.waterlogged());
    }

    @Override
    protected net.minecraft.block.state.BlockStateContainer createBlockState() {
        com.michaelsebero.portium.modern.mc.state.StateContainer$Builder<net.minecraft.block.Block, net.minecraft.block.state.IBlockState> builder =
                new com.michaelsebero.portium.modern.mc.state.StateContainer$Builder<>(this);
        fillStateContainer(builder);
        return builder.build();
    }
}
