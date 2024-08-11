package com.michaelsebero.portium.entity.ai;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;

/**
 * 1.17's FollowTemptation for any navigator (1.12's EntityAITempt wants a ground navigator): follows the nearest player
 * within 10 blocks holding the item, stops 2.5 blocks short, and rests 100 ticks after.
 */
public class TemptGoal extends EntityAIBase {

    private final EntityLiving mob;
    private final double speed;
    private final Item item;
    private EntityPlayer player;
    private int cooldown;

    public TemptGoal(EntityLiving mob, double speed, Item item) {
        this.mob = mob;
        this.speed = speed;
        this.item = item;
        this.setMutexBits(3);
    }

    private boolean tempting(EntityPlayer player) {
        return !player.isSpectator() && (player.getHeldItemMainhand().getItem() == this.item || player.getHeldItemOffhand().getItem() == this.item);
    }

    public boolean isRunning() {
        return this.player != null;
    }

    @Override
    public boolean shouldExecute() {
        if (this.cooldown > 0) {
            this.cooldown--;
            return false;
        }
        EntityPlayer nearest = this.mob.world.getClosestPlayerToEntity(this.mob, 10.0D);
        this.player = nearest != null && this.tempting(nearest) ? nearest : null;
        return this.player != null;
    }

    @Override
    public boolean shouldContinueExecuting() {
        return this.player != null && this.player.isEntityAlive() && this.tempting(this.player) && this.mob.getDistanceSq(this.player) < 100.0D;
    }

    @Override
    public void updateTask() {
        this.mob.getLookHelper().setLookPositionWithEntity(this.player, this.mob.getHorizontalFaceSpeed() + 20, this.mob.getVerticalFaceSpeed());
        if (this.mob.getDistanceSq(this.player) < 6.25D) {
            this.mob.getNavigator().clearPath();
        } else {
            this.mob.getNavigator().tryMoveToEntityLiving(this.player, this.speed);
        }
    }

    @Override
    public void resetTask() {
        this.player = null;
        this.cooldown = 100;
        this.mob.getNavigator().clearPath();
    }
}
