package com.michaelsebero.portium.mixin.entity;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.ai.EntityLookHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** 1.16's look controller's target angles, which a 1.16 mob's own look controller calls on its super (Wither Storm's). */
@Mixin(EntityLookHelper.class)
public abstract class MixinEntityLookHelper116 {

    @Shadow @Final private EntityLiving entity;
    @Shadow private double posX;
    @Shadow private double posY;
    @Shadow private double posZ;

    /** 1.16's {@code getTargetPitch()}: the pitch from the mob's eyes to where it looks. */
    protected float func_220677_g() {
        double x = this.posX - this.entity.posX;
        double y = this.posY - (this.entity.posY + this.entity.getEyeHeight());
        double z = this.posZ - this.entity.posZ;
        return (float) -(Math.atan2(y, Math.sqrt(x * x + z * z)) * (180.0 / Math.PI));
    }

    /** 1.16's {@code getTargetYaw()}: the yaw from the mob to where it looks. */
    protected float func_220678_h() {
        double x = this.posX - this.entity.posX;
        double z = this.posZ - this.entity.posZ;
        return (float) (Math.atan2(z, x) * (180.0 / Math.PI)) - 90.0F;
    }
}
