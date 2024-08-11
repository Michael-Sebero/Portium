package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.adapter.IBlockPropertyHolder;
import com.michaelsebero.portium.modern.mc.block.Block$Properties;
import net.minecraft.block.BlockFenceGate;

/**
 * What a 1.16 mod's fence gates are, made or extended: 1.12's (with Portium's additions to blocks) made from 1.16's
 * properties.
 */
public class FenceGateBlock116 extends BlockFenceGate {

    public FenceGateBlock116(Block$Properties properties) {
        super(net.minecraft.block.BlockPlanks.EnumType.OAK);
        ((IBlockPropertyHolder) this).portium$applyBlockProperties(properties);
    }
}
