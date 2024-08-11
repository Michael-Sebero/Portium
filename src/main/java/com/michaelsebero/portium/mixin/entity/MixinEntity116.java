package com.michaelsebero.portium.mixin.entity;

import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

/** 1.16's {@code Entity} position methods 1.12's has no form of, which 1.16 mods' entities call on themselves (Wither Storm's). */
@Mixin(Entity.class)
public abstract class MixinEntity116 {

    /** 1.16's {@code forceSetPosition(x, y, z)}: the position, its previous and last-tick positions too, and the box. */
    public void func_226286_f_(double x, double y, double z) {
        Entity entity = (Entity) (Object) this;
        entity.setPosition(x, y, z);
        entity.prevPosX = entity.lastTickPosX = x;
        entity.prevPosY = entity.lastTickPosY = y;
        entity.prevPosZ = entity.lastTickPosZ = z;
    }

    /** 1.16's {@code recenterBoundingBox()}: the box put back around the entity's position. */
    public void func_226264_Z_() {
        Entity entity = (Entity) (Object) this;
        entity.setPosition(entity.posX, entity.posY, entity.posZ);
    }
}
