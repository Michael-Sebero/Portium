package com.michaelsebero.portium.mods107.api;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Forge 1.7.10's OBJ model: vertices, texture coordinates and normals, faces by group ({@code g}/{@code o}), parsed when it's first drawn
 * (the resources of the mods aren't there when the mods build their renderers) and drawn as 1.12's tessellator draws quads and triangles.
 */
public class WavefrontObject implements IModelCustom {

    private final ResourceLocation location;
    private final List<float[]> vertices = new ArrayList<>();
    private final List<float[]> uvs = new ArrayList<>();
    private final List<float[]> normals = new ArrayList<>();
    private final Map<String, List<int[][]>> groups = new LinkedHashMap<>();
    private boolean parsed;

    public WavefrontObject(ResourceLocation location) {
        this.location = location;
    }

    private void parse() {
        if (this.parsed) return;
        this.parsed = true;
        try {
            IResource resource = Minecraft.getMinecraft().getResourceManager().getResource(this.location);
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
                String group = "Default";
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) continue;
                    String[] t = line.split("\\s+");
                    switch (t[0]) {
                        case "v": this.vertices.add(floats(t, 3)); break;
                        case "vt": this.uvs.add(floats(t, 2)); break;
                        case "vn": this.normals.add(floats(t, 3)); break;
                        case "g":
                        case "o": group = t.length > 1 ? t[1] : "Default"; break;
                        case "f": {
                            int[][] face = new int[t.length - 1][3];
                            for (int i = 1; i < t.length; i++) {
                                String[] p = t[i].split("/", -1);
                                face[i - 1][0] = index(p[0], this.vertices.size());
                                face[i - 1][1] = p.length > 1 && !p[1].isEmpty() ? index(p[1], this.uvs.size()) : -1;
                                face[i - 1][2] = p.length > 2 && !p[2].isEmpty() ? index(p[2], this.normals.size()) : -1;
                            }
                            this.groups.computeIfAbsent(group, k -> new ArrayList<>()).add(face);
                            break;
                        }
                        default: break;
                    }
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Couldn't read the model " + this.location, e);
        }
    }

    private static float[] floats(String[] t, int count) {
        float[] values = new float[count];
        for (int i = 0; i < count && i + 1 < t.length; i++) values[i] = Float.parseFloat(t[i + 1]);
        return values;
    }

    private static int index(String text, int size) {
        int i = Integer.parseInt(text);
        return i < 0 ? size + i : i - 1;
    }

    @Override
    public String getType() {
        return "obj";
    }

    @Override
    public void renderAll() {
        parse();
        draw(this.groups.values());
    }

    @Override
    public void renderOnly(String... names) {
        parse();
        List<List<int[][]>> chosen = new ArrayList<>();
        for (Map.Entry<String, List<int[][]>> entry : this.groups.entrySet()) {
            for (String name : names) if (entry.getKey().equalsIgnoreCase(name)) chosen.add(entry.getValue());
        }
        draw(chosen);
    }

    @Override
    public void renderPart(String name) {
        renderOnly(name);
    }

    @Override
    public void renderAllExcept(String... names) {
        parse();
        List<List<int[][]>> chosen = new ArrayList<>();
        for (Map.Entry<String, List<int[][]>> entry : this.groups.entrySet()) {
            boolean skip = false;
            for (String name : names) skip |= entry.getKey().equalsIgnoreCase(name);
            if (!skip) chosen.add(entry.getValue());
        }
        draw(chosen);
    }

    private void draw(Iterable<List<int[][]>> parts) {
        if (!com.michaelsebero.portium.mods107.Mods107.rendering()) return;
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_TEX_NORMAL);
        for (List<int[][]> faces : parts) {
            for (int[][] face : faces) {
                // A face of any number of corners is a fan of triangles.
                for (int i = 1; i + 1 < face.length; i++) {
                    corner(buffer, face[0]);
                    corner(buffer, face[i]);
                    corner(buffer, face[i + 1]);
                }
            }
        }
        tessellator.draw();
    }

    private void corner(BufferBuilder buffer, int[] c) {
        float[] v = this.vertices.get(c[0]);
        float[] uv = c[1] >= 0 ? this.uvs.get(c[1]) : new float[]{0, 0};
        float[] n = c[2] >= 0 ? this.normals.get(c[2]) : new float[]{0, 1, 0};
        // OBJ's v runs up, the texture's down.
        buffer.pos(v[0], v[1], v[2]).tex(uv[0], 1.0F - uv[1]).normal(n[0], n[1], n[2]).endVertex();
    }
}
