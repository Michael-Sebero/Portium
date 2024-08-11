package com.michaelsebero.portium.mods107.adapter;

import com.michaelsebero.portium.mods107.shim.GameShims107;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.inventory.EntityEquipmentSlot;

/**
 * What a 1.7.10 mod's enchantments extend: 1.12's enchantment made with 1.7.10's id, weight and type (a rarity and the slots it works in here).
 * They're kept by id for {@code Enchantment.enchantmentsList} and registered as the registry events come.
 */
public class Enchantment107 extends Enchantment {

    /** 1.7.10's {@code effectId}. */
    public final int field_77352_x;

    public Enchantment107(int id, int weight, EnumEnchantmentType type) {
        super(rarity(weight), type, slots(type));
        this.field_77352_x = id;
        GameShims107.keepEnchantment(id, this);
    }

    private static Rarity rarity(int weight) {
        return weight >= 10 ? Rarity.COMMON : weight >= 5 ? Rarity.UNCOMMON : weight >= 2 ? Rarity.RARE : Rarity.VERY_RARE;
    }

    private static EntityEquipmentSlot[] slots(EnumEnchantmentType type) {
        switch (type) {
            case ARMOR: return new EntityEquipmentSlot[]{EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST, EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET};
            case ARMOR_HEAD: return new EntityEquipmentSlot[]{EntityEquipmentSlot.HEAD};
            case ARMOR_CHEST: return new EntityEquipmentSlot[]{EntityEquipmentSlot.CHEST};
            case ARMOR_LEGS: return new EntityEquipmentSlot[]{EntityEquipmentSlot.LEGS};
            case ARMOR_FEET: return new EntityEquipmentSlot[]{EntityEquipmentSlot.FEET};
            default: return new EntityEquipmentSlot[]{EntityEquipmentSlot.MAINHAND};
        }
    }
}
