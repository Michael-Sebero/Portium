package com.michaelsebero.portium.client.model;

import java.util.Arrays;
import java.util.List;

import com.michaelsebero.portium.client.model.anim.AnimatedPart;
import com.michaelsebero.portium.client.model.anim.KeyframeModel;
import com.michaelsebero.portium.client.model.anim.WardenAnimation;
import com.michaelsebero.portium.entity.monster.EntityWarden;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** 1.19's WardenModel (128x128): its parts, walk, idle sway, tendrils and keyframe animations as 1.20.1 has them. */
@SideOnly(Side.CLIENT)
public class ModelWarden extends KeyframeModel {

    private final AnimatedPart body;
    private final AnimatedPart head;
    private final AnimatedPart rightTendril;
    private final AnimatedPart leftTendril;
    private final AnimatedPart leftLeg;
    private final AnimatedPart leftArm;
    private final AnimatedPart rightArm;
    private final AnimatedPart rightLeg;
    public final List<AnimatedPart> tendrilsLayerParts;
    public final List<AnimatedPart> heartLayerParts;
    public final List<AnimatedPart> bioluminescentLayerParts;
    public final List<AnimatedPart> pulsatingSpotsLayerParts;

    public ModelWarden() {
        super(128, 128);
        AnimatedPart root = this.part("root", null, 0.0F, 0.0F, 0.0F);
        AnimatedPart bone = this.part("bone", root, 0.0F, 24.0F, 0.0F);
        this.body = this.part("body", bone, 0.0F, -21.0F, 0.0F).box(0, 0, -9.0F, -13.0F, -4.0F, 18, 21, 11);
        this.part("right_ribcage", this.body, -7.0F, -2.0F, -4.0F).box(90, 11, -2.0F, -11.0F, -0.1F, 9, 21, 0);
        AnimatedPart leftRibcage = this.part("left_ribcage", this.body, 7.0F, -2.0F, -4.0F);
        leftRibcage.mirror = true;
        leftRibcage.box(90, 11, -7.0F, -11.0F, -0.1F, 9, 21, 0);
        leftRibcage.mirror = false;
        this.head = this.part("head", this.body, 0.0F, -13.0F, 0.0F).box(0, 32, -8.0F, -16.0F, -5.0F, 16, 16, 10);
        this.rightTendril = this.part("right_tendril", this.head, -8.0F, -12.0F, 0.0F).box(52, 32, -16.0F, -13.0F, 0.0F, 16, 16, 0);
        this.leftTendril = this.part("left_tendril", this.head, 8.0F, -12.0F, 0.0F).box(58, 0, 0.0F, -13.0F, 0.0F, 16, 16, 0);
        this.rightArm = this.part("right_arm", this.body, -13.0F, -13.0F, 1.0F).box(44, 50, -4.0F, 0.0F, -4.0F, 8, 28, 8);
        this.leftArm = this.part("left_arm", this.body, 13.0F, -13.0F, 1.0F).box(0, 58, -4.0F, 0.0F, -4.0F, 8, 28, 8);
        this.rightLeg = this.part("right_leg", bone, -5.9F, -13.0F, 0.0F).box(76, 48, -3.1F, 0.0F, -3.0F, 6, 13, 6);
        this.leftLeg = this.part("left_leg", bone, 5.9F, -13.0F, 0.0F).box(76, 76, -2.9F, 0.0F, -3.0F, 6, 13, 6);
        this.tendrilsLayerParts = Arrays.asList(this.leftTendril, this.rightTendril);
        this.heartLayerParts = Arrays.asList(this.body);
        this.bioluminescentLayerParts = Arrays.asList(this.head, this.leftArm, this.rightArm, this.leftLeg, this.rightLeg);
        this.pulsatingSpotsLayerParts = Arrays.asList(this.body, this.head, this.leftArm, this.rightArm, this.leftLeg, this.rightLeg);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale, Entity entity) {
        EntityWarden warden = (EntityWarden) entity;
        this.resetPoses();
        float partialTicks = ageInTicks - warden.ticksExisted;
        this.head.rotateAngleX = headPitch * ((float) Math.PI / 180F);
        this.head.rotateAngleY = netHeadYaw * ((float) Math.PI / 180F);
        this.animateWalk(limbSwing, limbSwingAmount);
        this.animateIdlePose(ageInTicks);
        float tendril = warden.getTendrilAnimation(partialTicks) * (float) (Math.cos(ageInTicks * 2.25D) * Math.PI * 0.1F);
        this.leftTendril.rotateAngleX = tendril;
        this.rightTendril.rotateAngleX = -tendril;
        this.animate(warden.attackAnimationState, WardenAnimation.WARDEN_ATTACK, ageInTicks);
        this.animate(warden.sonicBoomAnimationState, WardenAnimation.WARDEN_SONIC_BOOM, ageInTicks);
        this.animate(warden.diggingAnimationState, WardenAnimation.WARDEN_DIG, ageInTicks);
        this.animate(warden.emergeAnimationState, WardenAnimation.WARDEN_EMERGE, ageInTicks);
        this.animate(warden.roarAnimationState, WardenAnimation.WARDEN_ROAR, ageInTicks);
        this.animate(warden.sniffAnimationState, WardenAnimation.WARDEN_SNIFF, ageInTicks);
    }

    private void animateIdlePose(float ageInTicks) {
        float f = ageInTicks * 0.1F;
        float cos = MathHelper.cos(f);
        float sin = MathHelper.sin(f);
        this.head.rotateAngleZ += 0.06F * cos;
        this.head.rotateAngleX += 0.06F * sin;
        this.body.rotateAngleZ += 0.025F * sin;
        this.body.rotateAngleX += 0.025F * cos;
    }

    private void animateWalk(float limbSwing, float limbSwingAmount) {
        float f = Math.min(0.5F, 3.0F * limbSwingAmount);
        float f1 = limbSwing * 0.8662F;
        float f2 = MathHelper.cos(f1);
        float f3 = MathHelper.sin(f1);
        float f4 = Math.min(0.35F, f);
        this.head.rotateAngleZ += 0.3F * f3 * f;
        this.head.rotateAngleX += 1.2F * MathHelper.cos(f1 + ((float) Math.PI / 2F)) * f4;
        this.body.rotateAngleZ = 0.1F * f3 * f;
        this.body.rotateAngleX = 1.0F * f2 * f4;
        this.leftLeg.rotateAngleX = 1.0F * f2 * f;
        this.rightLeg.rotateAngleX = 1.0F * MathHelper.cos(f1 + (float) Math.PI) * f;
        this.leftArm.rotateAngleX = -(0.8F * f2 * f);
        this.leftArm.rotateAngleZ = 0.0F;
        this.rightArm.rotateAngleX = -(0.8F * f3 * f);
        this.rightArm.rotateAngleZ = 0.0F;
        this.leftArm.rotateAngleY = 0.0F;
        this.leftArm.rotationPointZ = 1.0F;
        this.leftArm.rotationPointX = 13.0F;
        this.leftArm.rotationPointY = -13.0F;
        this.rightArm.rotateAngleY = 0.0F;
        this.rightArm.rotationPointZ = 1.0F;
        this.rightArm.rotationPointX = -13.0F;
        this.rightArm.rotationPointY = -13.0F;
    }
}
