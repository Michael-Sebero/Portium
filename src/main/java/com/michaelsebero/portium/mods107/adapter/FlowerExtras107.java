package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.block.BlockFlower;

/**
 * Template (see TraitCopy107): what a copy of the block adapter for a flower adds. 1.12's flower is abstract in which
 * of its two colours' flowers it is, and asks while it is constructed (its kind property); a 1.7.10 mod's flower
 * (Ars Magica 2's) is its own single flower, so it's a yellow one with the dandelion as its only kind.
 */
public abstract class FlowerExtras107 extends BlockFlower {

    @Override
    public BlockFlower.EnumFlowerColor getBlockType() {
        return BlockFlower.EnumFlowerColor.YELLOW;
    }
}
