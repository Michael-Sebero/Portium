package com.michaelsebero.portium.client.model;

import com.michaelsebero.portium.client.model.anim.AnimatedPart;
import com.michaelsebero.portium.client.model.anim.KeyframeAnimations;
import com.michaelsebero.portium.client.model.anim.KeyframeModel;
import com.michaelsebero.portium.client.model.anim.SnifferAnimation;
import com.michaelsebero.portium.client.model.anim.Vec3f;
import com.michaelsebero.portium.entity.passive.EntitySniffer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** 1.20's sniffer model (SnifferModel), animated by SnifferAnimation. */
@SideOnly(Side.CLIENT)
public class ModelSniffer extends KeyframeModel {

    private final AnimatedPart head;
    private final Vec3f cache = new Vec3f(0.0F, 0.0F, 0.0F);

    public ModelSniffer() {
        super(192, 192);
        AnimatedPart root = part("root", null, 0.0F, 5.0F, 0.0F);
        AnimatedPart bone = part("bone", root, 0.0F, 0.0F, 0.0F);
        AnimatedPart body = part("body", bone, 0.0F, 0.0F, 0.0F).box(62, 68, -12.5F, -14.0F, -20.0F, 25, 29, 40)
                .box(62, 0, -12.5F, -14.0F, -20.0F, 25, 24, 40, 0.5F).box(87, 68, -12.5F, 12.0F, -20.0F, 25, 0, 40);
        part("right_front_leg", bone, -7.5F, 10.0F, -15.0F).box(32, 87, -3.5F, -1.0F, -4.0F, 7, 10, 8);
        part("right_mid_leg", bone, -7.5F, 10.0F, 0.0F).box(32, 105, -3.5F, -1.0F, -4.0F, 7, 10, 8);
        part("right_hind_leg", bone, -7.5F, 10.0F, 15.0F).box(32, 123, -3.5F, -1.0F, -4.0F, 7, 10, 8);
        part("left_front_leg", bone, 7.5F, 10.0F, -15.0F).box(0, 87, -3.5F, -1.0F, -4.0F, 7, 10, 8);
        part("left_mid_leg", bone, 7.5F, 10.0F, 0.0F).box(0, 105, -3.5F, -1.0F, -4.0F, 7, 10, 8);
        part("left_hind_leg", bone, 7.5F, 10.0F, 15.0F).box(0, 123, -3.5F, -1.0F, -4.0F, 7, 10, 8);
        this.head = part("head", body, 0.0F, 6.5F, -19.48F).box(8, 15, -6.5F, -7.5F, -11.5F, 13, 18, 11).box(8, 4, -6.5F, 7.5F, -11.5F, 13, 0, 11);
        part("left_ear", this.head, 6.51F, -7.5F, -4.51F).box(2, 0, 0.0F, 0.0F, -3.0F, 1, 19, 7);
        part("right_ear", this.head, -6.51F, -7.5F, -4.51F).box(48, 0, -1.0F, 0.0F, -3.0F, 1, 19, 7);
        part("nose", this.head, 0.0F, -4.5F, -11.5F).box(10, 45, -6.5F, -2.0F, -9.0F, 13, 2, 9);
        part("lower_beak", this.head, 0.0F, 2.5F, -12.5F).box(10, 57, -6.5F, -7.0F, -8.0F, 13, 12, 9);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale, Entity entity) {
        if (!(entity instanceof EntitySniffer)) return;
        EntitySniffer sniffer = (EntitySniffer) entity;
        resetPoses();
        this.head.rotateAngleX = headPitch * ((float) Math.PI / 180F);
        this.head.rotateAngleY = netHeadYaw * ((float) Math.PI / 180F);
        if (sniffer.isSearching()) {
            animateWalk(SnifferAnimation.SNIFFER_SNIFF_SEARCH, limbSwing, limbSwingAmount, 9.0F, 100.0F);
        } else {
            animateWalk(SnifferAnimation.SNIFFER_WALK, limbSwing, limbSwingAmount, 9.0F, 100.0F);
        }
        animate(sniffer.diggingAnimationState, SnifferAnimation.SNIFFER_DIG, ageInTicks);
        animate(sniffer.sniffingAnimationState, SnifferAnimation.SNIFFER_LONGSNIFF, ageInTicks);
        animate(sniffer.risingAnimationState, SnifferAnimation.SNIFFER_STAND_UP, ageInTicks);
        animate(sniffer.feelingHappyAnimationState, SnifferAnimation.SNIFFER_HAPPY, ageInTicks);
        animate(sniffer.scentingAnimationState, SnifferAnimation.SNIFFER_SNIFFSNIFF, ageInTicks);
        if (this.isChild) KeyframeAnimations.animate(this, SnifferAnimation.BABY_TRANSFORM, 0L, 1.0F, this.cache);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        if (this.isChild) {
            // AgeableMob.getScale: half size.
            GlStateManager.pushMatrix();
            GlStateManager.scale(0.5F, 0.5F, 0.5F);
            GlStateManager.translate(0.0F, 1.5F, 0.0F);
            this.root.render(scale);
            GlStateManager.popMatrix();
        } else {
            this.root.render(scale);
        }
    }
}
