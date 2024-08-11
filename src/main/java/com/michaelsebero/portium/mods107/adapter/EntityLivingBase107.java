package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHandSide;
import net.minecraft.world.World;

import java.util.Collections;

/** Template (see TraitCopy107) for a 1.7.10 mod's living entities that aren't mobs: what 1.12 asks of a subclass, with nothing equipped. */
public abstract class EntityLivingBase107 extends EntityLivingBase {

    public EntityLivingBase107(World world) {
        super(world);
    }

    @Override
    public Iterable<ItemStack> getArmorInventoryList() {
        return Collections.emptyList();
    }

    @Override
    public ItemStack getItemStackFromSlot(EntityEquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemStackToSlot(EntityEquipmentSlot slot, ItemStack stack) {}

    @Override
    public EnumHandSide getPrimaryHand() {
        return EnumHandSide.RIGHT;
    }
}
