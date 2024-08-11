package com.michaelsebero.portium.item;

import com.michaelsebero.portium.init.PortiumBlocks;
import com.michaelsebero.portium.init.PortiumSounds;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** A bucket of powder snow (1.17, SolidBucketItem): puts the snow where clicked, leaving an empty bucket. */
public class ItemPowderSnowBucket extends Item {

    public ItemPowderSnowBucket() {
        this.setMaxStackSize(1);
        this.setCreativeTab(CreativeTabs.MISC);
        this.setContainerItem(Items.BUCKET);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        BlockPos at = world.getBlockState(pos).getBlock().isReplaceable(world, pos) ? pos : pos.offset(facing);
        ItemStack stack = player.getHeldItem(hand);
        if (!player.canPlayerEdit(at, facing, stack) || !world.getBlockState(at).getBlock().isReplaceable(world, at)) return EnumActionResult.FAIL;
        if (world.getBlockState(at).getMaterial().isLiquid()) return EnumActionResult.FAIL;
        world.setBlockState(at, PortiumBlocks.POWDER_SNOW.getDefaultState(), 11);
        world.playSound(player, at, PortiumSounds.ITEM_BUCKET_EMPTY_POWDER_SNOW, SoundCategory.BLOCKS, 1.0F, 1.0F);
        if (!player.capabilities.isCreativeMode) player.setHeldItem(hand, new ItemStack(Items.BUCKET));
        return EnumActionResult.SUCCESS;
    }
}
