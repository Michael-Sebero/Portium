package com.michaelsebero.portium.modern;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * How to make the tile entities of newer mods, by class: from their tile entity type's factory. 1.12 remakes a saved
 * tile entity with its class's constructor taking nothing, which 1.16's tile entities (taking their type) lack.
 */
public final class TileEntityFactories {

    private static final Map<Class<?>, Supplier<?>> FACTORIES = new ConcurrentHashMap<>();

    public static void register(Class<?> tileClass, Supplier<?> factory) {
        FACTORIES.putIfAbsent(tileClass, factory);
    }

    /** A new tile entity of the class: by its type's factory if it has one, else by its constructor taking nothing. */
    public static Object make(Class<?> tileClass) throws InstantiationException, IllegalAccessException {
        Supplier<?> factory = FACTORIES.get(tileClass);
        return factory != null ? factory.get() : tileClass.newInstance();
    }

    /** Stands for "make it by its factory" in Cleanroom's {@code getConstructor().newInstance()} (see MixinTileEntityCreate). */
    private static final class Marker {
        public Marker() {}
    }

    private static final java.lang.reflect.Constructor<?> MARKER;
    private static final ThreadLocal<Class<?>> PENDING = new ThreadLocal<>();

    static {
        try {
            MARKER = Marker.class.getConstructor();
        } catch (NoSuchMethodException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /**
     * Cleanroom's {@code tileClass.getConstructor()}: a class made by its factory has no constructor taking nothing, so the
     * marker stands in and {@link #newInstance} makes it by the factory.
     */
    public static java.lang.reflect.Constructor<?> constructor(Class<?> tileClass, Class<?>[] parameters) throws NoSuchMethodException {
        if (parameters.length == 0 && FACTORIES.containsKey(tileClass)) {
            PENDING.set(tileClass);
            return MARKER;
        }
        return tileClass.getConstructor(parameters);
    }

    /** Cleanroom's {@code constructor.newInstance()}: the factory's tile entity for the marker. */
    public static Object newInstance(java.lang.reflect.Constructor<?> constructor, Object[] arguments) throws ReflectiveOperationException {
        if (constructor == MARKER) {
            Class<?> tileClass = PENDING.get();
            PENDING.remove();
            return make(tileClass);
        }
        return arguments.length == 0 ? make(constructor.getDeclaringClass()) : constructor.newInstance(arguments);
    }

    private TileEntityFactories() {}
}
