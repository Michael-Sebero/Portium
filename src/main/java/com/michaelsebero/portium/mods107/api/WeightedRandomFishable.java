package com.michaelsebero.portium.mods107.api;

import net.minecraft.item.ItemStack;

import java.util.Random;

/**
 * 1.7.10's {@code WeightedRandomFishable}: a catch, how often, how damaged and whether enchanted. A weighted item of
 * 1.12's {@code WeightedRandom} (as 1.7.10's was), so its pickers take a list of them (a fishing golem's); its weight is
 * 1.12's {@code itemWeight}, the same id 1.7.10's had.
 */
public class WeightedRandomFishable extends net.minecraft.util.WeightedRandom.Item {

    private final ItemStack stack;
    private float damage;
    private boolean enchantable;

    public WeightedRandomFishable(ItemStack stack, int weight) {
        super(weight);
        this.stack = stack;
    }

    /** {@code getItemStack(random)}. */
    public ItemStack func_150708_a(Random random) {
        ItemStack copy = this.stack.copy();
        if (this.damage > 0.0F && copy.isItemStackDamageable()) {
            int max = (int) (this.damage * copy.getMaxDamage());
            copy.setItemDamage(copy.getMaxDamage() - random.nextInt(random.nextInt(Math.max(max, 1)) + 1));
        }
        if (this.enchantable) net.minecraft.enchantment.EnchantmentHelper.addRandomEnchantment(random, copy, 30, true);
        return copy;
    }

    /** {@code setMaxDamagePercent(percent)}. */
    public WeightedRandomFishable func_150709_a(float percent) {
        this.damage = percent;
        return this;
    }

    /** {@code setEnchantable()}. */
    public WeightedRandomFishable func_150707_a() {
        this.enchantable = true;
        return this;
    }
}
