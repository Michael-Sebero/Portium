package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockPlanks;

/** Template (see TraitCopy107): a 1.7.10 mod's leaves are of their own wood, which 1.12's leaves ask by an oak-to-dark-oak kind; oak. */
public abstract class LeavesExtras107 extends BlockLeaves {

    @Override
    public BlockPlanks.EnumType getWoodType(int meta) {
        return BlockPlanks.EnumType.OAK;
    }
}
