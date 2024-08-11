package com.michaelsebero.portium.mods107.adapter;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps a 1.7.10 world generator's state across a nested run of itself. Mods keep one generator per biome and keep a
 * tree's position and size in its fields (Thaumcraft's {@code WorldGenBigMagicTree}: {@code basePos}, {@code heightLimit},
 * {@code worldObj}); placing leaves in an unloaded chunk populates that chunk, which can run the same generator again, and
 * the outer tree then built its trunk where the inner one stood, on the canopy, with no leaves (bare log poles). On a
 * nested run the fields are copied first and put back after it.
 */
public final class GenState107 {

    private static final Object OUTERMOST = new Object();
    private static final ThreadLocal<Map<Object, Boolean>> RUNNING = ThreadLocal.withInitial(IdentityHashMap::new);
    private static final Map<Class<?>, List<Field>> FIELDS = new java.util.concurrent.ConcurrentHashMap<>();

    private GenState107() {}

    /** Before {@code generate}: {@link #OUTERMOST}, or (nested) a copy of the generator's fields. */
    public static Object enter(Object generator) {
        Map<Object, Boolean> running = RUNNING.get();
        if (running.put(generator, Boolean.TRUE) == null) return OUTERMOST;
        List<Field> fields = fields(generator.getClass());
        Object[] values = new Object[fields.size()];
        for (int i = 0; i < values.length; i++) {
            try {
                values[i] = copy(fields.get(i).get(generator));
            } catch (Throwable ignored) {
            }
        }
        return values;
    }

    /** After {@code generate} (in a finally block), with what {@link #enter} returned. */
    public static void exit(Object generator, Object state) {
        if (state == OUTERMOST) {
            RUNNING.get().remove(generator);
            return;
        }
        if (!(state instanceof Object[])) return;
        Object[] values = (Object[]) state;
        List<Field> fields = fields(generator.getClass());
        for (int i = 0; i < values.length && i < fields.size(); i++) {
            try {
                Field f = fields.get(i);
                if (!Modifier.isFinal(f.getModifiers())) f.set(generator, values[i]);
                else restoreInPlace(f.get(generator), values[i]);
            } catch (Throwable ignored) {
            }
        }
    }

    /** A final array field: its old contents back into the same array. */
    private static void restoreInPlace(Object now, Object was) {
        if (now == null || was == null || now.getClass() != was.getClass()) return;
        int length = java.lang.reflect.Array.getLength(now);
        if (length == java.lang.reflect.Array.getLength(was)) System.arraycopy(was, 0, now, 0, length);
    }

    /** Arrays are copied (a tree's position is an int[] it fills in place); other values are kept as they are. */
    private static Object copy(Object value) {
        if (value instanceof int[]) return ((int[]) value).clone();
        if (value instanceof int[][]) {
            int[][] rows = ((int[][]) value).clone();
            for (int i = 0; i < rows.length; i++) if (rows[i] != null) rows[i] = rows[i].clone();
            return rows;
        }
        if (value instanceof double[]) return ((double[]) value).clone();
        if (value instanceof float[]) return ((float[]) value).clone();
        if (value instanceof byte[]) return ((byte[]) value).clone();
        return value;
    }

    /** The mod's own instance fields (not 1.12's or Portium's), up to the first game class. */
    private static List<Field> fields(Class<?> type) {
        return FIELDS.computeIfAbsent(type, c -> {
            List<Field> out = new ArrayList<>();
            for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
                String name = k.getName();
                if (name.startsWith("net.minecraft.") || name.startsWith("com.michaelsebero.portium.")) break;
                for (Field f : k.getDeclaredFields()) {
                    int m = f.getModifiers();
                    if (Modifier.isStatic(m) || Modifier.isFinal(m) && !f.getType().isArray()) continue;
                    try {
                        f.setAccessible(true);
                        out.add(f);
                    } catch (Throwable ignored) {
                    }
                }
            }
            return out;
        });
    }
}
