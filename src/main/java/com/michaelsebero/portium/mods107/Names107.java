package com.michaelsebero.portium.mods107;

import org.apache.logging.log4j.LogManager;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.HashMap;
import java.util.Map;

/**
 * The names 1.12's members have where this runs. 1.7.10 mods are compiled against SRG ids ({@code func_70071_h_}); 1.12 here has
 * the same ids in a normal install, and its readable MCP names in the development environment (which tells where from the
 * mappings file the build passes in, as for the other layers).
 */
final class Names107 {

    private static final Map<String, String> READABLE = new HashMap<>();

    static {
        String path = System.getProperty("portium.modern.srgMcp");
        if (path != null && new File(path).isFile()) {
            try (BufferedReader reader = new BufferedReader(new FileReader(path))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String[] parts = line.split(" ");
                    if (parts.length >= 3 && (parts[0].equals("FD:") || parts[0].equals("MD:"))) {
                        String from = parts[1].substring(parts[1].lastIndexOf('/') + 1);
                        String to = parts[parts[0].equals("MD:") ? 3 : 2];
                        READABLE.put(from, to.substring(to.lastIndexOf('/') + 1));
                    }
                }
            } catch (java.io.IOException e) {
                LogManager.getLogger("Portium/1.7.10").warn("Couldn't read {}", path, e);
            }
        }
    }

    /** The readable name for an id, or null where there is none (a normal install, or an id 1.12 lacks). */
    static String readable(String name) {
        return READABLE.get(name);
    }

    /** What 1.12 calls a member the mod names by its SRG id (anything else is returned as it is). */
    static String member(String name) {
        if (!name.startsWith("func_") && !name.startsWith("field_")) return name;
        String readable = READABLE.get(name);
        return readable == null ? name : readable;
    }

    private Names107() {}
}
