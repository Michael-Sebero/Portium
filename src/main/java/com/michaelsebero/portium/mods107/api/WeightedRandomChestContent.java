package com.michaelsebero.portium.mods107.api;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** 1.7.10's {@code WeightedRandomChestContent}: a stack, how many to give and how often. */
public class WeightedRandomChestContent {

    public ItemStack field_76297_b;
    public int field_76295_d;
    public int field_76296_e;
    public int field_76292_a;

    public WeightedRandomChestContent(ItemStack stack, int min, int max, int weight) {
        this.field_76297_b = stack;
        this.field_76295_d = min;
        this.field_76296_e = max;
        this.field_76292_a = weight;
    }

    public WeightedRandomChestContent(Item item, int meta, int min, int max, int weight) {
        this(new ItemStack(item, 1, meta), min, max, weight);
    }

    /** {@code generateChestContents(random, contents, inventory, count)}. */
    public static void func_76293_a(java.util.Random random, WeightedRandomChestContent[] contents, net.minecraft.inventory.IInventory inventory, int count) {
        if (contents.length == 0) return;
        int total = 0;
        for (WeightedRandomChestContent content : contents) total += Math.max(content.field_76292_a, 0);
        for (int i = 0; i < count && total > 0; i++) {
            int pick = random.nextInt(total);
            for (WeightedRandomChestContent content : contents) {
                pick -= Math.max(content.field_76292_a, 0);
                if (pick >= 0) continue;
                ItemStack stack = content.field_76297_b.copy();
                stack.setCount(content.field_76295_d + random.nextInt(Math.max(1, content.field_76296_e - content.field_76295_d + 1)));
                inventory.setInventorySlotContents(random.nextInt(inventory.getSizeInventory()), stack);
                break;
            }
        }
    }
}
