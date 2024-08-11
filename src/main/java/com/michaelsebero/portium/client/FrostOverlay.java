package com.michaelsebero.portium.client;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.block.caves.Freezing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/** 1.17's frost on the screen edges while freezing, as strong as the player is frozen. */
public final class FrostOverlay {

    private static final ResourceLocation OUTLINE = new ResourceLocation(Tags.MOD_ID, "textures/misc/powder_snow_outline.png");

    @SubscribeEvent
    public static void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.HELMET) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || Freezing.ticksFrozen(mc.player) <= 0) return;
        float alpha = Freezing.percentFrozen(mc.player);
        ScaledResolution res = event.getResolution();
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
        GlStateManager.disableAlpha();
        mc.getTextureManager().bindTexture(OUTLINE);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        double w = res.getScaledWidth_double(), h = res.getScaledHeight_double();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(0, h, -90).tex(0, 1).endVertex();
        buffer.pos(w, h, -90).tex(1, 1).endVertex();
        buffer.pos(w, 0, -90).tex(1, 0).endVertex();
        buffer.pos(0, 0, -90).tex(0, 0).endVertex();
        tessellator.draw();
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.enableAlpha();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private FrostOverlay() {}
}
