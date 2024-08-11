package com.michaelsebero.portium.mods107.client;

import net.minecraft.util.ResourceLocation;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Models and block states for the 1.7.10 mods' items and blocks, which 1.7.10 drew from an icon and the block's own code: each item is a flat
 * item with its icon's texture, each block a cube of its icon (a block drawn by a mod's code is invisible to the model and drawn by the renderer
 * hooks). Registered by name as the mods register their items and blocks.
 */
public final class GeneratedAssets107 {

    private static final Map<String, String> FILES = new ConcurrentHashMap<>();

    /** An item's model ({@code models/item/<name>.json}) with this texture, a name like "thaumcraft:thaumonomicon". */
    public static void item(ResourceLocation name, String... layers) {
        item(name, false, layers);
    }

    /**
     * As {@link #item(ResourceLocation, String...)}; a handheld one is held as a tool. 1.7.10 turned an item
     * {@code isFull3D} (swords, tools, staffs) in the hand in code; 1.12 does it with the item/handheld model.
     */
    public static void item(ResourceLocation name, boolean handheld, String... layers) {
        // One layer per 1.7.10 render pass: item/generated tints layer N by colour index N, the pass 1.7.10's colour asked.
        StringBuilder textures = new StringBuilder();
        for (int i = 0; i < layers.length; i++) textures.append(i == 0 ? "" : ", ").append("\"layer").append(i).append("\": \"").append(layers[i]).append('"');
        FILES.put(name.getNamespace() + ":models/item/" + name.getPath() + ".json",
                "{\"parent\": \"minecraft:item/" + (handheld ? "handheld" : "generated") + "\", \"textures\": {" + textures + "}}");
    }

    /** The item model of a block's data value: the block's name, or {@code <name>_m<meta>} past the first. */
    public static String itemModelName(String path, int meta, boolean metas) {
        return !metas || meta == 0 ? path : path + "_m" + meta;
    }

    /**
     * A block's state file and models: one cube of these textures (by side) per data value when it has 1.7.10's
     * meta property ({@code meta=N} variants), else the one ({@code normal}); and its item's model of each.
     */
    public static void block(ResourceLocation name, Map<Integer, String[]> sidesByMeta, boolean metas) {
        block(name, sidesByMeta, metas, false);
    }

    /** The faces of a full cube, each tinted by the block's colour (tint index 0) and culled by its neighbour. */
    private static String tintedCube() {
        StringBuilder faces = new StringBuilder();
        for (String side : new String[]{"down", "up", "north", "south", "west", "east"}) {
            if (faces.length() > 0) faces.append(", ");
            faces.append('"').append(side).append("\": {\"texture\": \"#").append(side).append("\", \"cullface\": \"").append(side).append("\", \"tintindex\": 0}");
        }
        return "\"elements\": [{\"from\": [0, 0, 0], \"to\": [16, 16, 16], \"faces\": {" + faces + "}}]";
    }

    /** As above; a tinted block's faces take its colour (1.7.10's colour multiplier: leaves, grass). */
    public static void block(ResourceLocation name, Map<Integer, String[]> sidesByMeta, boolean metas, boolean tinted) {
        block(name, sidesByMeta, metas, tinted, false);
    }

    /** As above; with flat items (a plant's: 1.7.10 drew those blocks' items as their icon, not a cube). */
    public static void block(ResourceLocation name, Map<Integer, String[]> sidesByMeta, boolean metas, boolean tinted, boolean flatItems) {
        StringBuilder variants = new StringBuilder("{\"variants\": {");
        boolean first = true;
        for (Map.Entry<Integer, String[]> entry : sidesByMeta.entrySet()) {
            int meta = entry.getKey();
            String[] sides = entry.getValue();
            String path = itemModelName(name.getPath(), meta, metas);
            String model = name.getNamespace() + ":" + path;
            if (!first) variants.append(", ");
            first = false;
            variants.append("\"").append(metas ? "meta=" + meta : "normal").append("\": {\"model\": \"").append(model).append("\"}");
            if (flatItems) {
                // Crossed squares (a plant): 1.12's cross model of the icon, as 1.7.10's renderCrossedSquares drew it.
                FILES.put(name.getNamespace() + ":models/block/" + path + ".json", "{\"parent\": \"minecraft:block/" + (tinted ? "tinted_cross" : "cross")
                        + "\", \"textures\": {\"cross\": \"" + sides[2] + "\", \"particle\": \"" + sides[2] + "\"}}");
            } else
            FILES.put(name.getNamespace() + ":models/block/" + path + ".json", "{" + (tinted ? "\"parent\": \"minecraft:block/block\", " + tintedCube() : "\"parent\": \"minecraft:block/cube\"") + ", \"textures\": {"
                    + "\"down\": \"" + sides[0] + "\", \"up\": \"" + sides[1] + "\", \"north\": \"" + sides[2] + "\", \"south\": \"" + sides[3]
                    + "\", \"west\": \"" + sides[4] + "\", \"east\": \"" + sides[5] + "\", \"particle\": \"" + sides[1] + "\"}}");
            FILES.put(name.getNamespace() + ":models/item/" + path + ".json", flatItems
                    ? "{\"parent\": \"minecraft:item/generated\", \"textures\": {\"layer0\": \"" + sides[2] + "\"}}"
                    : "{\"parent\": \"" + name.getNamespace() + ":block/" + path + "\"}");
        }
        FILES.put(name.getNamespace() + ":blockstates/" + name.getPath() + ".json", variants.append("}}").toString());
    }

    /** Writes the generated files under a directory (a development aid). */
    public static void dump(java.io.File dir) {
        for (Map.Entry<String, String> entry : FILES.entrySet()) {
            int colon = entry.getKey().indexOf(':');
            java.io.File file = new java.io.File(dir, entry.getKey().substring(0, colon) + "/" + entry.getKey().substring(colon + 1));
            file.getParentFile().mkdirs();
            try {
                java.nio.file.Files.write(file.toPath(), entry.getValue().getBytes(StandardCharsets.UTF_8));
            } catch (java.io.IOException ignored) {
            }
        }
    }

    public static boolean has(ResourceLocation location) {
        return FILES.containsKey(location.getNamespace() + ":" + location.getPath());
    }

    static byte[] answer(ResourceLocation location) {
        String text = FILES.get(location.getNamespace() + ":" + location.getPath());
        return text == null ? null : text.getBytes(StandardCharsets.UTF_8);
    }

    private GeneratedAssets107() {}
}
