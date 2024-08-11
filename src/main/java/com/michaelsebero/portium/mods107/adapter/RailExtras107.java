package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.block.BlockRail;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.BlockStateContainer;

/** Template (see TraitCopy107): a 1.7.10 mod's rail (Ars Magica 2's inlays) keeps a plain rail's shapes, which 1.12's rail base leaves abstract. */
public abstract class RailExtras107 extends BlockRailBase {

    protected RailExtras107(boolean powered) {
        super(powered);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, BlockRail.SHAPE);
    }

    @Override
    public IProperty<BlockRailBase.EnumRailDirection> getShapeProperty() {
        return BlockRail.SHAPE;
    }
}
