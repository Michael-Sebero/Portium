package com.michaelsebero.portium.item;

import com.michaelsebero.portium.block.sculk.BlockSculkVein;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** The sculk vein's item: put against the face clicked, joining veins already in that cell (MultifaceBlock placement). */
public class ItemSculkVein extends ItemBlock {

    public ItemSculkVein(Block block) {
        super(block);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack stack = player.getHeldItem(hand);
        IBlockState clicked = world.getBlockState(pos);
        BlockPos at = clicked.getBlock().isReplaceable(world, pos) && !BlockSculkVein.isVein(clicked) ? pos : pos.offset(facing);
        EnumFacing attach = facing.getOpposite();
        if (!player.canPlayerEdit(at, facing, stack)) return EnumActionResult.FAIL;
        IBlockState there = world.getBlockState(at);
        if (!BlockSculkVein.isVein(there) && !there.getBlock().isReplaceable(world, at)) return EnumActionResult.FAIL;
        if (!BlockSculkVein.isVein(there) && !there.getBlock().isAir(there, world, at)) world.setBlockToAir(at);
        if (!BlockSculkVein.addFace(world, at, attach, 11)) return EnumActionResult.FAIL;
        SoundType sound = this.block.getSoundType();
        world.playSound(player, at, sound.getPlaceSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
