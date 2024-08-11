package com.michaelsebero.portium.item;

import com.michaelsebero.portium.init.PortiumSounds;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.stats.StatList;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

/**
 * 1.19's goat horn (InstrumentItem): blown for its instrument's seven seconds, heard 256 blocks away, then rests for as
 * long. The instrument is the stack's {@code instrument} tag, as 1.19's ("minecraft:ponder_goat_horn").
 */
public class ItemGoatHorn extends Item {

    /** 1.19's instruments in the order of their sounds (item.goat_horn.sound.0-7); the first four are regular goats'. */
    public static final String[] INSTRUMENTS = {"ponder", "sing", "seek", "feel", "admire", "call", "yearn", "dream"};
    private static final int USE_TICKS = 140;

    public ItemGoatHorn() {
        this.maxStackSize = 1;
        setCreativeTab(CreativeTabs.MISC);
    }

    public static ItemStack withInstrument(Item horn, int instrument) {
        ItemStack stack = new ItemStack(horn);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("instrument", "minecraft:" + INSTRUMENTS[instrument] + "_goat_horn");
        stack.setTagCompound(tag);
        return stack;
    }

    /** A random instrument of a regular goat's (or a screaming goat's) four. */
    public static ItemStack random(Item horn, boolean screaming, Random random) {
        return withInstrument(horn, (screaming ? 4 : 0) + random.nextInt(4));
    }

    /** The stack's instrument, or -1. */
    public static int instrument(ItemStack stack) {
        if (!stack.hasTagCompound()) return -1;
        String id = stack.getTagCompound().getString("instrument");
        for (int i = 0; i < INSTRUMENTS.length; i++) {
            if (id.equals("minecraft:" + INSTRUMENTS[i] + "_goat_horn")) return i;
        }
        return -1;
    }

    @Override
    public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
        if (!isInCreativeTab(tab)) return;
        for (int i = 0; i < INSTRUMENTS.length; i++) items.add(withInstrument(this, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        int instrument = instrument(stack);
        if (instrument >= 0) tooltip.add(TextFormatting.GRAY + I18n.translateToLocal("instrument.minecraft." + INSTRUMENTS[instrument] + "_goat_horn"));
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        int instrument = instrument(stack);
        if (instrument < 0) return new ActionResult<>(EnumActionResult.FAIL, stack);
        player.setActiveHand(hand);
        SoundEvent sound = PortiumSounds.GOAT_HORN_SOUNDS[instrument];
        if (sound != null) world.playSound(null, player.posX, player.posY, player.posZ, sound, SoundCategory.RECORDS, 256.0F / 16.0F, 1.0F);
        player.getCooldownTracker().setCooldown(this, USE_TICKS);
        player.addStat(StatList.getObjectUseStats(this));
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return USE_TICKS;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.NONE;
    }
}
