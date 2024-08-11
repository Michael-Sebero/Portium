package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.world.World;

/**
 * Template (see TraitCopy107) for a 1.7.10 mod's thrown entities: 1.7.10's thrower constructor set the motion from the thrower's look, by the
 * entity's velocity and its inaccuracy; 1.12's leaves it to the caller. After each constructor it's set as 1.7.10 did.
 */
public abstract class EntityThrowable107 extends EntityThrowable {

    public EntityThrowable107(World world) {
        super(world);
    }

    /** {@code func_70182_d()}: the throwing velocity. */
    protected float func_70182_d() {
        return 1.5F;
    }

    /** {@code func_70183_g()}: the throwing pitch offset. */
    protected float func_70183_g() {
        return 0.0F;
    }

    /** Called after the constructors of the copy (see TraitCopy107). */
    public void portium$initAfter() {
        if (getThrower() != null && this.motionX == 0 && this.motionY == 0 && this.motionZ == 0) {
            shoot(getThrower(), getThrower().rotationPitch, getThrower().rotationYaw, func_70183_g() * 20.0F, func_70182_d(), 1.0F);
        }
    }
}
