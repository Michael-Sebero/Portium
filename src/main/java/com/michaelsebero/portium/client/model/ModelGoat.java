package com.michaelsebero.portium.client.model;

import com.michaelsebero.portium.entity.passive.EntityGoat;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;

/** 1.17's goat model (GoatModel on QuadrupedModel(true, 19, 1, 2.5, 2, 24)): horns hidden on kids, the head lowered to ram. */
public class ModelGoat extends ModelBase {

    private final ModelRenderer head;
    private final ModelRenderer leftHorn;
    private final ModelRenderer rightHorn;
    private final ModelRenderer body;
    private final ModelRenderer leftHindLeg;
    private final ModelRenderer rightHindLeg;
    private final ModelRenderer leftFrontLeg;
    private final ModelRenderer rightFrontLeg;

    public ModelGoat() {
        this.textureWidth = 64;
        this.textureHeight = 64;
        this.head = new ModelRenderer(this);
        this.head.setRotationPoint(1.0F, 14.0F, 0.0F);
        this.head.setTextureOffset(2, 61).addBox(-6.0F, -11.0F, -10.0F, 3, 2, 1);
        // 1.17's builder stays mirrored after the left ear, so the goatee is mirrored too.
        this.head.mirror = true;
        this.head.setTextureOffset(2, 61).addBox(2.0F, -11.0F, -10.0F, 3, 2, 1);
        this.head.setTextureOffset(23, 52).addBox(-0.5F, -3.0F, -14.0F, 0, 7, 5);
        this.head.mirror = false;
        this.leftHorn = new ModelRenderer(this, 12, 55);
        this.leftHorn.addBox(-0.01F, -16.0F, -10.0F, 2, 7, 2);
        this.head.addChild(this.leftHorn);
        this.rightHorn = new ModelRenderer(this, 12, 55);
        this.rightHorn.addBox(-2.99F, -16.0F, -10.0F, 2, 7, 2);
        this.head.addChild(this.rightHorn);
        ModelRenderer nose = new ModelRenderer(this, 34, 46);
        nose.setRotationPoint(0.0F, -8.0F, -8.0F);
        nose.rotateAngleX = 0.9599F;
        nose.addBox(-3.0F, -4.0F, -8.0F, 5, 7, 10);
        this.head.addChild(nose);
        this.body = new ModelRenderer(this);
        this.body.setRotationPoint(0.0F, 24.0F, 0.0F);
        this.body.setTextureOffset(1, 1).addBox(-4.0F, -17.0F, -7.0F, 9, 11, 16);
        this.body.setTextureOffset(0, 28).addBox(-5.0F, -18.0F, -8.0F, 11, 14, 11);
        this.leftHindLeg = leg(36, 29, 1.0F, 4.0F, 4.0F, 6);
        this.rightHindLeg = leg(49, 29, -3.0F, 4.0F, 4.0F, 6);
        this.leftFrontLeg = leg(49, 2, 1.0F, 0.0F, -6.0F, 10);
        this.rightFrontLeg = leg(35, 2, -3.0F, 0.0F, -6.0F, 10);
    }

    private ModelRenderer leg(int u, int v, float x, float boxY, float z, int height) {
        ModelRenderer leg = new ModelRenderer(this, u, v);
        leg.setRotationPoint(x, 14.0F, z);
        leg.addBox(0.0F, boxY, 0.0F, 3, height, 3);
        return leg;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        if (this.isChild) {
            GlStateManager.pushMatrix();
            float headScale = 1.5F / 2.5F;
            GlStateManager.scale(headScale, headScale, headScale);
            GlStateManager.translate(0.0F, 19.0F * scale, 1.0F * scale);
            this.head.render(scale);
            GlStateManager.popMatrix();
            GlStateManager.pushMatrix();
            GlStateManager.scale(0.5F, 0.5F, 0.5F);
            GlStateManager.translate(0.0F, 24.0F * scale, 0.0F);
            this.renderBody(scale);
            GlStateManager.popMatrix();
        } else {
            this.head.render(scale);
            this.renderBody(scale);
        }
    }

    private void renderBody(float scale) {
        this.body.render(scale);
        this.leftHindLeg.render(scale);
        this.rightHindLeg.render(scale);
        this.leftFrontLeg.render(scale);
        this.rightFrontLeg.render(scale);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale, Entity entity) {
        boolean kid = entity instanceof EntityGoat && ((EntityGoat) entity).isChild();
        this.leftHorn.showModel = !kid && (!(entity instanceof EntityGoat) || ((EntityGoat) entity).hasLeftHorn());
        this.rightHorn.showModel = !kid && (!(entity instanceof EntityGoat) || ((EntityGoat) entity).hasRightHorn());
        this.head.rotateAngleX = headPitch * ((float) Math.PI / 180.0F);
        this.head.rotateAngleY = netHeadYaw * ((float) Math.PI / 180.0F);
        this.rightHindLeg.rotateAngleX = MathHelper.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
        this.leftHindLeg.rotateAngleX = MathHelper.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.4F * limbSwingAmount;
        this.rightFrontLeg.rotateAngleX = MathHelper.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.4F * limbSwingAmount;
        this.leftFrontLeg.rotateAngleX = MathHelper.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
        if (entity instanceof EntityGoat) {
            float ram = ((EntityGoat) entity).getRammingXHeadRot();
            if (ram != 0.0F) this.head.rotateAngleX = ram;
        }
    }
}
