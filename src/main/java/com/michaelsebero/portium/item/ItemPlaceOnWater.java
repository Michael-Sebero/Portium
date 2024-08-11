package com.michaelsebero.portium.item;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

/** 1.19's PlaceOnWaterBlockItem (frogspawn): placed on the surface of still water, as a lily pad is, not on blocks. */
public class ItemPlaceOnWater extends ItemBlock {

    public ItemPlaceOnWater(Block block) {
        super(block);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        return EnumActionResult.PASS;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        RayTraceResult hit = this.rayTrace(world, player, true);
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) return new ActionResult<>(EnumActionResult.PASS, stack);
        BlockPos water = hit.getBlockPos();
        BlockPos above = water.up();
        if (!world.isBlockModifiable(player, water) || !player.canPlayerEdit(above, EnumFacing.UP, stack) || !world.isAirBlock(above)
                || !this.block.canPlaceBlockAt(world, above)) {
            return new ActionResult<>(EnumActionResult.FAIL, stack);
        }
        net.minecraftforge.common.util.BlockSnapshot snapshot = net.minecraftforge.common.util.BlockSnapshot.getBlockSnapshot(world, above);
        IBlockState state = this.block.getDefaultState();
        world.setBlockState(above, state, 11);
        if (net.minecraftforge.event.ForgeEventFactory.onPlayerBlockPlace(player, snapshot, EnumFacing.UP, hand).isCanceled()) {
            snapshot.restore(true, false);
            return new ActionResult<>(EnumActionResult.FAIL, stack);
        }
        if (player instanceof EntityPlayerMP) CriteriaTriggers.PLACED_BLOCK.trigger((EntityPlayerMP) player, above, stack);
        if (!player.capabilities.isCreativeMode) stack.shrink(1);
        player.addStat(StatList.getObjectUseStats(this));
        SoundType sound = this.block.getSoundType(state, world, above, player);
        world.playSound(player, above, sound.getPlaceSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }
}
