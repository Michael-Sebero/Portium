package com.michaelsebero.portium.mods107.client;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Every 1.7.10 mod drawing call (render events, tile and entity renderers) runs inside this: the GL attributes and
 * matrix stacks are put back as they were afterwards (1.7.10 code sets GL state directly and may stop half way), a
 * drawing half begun is ended, and a drawer that throws, or is slow again and again, is switched off for the session
 * instead of being run every frame. (Whole-computer freezes on 2026-11-19 and 2026-11-20 came with the mods' drawing on.)
 */
@SideOnly(Side.CLIENT)
public final class DrawGuard107 {

    private static final Logger LOGGER = LogManager.getLogger("Portium/1.7.10");
    /** A draw slower than this counts against the drawer. */
    private static final long SLOW_NANOS = 50_000_000L;
    private static final int SLOW_LIMIT = 3;

    private static final Set<Object> OFF = ConcurrentHashMap.newKeySet();
    private static final java.util.Map<Object, Integer> SLOW = new ConcurrentHashMap<>();

    private DrawGuard107() {}

    /** Whether a drawer has been switched off. */
    public static boolean off(Object key) {
        return OFF.contains(key);
    }

    /** Runs a mod's drawing, guarded; false if the drawer is off (or was switched off now). */
    public static boolean run(Object key, String what, Runnable draw) {
        if (OFF.contains(key)) return false;
        int mode = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
        int modelview = GL11.glGetInteger(GL11.GL_MODELVIEW_STACK_DEPTH);
        int projection = GL11.glGetInteger(GL11.GL_PROJECTION_STACK_DEPTH);
        int texture = GL11.glGetInteger(GL11.GL_TEXTURE_STACK_DEPTH);
        int attribs = GL11.glGetInteger(GL11.GL_ATTRIB_STACK_DEPTH);
        CachedState cached = new CachedState();
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        long start = System.nanoTime();
        boolean ok = true;
        try {
            draw.run();
        } catch (Throwable t) {
            ok = false;
            if (OFF.add(key)) LOGGER.error("1.7.10 drawing {} failed; it's switched off for this session", what, t);
        } finally {
            endHalfDrawing();
            restore(GL11.GL_TEXTURE, GL11.GL_TEXTURE_STACK_DEPTH, texture);
            restore(GL11.GL_PROJECTION, GL11.GL_PROJECTION_STACK_DEPTH, projection);
            restore(GL11.GL_MODELVIEW, GL11.GL_MODELVIEW_STACK_DEPTH, modelview);
            GL11.glMatrixMode(mode);
            for (int depth = GL11.glGetInteger(GL11.GL_ATTRIB_STACK_DEPTH); depth > attribs; depth--) GL11.glPopAttrib();
            cached.resync();
            // Errors the mod's GL calls left are cleared, so they aren't blamed on 1.12's drawing.
            for (int i = 0; i < 16 && GL11.glGetError() != GL11.GL_NO_ERROR; i++) {
                // drained
            }
        }
        long took = System.nanoTime() - start;
        if (ok && took > SLOW_NANOS) {
            int count = SLOW.merge(key, 1, Integer::sum);
            LOGGER.warn("1.7.10 drawing {} took {} ms", what, took / 1_000_000L);
            if (count >= SLOW_LIMIT && OFF.add(key)) LOGGER.error("1.7.10 drawing {} was slow {} times; it's switched off for this session", what, count);
        }
        return ok;
    }

    /**
     * What 1.12's GlStateManager caches, as GL had it before a draw. The attribute pop puts GL back, but a change the
     * mod made through 1.12 (a texture bound through the TextureManager) is left in the cache, and 1.12 would then skip
     * binding that texture again: the next drawing with it got the block atlas. Set again through GlStateManager after
     * the pop: a no-op where the cache already agrees, and both back in step where it doesn't.
     */
    public static final class CachedState {
        private static final int[] SWITCHES = {GL11.GL_BLEND, GL11.GL_ALPHA_TEST, GL11.GL_LIGHTING, GL11.GL_DEPTH_TEST, GL11.GL_CULL_FACE,
                GL11.GL_COLOR_MATERIAL, GL11.GL_FOG, org.lwjgl.opengl.GL12.GL_RESCALE_NORMAL, GL11.GL_NORMALIZE, GL11.GL_POLYGON_OFFSET_FILL};
        final int active = GL11.glGetInteger(org.lwjgl.opengl.GL13.GL_ACTIVE_TEXTURE);
        final int[] bound = new int[2];
        final boolean[] textured = new boolean[2];
        final boolean[] on = new boolean[SWITCHES.length];
        final java.nio.FloatBuffer color = org.lwjgl.BufferUtils.createFloatBuffer(16);
        final boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        final int srcRgb = GL11.glGetInteger(org.lwjgl.opengl.GL14.GL_BLEND_SRC_RGB), dstRgb = GL11.glGetInteger(org.lwjgl.opengl.GL14.GL_BLEND_DST_RGB);
        final int srcAlpha = GL11.glGetInteger(org.lwjgl.opengl.GL14.GL_BLEND_SRC_ALPHA), dstAlpha = GL11.glGetInteger(org.lwjgl.opengl.GL14.GL_BLEND_DST_ALPHA);

        public CachedState() {
            for (int unit = 0; unit < 2; unit++) {
                org.lwjgl.opengl.GL13.glActiveTexture(org.lwjgl.opengl.GL13.GL_TEXTURE0 + unit);
                this.bound[unit] = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
                this.textured[unit] = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
            }
            org.lwjgl.opengl.GL13.glActiveTexture(this.active);
            for (int i = 0; i < SWITCHES.length; i++) this.on[i] = GL11.glIsEnabled(SWITCHES[i]);
            GL11.glGetFloat(GL11.GL_CURRENT_COLOR, this.color);
        }

        public void resync() {
            for (int unit = 0; unit < 2; unit++) {
                GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit + unit);
                GlStateManager.bindTexture(this.bound[unit]);
                if (this.textured[unit]) GlStateManager.enableTexture2D();
                else GlStateManager.disableTexture2D();
            }
            GlStateManager.setActiveTexture(this.active);
            for (int i = 0; i < SWITCHES.length; i++) set(SWITCHES[i], this.on[i]);
            GlStateManager.color(this.color.get(0), this.color.get(1), this.color.get(2), this.color.get(3));
            GlStateManager.depthMask(this.depthMask);
            GlStateManager.tryBlendFuncSeparate(this.srcRgb, this.dstRgb, this.srcAlpha, this.dstAlpha);
        }

        private static void set(int cap, boolean enabled) {
            switch (cap) {
                case GL11.GL_BLEND: if (enabled) GlStateManager.enableBlend(); else GlStateManager.disableBlend(); break;
                case GL11.GL_ALPHA_TEST: if (enabled) GlStateManager.enableAlpha(); else GlStateManager.disableAlpha(); break;
                case GL11.GL_LIGHTING: if (enabled) GlStateManager.enableLighting(); else GlStateManager.disableLighting(); break;
                case GL11.GL_DEPTH_TEST: if (enabled) GlStateManager.enableDepth(); else GlStateManager.disableDepth(); break;
                case GL11.GL_CULL_FACE: if (enabled) GlStateManager.enableCull(); else GlStateManager.disableCull(); break;
                case GL11.GL_COLOR_MATERIAL: if (enabled) GlStateManager.enableColorMaterial(); else GlStateManager.disableColorMaterial(); break;
                case GL11.GL_FOG: if (enabled) GlStateManager.enableFog(); else GlStateManager.disableFog(); break;
                case org.lwjgl.opengl.GL12.GL_RESCALE_NORMAL: if (enabled) GlStateManager.enableRescaleNormal(); else GlStateManager.disableRescaleNormal(); break;
                case GL11.GL_NORMALIZE: if (enabled) GlStateManager.enableNormalize(); else GlStateManager.disableNormalize(); break;
                case GL11.GL_POLYGON_OFFSET_FILL: if (enabled) GlStateManager.enablePolygonOffset(); else GlStateManager.disablePolygonOffset(); break;
                default: break;
            }
        }
    }

    /** Pops a matrix stack back down to its depth before the draw (1.7.10 code pushing without popping). */
    private static void restore(int matrix, int depthName, int depth) {
        GL11.glMatrixMode(matrix);
        for (int now = GL11.glGetInteger(depthName); now > depth; now--) GL11.glPopMatrix();
    }

    /** A tessellator left drawing by a failed draw: 1.7.10's stand-in and 1.12's buffer both start over. */
    private static void endHalfDrawing() {
        com.michaelsebero.portium.mods107.api.Tessellator107.field_78398_a.portium$reset();
        try {
            net.minecraft.client.renderer.Tessellator.getInstance().getBuffer().finishDrawing();
        } catch (IllegalStateException notDrawing) {
            // Nothing begun.
        }
    }
}
