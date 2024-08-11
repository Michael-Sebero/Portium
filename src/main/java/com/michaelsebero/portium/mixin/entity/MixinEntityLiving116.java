package com.michaelsebero.portium.mixin.entity;

import net.minecraft.entity.EntityLiving;
import org.spongepowered.asm.mixin.Mixin;

/** 1.16's {@code MobEntity} methods 1.12's has no form of, which 1.16 mods' mobs call on their super (Wither Storm's). */
@Mixin(EntityLiving.class)
public abstract class MixinEntityLiving116 {

    /** 1.16's {@code updateMovementGoalFlags()}: 1.12's goals have no flags switched by riding, so nothing to do. */
    public void func_213385_F() {}

    /** 1.16's {@code isInDaylight()}: whether a sun-burning mob should catch fire this tick, as 1.12's zombies ask it. */
    public boolean func_204609_dp() {
        EntityLiving mob = (EntityLiving) (Object) this;
        if (!mob.world.isDaytime() || mob.world.isRemote) return false;
        float brightness = mob.getBrightness();
        net.minecraft.util.math.BlockPos pos = mob.getRidingEntity() instanceof net.minecraft.entity.item.EntityBoat
                ? new net.minecraft.util.math.BlockPos(mob.posX, Math.round(mob.posY), mob.posZ).up()
                : new net.minecraft.util.math.BlockPos(mob.posX, Math.round(mob.posY), mob.posZ);
        return brightness > 0.5F && mob.getRNG().nextFloat() * 30.0F < (brightness - 0.4F) * 2.0F && !mob.isWet() && mob.world.canSeeSky(pos);
    }
}
