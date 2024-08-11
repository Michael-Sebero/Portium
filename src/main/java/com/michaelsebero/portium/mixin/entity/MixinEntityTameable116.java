package com.michaelsebero.portium.mixin.entity;

import net.minecraft.entity.passive.EntityTameable;
import org.spongepowered.asm.mixin.Mixin;

/** 1.16's names for whether a tameable animal sits and for making it sit (a 1.16 mod's pet calls them on itself). */
@Mixin(EntityTameable.class)
public abstract class MixinEntityTameable116 {

    public boolean func_233684_eK_() {
        return ((EntityTameable) (Object) this).isSitting();
    }

    public void func_233687_w_(boolean sitting) {
        ((EntityTameable) (Object) this).setSitting(sitting);
    }
}
