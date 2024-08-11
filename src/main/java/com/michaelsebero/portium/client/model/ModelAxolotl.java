package com.michaelsebero.portium.client.model;

import com.michaelsebero.portium.entity.passive.EntityAxolotl;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;

/**
 * 1.17's axolotl model (AxolotlModel). Its poses (playing dead, swimming, hovering, crawling, lying still) are eased
 * into a little each frame from the rotations the entity kept from its last frame, as 1.17's LerpingModel does.
 */
public class ModelAxolotl extends ModelBase {

    private static final float DEG = (float) Math.PI / 180.0F;
    private static final float SWIMMING_LEG_XROT = 1.8849558F;

    private final ModelRenderer body;
    private final ModelRenderer head;
    private final ModelRenderer topGills;
    private final ModelRenderer leftGills;
    private final ModelRenderer rightGills;
    private final ModelRenderer rightHindLeg;
    private final ModelRenderer leftHindLeg;
    private final ModelRenderer rightFrontLeg;
    private final ModelRenderer leftFrontLeg;
    private final ModelRenderer tail;
    private final ModelRenderer[] parts;

    public ModelAxolotl() {
        this.textureWidth = 64;
        this.textureHeight = 64;
        this.body = new ModelRenderer(this);
        this.body.setRotationPoint(0.0F, 20.0F, 5.0F);
        this.body.setTextureOffset(0, 11).addBox(-4.0F, -2.0F, -9.0F, 8, 4, 10);
        this.body.setTextureOffset(2, 17).addBox(0.0F, -3.0F, -8.0F, 0, 5, 9);
        this.head = part(0, 1, -4.0F, -3.0F, -5.0F, 8, 5, 5, 0.0F, 0.0F, -9.0F, this.body);
        this.topGills = part(3, 37, -4.0F, -3.0F, 0.0F, 8, 3, 0, 0.0F, -3.0F, -1.0F, this.head);
        this.leftGills = part(0, 40, -3.0F, -5.0F, 0.0F, 3, 7, 0, -4.0F, 0.0F, -1.0F, this.head);
        this.rightGills = part(11, 40, 0.0F, -5.0F, 0.0F, 3, 7, 0, 4.0F, 0.0F, -1.0F, this.head);
        this.rightHindLeg = part(2, 13, -2.0F, 0.0F, 0.0F, 3, 5, 0, -3.5F, 1.0F, -1.0F, this.body);
        this.leftHindLeg = part(2, 13, -1.0F, 0.0F, 0.0F, 3, 5, 0, 3.5F, 1.0F, -1.0F, this.body);
        this.rightFrontLeg = part(2, 13, -2.0F, 0.0F, 0.0F, 3, 5, 0, -3.5F, 1.0F, -8.0F, this.body);
        this.leftFrontLeg = part(2, 13, -1.0F, 0.0F, 0.0F, 3, 5, 0, 3.5F, 1.0F, -8.0F, this.body);
        this.tail = new ModelRenderer(this, 2, 19);
        this.tail.setRotationPoint(0.0F, 0.0F, 1.0F);
        this.tail.addBox(0.0F, -3.0F, 0.0F, 0, 5, 12);
        this.body.addChild(this.tail);
        this.parts = new ModelRenderer[] {this.body, this.head, this.rightHindLeg, this.leftHindLeg, this.rightFrontLeg, this.leftFrontLeg,
                this.tail, this.topGills, this.leftGills, this.rightGills};
    }

    /** A part with 1.17's 0.001 inflation (CubeDeformation), as a child of the given part. */
    private ModelRenderer part(int u, int v, float x, float y, float z, int width, int height, int depth, float px, float py, float pz, ModelRenderer parent) {
        ModelRenderer part = new ModelRenderer(this, u, v);
        part.setRotationPoint(px, py, pz);
        part.addBox(x, y, z, width, height, depth, 0.001F);
        parent.addChild(part);
        return part;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        if (this.isChild) {
            GlStateManager.pushMatrix();
            GlStateManager.scale(0.5F, 0.5F, 0.5F);
            GlStateManager.translate(0.0F, 24.0F * scale, 0.0F);
            this.body.render(scale);
            GlStateManager.popMatrix();
        } else {
            this.body.render(scale);
        }
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale, Entity entity) {
        if (!(entity instanceof EntityAxolotl)) return;
        EntityAxolotl axolotl = (EntityAxolotl) entity;
        this.setupInitialAnimationValues(axolotl, netHeadYaw, headPitch);
        if (axolotl.isPlayingDead()) {
            this.setupPlayDeadAnimation(netHeadYaw);
        } else {
            boolean moving = entity.motionX * entity.motionX + entity.motionZ * entity.motionZ > 1.0E-7D || entity.rotationPitch != entity.prevRotationPitch
                    || entity.rotationYaw != entity.prevRotationYaw || entity.lastTickPosX != entity.posX || entity.lastTickPosZ != entity.posZ;
            if (entity.isInWater()) {
                if (moving) this.setupSwimmingAnimation(ageInTicks, headPitch);
                else this.setupWaterHoveringAnimation(ageInTicks);
            } else if (entity.onGround) {
                if (moving) this.setupGroundCrawlingAnimation(ageInTicks, netHeadYaw);
                else this.setupLayStillOnGroundAnimation(ageInTicks, netHeadYaw);
            }
        }
        this.saveAnimationValues(axolotl);
    }

    private void saveAnimationValues(EntityAxolotl axolotl) {
        float[][] saved = new float[this.parts.length][];
        for (int i = 0; i < this.parts.length; i++) {
            saved[i] = new float[] {this.parts[i].rotateAngleX, this.parts[i].rotateAngleY, this.parts[i].rotateAngleZ};
        }
        axolotl.modelRotations = saved;
    }

    private void setupInitialAnimationValues(EntityAxolotl axolotl, float netHeadYaw, float headPitch) {
        this.body.rotationPointX = 0.0F;
        this.head.rotationPointY = 0.0F;
        this.body.rotationPointY = 20.0F;
        float[][] saved = axolotl.modelRotations;
        if (saved == null) {
            for (ModelRenderer part : this.parts) set(part, 0.0F, 0.0F, 0.0F);
            set(this.body, headPitch * DEG, netHeadYaw * DEG, 0.0F);
        } else {
            for (int i = 0; i < this.parts.length; i++) set(this.parts[i], saved[i][0], saved[i][1], saved[i][2]);
        }
    }

    private static void set(ModelRenderer part, float x, float y, float z) {
        part.rotateAngleX = x;
        part.rotateAngleY = y;
        part.rotateAngleZ = z;
    }

    private static float lerpTo(float from, float to) {
        return lerpTo(0.05F, from, to);
    }

    /** 1.17's Mth.rotLerp, which wraps the difference as degrees (these are radians, so it never wraps in practice). */
    private static float lerpTo(float delta, float from, float to) {
        return from + delta * MathHelper.wrapDegrees(to - from);
    }

    private static void lerpPart(ModelRenderer part, float x, float y, float z) {
        set(part, lerpTo(part.rotateAngleX, x), lerpTo(part.rotateAngleY, y), lerpTo(part.rotateAngleZ, z));
    }

    private void setupLayStillOnGroundAnimation(float ageInTicks, float netHeadYaw) {
        float f = ageInTicks * 0.09F;
        float sin = MathHelper.sin(f);
        float cos = MathHelper.cos(f);
        float a = sin * sin - 2.0F * sin;
        float b = cos * cos - 3.0F * sin;
        this.head.rotateAngleX = lerpTo(this.head.rotateAngleX, -0.09F * a);
        this.head.rotateAngleY = lerpTo(this.head.rotateAngleY, 0.0F);
        this.head.rotateAngleZ = lerpTo(this.head.rotateAngleZ, -0.2F);
        this.tail.rotateAngleY = lerpTo(this.tail.rotateAngleY, -0.1F + 0.1F * a);
        this.topGills.rotateAngleX = lerpTo(this.topGills.rotateAngleX, 0.6F + 0.05F * b);
        this.leftGills.rotateAngleY = lerpTo(this.leftGills.rotateAngleY, -this.topGills.rotateAngleX);
        this.rightGills.rotateAngleY = lerpTo(this.rightGills.rotateAngleY, -this.leftGills.rotateAngleY);
        lerpPart(this.leftHindLeg, 1.1F, 1.0F, 0.0F);
        lerpPart(this.leftFrontLeg, 0.8F, 2.3F, -0.5F);
        this.applyMirrorLegRotations();
        this.body.rotateAngleX = lerpTo(0.2F, this.body.rotateAngleX, 0.0F);
        this.body.rotateAngleY = lerpTo(this.body.rotateAngleY, netHeadYaw * DEG);
        this.body.rotateAngleZ = lerpTo(this.body.rotateAngleZ, 0.0F);
    }

    private void setupGroundCrawlingAnimation(float ageInTicks, float netHeadYaw) {
        float f = ageInTicks * 0.11F;
        float cos = MathHelper.cos(f);
        float a = (cos * cos - 2.0F * cos) / 5.0F;
        float b = 0.7F * cos;
        this.head.rotateAngleX = lerpTo(this.head.rotateAngleX, 0.0F);
        this.head.rotateAngleY = lerpTo(this.head.rotateAngleY, 0.09F * cos);
        this.head.rotateAngleZ = lerpTo(this.head.rotateAngleZ, 0.0F);
        this.tail.rotateAngleY = lerpTo(this.tail.rotateAngleY, this.head.rotateAngleY);
        this.topGills.rotateAngleX = lerpTo(this.topGills.rotateAngleX, 0.6F - 0.08F * (cos * cos + 2.0F * MathHelper.sin(f)));
        this.leftGills.rotateAngleY = lerpTo(this.leftGills.rotateAngleY, -this.topGills.rotateAngleX);
        this.rightGills.rotateAngleY = lerpTo(this.rightGills.rotateAngleY, -this.leftGills.rotateAngleY);
        lerpPart(this.leftHindLeg, 0.9424779F, 1.5F - a, -0.1F);
        lerpPart(this.leftFrontLeg, 1.0995574F, ((float) Math.PI / 2F) - b, 0.0F);
        lerpPart(this.rightHindLeg, this.leftHindLeg.rotateAngleX, -1.0F - a, 0.0F);
        lerpPart(this.rightFrontLeg, this.leftFrontLeg.rotateAngleX, (-(float) Math.PI / 2F) - b, 0.0F);
        this.body.rotateAngleX = lerpTo(0.2F, this.body.rotateAngleX, 0.0F);
        this.body.rotateAngleY = lerpTo(this.body.rotateAngleY, netHeadYaw * DEG);
        this.body.rotateAngleZ = lerpTo(this.body.rotateAngleZ, 0.0F);
    }

    private void setupWaterHoveringAnimation(float ageInTicks) {
        float f = ageInTicks * 0.075F;
        float cos = MathHelper.cos(f);
        float sin = MathHelper.sin(f) * 0.15F;
        this.body.rotateAngleX = lerpTo(this.body.rotateAngleX, -0.15F + 0.075F * cos);
        this.body.rotationPointY -= sin;
        this.head.rotateAngleX = lerpTo(this.head.rotateAngleX, -this.body.rotateAngleX);
        this.topGills.rotateAngleX = lerpTo(this.topGills.rotateAngleX, 0.2F * cos);
        this.leftGills.rotateAngleY = lerpTo(this.leftGills.rotateAngleY, -0.3F * cos - 0.19F);
        this.rightGills.rotateAngleY = lerpTo(this.rightGills.rotateAngleY, -this.leftGills.rotateAngleY);
        lerpPart(this.leftHindLeg, 2.3561945F - cos * 0.11F, 0.47123894F, 1.7278761F);
        lerpPart(this.leftFrontLeg, ((float) Math.PI / 4F) - cos * 0.2F, 2.042035F, 0.0F);
        this.applyMirrorLegRotations();
        this.tail.rotateAngleY = lerpTo(this.tail.rotateAngleY, 0.5F * cos);
        this.head.rotateAngleY = lerpTo(this.head.rotateAngleY, 0.0F);
        this.head.rotateAngleZ = lerpTo(this.head.rotateAngleZ, 0.0F);
    }

    private void setupSwimmingAnimation(float ageInTicks, float headPitch) {
        float f = ageInTicks * 0.33F;
        float sin = MathHelper.sin(f);
        float cos = MathHelper.cos(f);
        float a = 0.13F * sin;
        this.body.rotateAngleX = lerpTo(0.1F, this.body.rotateAngleX, headPitch * DEG + a);
        this.head.rotateAngleX = -a * 1.8F;
        this.body.rotationPointY -= 0.45F * cos;
        this.topGills.rotateAngleX = lerpTo(this.topGills.rotateAngleX, -0.5F * sin - 0.8F);
        this.leftGills.rotateAngleY = lerpTo(this.leftGills.rotateAngleY, 0.3F * sin + 0.9F);
        this.rightGills.rotateAngleY = lerpTo(this.rightGills.rotateAngleY, -this.leftGills.rotateAngleY);
        this.tail.rotateAngleY = lerpTo(this.tail.rotateAngleY, 0.3F * MathHelper.cos(f * 0.9F));
        lerpPart(this.leftHindLeg, SWIMMING_LEG_XROT, -0.4F * sin, ((float) Math.PI / 2F));
        lerpPart(this.leftFrontLeg, SWIMMING_LEG_XROT, -0.2F * cos - 0.1F, ((float) Math.PI / 2F));
        this.applyMirrorLegRotations();
        this.head.rotateAngleY = lerpTo(this.head.rotateAngleY, 0.0F);
        this.head.rotateAngleZ = lerpTo(this.head.rotateAngleZ, 0.0F);
    }

    private void setupPlayDeadAnimation(float netHeadYaw) {
        lerpPart(this.leftHindLeg, 1.4137167F, 1.0995574F, ((float) Math.PI / 4F));
        lerpPart(this.leftFrontLeg, ((float) Math.PI / 4F), 2.042035F, 0.0F);
        this.body.rotateAngleX = lerpTo(this.body.rotateAngleX, -0.15F);
        this.body.rotateAngleZ = lerpTo(this.body.rotateAngleZ, 0.35F);
        this.applyMirrorLegRotations();
        this.body.rotateAngleY = lerpTo(this.body.rotateAngleY, netHeadYaw * DEG);
        this.head.rotateAngleX = lerpTo(this.head.rotateAngleX, 0.0F);
        this.head.rotateAngleY = lerpTo(this.head.rotateAngleY, 0.0F);
        this.head.rotateAngleZ = lerpTo(this.head.rotateAngleZ, 0.0F);
        this.tail.rotateAngleY = lerpTo(this.tail.rotateAngleY, 0.0F);
        lerpPart(this.topGills, 0.0F, 0.0F, 0.0F);
        lerpPart(this.leftGills, 0.0F, 0.0F, 0.0F);
        lerpPart(this.rightGills, 0.0F, 0.0F, 0.0F);
    }

    private void applyMirrorLegRotations() {
        lerpPart(this.rightHindLeg, this.leftHindLeg.rotateAngleX, -this.leftHindLeg.rotateAngleY, -this.leftHindLeg.rotateAngleZ);
        lerpPart(this.rightFrontLeg, this.leftFrontLeg.rotateAngleX, -this.leftFrontLeg.rotateAngleY, -this.leftFrontLeg.rotateAngleZ);
    }
}
