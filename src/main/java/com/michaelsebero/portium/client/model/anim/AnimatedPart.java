package com.michaelsebero.portium.client.model.anim;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * 1.17's ModelPart as a 1.12 ModelRenderer: a named part with an initial pose to reset to each frame, and a scale
 * (1.19's keyframe animations scale parts). Drawn as 1.17 draws it: translate, rotate Z-Y-X, scale, its boxes, then
 * its children.
 */
@SideOnly(Side.CLIENT)
public class AnimatedPart extends ModelRenderer {

    public final String name;
    public float xScale = 1.0F;
    public float yScale = 1.0F;
    public float zScale = 1.0F;
    /** 1.19's ModelPart.skipDraw: its own boxes are left out (its children are not), for layers drawing some parts only. */
    public boolean skipDraw;
    private float initialX;
    private float initialY;
    private float initialZ;
    private float initialXRot;
    private float initialYRot;
    private float initialZRot;
    private int displayList = -1;

    public AnimatedPart(ModelBase model, String name) {
        super(model, name);
        this.name = name;
    }

    /** Sets the part's pose (rotation point and rotations, in radians) and keeps it as the initial one. */
    public AnimatedPart pose(float x, float y, float z, float xRot, float yRot, float zRot) {
        this.initialX = this.rotationPointX = x;
        this.initialY = this.rotationPointY = y;
        this.initialZ = this.rotationPointZ = z;
        this.initialXRot = this.rotateAngleX = xRot;
        this.initialYRot = this.rotateAngleY = yRot;
        this.initialZRot = this.rotateAngleZ = zRot;
        return this;
    }

    public AnimatedPart box(int u, int v, float x, float y, float z, int width, int height, int depth) {
        return this.box(u, v, x, y, z, width, height, depth, 0.0F);
    }

    public AnimatedPart box(int u, int v, float x, float y, float z, int width, int height, int depth, float inflate) {
        this.setTextureOffset(u, v);
        this.addBox(x, y, z, width, height, depth, inflate);
        return this;
    }

    public void resetPose() {
        this.rotationPointX = this.initialX;
        this.rotationPointY = this.initialY;
        this.rotationPointZ = this.initialZ;
        this.rotateAngleX = this.initialXRot;
        this.rotateAngleY = this.initialYRot;
        this.rotateAngleZ = this.initialZRot;
        this.xScale = 1.0F;
        this.yScale = 1.0F;
        this.zScale = 1.0F;
    }

    public void offsetPos(Vec3f offset) {
        this.rotationPointX += offset.x;
        this.rotationPointY += offset.y;
        this.rotationPointZ += offset.z;
    }

    public void offsetRotation(Vec3f offset) {
        this.rotateAngleX += offset.x;
        this.rotateAngleY += offset.y;
        this.rotateAngleZ += offset.z;
    }

    public void offsetScale(Vec3f offset) {
        this.xScale += offset.x;
        this.yScale += offset.y;
        this.zScale += offset.z;
    }

    @Override
    public void render(float scale) {
        if (this.isHidden || !this.showModel) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(this.rotationPointX * scale, this.rotationPointY * scale, this.rotationPointZ * scale);
        if (this.rotateAngleZ != 0.0F) GlStateManager.rotate(this.rotateAngleZ * (180.0F / (float) Math.PI), 0.0F, 0.0F, 1.0F);
        if (this.rotateAngleY != 0.0F) GlStateManager.rotate(this.rotateAngleY * (180.0F / (float) Math.PI), 0.0F, 1.0F, 0.0F);
        if (this.rotateAngleX != 0.0F) GlStateManager.rotate(this.rotateAngleX * (180.0F / (float) Math.PI), 1.0F, 0.0F, 0.0F);
        if (this.xScale != 1.0F || this.yScale != 1.0F || this.zScale != 1.0F) GlStateManager.scale(this.xScale, this.yScale, this.zScale);
        if (!this.cubeList.isEmpty() && !this.skipDraw) {
            if (this.displayList < 0) {
                this.displayList = GLAllocation.generateDisplayLists(1);
                GlStateManager.glNewList(this.displayList, GL11.GL_COMPILE);
                for (ModelBox box : this.cubeList) box.render(Tessellator.getInstance().getBuffer(), scale);
                GlStateManager.glEndList();
            }
            GlStateManager.callList(this.displayList);
        }
        if (this.childModels != null) {
            for (ModelRenderer child : this.childModels) child.render(scale);
        }
        GlStateManager.popMatrix();
    }
}
