package com.michaelsebero.portium.enchantment;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.inventory.EntityEquipmentSlot;

/**
 * 1.19's Swift Sneak: leggings that sneak faster, 0.3 of walking speed plus 0.15 a level (client/SwiftSneak). A treasure
 * enchantment found only in ancient cities: not from the enchanting table, random loot or librarians.
 */
public class EnchantmentSwiftSneak extends Enchantment {

    public EnchantmentSwiftSneak() {
        super(Rarity.VERY_RARE, EnumEnchantmentType.ARMOR_LEGS, new EntityEquipmentSlot[] {EntityEquipmentSlot.LEGS});
        this.setName(com.michaelsebero.portium.Tags.MOD_ID + ".swift_sneak");
    }

    @Override
    public int getMinEnchantability(int level) {
        return level * 25;
    }

    @Override
    public int getMaxEnchantability(int level) {
        return this.getMinEnchantability(level) + 50;
    }

    @Override
    public boolean isTreasureEnchantment() {
        return true;
    }

    @Override
    public int getMaxLevel() {
        return 3;
    }

    /** 1.19's sneaking speed: 0.3 plus 0.15 a level, at most walking speed. */
    public static float sneakingSpeed(int level) {
        return Math.min(1.0F, 0.3F + 0.15F * level);
    }
}
