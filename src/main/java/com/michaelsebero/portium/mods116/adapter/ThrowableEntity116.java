package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.Srg;
import com.michaelsebero.portium.modern.mc.entity.EntityType;
import com.michaelsebero.portium.modern.mc.util.math.BlockRayTraceResult;
import com.michaelsebero.portium.modern.mc.util.math.EntityRayTraceResult;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

/**
 * What a 1.16 mod's thrown projectiles extend in place of 1.16's {@code ThrowableEntity} (Cataclysm's lava bomb): 1.12's
 * throwable, whose impact goes to 1.16's {@code onHit}, and from there to {@code onEntityHit} or {@code onBlockHit}, which
 * such mods override (and call on their super) instead of 1.12's {@code onImpact}.
 */
public abstract class ThrowableEntity116 extends net.minecraft.entity.projectile.EntityThrowable {

    public ThrowableEntity116(EntityType<?> type, World world) {
        super(world);
    }

    public ThrowableEntity116(EntityType<?> type, double x, double y, double z, World world) {
        super(world, x, y, z);
    }

    public ThrowableEntity116(EntityType<?> type, EntityLivingBase shooter, World world) {
        super(world, shooter);
    }

    public ThrowableEntity116(World world) {
        super(world);
    }

    /** 1.12's impact: 1.16's {@link #onHit}. */
    @Override
    protected void onImpact(RayTraceResult hit) {
        onHit(hit);
    }

    /** 1.16's {@code onHit(hit)}: on to {@link #onEntityHit} or {@link #onBlockHit} by what was hit. */
    @Srg("func_70227_a")
    protected void onHit(RayTraceResult hit) {
        if (hit.typeOfHit == RayTraceResult.Type.ENTITY && hit.entityHit != null) {
            onEntityHit(hit instanceof EntityRayTraceResult ? (EntityRayTraceResult) hit : new EntityRayTraceResult(hit.entityHit, hit.hitVec));
        } else if (hit.typeOfHit == RayTraceResult.Type.BLOCK) {
            onBlockHit(hit instanceof BlockRayTraceResult ? (BlockRayTraceResult) hit : BlockRayTraceResult.of(hit));
        }
    }

    /** 1.16's {@code canHitEntity(entity)}. */
    @Srg("func_230298_a_")
    protected boolean canHitEntity(Entity entity) {
        return !entity.isDead && entity.canBeCollidedWith() && entity != getThrower()
                && !(entity instanceof net.minecraft.entity.player.EntityPlayer && ((net.minecraft.entity.player.EntityPlayer) entity).isSpectator());
    }

    /** 1.16's {@code onEntityHit}: nothing of its own. */
    @Srg("func_213868_a")
    protected void onEntityHit(EntityRayTraceResult hit) {}

    /** 1.16's {@code onBlockHit}: nothing 1.12 has (1.16 tells the block it was hit). */
    @Srg("func_230299_a_")
    protected void onBlockHit(BlockRayTraceResult hit) {}

    /** 1.16's {@code shoot(shooter, pitch, yaw, roll, velocity, inaccuracy)}: thrown the way the shooter faces, with its motion added. */
    @Srg("func_234612_a_")
    public void shootFrom(Entity shooter, float pitch, float yaw, float roll, float velocity, float inaccuracy) {
        float radians = (float) Math.PI / 180.0F;
        float x = -net.minecraft.util.math.MathHelper.sin(yaw * radians) * net.minecraft.util.math.MathHelper.cos(pitch * radians);
        float y = -net.minecraft.util.math.MathHelper.sin((pitch + roll) * radians);
        float z = net.minecraft.util.math.MathHelper.cos(yaw * radians) * net.minecraft.util.math.MathHelper.cos(pitch * radians);
        shoot(x, y, z, velocity, inaccuracy);
        this.motionX += shooter.motionX;
        this.motionZ += shooter.motionZ;
        if (!shooter.onGround) this.motionY += shooter.motionY;
    }

    /** 1.16's {@code updateRotation()}: facing the way it moves, turned a fifth of the way each tick. */
    @Srg("func_234617_x_")
    protected void updateRotation() {
        float horizontal = net.minecraft.util.math.MathHelper.sqrt(this.motionX * this.motionX + this.motionZ * this.motionZ);
        this.rotationPitch = lerpRotation(this.prevRotationPitch, (float) (net.minecraft.util.math.MathHelper.atan2(this.motionY, horizontal) * (180.0D / Math.PI)));
        this.rotationYaw = lerpRotation(this.prevRotationYaw, (float) (net.minecraft.util.math.MathHelper.atan2(this.motionX, this.motionZ) * (180.0D / Math.PI)));
    }

    /** 1.16's {@code lerpRotation(from, to)}: a fifth of the way, the short way round. */
    @Srg("func_234614_e_")
    protected static float lerpRotation(float from, float to) {
        while (to - from < -180.0F) from -= 360.0F;
        while (to - from >= 180.0F) from += 360.0F;
        return from + 0.2F * (to - from);
    }
}
