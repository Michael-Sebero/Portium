package com.michaelsebero.portium.mods107.shim;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * What a 1.7.10 mod's method returns, as the 1.12 method of the same id and parameters returns it (a creative tab's
 * icon: 1.7.10's an item, 1.12's a stack). Translator107 adds a method of 1.12's return beside the mod's, calling it
 * through here.
 */
public final class Returns107 {

    private Returns107() {}

    /** A stack of an item or block (a creative tab's of its icon damage, 1.7.10's {@code getIconItemDamage}). */
    public static ItemStack stack(Object value, Object owner) {
        if (value instanceof ItemStack) return (ItemStack) value;
        int damage = 0;
        if (owner instanceof net.minecraft.creativetab.CreativeTabs) {
            try {
                java.lang.reflect.Method meta = owner.getClass().getMethod("func_151243_f");
                damage = (Integer) meta.invoke(owner);
            } catch (ReflectiveOperationException | ClassCastException e) {
                // Damage 0, as 1.7.10's default.
            }
        }
        if (value instanceof Item) return new ItemStack((Item) value, 1, damage);
        if (value instanceof Block) return new ItemStack((Block) value, 1, damage);
        return ItemStack.EMPTY;
    }

    /** An item of a block (or the item itself). */
    public static Item item(Object value, Object owner) {
        if (value instanceof Item) return (Item) value;
        if (value instanceof Block) return Item.getItemFromBlock((Block) value);
        if (value instanceof ItemStack) return ((ItemStack) value).getItem();
        return net.minecraft.init.Items.AIR;
    }
}
