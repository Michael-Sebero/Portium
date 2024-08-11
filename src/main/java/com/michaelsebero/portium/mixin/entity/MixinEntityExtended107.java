package com.michaelsebero.portium.mixin.entity;

import com.michaelsebero.portium.mods107.shim.EntityShims107;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge 1.7.10 saved and loaded each of an entity's extended properties (1.7.10 mods' data on it: Ars Magica 2's mana,
 * Witchery's curses) with the entity's own data; 1.12 has no such properties, so Portium does (EntityShims107).
 */
@Mixin(Entity.class)
public abstract class MixinEntityExtended107 {

    @Inject(method = "writeToNBT", at = @At("RETURN"))
    private void portium$saveExtended107(NBTTagCompound compound, CallbackInfoReturnable<NBTTagCompound> cir) {
        EntityShims107.saveExtended((Entity) (Object) this, compound);
    }

    @Inject(method = "readFromNBT", at = @At("RETURN"))
    private void portium$loadExtended107(NBTTagCompound compound, CallbackInfo ci) {
        EntityShims107.loadExtended((Entity) (Object) this, compound);
    }
}
