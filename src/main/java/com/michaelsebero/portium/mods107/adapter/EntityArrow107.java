package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Template (see TraitCopy107) for a 1.7.10 mod's arrows: 1.12's arrow is abstract in the stack it gives back. */
public abstract class EntityArrow107 extends EntityArrow {

    public EntityArrow107(World world) {
        super(world);
    }

    @Override
    protected ItemStack getArrowStack() {
        return new ItemStack(Items.ARROW);
    }
}
