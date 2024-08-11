package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.adapter.IBlockPropertyHolder;
import com.michaelsebero.portium.modern.mc.block.Block$Properties;
import net.minecraft.block.BlockButtonWood;

/**
 * What a 1.16 mod's wooden buttons are, made or extended: 1.12's (with Portium's additions to blocks) made from 1.16's
 * properties.
 */
public class WoodButtonBlock116 extends BlockButtonWood {

    public WoodButtonBlock116(Block$Properties properties) {
        super();
        ((IBlockPropertyHolder) this).portium$applyBlockProperties(properties);
    }
}
