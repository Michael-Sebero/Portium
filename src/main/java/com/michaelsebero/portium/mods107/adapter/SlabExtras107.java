package com.michaelsebero.portium.mods107.adapter;

import com.michaelsebero.portium.mods107.shim.LegacyBlocks107;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;

/**
 * Template (see TraitCopy107): what a copy of the block adapter for a slab adds, since 1.12's slab is abstract in what 1.7.10's was a flag and a
 * metadata bit: whether it's a double slab (the constructor's argument), one variant, and the half in bit 3 of the metadata.
 */
public abstract class SlabExtras107 extends BlockSlab {

    protected SlabExtras107(Material material) {
        super(material);
    }

    @Override
    protected net.minecraft.block.state.BlockStateContainer createBlockState() {
        return isDouble() ? new net.minecraft.block.state.BlockStateContainer(this, LegacyBlocks107.SLAB_VARIANT)
                : new net.minecraft.block.state.BlockStateContainer(this, HALF, LegacyBlocks107.SLAB_VARIANT);
    }

    @Override
    public boolean isDouble() {
        return LegacyBlocks107.slabDouble(this);
    }

    @Override
    public String getTranslationKey(int meta) {
        return getTranslationKey();
    }

    @Override
    public IProperty<?> getVariantProperty() {
        return LegacyBlocks107.SLAB_VARIANT;
    }

    @Override
    public Comparable<?> getTypeForItem(ItemStack stack) {
        return LegacyBlocks107.SlabVariant.ONLY;
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState getStateFromMeta(int meta) {
        IBlockState state = getDefaultState().withProperty(LegacyBlocks107.SLAB_VARIANT, LegacyBlocks107.SlabVariant.ONLY);
        if (!isDouble()) state = state.withProperty(HALF, (meta & 8) == 0 ? EnumBlockHalf.BOTTOM : EnumBlockHalf.TOP);
        return state;
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return !isDouble() && state.getValue(HALF) == EnumBlockHalf.TOP ? 8 : 0;
    }
}
