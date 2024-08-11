package com.michaelsebero.portium.client.render;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.client.model.ModelAllay;
import com.michaelsebero.portium.entity.passive.EntityAllay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** 1.19's allay renderer: translucent, always full bright (EntityAllay.getBrightnessForRender), item in hand. */
@SideOnly(Side.CLIENT)
public class RenderAllay extends RenderLiving<EntityAllay> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(Tags.MOD_ID, "textures/entity/allay/allay.png");

    public RenderAllay(RenderManager manager) {
        super(manager, new ModelAllay(), 0.4F);
        addLayer(new HeldItem());
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityAllay entity) {
        return TEXTURE;
    }

    @Override
    protected void renderModel(EntityAllay entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        super.renderModel(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        GlStateManager.disableBlend();
    }

    /** ItemInHandLayer over ModelAllay.translateToHand. */
    private class HeldItem implements LayerRenderer<EntityAllay> {
        @Override
        public void doRenderLayer(EntityAllay entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch, float scale) {
            ItemStack stack = entity.getHeldItemMainhand();
            if (stack.isEmpty()) return;
            GlStateManager.pushMatrix();
            ((ModelAllay) getMainModel()).translateToHand(scale);
            GlStateManager.rotate(-90.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
            GlStateManager.translate(1.0F / 16.0F, 0.125F, -0.625F);
            Minecraft.getMinecraft().getItemRenderer().renderItemSide(entity, stack, ItemCameraTransforms.TransformType.THIRD_PERSON_RIGHT_HAND, false);
            GlStateManager.popMatrix();
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }
}
