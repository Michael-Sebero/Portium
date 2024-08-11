package com.michaelsebero.portium.mods107.shim;

import com.michaelsebero.portium.mods107.client.DrawGuard107;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * 1.7.10 mods' raw GL state calls through 1.12's {@link GlStateManager}. 1.12 caches GL state and skips a call that
 * matches its cache; a 1.7.10 mod changes GL behind it ({@code GL11.glDisable(GL_TEXTURE_2D)}), and 1.12's next
 * {@code enableTexture2D()} is skipped (the Thaumonomicon's text then drew as boxes, untextured). Through the state
 * manager, as 1.12 mods are written, the cache stays true. What it doesn't cache goes to GL as before.
 */
@SideOnly(Side.CLIENT)
public final class GLShims107 {

    private GLShims107() {}

    public static void glEnable(int cap) {
        switch (cap) {
            case GL11.GL_TEXTURE_2D: GlStateManager.enableTexture2D(); break;
            case GL11.GL_BLEND: GlStateManager.enableBlend(); break;
            case GL11.GL_ALPHA_TEST: GlStateManager.enableAlpha(); break;
            case GL11.GL_LIGHTING: GlStateManager.enableLighting(); break;
            case GL11.GL_DEPTH_TEST: GlStateManager.enableDepth(); break;
            case GL11.GL_CULL_FACE: GlStateManager.enableCull(); break;
            case GL11.GL_COLOR_MATERIAL: GlStateManager.enableColorMaterial(); break;
            case GL11.GL_FOG: GlStateManager.enableFog(); break;
            case GL12.GL_RESCALE_NORMAL: GlStateManager.enableRescaleNormal(); break;
            case GL11.GL_NORMALIZE: GlStateManager.enableNormalize(); break;
            case GL11.GL_POLYGON_OFFSET_FILL: GlStateManager.enablePolygonOffset(); break;
            case GL11.GL_COLOR_LOGIC_OP: GlStateManager.enableColorLogic(); break;
            case GL11.GL_LIGHT0: GlStateManager.enableLight(0); break;
            case GL11.GL_LIGHT1: GlStateManager.enableLight(1); break;
            default: GL11.glEnable(cap);
        }
    }

    public static void glDisable(int cap) {
        switch (cap) {
            case GL11.GL_TEXTURE_2D: GlStateManager.disableTexture2D(); break;
            case GL11.GL_BLEND: GlStateManager.disableBlend(); break;
            case GL11.GL_ALPHA_TEST: GlStateManager.disableAlpha(); break;
            case GL11.GL_LIGHTING: GlStateManager.disableLighting(); break;
            case GL11.GL_DEPTH_TEST: GlStateManager.disableDepth(); break;
            case GL11.GL_CULL_FACE: GlStateManager.disableCull(); break;
            case GL11.GL_COLOR_MATERIAL: GlStateManager.disableColorMaterial(); break;
            case GL11.GL_FOG: GlStateManager.disableFog(); break;
            case GL12.GL_RESCALE_NORMAL: GlStateManager.disableRescaleNormal(); break;
            case GL11.GL_NORMALIZE: GlStateManager.disableNormalize(); break;
            case GL11.GL_POLYGON_OFFSET_FILL: GlStateManager.disablePolygonOffset(); break;
            case GL11.GL_COLOR_LOGIC_OP: GlStateManager.disableColorLogic(); break;
            case GL11.GL_LIGHT0: GlStateManager.disableLight(0); break;
            case GL11.GL_LIGHT1: GlStateManager.disableLight(1); break;
            default: GL11.glDisable(cap);
        }
    }

    public static void glBlendFunc(int source, int destination) {
        GlStateManager.blendFunc(source, destination);
    }

    public static void glDepthMask(boolean mask) {
        GlStateManager.depthMask(mask);
    }

    public static void glDepthFunc(int function) {
        GlStateManager.depthFunc(function);
    }

    public static void glAlphaFunc(int function, float reference) {
        GlStateManager.alphaFunc(function, reference);
    }

    public static void glShadeModel(int mode) {
        GlStateManager.shadeModel(mode);
    }

    public static void glColorMask(boolean red, boolean green, boolean blue, boolean alpha) {
        GlStateManager.colorMask(red, green, blue, alpha);
    }

    public static void glPolygonOffset(float factor, float units) {
        GlStateManager.doPolygonOffset(factor, units);
    }

    public static void glColor4f(float red, float green, float blue, float alpha) {
        GlStateManager.color(red, green, blue, alpha);
    }

    public static void glColor3f(float red, float green, float blue) {
        GlStateManager.color(red, green, blue, 1.0F);
    }

    public static void glColor4d(double red, double green, double blue, double alpha) {
        GlStateManager.color((float) red, (float) green, (float) blue, (float) alpha);
    }

    public static void glColor3d(double red, double green, double blue) {
        GlStateManager.color((float) red, (float) green, (float) blue, 1.0F);
    }

    public static void glColor4ub(byte red, byte green, byte blue, byte alpha) {
        GlStateManager.color((red & 255) / 255.0F, (green & 255) / 255.0F, (blue & 255) / 255.0F, (alpha & 255) / 255.0F);
    }

    public static void glColor3ub(byte red, byte green, byte blue) {
        GlStateManager.color((red & 255) / 255.0F, (green & 255) / 255.0F, (blue & 255) / 255.0F, 1.0F);
    }

    public static void glBindTexture(int target, int texture) {
        if (target == GL11.GL_TEXTURE_2D) GlStateManager.bindTexture(texture);
        else GL11.glBindTexture(target, texture);
    }

    /** {@code GL13.glActiveTexture} and {@code OpenGlHelper.setActiveTexture}: the unit 1.12's texture states are kept for. */
    public static void glActiveTexture(int unit) {
        GlStateManager.setActiveTexture(unit);
    }

    /** What GL had at each {@code glPushAttrib}, set again (through the state manager) at its {@code glPopAttrib}. */
    private static final Deque<DrawGuard107.CachedState> ATTRIBUTES = new ArrayDeque<>();

    public static void glPushAttrib(int mask) {
        ATTRIBUTES.push(new DrawGuard107.CachedState());
        GL11.glPushAttrib(mask);
    }

    public static void glPopAttrib() {
        GL11.glPopAttrib();
        DrawGuard107.CachedState state = ATTRIBUTES.poll();
        if (state != null) state.resync();
    }
}
