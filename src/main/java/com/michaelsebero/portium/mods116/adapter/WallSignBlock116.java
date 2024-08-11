package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.Srg;
import com.michaelsebero.portium.modern.adapter.IBlockPropertyHolder;
import com.michaelsebero.portium.modern.mc.block.Block$Properties;
import com.michaelsebero.portium.modern.mc.item.BlockItemUseContext;
import net.minecraft.block.BlockWallSign;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/** What a 1.16 mod's wall signs are: 1.12's wall sign, as {@link StandingSignBlock116} is for standing ones. */
public class WallSignBlock116 extends BlockWallSign {

    public WallSignBlock116(Block$Properties properties, Object woodType) {
        ((IBlockPropertyHolder) this).portium$applyBlockProperties(properties);
    }

    /** 1.16's placement: on the wall the placer looks at most nearly, if it's solid; else none (the item tries standing). */
    @Nullable
    @Srg("func_196258_a")
    public IBlockState getStateForPlacement(BlockItemUseContext context) {
        World world = context.getWorld();
        BlockPos pos = context.getPos();
        for (EnumFacing looking : context.getNearestLookingDirections()) {
            if (!looking.getAxis().isHorizontal()) continue;
            EnumFacing facing = looking.getOpposite();
            if (world.getBlockState(pos.offset(looking)).getMaterial().isSolid()) return getDefaultState().withProperty(FACING, facing);
        }
        return null;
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
