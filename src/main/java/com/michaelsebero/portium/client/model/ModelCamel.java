package com.michaelsebero.portium.client.model;

import com.michaelsebero.portium.client.model.anim.AnimatedPart;
import com.michaelsebero.portium.client.model.anim.CamelAnimation;
import com.michaelsebero.portium.client.model.anim.KeyframeModel;
import com.michaelsebero.portium.entity.passive.EntityCamel;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** 1.20's camel model (CamelModel): saddle, bridle and reins shown as it's saddled and ridden; keyframe walking, sitting and dashing. */
@SideOnly(Side.CLIENT)
public class ModelCamel extends KeyframeModel {

    private final AnimatedPart head;
    private final AnimatedPart[] saddleParts;
    private final AnimatedPart reins;

    public ModelCamel() {
        super(128, 128);
        AnimatedPart root = part("root", null, 0.0F, 0.0F, 0.0F);
        AnimatedPart body = part("body", root, 0.0F, 4.0F, 9.5F).box(0, 25, -7.5F, -12.0F, -23.5F, 15, 12, 27);
        part("hump", body, 0.0F, -12.0F, -10.0F).box(74, 0, -4.5F, -5.0F, -5.5F, 9, 5, 11);
        part("tail", body, 0.0F, -9.0F, 3.5F).box(122, 0, -1.5F, 0.0F, 0.0F, 3, 14, 0);
        this.head = part("head", body, 0.0F, -3.0F, -19.5F).box(60, 24, -3.5F, -7.0F, -15.0F, 7, 8, 19).box(21, 0, -3.5F, -21.0F, -15.0F, 7, 14, 7)
                .box(50, 0, -2.5F, -21.0F, -21.0F, 5, 5, 6);
        part("left_ear", this.head, 3.0F, -21.0F, -9.5F).box(45, 0, -0.5F, 0.5F, -1.0F, 3, 1, 2);
        part("right_ear", this.head, -3.0F, -21.0F, -9.5F).box(67, 0, -2.5F, 0.5F, -1.0F, 3, 1, 2);
        part("left_hind_leg", root, 4.9F, 1.0F, 9.5F).box(58, 16, -2.5F, 2.0F, -2.5F, 5, 21, 5);
        part("right_hind_leg", root, -4.9F, 1.0F, 9.5F).box(94, 16, -2.5F, 2.0F, -2.5F, 5, 21, 5);
        part("left_front_leg", root, 4.9F, 1.0F, -10.5F).box(0, 0, -2.5F, 2.0F, -2.5F, 5, 21, 5);
        part("right_front_leg", root, -4.9F, 1.0F, -10.5F).box(0, 26, -2.5F, 2.0F, -2.5F, 5, 21, 5);
        AnimatedPart saddle = part("saddle", body, 0.0F, 0.0F, 0.0F).box(74, 64, -4.5F, -17.0F, -15.5F, 9, 5, 11, 0.1F)
                .box(92, 114, -3.5F, -20.0F, -15.5F, 7, 3, 11, 0.1F).box(0, 89, -7.5F, -12.0F, -23.5F, 15, 12, 27, 0.1F);
        this.reins = part("reins", this.head, 0.0F, 0.0F, 0.0F).box(98, 42, 3.51F, -18.0F, -17.0F, 0, 7, 15).box(84, 57, -3.5F, -18.0F, -2.0F, 7, 7, 0)
                .box(98, 42, -3.51F, -18.0F, -17.0F, 0, 7, 15);
        AnimatedPart bridle = part("bridle", this.head, 0.0F, 0.0F, 0.0F).box(60, 87, -3.5F, -7.0F, -15.0F, 7, 8, 19, 0.1F)
                .box(21, 64, -3.5F, -21.0F, -15.0F, 7, 14, 7, 0.1F).box(50, 64, -2.5F, -21.0F, -21.0F, 5, 5, 6, 0.1F).box(74, 70, 2.5F, -19.0F, -18.0F, 1, 2, 2);
        bridle.mirror = true;
        bridle.box(74, 70, -3.5F, -19.0F, -18.0F, 1, 2, 2);
        bridle.mirror = false;
        this.saddleParts = new AnimatedPart[] {saddle, bridle};
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale, Entity entity) {
        if (!(entity instanceof EntityCamel)) return;
        EntityCamel camel = (EntityCamel) entity;
        resetPoses();
        float yaw = MathHelper.clamp(netHeadYaw, -30.0F, 30.0F);
        float pitch = MathHelper.clamp(headPitch, -25.0F, 45.0F);
        if (camel.getJumpCooldown() > 0) {
            float partial = ageInTicks - camel.ticksExisted;
            pitch = MathHelper.clamp(pitch + 45.0F * (camel.getJumpCooldown() - partial) / 55.0F, -25.0F, 70.0F);
        }
        this.head.rotateAngleY = yaw * ((float) Math.PI / 180F);
        this.head.rotateAngleX = pitch * ((float) Math.PI / 180F);
        boolean saddled = camel.isHorseSaddled();
        for (AnimatedPart part : this.saddleParts) part.showModel = saddled;
        this.reins.showModel = saddled && camel.isBeingRidden();
        // 1.20's updateWalkAnimation: no walking while sitting or dashing.
        if (!camel.isCamelSitting() && !camel.isInPoseTransition() && !camel.dashAnimationState.isStarted()) {
            animateWalk(CamelAnimation.CAMEL_WALK, limbSwing, limbSwingAmount, 2.0F, 2.5F);
        }
        animate(camel.sitAnimationState, CamelAnimation.CAMEL_SIT, ageInTicks);
        animate(camel.sitPoseAnimationState, CamelAnimation.CAMEL_SIT_POSE, ageInTicks);
        animate(camel.sitUpAnimationState, CamelAnimation.CAMEL_STANDUP, ageInTicks);
        animate(camel.idleAnimationState, CamelAnimation.CAMEL_IDLE, ageInTicks);
        animate(camel.dashAnimationState, CamelAnimation.CAMEL_DASH, ageInTicks);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        if (this.isChild) {
            GlStateManager.pushMatrix();
            GlStateManager.scale(0.45F, 0.45F, 0.45F);
            GlStateManager.translate(0.0F, 1.834375F, 0.0F);
            this.root.render(scale);
            GlStateManager.popMatrix();
        } else {
            this.root.render(scale);
        }
    }
}
