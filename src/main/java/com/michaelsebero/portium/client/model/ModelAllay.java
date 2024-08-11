package com.michaelsebero.portium.client.model;

import com.michaelsebero.portium.client.model.anim.AnimatedPart;
import com.michaelsebero.portium.client.model.anim.KeyframeModel;
import com.michaelsebero.portium.entity.passive.EntityAllay;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** 1.19's allay model (AllayModel): bobbing, wings, arms raised while holding, spinning dance. */
@SideOnly(Side.CLIENT)
public class ModelAllay extends KeyframeModel {

    private final AnimatedPart head, body, rightArm, leftArm, rightWing, leftWing;

    public ModelAllay() {
        super(32, 32);
        AnimatedPart root = part("root", null, 0.0F, 23.5F, 0.0F);
        this.head = part("head", root, 0.0F, -3.99F, 0.0F).box(0, 0, -2.5F, -5.0F, -2.5F, 5, 5, 5);
        this.body = part("body", root, 0.0F, -4.0F, 0.0F).box(0, 10, -1.5F, 0.0F, -1.0F, 3, 4, 2).box(0, 16, -1.5F, 0.0F, -1.0F, 3, 5, 2, -0.2F);
        this.rightArm = part("right_arm", this.body, -1.75F, 0.5F, 0.0F).box(23, 0, -0.75F, -0.5F, -1.0F, 1, 4, 2, -0.01F);
        this.leftArm = part("left_arm", this.body, 1.75F, 0.5F, 0.0F).box(23, 6, -0.25F, -0.5F, -1.0F, 1, 4, 2, -0.01F);
        this.rightWing = part("right_wing", this.body, -0.5F, 0.0F, 0.6F).box(16, 14, 0.0F, 1.0F, 0.0F, 0, 5, 8);
        this.leftWing = part("left_wing", this.body, 0.5F, 0.0F, 0.6F).box(16, 14, 0.0F, 1.0F, 0.0F, 0, 5, 8);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale, Entity entity) {
        if (!(entity instanceof EntityAllay)) return;
        EntityAllay allay = (EntityAllay) entity;
        resetPoses();
        final float deg = (float) Math.PI / 180F;
        float flap = ageInTicks * 20.0F * deg + limbSwing;
        float wing = MathHelper.cos(flap) * (float) Math.PI * 0.15F + limbSwingAmount;
        float partial = ageInTicks - allay.ticksExisted;
        float bob = ageInTicks * 9.0F * deg;
        float moving = Math.min(limbSwingAmount / 0.3F, 1.0F);
        float still = 1.0F - moving;
        float holding = allay.getHoldingItemAnimationProgress(partial);
        if (allay.isDancing()) {
            float dance = ageInTicks * 8.0F * deg + limbSwingAmount;
            float sway = MathHelper.cos(dance) * 16.0F * deg;
            float spin = allay.getSpinningProgress(partial);
            float headRoll = MathHelper.cos(dance) * 14.0F * deg;
            float headYaw = MathHelper.cos(dance) * 30.0F * deg;
            if (allay.isSpinning()) this.root.rotateAngleY = 12.566371F * spin;
            this.root.rotateAngleZ = sway * (1.0F - spin);
            this.head.rotateAngleY = headYaw * (1.0F - spin);
            this.head.rotateAngleZ = headRoll * (1.0F - spin);
        } else {
            this.head.rotateAngleX = headPitch * deg;
            this.head.rotateAngleY = netHeadYaw * deg;
        }
        this.rightWing.rotateAngleX = 0.43633232F * (1.0F - moving);
        this.rightWing.rotateAngleY = -(float) Math.PI / 4F + wing;
        this.leftWing.rotateAngleX = 0.43633232F * (1.0F - moving);
        this.leftWing.rotateAngleY = (float) Math.PI / 4F - wing;
        this.body.rotateAngleX = moving * (float) Math.PI / 4F;
        float armX = holding * (-(float) Math.PI / 3F + (-1.134464F + (float) Math.PI / 3F) * moving);
        this.root.rotationPointY += (float) Math.cos(bob) * 0.25F * still;
        this.rightArm.rotateAngleX = armX;
        this.leftArm.rotateAngleX = armX;
        float idle = still * (1.0F - holding);
        float armZ = 0.43633232F - MathHelper.cos(bob + (float) Math.PI * 1.5F) * (float) Math.PI * 0.075F * idle;
        this.leftArm.rotateAngleZ = -armZ;
        this.rightArm.rotateAngleZ = armZ;
        this.rightArm.rotateAngleY = 0.27925268F * holding;
        this.leftArm.rotateAngleY = -0.27925268F * holding;
    }

    /** AllayModel.translateToHand: where the held item sits. */
    public void translateToHand(float scale) {
        this.root.postRender(scale);
        this.body.postRender(scale);
        GlStateManager.translate(0.0F, 0.0625F, 0.1875F);
        GlStateManager.rotate(this.rightArm.rotateAngleX * (180F / (float) Math.PI), 1.0F, 0.0F, 0.0F);
        GlStateManager.scale(0.7F, 0.7F, 0.7F);
        GlStateManager.translate(0.0625F, 0.0F, 0.0F);
    }
}
