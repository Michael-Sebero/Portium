package com.michaelsebero.portium.mods107.shim;

import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.apache.logging.log4j.LogManager;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 1.7.10 mods' reflection helpers ({@code ReflectionHelper.getPrivateValue(type, object, "readable", "srgId")} and the
 * rest). They name members by 1.7.10's readable name and the SRG id; 1.12 kept most SRG ids, which is what an
 * obfuscated game runs with. A development game runs with readable names (1.12's, often not 1.7.10's): there, each SRG
 * id is also looked up under its readable name from ForgeGradle's MCP mappings. Nothing changes in a normal game.
 */
public final class ReflectShims107 {

    private ReflectShims107() {}

    private static volatile Map<String, String> devNames;

    /** SRG id to readable name, in a development game only (empty otherwise, or without the mapping files). */
    private static Map<String, String> devNames() {
        Map<String, String> names = devNames;
        if (names != null) return names;
        synchronized (ReflectShims107.class) {
            if (devNames != null) return devNames;
            Map<String, String> loaded = new HashMap<>();
            Object deobf = net.minecraft.launchwrapper.Launch.blackboard == null ? null : net.minecraft.launchwrapper.Launch.blackboard.get("fml.deobfuscatedEnvironment");
            if (Boolean.TRUE.equals(deobf)) {
                File dir = new File(System.getProperty("user.home"), ".gradle/caches/minecraft/de/oceanlabs/mcp/mcp_stable/39");
                for (String file : new String[]{"fields.csv", "methods.csv"}) {
                    File csv = new File(dir, file);
                    if (!csv.isFile()) continue;
                    try (BufferedReader reader = Files.newBufferedReader(csv.toPath(), StandardCharsets.UTF_8)) {
                        reader.readLine();
                        for (String line; (line = reader.readLine()) != null; ) {
                            int first = line.indexOf(','), second = line.indexOf(',', first + 1);
                            if (first > 0 && second > first) loaded.put(line.substring(0, first), line.substring(first + 1, second));
                        }
                    } catch (IOException e) {
                        LogManager.getLogger("Portium/1.7.10").warn("Couldn't read {}", csv, e);
                    }
                }
            }
            devNames = Collections.unmodifiableMap(loaded);
            return devNames;
        }
    }

    /**
     * 1.7.10 fields 1.12 renamed or split, by owner: mods found them by reflection (Thaumcraft's thaumometer read the
     * item renderer's equip progress; without it the device stood a whole step too high).
     */
    private static final Map<String, String[]> ALIASES = new HashMap<>();

    static {
        String renderer = "net.minecraft.client.renderer.ItemRenderer.";
        for (String old : new String[]{"equippedProgress", "f", "field_78454_c"}) ALIASES.put(renderer + old, new String[]{"field_187469_f", "equippedProgressMainHand"});
        for (String old : new String[]{"prevEquippedProgress", "g", "field_78451_d"}) ALIASES.put(renderer + old, new String[]{"field_187470_g", "prevEquippedProgressMainHand"});
    }

    /** The names given, 1.12's for fields it renamed, then the readable names of SRG ids (a development game). */
    public static String[] names(Class<?> owner, String[] names) {
        List<String> all = new ArrayList<>(Arrays.asList(names));
        for (String name : names) {
            String[] aliases = owner == null ? null : ALIASES.get(owner.getName() + "." + name);
            if (aliases != null) for (String alias : aliases) if (!all.contains(alias)) all.add(alias);
        }
        return names(all.toArray(new String[0]));
    }

    /** The names given, then the readable names of their SRG ids (a development game). */
    public static String[] names(String[] names) {
        Map<String, String> dev = devNames();
        if (dev.isEmpty()) return names;
        List<String> all = new ArrayList<>(Arrays.asList(names));
        for (String name : names) {
            String readable = dev.get(name);
            if (readable != null && !all.contains(readable)) all.add(readable);
        }
        return all.toArray(new String[0]);
    }

    public static Field findField(Class<?> type, String... names) {
        // 1.7.10 mods grew the potion array (32 ids) by reflection to fit theirs (Witchery): Portium's table of
        // 1.7.10 ids already holds 256, so what they set goes to a field nothing reads.
        if (type == net.minecraft.potion.Potion.class && Arrays.asList(names).contains("field_76425_a")) {
            try {
                Field sink = PotionShims107.class.getDeclaredField("extendedArray");
                sink.setAccessible(true);
                return sink;
            } catch (NoSuchFieldException e) {
                throw new IllegalStateException(e);
            }
        }
        return ReflectionHelper.findField(type, names(type, names));
    }

    @SuppressWarnings("unchecked")
    public static <T, E> T getPrivateValue(Class<? super E> type, E instance, String... names) {
        return ReflectionHelper.getPrivateValue(type, instance, names(type, names));
    }

    public static <T, E> void setPrivateValue(Class<? super T> type, T instance, E value, String... names) {
        ReflectionHelper.setPrivateValue(type, instance, value, names(type, names));
    }

    @SuppressWarnings("unchecked")
    public static <T, E> T obfGetPrivateValue(Class<? super E> type, E instance, String... names) {
        return ReflectionHelper.getPrivateValue(type, instance, names(type, names));
    }

    public static <T, E> void obfSetPrivateValue(Class<? super T> type, T instance, E value, String... names) {
        ReflectionHelper.setPrivateValue(type, instance, value, names(type, names));
    }

    /** Whether the game runs with readable (development) names. */
    public static boolean deobfuscated() {
        Object deobf = net.minecraft.launchwrapper.Launch.blackboard == null ? null : net.minecraft.launchwrapper.Launch.blackboard.get("fml.deobfuscatedEnvironment");
        return Boolean.TRUE.equals(deobf);
    }

    private static final Map<String, java.lang.reflect.Method> BRIDGES = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.lang.reflect.Method NONE;

    static {
        try {
            NONE = Object.class.getMethod("hashCode");
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * A development game only: calls a 1.7.10 mod's method named by an SRG id that 1.12 also uses with the same
     * descriptor (in production the mod's method is 1.12's own, overriding it, and nothing is bridged). The method is
     * looked for below {@code base} (the adapter), so the adapter's own doesn't count.
     */
    public static void devBridge(Object target, Class<?> base, String name, Class<?>[] types, Object... args) {
        if (!deobfuscated()) return;
        String key = target.getClass().getName() + "." + name;
        java.lang.reflect.Method method = BRIDGES.computeIfAbsent(key, k -> {
            for (Class<?> type = target.getClass(); type != null && type != base; type = type.getSuperclass()) {
                try {
                    java.lang.reflect.Method found = type.getDeclaredMethod(name, types);
                    found.setAccessible(true);
                    return found;
                } catch (NoSuchMethodException ignored) {
                }
            }
            return NONE;
        });
        if (method == NONE) return;
        try {
            method.invoke(target, args);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        } catch (java.lang.reflect.InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) throw (RuntimeException) cause;
            if (cause instanceof Error) throw (Error) cause;
            throw new IllegalStateException(cause);
        }
    }
}
