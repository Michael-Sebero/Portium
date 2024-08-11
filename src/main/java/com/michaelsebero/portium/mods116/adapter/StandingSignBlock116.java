package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.Srg;
import com.michaelsebero.portium.modern.adapter.IBlockPropertyHolder;
import com.michaelsebero.portium.modern.mc.block.Block$Properties;
import com.michaelsebero.portium.modern.mc.item.BlockItemUseContext;
import net.minecraft.block.BlockStandingSign;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * What a 1.16 mod's standing signs are (Tinkers' Construct's, made by Mantle): 1.12's standing sign, so code holding
 * one as a {@code StandingSignBlock} gets it; made from 1.16's properties (its wood type, which only picks its texture
 * on 1.16, is set aside). Placed by 1.16's sign item, which asks {@link #getStateForPlacement}.
 */
public class StandingSignBlock116 extends BlockStandingSign {

    public StandingSignBlock116(Block$Properties properties, Object woodType) {
        ((IBlockPropertyHolder) this).portium$applyBlockProperties(properties);
    }

    /** 1.16's placement: turned to face the placer, as 1.12's sign item turns it. */
    @Srg("func_196258_a")
    public IBlockState getStateForPlacement(BlockItemUseContext context) {
        int rotation = MathHelper.floor((180.0F + context.getPlacementYaw()) * 16.0F / 360.0F + 0.5D) & 15;
        return getDefaultState().withProperty(ROTATION, rotation);
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        if (!Signs116.tableDrops(this, drops, world, pos, state, fortune)) super.getDrops(drops, world, pos, state, fortune);
    }

    @Override
    public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
        ItemStack own = Signs116.ownItem(this, world, pos, state);
        return own != null ? own : super.getItem(world, pos, state);
    }
}
