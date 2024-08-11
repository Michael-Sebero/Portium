package com.michaelsebero.portium.mods107.api;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;

/**
 * 1.7.10's {@code BlockLeavesBase} (a see-through block drawn fancy or not, the base of leaves), which 1.12 folded
 * into its leaves. A mod's own leaves-like block (Witchery's) extends this, with Portium's 1.7.10 block adapter
 * copied on top as for any block.
 */
public class BlockLeavesBase107 extends Block {

    /** 1.7.10's {@code field_150121_P}: drawn with its sides (fancy graphics). */
    protected boolean field_150121_P;

    public BlockLeavesBase107(Material material, boolean fancy) {
        super(material);
        this.field_150121_P = fancy;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }
}
