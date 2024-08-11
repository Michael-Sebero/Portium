package com.michaelsebero.portium.item;

import com.michaelsebero.portium.init.PortiumBlocks;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Glow berries (1.17): food (2, 0.1), and planted under a block as cave vines. */
public class ItemGlowBerries extends ItemFood {

    public ItemGlowBerries() {
        super(2, 0.1F, false);
        this.setCreativeTab(CreativeTabs.FOOD);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (PortiumBlocks.CAVE_VINES == null) return EnumActionResult.PASS;
        ItemStack stack = player.getHeldItem(hand);
        BlockPos at = world.getBlockState(pos).getBlock().isReplaceable(world, pos) ? pos : pos.offset(facing);
        if (!player.canPlayerEdit(at, facing, stack) || !world.mayPlace(PortiumBlocks.CAVE_VINES, at, false, facing, player)
                || !PortiumBlocks.CAVE_VINES.canPlaceBlockAt(world, at)) {
            return EnumActionResult.PASS;
        }
        IBlockState state = PortiumBlocks.CAVE_VINES.getStateForPlacement(world, at, facing, hitX, hitY, hitZ, 0, player, hand);
        if (!world.setBlockState(at, state, 11)) return EnumActionResult.FAIL;
        net.minecraft.block.SoundType sound = state.getBlock().getSoundType(state, world, at, player);
        world.playSound(player, at, sound.getPlaceSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        return EnumActionResult.SUCCESS;
    }
}
