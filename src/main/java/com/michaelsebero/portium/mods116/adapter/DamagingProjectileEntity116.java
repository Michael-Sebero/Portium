package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.Srg;
import com.michaelsebero.portium.modern.mc.entity.EntityType;
import com.michaelsebero.portium.modern.mc.util.math.BlockRayTraceResult;
import com.michaelsebero.portium.modern.mc.util.math.EntityRayTraceResult;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

/**
 * What a 1.16 mod's fireball-like projectiles extend in place of 1.16's {@code DamagingProjectileEntity} (Create's
 * potato cannon shots): 1.12's fireball, whose impact goes on to 1.16's {@code onEntityHit} and
 * {@code onBlockHit}, which such mods override instead.
 */
public abstract class DamagingProjectileEntity116 extends net.minecraft.entity.projectile.EntityFireball {

    public DamagingProjectileEntity116(EntityType<?> type, World world) {
        super(world);
    }

    public DamagingProjectileEntity116(EntityType<?> type, double x, double y, double z, double accelX, double accelY, double accelZ, World world) {
        super(world, x, y, z, accelX, accelY, accelZ);
    }

    public DamagingProjectileEntity116(EntityType<?> type, EntityLivingBase shooter, double accelX, double accelY, double accelZ, World world) {
        super(world, shooter, accelX, accelY, accelZ);
    }

    public DamagingProjectileEntity116(World world) {
        super(world);
    }

    /**
     * 1.16's {@code onImpact(hit)}: on to {@link #onEntityHit} or {@link #onBlockHit} by what was hit, as 1.16's
     * projectiles do (1.16 mods override either, or this).
     */
    @Override
    protected void onImpact(RayTraceResult hit) {
        if (hit.typeOfHit == RayTraceResult.Type.ENTITY && hit.entityHit != null) {
            onEntityHit(hit instanceof EntityRayTraceResult ? (EntityRayTraceResult) hit : new EntityRayTraceResult(hit.entityHit, hit.hitVec));
        } else if (hit.typeOfHit == RayTraceResult.Type.BLOCK) {
            onBlockHit(hit instanceof BlockRayTraceResult ? (BlockRayTraceResult) hit : BlockRayTraceResult.of(hit));
        }
    }

    /** 1.16's {@code canHitEntity(entity)}: what 1.16 projectiles pass through otherwise (1.12 asks its own way). */
    @Srg("func_230298_a_")
    protected boolean canHitEntity(Entity entity) {
        return !entity.isDead && entity.canBeCollidedWith() && !(entity instanceof net.minecraft.entity.player.EntityPlayer
                && ((net.minecraft.entity.player.EntityPlayer) entity).isSpectator());
    }

    /** 1.16's {@code lerpRotation(from, to)}: a fifth of the way, the short way round. */
    @Srg("func_234614_e_")
    protected static float lerpRotation(float from, float to) {
        while (to - from < -180.0F) from -= 360.0F;
        while (to - from >= 180.0F) from += 360.0F;
        return from + 0.2F * (to - from);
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
        shoot((double) x, (double) y, (double) z, velocity, inaccuracy);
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

    /** 1.16's {@code shoot(x, y, z, velocity, inaccuracy)} (1.12's fireball has no such method): along the direction, spread by the inaccuracy. */
    @Srg("func_70186_c")
    public void shoot(double x, double y, double z, float velocity, float inaccuracy) {
        net.minecraft.util.math.Vec3d direction = new net.minecraft.util.math.Vec3d(x, y, z).normalize().add(
                this.rand.nextGaussian() * 0.0075D * inaccuracy, this.rand.nextGaussian() * 0.0075D * inaccuracy, this.rand.nextGaussian() * 0.0075D * inaccuracy)
                .scale(velocity);
        this.motionX = direction.x;
        this.motionY = direction.y;
        this.motionZ = direction.z;
        float flat = net.minecraft.util.math.MathHelper.sqrt(direction.x * direction.x + direction.z * direction.z);
        this.rotationYaw = (float) (net.minecraft.util.math.MathHelper.atan2(direction.x, direction.z) * (180.0D / Math.PI));
        this.rotationPitch = (float) (net.minecraft.util.math.MathHelper.atan2(direction.y, flat) * (180.0D / Math.PI));
        this.prevRotationYaw = this.rotationYaw;
        this.prevRotationPitch = this.rotationPitch;
    }
}
