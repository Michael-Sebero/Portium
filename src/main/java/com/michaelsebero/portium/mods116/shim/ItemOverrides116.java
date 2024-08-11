package com.michaelsebero.portium.mods116.shim;

import net.minecraft.block.BlockSapling;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/**
 * Uses of 1.16 mods' items that Portium does for them where the mod's own code can't run: Create's tree fertilizer grows
 * its tree in a copy of the world (a 1.16 {@code ServerWorld} made by hand, which can't be made here), so it grows the
 * sapling as bone meal does, where the tree has room.
 */
public final class ItemOverrides116 {

    private static final String TREE_FERTILIZER = "com.simibubi.create.content.curiosities.TreeFertilizerItem";

    /** The result of using {@code item} if Portium does it for the mod, else null (the item does it). */
    @Nullable
    public static EnumActionResult use(Item item, EntityPlayer player, World world, BlockPos pos, EnumHand hand) {
        if (!TREE_FERTILIZER.equals(item.getClass().getName())) return null;
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockSapling)) return EnumActionResult.PASS;
        if (world.isRemote) return EnumActionResult.SUCCESS;
        ((BlockSapling) state.getBlock()).generateTree(world, pos, state, world.rand);
        ItemStack held = player.getHeldItem(hand);
        if (!player.capabilities.isCreativeMode) held.shrink(1);
        world.playEvent(2005, pos, 0);
        return EnumActionResult.SUCCESS;
    }

    private ItemOverrides116() {}
}
