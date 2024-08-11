package com.michaelsebero.portium.handler;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.init.PortiumBlocks;
import net.minecraft.block.BlockDirt;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.PotionTypes;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * 1.19's PotionItem.useOn: a water bottle poured on dirt (plain or coarse) or rooted dirt, from any side but below,
 * turns it into mud, leaving a glass bottle.
 */
@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class Mud119 {

    public static boolean isMuddable(IBlockState state) {
        if (state.getBlock() == Blocks.DIRT) return state.getValue(BlockDirt.VARIANT) != BlockDirt.DirtType.PODZOL;
        return PortiumBlocks.ROOTED_DIRT != null && state.getBlock() == PortiumBlocks.ROOTED_DIRT;
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (PortiumBlocks.MUD == null || event.getFace() == EnumFacing.DOWN) return;
        ItemStack stack = event.getItemStack();
        if (stack.getItem() != Items.POTIONITEM || PotionUtils.getPotionFromItem(stack) != PotionTypes.WATER) return;
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        if (!isMuddable(world.getBlockState(pos))) return;
        EntityPlayer player = event.getEntityPlayer();
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.util.EnumActionResult.SUCCESS);
        player.swingArm(event.getHand());
        if (world.isRemote) return;
        world.playSound(null, pos, SoundEvents.ENTITY_GENERIC_SPLASH, SoundCategory.PLAYERS, 1.0F, 1.0F);
        if (!player.capabilities.isCreativeMode) {
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            stack.shrink(1);
            if (stack.isEmpty()) player.setHeldItem(event.getHand(), bottle);
            else if (!player.inventory.addItemStackToInventory(bottle)) player.dropItem(bottle, false);
        }
        if (world instanceof WorldServer) {
            for (int i = 0; i < 5; ++i) {
                ((WorldServer) world).spawnParticle(EnumParticleTypes.WATER_SPLASH, pos.getX() + world.rand.nextDouble(), pos.getY() + 1,
                        pos.getZ() + world.rand.nextDouble(), 1, 0.0D, 0.0D, 0.0D, 1.0D);
            }
        }
        world.setBlockState(pos, PortiumBlocks.MUD.getDefaultState(), 3);
    }

    private Mud119() {}
}
