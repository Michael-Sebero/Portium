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
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundEvent;

/**
 * What a 1.16 mod's arrows extend in place of 1.16's {@code AbstractArrowEntity} (Create's and Ars Nouveau's projectiles): 1.12's, whose one hit
 * handler ({@code onHit}) goes through 1.16's {@code onImpact}, {@code onEntityHit} and {@code onBlockHit},
 * which a mod overrides; what they do unless overridden is 1.12's arrow hit (damage, or sticking in the block).
 */
public abstract class AbstractArrowEntity116 extends net.minecraft.entity.projectile.EntityArrow {

    private SoundEvent hitSound116 = SoundEvents.ENTITY_ARROW_HIT;

    public AbstractArrowEntity116(EntityType<?> type, World world) {
        super(world);
    }

    public AbstractArrowEntity116(EntityType<?> type, double x, double y, double z, World world) {
        super(world, x, y, z);
    }

    public AbstractArrowEntity116(EntityType<?> type, EntityLivingBase shooter, World world) {
        super(world, shooter);
    }

    public AbstractArrowEntity116(World world) {
        super(world);
    }

    public AbstractArrowEntity116(World world, double x, double y, double z) {
        super(world, x, y, z);
    }

    public AbstractArrowEntity116(World world, EntityLivingBase shooter) {
        super(world, shooter);
    }

    /** 1.12's hit, which 1.12's arrow update calls: 1.16's impact. */
    @Override
    protected void onHit(RayTraceResult hit) {
        onImpact116(hit);
    }

    /**
     * 1.16's {@code onImpact(hit)}: on to {@link #onEntityHit} or {@link #onBlockHit} by what was hit, as 1.16's
     * projectiles do (1.16 mods override either, or this).
     */
    @Srg("func_70227_a")
    protected void onImpact116(RayTraceResult hit) {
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

    /** 1.16's {@code onEntityHit}: 1.12's arrow hitting the entity. */
    @Srg("func_213868_a")
    protected void onEntityHit(EntityRayTraceResult hit) {
        super.onHit(hit);
    }

    /** 1.16's {@code onBlockHit}: 1.12's arrow sticking in the block. */
    @Srg("func_230299_a_")
    protected void onBlockHit(BlockRayTraceResult hit) {
        super.onHit(hit);
    }

    /** 1.16's {@code getHitEntitySound()} (1.12 plays its arrow's own). */
    @Srg("func_213867_k")
    protected SoundEvent getHitEntitySound() {
        return SoundEvents.ENTITY_ARROW_HIT;
    }

    @Srg("func_203050_i")
    protected final SoundEvent getHitGroundSound() {
        return this.hitSound116;
    }

    @Srg("func_213869_a")
    public void setHitSound(SoundEvent sound) {
        this.hitSound116 = sound;
    }

    /** 1.16's {@code getWaterDrag()}: 1.12's arrows slow so in water. */
    @Srg("func_203044_p")
    protected float getWaterDrag() {
        return 0.6F;
    }

    @Srg("func_203047_q")
    public boolean getNoClip() {
        return this.noClip;
    }

    @Srg("func_203045_n")
    public void setNoClip(boolean noClip) {
        this.noClip = noClip;
    }

    /** 1.16's {@code shoot(shooter, pitch, yaw, roll, velocity, inaccuracy)}: 1.12's arrow does the same. */
    @Srg("func_234612_a_")
    public void shootFrom(Entity shooter, float pitch, float yaw, float roll, float velocity, float inaccuracy) {
        shoot(shooter, pitch, yaw, roll, velocity, inaccuracy);
    }
}
