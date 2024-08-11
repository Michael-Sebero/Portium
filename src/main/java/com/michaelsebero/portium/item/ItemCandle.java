package com.michaelsebero.portium.item;

import com.michaelsebero.portium.block.candle.BlockCandle;
import net.minecraft.block.Block;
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

/** A candle's item: used on candles of the same colour with room, adds one to them. */
public class ItemCandle extends ItemBlock {

    public ItemCandle(Block block) {
        super(block);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() == this.block && state.getValue(BlockCandle.CANDLES) < 4) {
            ItemStack stack = player.getHeldItem(hand);
            if (!player.canPlayerEdit(pos, facing, stack)) return EnumActionResult.FAIL;
            world.setBlockState(pos, state.withProperty(BlockCandle.CANDLES, state.getValue(BlockCandle.CANDLES) + 1), 11);
            net.minecraft.block.SoundType sound = this.block.getSoundType();
            world.playSound(player, pos, sound.getPlaceSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
            if (!player.capabilities.isCreativeMode) stack.shrink(1);
            return EnumActionResult.SUCCESS;
        }
        return super.onItemUse(player, world, pos, hand, facing, hitX, hitY, hitZ);
    }
}
