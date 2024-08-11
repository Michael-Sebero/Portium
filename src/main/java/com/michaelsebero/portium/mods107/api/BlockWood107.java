package com.michaelsebero.portium.mods107.api;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;

/**
 * 1.7.10's {@code BlockWood} (the planks' class: a wooden block in the building tab), which 1.12 replaced with its
 * planks of six variants. A mod's planks (Ars Magica 2's witchwood) extend this, with Portium's 1.7.10 block adapter
 * copied on top as for any block.
 */
public class BlockWood107 extends Block {

    public BlockWood107() {
        super(Material.WOOD);
        this.setSoundType(SoundType.WOOD);
        this.setCreativeTab(CreativeTabs.BUILDING_BLOCKS);
    }
}
