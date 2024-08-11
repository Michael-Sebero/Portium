package com.michaelsebero.portium.client;

import com.michaelsebero.portium.Tags;
import com.michaelsebero.portium.item.ItemSpyglass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.FOVUpdateEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/** Looking through a spyglass (1.17): a tenth of the field of view, no hand, and the scope over a black screen. */
public final class SpyglassView {

    private static final ResourceLocation SCOPE = new ResourceLocation(Tags.MOD_ID, "textures/misc/spyglass_scope.png");

    private static boolean scoping() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.player != null && mc.gameSettings.thirdPersonView == 0 && ItemSpyglass.isScoping(mc.player);
    }

    @SubscribeEvent
    public static void onFov(FOVUpdateEvent event) {
        if (ItemSpyglass.isScoping(event.getEntity()) && Minecraft.getMinecraft().gameSettings.thirdPersonView == 0) event.setNewfov(0.1F);
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (scoping()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onOverlay(RenderGameOverlayEvent.Pre event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.HELMET || !scoping()) return;
        ScaledResolution res = event.getResolution();
        float w = res.getScaledWidth(), h = res.getScaledHeight();
        float size = Math.min(w, h);
        float left = (w - size) / 2, top = (h - size) / 2, right = left + size, bottom = top + size;
        GlStateManager.disableDepth();
        GlStateManager.depthMask(false);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        Minecraft.getMinecraft().getTextureManager().bindTexture(SCOPE);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(left, bottom, -90).tex(0, 1).endVertex();
        buffer.pos(right, bottom, -90).tex(1, 1).endVertex();
        buffer.pos(right, top, -90).tex(1, 0).endVertex();
        buffer.pos(left, top, -90).tex(0, 0).endVertex();
        tessellator.draw();
        // Black around the scope.
        Gui.drawRect(0, 0, (int) Math.ceil(left), (int) h, 0xFF000000);
        Gui.drawRect((int) Math.floor(right), 0, (int) w, (int) h, 0xFF000000);
        Gui.drawRect(0, 0, (int) w, (int) Math.ceil(top), 0xFF000000);
        Gui.drawRect(0, (int) Math.floor(bottom), (int) w, (int) h, 0xFF000000);
        GlStateManager.depthMask(true);
        GlStateManager.enableDepth();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private SpyglassView() {}
}
