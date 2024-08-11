package com.michaelsebero.portium.mods107.shim;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * Writes to a field 1.12 made final that 1.7.10 code writes. An instance field takes {@code Field.set} once it is
 * accessible (any Java); a static one is written through {@code Unsafe}, as the old trick of clearing
 * {@code Field.modifiers} stopped working with Java 12 (Cleanroom runs on Java 25).
 */
final class FinalFields107 {

    private static final sun.misc.Unsafe UNSAFE;

    static {
        try {
            Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            UNSAFE = (sun.misc.Unsafe) f.get(null);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private FinalFields107() {}

    @SuppressWarnings("deprecation")
    static void set(Field field, Object target, Object value) throws IllegalAccessException {
        int mods = field.getModifiers();
        if (!Modifier.isStatic(mods) || !Modifier.isFinal(mods)) {
            field.set(target, value);
            return;
        }
        Object base = UNSAFE.staticFieldBase(field);
        long offset = UNSAFE.staticFieldOffset(field);
        Class<?> t = field.getType();
        if (!t.isPrimitive()) UNSAFE.putObjectVolatile(base, offset, value);
        else if (t == int.class) UNSAFE.putIntVolatile(base, offset, ((Number) value).intValue());
        else if (t == long.class) UNSAFE.putLongVolatile(base, offset, ((Number) value).longValue());
        else if (t == float.class) UNSAFE.putFloatVolatile(base, offset, ((Number) value).floatValue());
        else if (t == double.class) UNSAFE.putDoubleVolatile(base, offset, ((Number) value).doubleValue());
        else if (t == boolean.class) UNSAFE.putBooleanVolatile(base, offset, (Boolean) value);
        else if (t == byte.class) UNSAFE.putByteVolatile(base, offset, ((Number) value).byteValue());
        else if (t == short.class) UNSAFE.putShortVolatile(base, offset, ((Number) value).shortValue());
        else if (t == char.class) UNSAFE.putCharVolatile(base, offset, (Character) value);
    }
}
