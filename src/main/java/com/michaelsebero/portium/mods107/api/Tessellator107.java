package com.michaelsebero.portium.mods107.api;

import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.vertex.VertexFormat;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 1.7.10's {@code Tessellator}: immediate-mode drawing by state (colour, normal, brightness, texture coordinates) and
 * vertices. Two ways of drawing, as in 1.7.10:
 * <ul>
 * <li>On its own (entity, tile and item renderers, on the render thread): the vertices are kept until {@code draw()},
 * when the format they need is known, and drawn through 1.12's tessellator.</li>
 * <li>Into a chunk being built ({@link #portium$sink}: a 1.7.10 block's rendering handler, run by
 * {@code LegacyBlockRendering107} on 1.12's chunk building threads): each vertex goes straight into the chunk's
 * buffer, in 1.12's block format, as 1.7.10's handlers wrote into the tessellator the chunk renderer had drawing.</li>
 * </ul>
 * The state is the thread's own: 1.12 builds chunks on several threads, and 1.7.10's one tessellator would be shared.
 * Methods carry 1.7.10's ids as names.
 */
@SideOnly(Side.CLIENT)
public class Tessellator107 {

    /** {@code Tessellator.instance}. */
    public static final Tessellator107 field_78398_a = new Tessellator107();

    /** Formats 1.12 has no constant for: textured with light and no colour; position and normal. */
    private static final VertexFormat POSITION_TEX_LMAP = new VertexFormat().addElement(DefaultVertexFormats.POSITION_3F)
            .addElement(DefaultVertexFormats.TEX_2F).addElement(DefaultVertexFormats.TEX_2S);
    private static final VertexFormat POSITION_NORMAL = new VertexFormat().addElement(DefaultVertexFormats.POSITION_3F)
            .addElement(DefaultVertexFormats.NORMAL_3B).addElement(DefaultVertexFormats.PADDING_1B);

    /** The most vertices one draw sends (1.7.10's own buffer held 2097152 ints, about 262000 vertices). */
    private static final int MAX_VERTICES = 262144;

    /** A development aid: logs this many draws (-Dportium.mods107.drawlog=N). */
    private static final int DRAW_LOG = Integer.getInteger("portium.mods107.drawlog", 0);
    private static int drawLogged;
    /** A development aid: logs this many vertices written into chunks (-Dportium.mods107.sinklog=N). */
    private static final int SINK_LOG = Integer.getInteger("portium.mods107.sinklog", 0);
    private static int sinkLogged;
    /** Only draws whose caller chain names this (-Dportium.mods107.drawlog.filter=...). */
    private static final String DRAW_FILTER = System.getProperty("portium.mods107.drawlog.filter", "");

    private static final class Vertex {
        double x, y, z, u, v;
        int color = 0xFFFFFFFF;
        float nx, ny, nz;
        int brightness;
        boolean textured, hasNormal, hasBrightness, colored;
    }

    /** One thread's tessellator. */
    private static final class State {
        final List<Vertex> vertices = new ArrayList<>();
        int mode;
        boolean drawing;
        double u, v;
        boolean hasTexture;
        int color = 0xFFFFFFFF;
        /** Whether this draw set a colour (1.7.10 drew without colours otherwise: the GL colour applied). */
        boolean hasColor;
        float nx, ny, nz;
        boolean hasNormal;
        int brightness = 0x00F000F0;
        boolean hasBrightness;
        double tx, ty, tz;
        /** The chunk buffer vertices go into, or null to keep them for {@code draw()}. */
        @Nullable BufferBuilder sink;
        /** The sink is 1.12's particle batch (its format: position, texture, colour, light), not a chunk's. */
        boolean particles;
        /** The particle batch is begun (a particle that draws itself ends it and begins its own). */
        boolean open;
        /** Whether 1.12 had the batch begun (its layers 0 to 2) or leaves the particle to draw itself (layer 3). */
        boolean begunBy112;
    }

    private static final ThreadLocal<State> STATE = ThreadLocal.withInitial(State::new);

    private static State state() {
        return STATE.get();
    }

    /** Vertices of this thread go into a chunk's buffer (begun by 1.12 in its block format) until {@link #portium$endSink}. */
    public static void portium$sink(BufferBuilder buffer) {
        State state = state();
        state.sink = buffer;
        state.color = 0xFFFFFFFF;
        state.brightness = 0x00F000F0;
        state.hasTexture = false;
        state.tx = state.ty = state.tz = 0.0D;
    }

    /**
     * Vertices of this thread go into 1.12's particle batch (begun by its particle manager) until
     * {@link #portium$endParticles}: 1.7.10's particles wrote into the tessellator the effect renderer had drawing.
     */
    public static void portium$particles(BufferBuilder buffer, boolean begun) {
        State state = state();
        state.sink = buffer;
        state.particles = true;
        state.open = begun;
        state.begunBy112 = begun;
        state.tx = state.ty = state.tz = 0.0D;
    }

    /** Back to drawing on its own; the particle batch begun again if a particle ended it (1.12 goes on adding to it). */
    public static void portium$endParticles() {
        State state = state();
        if (state.particles && state.sink != null) {
            // As 1.12 left it: its batch begun again, or (a layer 3 particle) nothing left begun.
            if (state.begunBy112 && !state.open) state.sink.begin(7, DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP);
            else if (!state.begunBy112 && state.open) Tessellator.getInstance().draw();
        }
        state.sink = null;
        state.particles = false;
        state.open = false;
        state.vertices.clear();
        state.drawing = false;
    }

    /** The chunk buffer this thread's vertices go into, or null. */
    @Nullable
    public static BufferBuilder portium$currentSink() {
        return state().sink;
    }

    public static void portium$endSink() {
        State state = state();
        state.sink = null;
        state.vertices.clear();
        state.drawing = false;
    }

    /** {@code startDrawingQuads()}. */
    public void func_78382_b() {
        func_78371_b(7);
    }

    /** {@code startDrawing(mode)}. */
    public void func_78371_b(int mode) {
        State state = state();
        if (state.sink != null) {
            // A particle that ended the batch begins it again, in its mode.
            if (state.particles && !state.open) {
                state.sink.begin(mode, DefaultVertexFormats.PARTICLE_POSITION_TEX_COLOR_LMAP);
                state.open = true;
            }
            return; // The chunk's (or particles') buffer is drawing already.
        }
        if (state.drawing) throw new IllegalStateException("Already tesselating!");
        state.drawing = true;
        state.mode = mode;
        state.vertices.clear();
        state.hasTexture = false;
        state.hasNormal = false;
        state.hasBrightness = false;
        state.hasColor = false;
        state.color = 0xFFFFFFFF;
    }

    /** {@code setTextureUV(u, v)}. */
    public void func_78385_a(double u, double v) {
        State state = state();
        state.hasTexture = true;
        state.u = u;
        state.v = v;
    }

    /** {@code setBrightness(brightness)}. */
    public void func_78380_c(int brightness) {
        State state = state();
        state.hasBrightness = true;
        state.brightness = brightness;
    }

    private static int clamp(int value) {
        return value < 0 ? 0 : Math.min(value, 255);
    }

    private static int pack(int r, int g, int b, int a) {
        return clamp(a) << 24 | clamp(r) << 16 | clamp(g) << 8 | clamp(b);
    }

    /** {@code setColorRGBA_F(r, g, b, a)}. */
    public void func_78369_a(float r, float g, float b, float a) {
        state().hasColor = true;
        state().color = pack((int) (r * 255.0F), (int) (g * 255.0F), (int) (b * 255.0F), (int) (a * 255.0F));
    }

    /** {@code setColorOpaque_F(r, g, b)}. */
    public void func_78386_a(float r, float g, float b) {
        func_78369_a(r, g, b, 1.0F);
    }

    /** {@code setColorRGBA(r, g, b, a)}. */
    public void func_78370_a(int r, int g, int b, int a) {
        state().hasColor = true;
        state().color = pack(r, g, b, a);
    }

    /** {@code setColorOpaque(r, g, b)}. */
    public void func_78376_a(int r, int g, int b) {
        state().hasColor = true;
        state().color = pack(r, g, b, 255);
    }

    /** {@code setColorOpaque_I(rgb)}. */
    public void func_78378_d(int rgb) {
        state().hasColor = true;
        state().color = pack(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255);
    }

    /** {@code setColorRGBA_I(rgb, alpha)}. */
    public void func_78384_a(int rgb, int alpha) {
        state().hasColor = true;
        state().color = pack(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, alpha);
    }

    /** {@code setNormal(x, y, z)}. */
    public void func_78375_b(float x, float y, float z) {
        State state = state();
        state.hasNormal = true;
        state.nx = x;
        state.ny = y;
        state.nz = z;
    }

    /** {@code setTranslation(x, y, z)}. */
    public void func_78373_b(double x, double y, double z) {
        State state = state();
        state.tx = x;
        state.ty = y;
        state.tz = z;
    }

    /** {@code addTranslation(x, y, z)}. */
    public void func_78372_c(float x, float y, float z) {
        State state = state();
        state.tx += x;
        state.ty += y;
        state.tz += z;
    }

    /** {@code addVertexWithUV(x, y, z, u, v)}. */
    public void func_78374_a(double x, double y, double z, double u, double v) {
        func_78385_a(u, v);
        func_78377_a(x, y, z);
    }

    /** {@code addVertex(x, y, z)}. */
    public void func_78377_a(double x, double y, double z) {
        State state = state();
        if (state.sink != null && state.particles) {
            // Into the particle batch: position, texture, colour, light.
            if (!state.open) return;
            int color = state.color;
            int light = state.brightness;
            state.sink.pos(x + state.tx, y + state.ty, z + state.tz)
                    .tex(state.u, state.v)
                    .color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24)
                    .lightmap(light >> 16 & 0xFFFF, light & 0xFFFF)
                    .endVertex();
            return;
        }
        if (state.sink != null) {
            if (SINK_LOG > 0 && sinkLogged < SINK_LOG) {
                sinkLogged++;
                org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").info("sink vertex ({}, {}, {}) + ({}, {}, {}) uv ({}, {})", x, y, z, state.tx, state.ty, state.tz, state.u, state.v);
            }
            // Straight into the chunk: 1.12's block format (position, colour, texture, light).
            int color = state.color;
            int light = state.brightness;
            state.sink.pos(x + state.tx, y + state.ty, z + state.tz)
                    .color(color >> 16 & 255, color >> 8 & 255, color & 255, color >>> 24)
                    .tex(state.u, state.v)
                    .lightmap(light >> 16 & 0xFFFF, light & 0xFFFF)
                    .endVertex();
            return;
        }
        Vertex vertex = new Vertex();
        vertex.x = x + state.tx;
        vertex.y = y + state.ty;
        vertex.z = z + state.tz;
        vertex.u = state.u;
        vertex.v = state.v;
        vertex.textured = state.hasTexture;
        vertex.color = state.color;
        vertex.colored = state.hasColor;
        vertex.hasNormal = state.hasNormal;
        vertex.nx = state.nx;
        vertex.ny = state.ny;
        vertex.nz = state.nz;
        vertex.hasBrightness = state.hasBrightness;
        vertex.brightness = state.brightness;
        state.vertices.add(vertex);
    }

    /** {@code draw()}: the number of vertices. */
    public int func_78381_a() {
        State state = state();
        if (state.sink != null && state.particles) {
            // A particle drawing itself: what the batch holds is drawn now (1.12's tessellator owns the buffer).
            if (state.open) {
                Tessellator.getInstance().draw();
                state.open = false;
            }
            return 0;
        }
        if (state.sink != null) return 0; // The chunk renderer draws the chunk.
        if (!state.drawing) throw new IllegalStateException("Not tesselating!");
        state.drawing = false;
        int count = state.vertices.size();
        if (count == 0) return 0;
        if (!com.michaelsebero.portium.mods107.Mods107.rendering()) {
            state.vertices.clear();
            return count;
        }
        if (count > MAX_VERTICES) {
            // A runaway draw (a loop gone wrong) isn't sent to the GPU.
            org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").warn("A 1.7.10 draw of {} vertices was dropped", count);
            state.vertices.clear();
            return count;
        }
        StackTraceElement[] trace = DRAW_LOG > 0 && drawLogged < DRAW_LOG ? new Throwable().getStackTrace() : null;
        if (trace != null && (DRAW_FILTER.isEmpty() || java.util.Arrays.toString(trace).contains(DRAW_FILTER))) {
            drawLogged++;
            Vertex first = state.vertices.get(0);
            org.apache.logging.log4j.LogManager.getLogger("Portium/1.7.10").info("draw {} vertices mode {} first ({}, {}, {}) uv ({}, {}) colour {} from {}", count, state.mode,
                    String.format("%.2f", first.x), String.format("%.2f", first.y), String.format("%.2f", first.z), String.format("%.3f", first.u), String.format("%.3f", first.v),
                    Integer.toHexString(first.color), trace.length > 2 ? trace[1] + " < " + trace[2] : "?");
        }
        boolean textured = false, normal = false, light = false, colored = false;
        for (Vertex vertex : state.vertices) {
            textured |= vertex.textured;
            normal |= vertex.hasNormal;
            light |= vertex.hasBrightness;
            colored |= vertex.colored;
        }
        VertexFormat format;
        if (!colored) {
            // No colour set: none sent, so the GL colour applies (a mod's glColor tinting an icon, an underline in the text's colour).
            if (textured) format = normal ? DefaultVertexFormats.POSITION_TEX_NORMAL : light ? POSITION_TEX_LMAP : DefaultVertexFormats.POSITION_TEX;
            else format = normal ? POSITION_NORMAL : DefaultVertexFormats.POSITION;
        } else if (textured) format = normal ? DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL : light ? DefaultVertexFormats.POSITION_TEX_LMAP_COLOR : DefaultVertexFormats.POSITION_TEX_COLOR;
        else format = DefaultVertexFormats.POSITION_COLOR;
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(state.mode, format);
        for (Vertex vertex : state.vertices) {
            buffer.pos(vertex.x, vertex.y, vertex.z);
            if (textured) {
                buffer.tex(vertex.u, vertex.v);
                if (!normal && light) buffer.lightmap(vertex.brightness >> 16 & 0xFFFF, vertex.brightness & 0xFFFF);
            }
            if (colored) buffer.color(vertex.color >> 16 & 255, vertex.color >> 8 & 255, vertex.color & 255, vertex.color >>> 24);
            if (normal && (textured || !colored)) buffer.normal(vertex.nx, vertex.ny, vertex.nz);
            buffer.endVertex();
        }
        state.vertices.clear();
        tessellator.draw();
        return count;
    }

    /** Starts over after a draw that failed half way (DrawGuard107). */
    public void portium$reset() {
        State state = state();
        state.drawing = false;
        state.vertices.clear();
        state.tx = 0.0D;
        state.ty = 0.0D;
        state.tz = 0.0D;
    }

    /** {@code disableColor()}: the colour is the current GL colour. */
    public void func_78371_disableColor() {
        state().color = 0xFFFFFFFF;
    }
}
