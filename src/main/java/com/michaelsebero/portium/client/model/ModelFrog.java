package com.michaelsebero.portium.client.model;

import com.michaelsebero.portium.client.model.anim.AnimatedPart;
import com.michaelsebero.portium.client.model.anim.FrogAnimation;
import com.michaelsebero.portium.client.model.anim.KeyframeModel;
import com.michaelsebero.portium.entity.passive.EntityFrog;
import net.minecraft.entity.Entity;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** 1.19's frog model (FrogModel): jumping, croaking, tongue, walking and swimming by keyframe animations. */
@SideOnly(Side.CLIENT)
public class ModelFrog extends KeyframeModel {

    private final AnimatedPart croakingBody;

    public ModelFrog() {
        super(48, 48);
        AnimatedPart root = this.part("root", null, 0.0F, 24.0F, 0.0F);
        AnimatedPart body = this.part("body", root, 0.0F, -2.0F, 4.0F)
                .box(3, 1, -3.5F, -2.0F, -8.0F, 7, 3, 9).box(23, 22, -3.5F, -1.0F, -8.0F, 7, 0, 9);
        AnimatedPart head = this.part("head", body, 0.0F, -2.0F, -1.0F)
                .box(23, 13, -3.5F, -1.0F, -7.0F, 7, 0, 9).box(0, 13, -3.5F, -2.0F, -7.0F, 7, 3, 9);
        AnimatedPart eyes = this.part("eyes", head, -0.5F, 0.0F, 2.0F);
        this.part("right_eye", eyes, -1.5F, -3.0F, -6.5F).box(0, 0, -1.5F, -1.0F, -1.5F, 3, 2, 3);
        this.part("left_eye", eyes, 2.5F, -3.0F, -6.5F).box(0, 5, -1.5F, -1.0F, -1.5F, 3, 2, 3);
        this.croakingBody = this.part("croaking_body", body, 0.0F, -1.0F, -5.0F).box(26, 5, -3.5F, -0.1F, -2.9F, 7, 2, 3, -0.1F);
        this.part("tongue", body, 0.0F, -1.01F, 1.0F).box(17, 13, -2.0F, 0.0F, -7.1F, 4, 0, 7);
        AnimatedPart leftArm = this.part("left_arm", body, 4.0F, -1.0F, -6.5F).box(0, 32, -1.0F, 0.0F, -1.0F, 2, 3, 3);
        this.part("left_hand", leftArm, 0.0F, 3.0F, -1.0F).box(18, 40, -4.0F, 0.01F, -4.0F, 8, 0, 8);
        AnimatedPart rightArm = this.part("right_arm", body, -4.0F, -1.0F, -6.5F).box(0, 38, -1.0F, 0.0F, -1.0F, 2, 3, 3);
        this.part("right_hand", rightArm, 0.0F, 3.0F, 0.0F).box(2, 40, -4.0F, 0.01F, -5.0F, 8, 0, 8);
        AnimatedPart leftLeg = this.part("left_leg", root, 3.5F, -3.0F, 4.0F).box(14, 25, -1.0F, 0.0F, -2.0F, 3, 3, 4);
        this.part("left_foot", leftLeg, 2.0F, 3.0F, 0.0F).box(2, 32, -4.0F, 0.01F, -4.0F, 8, 0, 8);
        AnimatedPart rightLeg = this.part("right_leg", root, -3.5F, -3.0F, 4.0F).box(0, 25, -2.0F, 0.0F, -2.0F, 3, 3, 4);
        this.part("right_foot", rightLeg, -2.0F, 3.0F, 0.0F).box(18, 32, -4.0F, 0.01F, -4.0F, 8, 0, 8);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale, Entity entity) {
        if (!(entity instanceof EntityFrog)) return;
        EntityFrog frog = (EntityFrog) entity;
        this.resetPoses();
        this.animate(frog.jumpAnimationState, FrogAnimation.FROG_JUMP, ageInTicks);
        this.animate(frog.croakAnimationState, FrogAnimation.FROG_CROAK, ageInTicks);
        this.animate(frog.tongueAnimationState, FrogAnimation.FROG_TONGUE, ageInTicks);
        if (frog.isInWater()) {
            this.animateWalk(FrogAnimation.FROG_SWIM, limbSwing, limbSwingAmount, 1.0F, 2.5F);
        } else {
            this.animateWalk(FrogAnimation.FROG_WALK, limbSwing, limbSwingAmount, 1.5F, 2.5F);
        }
        this.animate(frog.swimIdleAnimationState, FrogAnimation.FROG_IDLE_WATER, ageInTicks);
        this.croakingBody.showModel = frog.croakAnimationState.isStarted();
    }
}
