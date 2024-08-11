package com.michaelsebero.portium.handler;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.block.wild.BlockPinkPetals;
import com.michaelsebero.portium.init.PortiumBlocks;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * 1.20's PinkPetalsBlock.canBeReplaced: pink petals used on a bed of fewer than four clusters (clicked, or the face
 * below it) add a cluster instead of being placed. Sneaking places as usual.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class Petals120 {

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        net.minecraft.block.Block block = PortiumBlocks.PINK_PETALS;
        if (block == null) return;
        ItemStack stack = event.getItemStack();
        EntityPlayer player = event.getEntityPlayer();
        if (stack.isEmpty() || net.minecraft.block.Block.getBlockFromItem(stack.getItem()) != block || player.isSneaking()) return;
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        if (world.getBlockState(pos).getBlock() != block && event.getFace() != null) pos = pos.offset(event.getFace());
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() != block || state.getValue(BlockPinkPetals.AMOUNT) >= 4) return;
        if (!player.canPlayerEdit(pos, event.getFace(), stack)) return;
        if (!world.isRemote) {
            world.setBlockState(pos, state.withProperty(BlockPinkPetals.AMOUNT, state.getValue(BlockPinkPetals.AMOUNT) + 1), 3);
            SoundType sound = block.getSoundType(state, world, pos, player);
            world.playSound(null, pos, sound.getPlaceSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
            if (!player.capabilities.isCreativeMode) stack.shrink(1);
        }
        player.swingArm(event.getHand());
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
    }

    private Petals120() {}

}
