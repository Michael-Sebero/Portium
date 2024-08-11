package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/**
 * What a 1.7.10 mod's slots extend: 1.12's slot whose pickup hook is the 1.7.10 one ({@code onPickupFromSlot(player, stack)},
 * void) where 1.12's {@code onTake} returns the stack.
 */
public class Slot107 extends Slot {

    public Slot107(IInventory inventory, int index, int x, int y) {
        super(inventory, index, x, y);
    }

    /** 1.7.10's {@code onPickupFromSlot}, whose name here is 1.12's {@code func_82870_a} for a mod to call and override. */
    @SuppressWarnings("unused")
    public void func_82870_a(EntityPlayer player, ItemStack stack) {
        super.onTake(player, stack);
    }

    @Override
    public ItemStack onTake(EntityPlayer player, ItemStack stack) {
        func_82870_a(player, stack);
        return stack;
    }
}
