package com.michaelsebero.portium.client.render;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.entity.vehicle.EntityBoat120;
import net.minecraft.client.model.ModelBoat;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderBoat;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.util.ResourceLocation;

/**
 * 1.20's boats, rafts and chest boats: vanilla's boat renderer (with Portium's rocking) drawing 1.20's BoatModel,
 * ChestBoatModel, RaftModel or ChestRaftModel, picked per entity.
 */
public class RenderBoat120 extends RenderBoat {

    private final Model boat = new Model(false, false);
    private final Model chestBoat = new Model(false, true);
    private final Model raft = new Model(true, false);
    private final Model chestRaft = new Model(true, true);

    public RenderBoat120(RenderManager manager) {
        super(manager);
    }

    private Model modelFor(EntityBoat entity) {
        EntityBoat120 boat = (EntityBoat120) entity;
        return boat.isRaft() ? (boat.hasChest() ? this.chestRaft : this.raft) : (boat.hasChest() ? this.chestBoat : this.boat);
    }

    @Override
    public void doRender(EntityBoat entity, double x, double y, double z, float entityYaw, float partialTicks) {
        this.modelBoat = modelFor(entity);
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    public void renderMultipass(EntityBoat entity, double x, double y, double z, float entityYaw, float partialTicks) {
        this.modelBoat = modelFor(entity);
        super.renderMultipass(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityBoat entity) {
        EntityBoat120 boat = (EntityBoat120) entity;
        return new ResourceLocation(Tags.MOD_ID, "textures/entity/" + (boat.hasChest() ? "chest_boat/" : "boat/") + boat.getWoodName() + ".png");
    }

    /** 1.20's boat models: the hull (or the raft's deck), the paddles, and the chest parts; 128 texels wide. */
    static class Model extends ModelBoat {

        private final ModelRenderer[] parts;
        private final boolean raft;

        Model(boolean raft, boolean chest) {
            this.raft = raft;
            int height = chest ? 128 : 64;
            java.util.List<ModelRenderer> parts = new java.util.ArrayList<>();
            float half = (float) Math.PI / 2F;
            if (raft) {
                ModelRenderer bottom = part(0, 0, height, 0.0F, -2.0F, 1.0F, 1.5708F, 0.0F, 0.0F);
                bottom.addBox(-14.0F, -11.0F, -4.0F, 28, 20, 4);
                bottom.addBox(-14.0F, -9.0F, -8.0F, 28, 16, 4);
                parts.add(bottom);
            } else {
                parts.add(box(part(0, 0, height, 0.0F, 3.0F, 1.0F, half, 0.0F, 0.0F), -14.0F, -9.0F, -3.0F, 28, 16, 3));
                parts.add(box(part(0, 19, height, -15.0F, 4.0F, 4.0F, 0.0F, (float) Math.PI * 1.5F, 0.0F), -13.0F, -7.0F, -1.0F, 18, 6, 2));
                parts.add(box(part(0, 27, height, 15.0F, 4.0F, 0.0F, 0.0F, half, 0.0F), -8.0F, -7.0F, -1.0F, 16, 6, 2));
                parts.add(box(part(0, 35, height, 0.0F, 4.0F, -9.0F, 0.0F, (float) Math.PI, 0.0F), -14.0F, -7.0F, -1.0F, 28, 6, 2));
                parts.add(box(part(0, 43, height, 0.0F, 4.0F, 9.0F, 0.0F, 0.0F, 0.0F), -14.0F, -7.0F, -1.0F, 28, 6, 2));
            }
            if (chest) {
                float y = raft ? -5.0F : 0.0F;
                parts.add(box(part(0, 76, height, -2.0F, -5.0F + y, -6.0F, 0.0F, -half, 0.0F), 0.0F, 0.0F, 0.0F, 12, 8, 12));
                parts.add(box(part(0, 59, height, -2.0F, -9.0F + y, -6.0F, 0.0F, -half, 0.0F), 0.0F, 0.0F, 0.0F, 12, 4, 12));
                parts.add(box(part(0, 59, height, -1.0F, -6.0F + y, -1.0F, 0.0F, -half, 0.0F), 0.0F, 0.0F, 0.0F, 2, 4, 1));
            }
            this.parts = parts.toArray(new ModelRenderer[0]);
            float paddleY = raft ? -4.0F : -5.0F;
            this.paddles[0] = paddle(raft ? 0 : 62, raft ? 24 : 0, height, true);
            this.paddles[0].setRotationPoint(3.0F, paddleY, 9.0F);
            this.paddles[0].rotateAngleZ = 0.19634955F;
            this.paddles[1] = paddle(raft ? 40 : 62, raft ? 24 : 20, height, false);
            this.paddles[1].setRotationPoint(3.0F, paddleY, -9.0F);
            this.paddles[1].rotateAngleY = (float) Math.PI;
            this.paddles[1].rotateAngleZ = 0.19634955F;
        }

        private ModelRenderer part(int u, int v, int height, float x, float y, float z, float rx, float ry, float rz) {
            ModelRenderer part = new ModelRenderer(this, u, v).setTextureSize(128, height);
            part.setRotationPoint(x, y, z);
            part.rotateAngleX = rx;
            part.rotateAngleY = ry;
            part.rotateAngleZ = rz;
            return part;
        }

        private static ModelRenderer box(ModelRenderer part, float x, float y, float z, int w, int h, int d) {
            part.addBox(x, y, z, w, h, d);
            return part;
        }

        private ModelRenderer paddle(int u, int v, int height, boolean left) {
            ModelRenderer paddle = new ModelRenderer(this, u, v).setTextureSize(128, height);
            paddle.addBox(-1.0F, 0.0F, -5.0F, 2, 2, 18);
            paddle.addBox(left ? -1.001F : 0.001F, -3.0F, 8.0F, 1, 6, 7);
            return paddle;
        }

        @Override
        public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
            GlStateManager.rotate(90.0F, 0.0F, 1.0F, 0.0F);
            for (ModelRenderer part : this.parts) part.render(scale);
            renderPaddle((EntityBoat) entity, 0, scale, limbSwing);
            renderPaddle((EntityBoat) entity, 1, scale, limbSwing);
        }

        /** A raft sits on the water: nothing to mask. */
        @Override
        public void renderMultipass(Entity entity, float partialTicks, float a, float b, float c, float d, float scale) {
            if (!this.raft) super.renderMultipass(entity, partialTicks, a, b, c, d, scale);
        }
    }
}
