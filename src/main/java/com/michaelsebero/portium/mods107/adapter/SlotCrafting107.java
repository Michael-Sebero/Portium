package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.inventory.SlotCrafting;
import net.minecraft.item.ItemStack;

/** What a 1.7.10 mod's crafting result slots extend: 1.7.10's constructor took the grid as any inventory, and its pickup hook was void. */
public class SlotCrafting107 extends SlotCrafting {

    public SlotCrafting107(EntityPlayer player, IInventory grid, IInventory result, int index, int x, int y) {
        super(player, grid instanceof InventoryCrafting ? (InventoryCrafting) grid : new GridView(grid), result, index, x, y);
    }

    /**
     * A mod's own inventory as 1.12's crafting grid (Thaumcraft's arcane workbench passes its tile entity): 1.12's slot
     * reads the grid for its crafting event and recipe book; 3 by 3 over the inventory's first nine slots.
     */
    static final class GridView extends InventoryCrafting {
        private final IInventory inventory;

        GridView(IInventory inventory) {
            super(null, 3, 3);
            this.inventory = inventory;
        }

        @Override
        public int getSizeInventory() {
            return Math.min(9, this.inventory.getSizeInventory());
        }

        @Override
        public boolean isEmpty() {
            for (int i = 0; i < getSizeInventory(); i++) if (!getStackInSlot(i).isEmpty()) return false;
            return true;
        }

        @Override
        public ItemStack getStackInSlot(int index) {
            if (index < 0 || index >= getSizeInventory()) return ItemStack.EMPTY;
            ItemStack stack = this.inventory.getStackInSlot(index);
            return stack == null ? ItemStack.EMPTY : stack;
        }

        @Override
        public ItemStack removeStackFromSlot(int index) {
            ItemStack stack = this.inventory.removeStackFromSlot(index);
            return stack == null ? ItemStack.EMPTY : stack;
        }

        @Override
        public ItemStack decrStackSize(int index, int count) {
            ItemStack stack = this.inventory.decrStackSize(index, count);
            return stack == null ? ItemStack.EMPTY : stack;
        }

        @Override
        public void setInventorySlotContents(int index, ItemStack stack) {
            this.inventory.setInventorySlotContents(index, stack);
        }

        @Override
        public void markDirty() {
            this.inventory.markDirty();
        }

        @Override
        public void clear() {
            for (int i = 0; i < getSizeInventory(); i++) this.inventory.setInventorySlotContents(i, ItemStack.EMPTY);
        }
    }

    private static final java.lang.reflect.Field AMOUNT = amountField();

    private static java.lang.reflect.Field amountField() {
        for (String name : new String[]{"field_75237_g", "amountCrafted"}) {
            try {
                java.lang.reflect.Field field = SlotCrafting.class.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
            }
        }
        return null;
    }

    /**
     * {@code onCrafting(stack)}: 1.7.10's told the stack it was crafted (and gave the crafting achievements); 1.12's
     * also unlocks the recipe in the recipe book, through a vanilla result inventory, which a mod's (Thaumcraft's
     * workbench) isn't.
     */
    @Override
    protected void onCrafting(ItemStack stack) {
        if (this.inventory instanceof net.minecraft.inventory.InventoryCraftResult) {
            super.onCrafting(stack);
            return;
        }
        try {
            int amount = AMOUNT == null ? 0 : AMOUNT.getInt(this);
            if (amount > 0) stack.onCrafting(this.player().world, this.player(), amount);
            if (AMOUNT != null) AMOUNT.setInt(this, 0);
        } catch (IllegalAccessException ignored) {
        }
    }

    private EntityPlayer player() {
        return PLAYER == null ? null : get(PLAYER);
    }

    private static final java.lang.reflect.Field PLAYER = playerField();

    private static java.lang.reflect.Field playerField() {
        for (String name : new String[]{"field_75238_b", "player"}) {
            try {
                java.lang.reflect.Field field = SlotCrafting.class.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
            }
        }
        return null;
    }

    private EntityPlayer get(java.lang.reflect.Field field) {
        try {
            return (EntityPlayer) field.get(this);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    /** {@code onPickupFromSlot(player, stack)}. */
    public void func_82870_a(EntityPlayer player, ItemStack stack) {
        super.onTake(player, stack);
    }

    @Override
    public ItemStack onTake(EntityPlayer player, ItemStack stack) {
        func_82870_a(player, stack);
        return stack;
    }
}
