package com.michaelsebero.portium.client.render;

import java.util.List;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.client.model.ModelWarden;
import com.michaelsebero.portium.client.model.anim.AnimatedPart;
import com.michaelsebero.portium.entity.monster.EntityWarden;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * 1.19's warden renderer: the model, then five emissive layers drawn full bright over chosen parts, as 1.20.1 has
 * them: the bioluminescent spots, two sets of pulsating spots in turn, the tendrils when it hears a vibration, and the
 * heart with each beat.
 */
@SideOnly(Side.CLIENT)
public class RenderWarden extends RenderLiving<EntityWarden> {

    private static final ResourceLocation TEXTURE = texture("warden");
    private static final ResourceLocation BIOLUMINESCENT = texture("warden_bioluminescent_layer");
    private static final ResourceLocation HEART = texture("warden_heart");
    private static final ResourceLocation PULSATING_SPOTS_1 = texture("warden_pulsating_spots_1");
    private static final ResourceLocation PULSATING_SPOTS_2 = texture("warden_pulsating_spots_2");

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(Tags.MOD_ID, "textures/entity/warden/" + name + ".png");
    }

    public RenderWarden(RenderManager manager) {
        super(manager, new ModelWarden(), 0.9F);
        ModelWarden model = (ModelWarden) this.mainModel;
        this.addLayer(new Emissive(BIOLUMINESCENT, (w, partial, age) -> 1.0F, model.bioluminescentLayerParts));
        this.addLayer(new Emissive(PULSATING_SPOTS_1, (w, partial, age) -> Math.max(0.0F, MathHelper.cos(age * 0.045F) * 0.25F), model.pulsatingSpotsLayerParts));
        this.addLayer(new Emissive(PULSATING_SPOTS_2, (w, partial, age) -> Math.max(0.0F, MathHelper.cos(age * 0.045F + (float) Math.PI) * 0.25F),
                model.pulsatingSpotsLayerParts));
        this.addLayer(new Emissive(TEXTURE, (w, partial, age) -> w.getTendrilAnimation(partial), model.tendrilsLayerParts));
        this.addLayer(new Emissive(HEART, (w, partial, age) -> w.getHeartAnimation(partial), model.heartLayerParts));
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityWarden entity) {
        return TEXTURE;
    }

    interface Alpha {
        float apply(EntityWarden warden, float partialTicks, float ageInTicks);
    }

    /** WardenEmissiveLayer: RenderType.entityTranslucentEmissive, the given parts only, alpha by a function. */
    private final class Emissive implements LayerRenderer<EntityWarden> {

        private final ResourceLocation texture;
        private final Alpha alpha;
        private final List<AnimatedPart> parts;

        Emissive(ResourceLocation texture, Alpha alpha, List<AnimatedPart> parts) {
            this.texture = texture;
            this.alpha = alpha;
            this.parts = parts;
        }

        @Override
        public void doRenderLayer(EntityWarden warden, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw,
                                  float headPitch, float scale) {
            if (warden.isInvisible()) return;
            float a = this.alpha.apply(warden, partialTicks, ageInTicks);
            if (a <= 0.0F) return;
            ModelWarden model = (ModelWarden) RenderWarden.this.mainModel;
            RenderWarden.this.bindTexture(this.texture);
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.alphaFunc(GL11.GL_GREATER, 0.003921569F);
            GlStateManager.depthFunc(GL11.GL_LEQUAL);
            float lastX = OpenGlHelper.lastBrightnessX;
            float lastY = OpenGlHelper.lastBrightnessY;
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
            GlStateManager.color(1.0F, 1.0F, 1.0F, a);
            model.drawOnly(this.parts);
            model.renderPosed(scale);
            model.drawOnly(java.util.Collections.emptyList());
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lastX, lastY);
            GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
            GlStateManager.disableBlend();
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }
}
