package com.michaelsebero.portium.mods107.adapter;

import com.michaelsebero.portium.mods107.shim.EntityShims107;
import com.michaelsebero.portium.mods107.shim.LegacyAI107;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

/**
 * Template (see TraitCopy107) for a 1.7.10 mod's creatures: what changed in EntityCreature, as in {@link Entity107}; and 1.7.10's
 * old AI (EntityCreature's {@code updateEntityActionState}, EntityMob's target and melee), for mobs without AI tasks.
 */
public abstract class EntityCreature107 extends EntityCreature implements com.michaelsebero.portium.mods107.api.LegacyCreature107 {

    public EntityCreature107(World world) {
        super(world);
    }

    /** {@code getBlockPathWeight(x, y, z)}. */
    public float func_70783_a(int x, int y, int z) {
        return super.getBlockPathWeight(new BlockPos(x, y, z));
    }

    @Override
    public float getBlockPathWeight(BlockPos pos) {
        return func_70783_a(pos.getX(), pos.getY(), pos.getZ());
    }

    private boolean portium$mob() {
        Object self = this;
        return self instanceof EntityMob;
    }

    /** {@code findPlayerToAttack()}: a hostile mob's is the nearest player it can hurt, in 16 blocks, that it can see. */
    @javax.annotation.Nullable
    protected Entity func_70782_k() {
        if (!portium$mob()) return null;
        EntityPlayer player = this.world.getNearestAttackablePlayer(this, 16.0D, 16.0D);
        return player != null && canEntityBeSeen(player) ? player : null;
    }

    /** {@code attackEntity(target, distance)}: a hostile mob's melee step (in reach, overlapping in height, every 20 ticks). */
    protected void func_70785_a(Entity target, float distance) {
        if (!portium$mob()) return;
        AxisAlignedBB own = getEntityBoundingBox();
        AxisAlignedBB its = target.getEntityBoundingBox();
        if (EntityShims107.extraInt(this) <= 0 && distance < 2.0F && its.maxY > own.minY && its.minY < own.maxY) {
            EntityShims107.setExtraInt(this, 20);
            attackEntityAsMob(target);
        }
    }

    /** {@code isMovementCeased()}. */
    protected boolean func_70780_i() {
        return false;
    }

    /** {@code updateWanderPath()}: the best of ten nearby spots by path weight. */
    protected void func_70779_j() {
        boolean found = false;
        int bestX = 0, bestY = 0, bestZ = 0;
        float best = -99999.0F;
        for (int i = 0; i < 10; ++i) {
            int x = MathHelper.floor(this.posX + this.rand.nextInt(13) - 6.0D);
            int y = MathHelper.floor(this.posY + this.rand.nextInt(7) - 3.0D);
            int z = MathHelper.floor(this.posZ + this.rand.nextInt(13) - 6.0D);
            float weight = getBlockPathWeight(new BlockPos(x, y, z));
            if (weight > best) {
                best = weight;
                bestX = x;
                bestY = y;
                bestZ = z;
                found = true;
            }
        }
        if (found) getNavigator().tryMoveToXYZ(bestX, bestY, bestZ, 1.0D);
    }

    /** 1.7.10's EntityCreature.updateEntityActionState, with 1.12's navigator following the path. */
    @Override
    public void portium$legacyAI() {
        boolean ceased = func_70780_i();
        Entity target = EntityShims107.target(this);
        if (target == null) {
            target = func_70782_k();
            EntityShims107.setTarget(this, target);
            if (target != null) getNavigator().tryMoveToEntityLiving(target, 1.0D);
        } else if (target.isEntityAlive()) {
            if (canEntityBeSeen(target)) func_70785_a(target, target.getDistance(this));
        } else {
            EntityShims107.setTarget(this, null);
        }
        target = EntityShims107.target(this);
        if (target instanceof EntityPlayer && (((EntityPlayer) target).isCreative() || ((EntityPlayer) target).isSpectator())) {
            target = null;
            EntityShims107.setTarget(this, null);
        }
        if (!ceased && target != null && (getNavigator().noPath() || this.rand.nextInt(20) == 0)) {
            getNavigator().tryMoveToEntityLiving(target, 1.0D);
        } else if (!ceased && (getNavigator().noPath() && this.rand.nextInt(180) == 0 || this.rand.nextInt(120) == 0) && getIdleTime() < 100) {
            func_70779_j();
        }
        if (target != null) getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
    }

    /** EntityMob's 1.7.10 retaliation: an old-AI mob goes for whatever hurt it. */
    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (!super.attackEntityFrom(source, amount)) return false;
        Entity attacker = source.getTrueSource();
        if (!this.world.isRemote && portium$mob() && attacker != null && attacker != this && !isRidingOrBeingRiddenBy(attacker)
                && LegacyAI107.oldAi(this)) {
            EntityShims107.setTarget(this, attacker);
        }
        return true;
    }

    /** {@code isWithinHomeDistance(x, y, z)}. */
    public boolean func_110176_b(int x, int y, int z) {
        return super.isWithinHomeDistanceFromPosition(new BlockPos(x, y, z));
    }

    @Override
    public boolean isWithinHomeDistanceFromPosition(BlockPos pos) {
        return func_110176_b(pos.getX(), pos.getY(), pos.getZ());
    }
}
