package com.michaelsebero.portium.item;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Small dripleaf's item: needs both cells free (water or air) before it places. */
public class ItemSmallDripleaf extends ItemBlock {

    public ItemSmallDripleaf(Block block) {
        super(block);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        BlockPos at = world.getBlockState(pos).getBlock().isReplaceable(world, pos) ? pos : pos.offset(facing);
        if (!this.block.canPlaceBlockAt(world, at)) return EnumActionResult.FAIL;
        return super.onItemUse(player, world, pos, hand, facing, hitX, hitY, hitZ);
    }
}
