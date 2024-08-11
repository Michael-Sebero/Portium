package com.michaelsebero.portium.mods107.shim;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Members of 1.12's classes that 1.7.10 had public and 1.12 made private or protected (an item entity's age, a
 * particle's position, an event's result): a 1.7.10 mod's use of one is translated into a call here, which reaches
 * it by reflection (Translator107's access pass). Keys are {@code owner.name:desc} for fields and
 * {@code owner.name(desc)} for methods, by the names they have at run time.
 */
public final class Access107 {

    private static final Map<String, Field> FIELDS = new ConcurrentHashMap<>();
    private static final Map<String, Method> METHODS = new ConcurrentHashMap<>();

    private Access107() {}

    public static Object get(Object target, String key) {
        try {
            return field(key).get(target);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(key, e);
        }
    }

    public static void set(Object target, Object value, String key) {
        try {
            FinalFields107.set(field(key), target, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(key, e);
        }
    }

    public static Object getStatic(String key) {
        return get(null, key);
    }

    public static void setStatic(Object value, String key) {
        set(null, value, key);
    }

    public static Object invoke(Object target, Object[] arguments, String key) {
        try {
            return method(key).invoke(target, arguments);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(key, e);
        } catch (java.lang.reflect.InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) throw (RuntimeException) cause;
            if (cause instanceof Error) throw (Error) cause;
            throw new IllegalStateException(key, cause);
        }
    }

    private static Class<?> owner(String key, int end) {
        try {
            return Class.forName(key.substring(0, end).replace('/', '.'), false, Access107.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("No class for " + key, e);
        }
    }

    private static Field field(String key) {
        return FIELDS.computeIfAbsent(key, k -> {
            int colon = k.indexOf(':');
            int dot = k.lastIndexOf('.', colon);
            String name = k.substring(dot + 1, colon);
            for (Class<?> each = owner(k, dot); each != null; each = each.getSuperclass()) {
                try {
                    Field found = each.getDeclaredField(name);
                    found.setAccessible(true);
                    // A final field 1.7.10 code writes (rare) is written by FinalFields107, as 1.7.10's wasn't final.
                    return found;
                } catch (NoSuchFieldException e) {
                    // Up the hierarchy.
                }
            }
            throw new IllegalStateException("No field " + k);
        });
    }

    private static Method method(String key) {
        return METHODS.computeIfAbsent(key, k -> {
            int paren = k.indexOf('(');
            int dot = k.lastIndexOf('.', paren);
            String name = k.substring(dot + 1, paren);
            String desc = k.substring(paren);
            for (Class<?> each = owner(k, dot); each != null; each = each.getSuperclass()) {
                for (Method method : each.getDeclaredMethods()) {
                    if (method.getName().equals(name) && org.objectweb.asm.Type.getMethodDescriptor(method).equals(desc)) {
                        method.setAccessible(true);
                        return method;
                    }
                }
            }
            throw new IllegalStateException("No method " + k);
        });
    }
}
