package com.michaelsebero.portium.item;

import com.michaelsebero.portium.entity.EntityGlowItemFrame;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemHangingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** The glow item frame's item: hangs a glow item frame on the side of a block. */
public class ItemGlowItemFrame extends ItemHangingEntity {

    public ItemGlowItemFrame() {
        super(EntityGlowItemFrame.class);
        this.setCreativeTab(CreativeTabs.DECORATIONS);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack stack = player.getHeldItem(hand);
        BlockPos at = pos.offset(facing);
        // 1.12 frames hang only on the sides of blocks.
        if (facing == EnumFacing.DOWN || facing == EnumFacing.UP || !player.canPlayerEdit(at, facing, stack)) return EnumActionResult.FAIL;
        EntityHanging frame = new EntityGlowItemFrame(world, at, facing);
        if (!frame.onValidSurface()) return EnumActionResult.FAIL;
        if (!world.isRemote) {
            frame.playPlaceSound();
            world.spawnEntity(frame);
        }
        stack.shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
