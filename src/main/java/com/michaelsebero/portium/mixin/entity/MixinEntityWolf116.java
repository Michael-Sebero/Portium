package com.michaelsebero.portium.mixin.entity;

import net.minecraft.entity.passive.EntityWolf;
import org.spongepowered.asm.mixin.Mixin;

/** 1.16's {@code WolfEntity.func_233678_J__()}: whether the wolf is angry (Quark's foxhound growls with it). */
@Mixin(EntityWolf.class)
public abstract class MixinEntityWolf116 {

    public boolean func_233678_J__() {
        return ((EntityWolf) (Object) this).isAngry();
    }
}
