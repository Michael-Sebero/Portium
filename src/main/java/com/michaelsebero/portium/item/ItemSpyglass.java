package com.michaelsebero.portium.item;

import com.michaelsebero.portium.init.PortiumSounds;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

/**
 * The spyglass (1.17): held to the eye (for up to a minute), it zooms the view ten times and shows its scope, in first
 * person ({@link com.michaelsebero.portium.client.SpyglassView}).
 */
public class ItemSpyglass extends Item {

    public static final int USE_DURATION = 1200;

    public ItemSpyglass() {
        this.setMaxStackSize(1);
        this.setCreativeTab(CreativeTabs.TOOLS);
    }

    public static boolean isScoping(EntityLivingBase entity) {
        return entity.isHandActive() && entity.getActiveItemStack().getItem() instanceof ItemSpyglass;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return USE_DURATION;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.NONE;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        player.playSound(PortiumSounds.ITEM_SPYGLASS_USE, 1.0F, 1.0F);
        player.setActiveHand(hand);
        return new ActionResult<>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        entity.playSound(PortiumSounds.ITEM_SPYGLASS_STOP_USING, 1.0F, 1.0F);
        return stack;
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityLivingBase entity, int timeLeft) {
        entity.playSound(PortiumSounds.ITEM_SPYGLASS_STOP_USING, 1.0F, 1.0F);
    }
}
