package com.michaelsebero.portium.mods107.adapter;

import com.michaelsebero.portium.mods107.shim.LegacyBlocks107;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;

/**
 * What a 1.7.10 mod's containers extend: 1.7.10's {@code slotClick} (a mode number, 1.12's a click type) and its shift-click, whose empty result is null
 * (the mod's override takes the name {@code portium$transferStackInSlot}, see Redirects107.GUARDED).
 */
public abstract class Container107 extends Container {

    /** {@code slotClick(slot, button, mode, player)}. */
    public ItemStack func_75144_a(int slot, int button, int mode, EntityPlayer player) {
        ClickType[] types = ClickType.values();
        return LegacyBlocks107.nul(super.slotClick(slot, button, types[Math.max(0, Math.min(mode, types.length - 1))], player));
    }

    @Override
    public ItemStack slotClick(int slot, int button, ClickType type, EntityPlayer player) {
        return LegacyBlocks107.nn(func_75144_a(slot, button, type.ordinal(), player));
    }

    /** {@code putStacksInSlots(stacks)}. */
    public void func_75131_a(ItemStack[] stacks) {
        for (int i = 0; i < stacks.length && i < this.inventorySlots.size(); i++) getSlot(i).putStack(LegacyBlocks107.nn(stacks[i]));
    }

    /** {@code transferStackInSlot(player, slot)}, 1.7.10's: null for nothing moved. */
    public ItemStack portium$transferStackInSlot(EntityPlayer player, int slot) {
        return LegacyBlocks107.nul(super.transferStackInSlot(player, slot));
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int slot) {
        return LegacyBlocks107.nn(portium$transferStackInSlot(player, slot));
    }
}
