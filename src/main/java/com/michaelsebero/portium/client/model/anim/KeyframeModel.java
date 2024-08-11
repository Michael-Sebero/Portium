package com.michaelsebero.portium.client.model.anim;

import com.michaelsebero.portium.entity.AnimationState;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.model.ModelBase;
import net.minecraft.entity.Entity;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * 1.19's HierarchicalModel: a tree of named parts under one root, posed each frame from their initial poses by
 * keyframe animations.
 */
@SideOnly(Side.CLIENT)
public abstract class KeyframeModel extends ModelBase {

    private final Map<String, AnimatedPart> parts = new HashMap<>();
    private final Vec3f cache = new Vec3f(0.0F, 0.0F, 0.0F);
    protected AnimatedPart root;

    protected KeyframeModel(int textureWidth, int textureHeight) {
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
    }

    /** A part named as 1.19 names it, posed at (x, y, z) under its parent (none: the root). */
    protected AnimatedPart part(String name, @Nullable AnimatedPart parent, float x, float y, float z) {
        return this.part(name, parent, x, y, z, 0.0F, 0.0F, 0.0F);
    }

    protected AnimatedPart part(String name, @Nullable AnimatedPart parent, float x, float y, float z, float xRot, float yRot, float zRot) {
        AnimatedPart part = new AnimatedPart(this, name).pose(x, y, z, xRot, yRot, zRot);
        if (parent == null) {
            this.root = part;
        } else {
            parent.addChild(part);
        }
        this.parts.put(name, part);
        return part;
    }

    @Nullable
    public AnimatedPart part(String name) {
        return this.parts.get(name);
    }

    /** Draws the parts as last posed (for layers drawn over the model in the same frame). */
    public void renderPosed(float scale) {
        this.root.render(scale);
    }

    /** Sets skipDraw on every part but these (none given: draws all again). */
    public void drawOnly(java.util.Collection<AnimatedPart> parts) {
        for (AnimatedPart part : this.parts.values()) part.skipDraw = !parts.isEmpty() && !parts.contains(part);
    }

    protected void resetPoses() {
        for (AnimatedPart part : this.parts.values()) part.resetPose();
    }

    protected void animate(AnimationState state, AnimationDefinition definition, float ageInTicks) {
        this.animate(state, definition, ageInTicks, 1.0F);
    }

    protected void animate(AnimationState state, AnimationDefinition definition, float ageInTicks, float speed) {
        state.updateTime(ageInTicks, speed);
        if (state.isStarted()) KeyframeAnimations.animate(this, definition, state.getAccumulatedTime(), 1.0F, this.cache);
    }

    protected void animateWalk(AnimationDefinition definition, float limbSwing, float limbSwingAmount, float maxSpeed, float scaleFactor) {
        long millis = (long) (limbSwing * 50.0F * maxSpeed);
        float scale = Math.min(limbSwingAmount * scaleFactor, 1.0F);
        KeyframeAnimations.animate(this, definition, millis, scale, this.cache);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        this.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        this.root.render(scale);
    }
}
