package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.dispenser.BehaviorProjectileDispense;
import net.minecraft.dispenser.IPosition;
import net.minecraft.entity.IProjectile;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** What a 1.7.10 mod's dispenser projectile behaviours extend: 1.7.10's {@code getProjectileEntity(world, position)} had no stack. */
public abstract class BehaviorProjectileDispense107 extends BehaviorProjectileDispense {

    /** {@code getProjectileEntity(world, position)}. */
    protected abstract IProjectile func_82499_a(World world, IPosition position);

    @Override
    protected IProjectile getProjectileEntity(World world, IPosition position, ItemStack stack) {
        return func_82499_a(world, position);
    }
}
