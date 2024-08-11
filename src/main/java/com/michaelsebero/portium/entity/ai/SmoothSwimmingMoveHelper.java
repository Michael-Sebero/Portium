package com.michaelsebero.portium.entity.ai;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.math.MathHelper;

/**
 * 1.17's SmoothSwimmingMoveControl: in water it swims straight at its target, pitching towards it (at most
 * {@code maxTurnX} degrees), at {@code inWater} of its speed; on land it walks at {@code outsideWater} of its speed,
 * slower while turning sharply. With gravity, it floats up a little in water.
 */
public class SmoothSwimmingMoveHelper extends EntityMoveHelper {

    private final int maxTurnX;
    private final int maxTurnY;
    private final float inWater;
    private final float outsideWater;
    private final boolean applyGravity;

    public SmoothSwimmingMoveHelper(EntityLiving mob, int maxTurnX, int maxTurnY, float inWater, float outsideWater, boolean applyGravity) {
        super(mob);
        this.maxTurnX = maxTurnX;
        this.maxTurnY = maxTurnY;
        this.inWater = inWater;
        this.outsideWater = outsideWater;
        this.applyGravity = applyGravity;
    }

    @Override
    public void onUpdateMoveHelper() {
        if (this.applyGravity && this.entity.isInWater()) this.entity.motionY += 0.005D;
        if (this.action != Action.MOVE_TO || this.entity.getNavigator().noPath()) {
            this.entity.setAIMoveSpeed(0.0F);
            this.entity.setMoveStrafing(0.0F);
            this.entity.setMoveVertical(0.0F);
            this.entity.setMoveForward(0.0F);
            return;
        }
        double dx = this.posX - this.entity.posX;
        double dy = this.posY - this.entity.posY;
        double dz = this.posZ - this.entity.posZ;
        if (dx * dx + dy * dy + dz * dz < 2.5000003E-7D) {
            this.entity.setMoveForward(0.0F);
            return;
        }
        float yaw = (float) (MathHelper.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        this.entity.rotationYaw = this.limitAngle(this.entity.rotationYaw, yaw, (float) this.maxTurnY);
        this.entity.renderYawOffset = this.entity.rotationYaw;
        this.entity.rotationYawHead = this.entity.rotationYaw;
        float speed = (float) (this.speed * this.entity.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue());
        if (this.entity.isInWater()) {
            this.entity.setAIMoveSpeed(speed * this.inWater);
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            if (Math.abs(dy) > 1.0E-5D || Math.abs(horizontal) > 1.0E-5D) {
                float pitch = -(float) (MathHelper.atan2(dy, horizontal) * (180.0D / Math.PI));
                pitch = MathHelper.clamp(MathHelper.wrapDegrees(pitch), (float) -this.maxTurnX, (float) this.maxTurnX);
                this.entity.rotationPitch = this.limitAngle(this.entity.rotationPitch, pitch, 5.0F);
            }
            float cos = MathHelper.cos(this.entity.rotationPitch * ((float) Math.PI / 180.0F));
            float sin = MathHelper.sin(this.entity.rotationPitch * ((float) Math.PI / 180.0F));
            this.entity.moveForward = cos * speed;
            this.entity.moveVertical = -sin * speed;
        } else {
            float turn = Math.abs(MathHelper.wrapDegrees(this.entity.rotationYaw - yaw));
            float factor = 1.0F - MathHelper.clamp((turn - 10.0F) / 50.0F, 0.0F, 1.0F);
            this.entity.setAIMoveSpeed(speed * this.outsideWater * factor);
        }
    }
}
