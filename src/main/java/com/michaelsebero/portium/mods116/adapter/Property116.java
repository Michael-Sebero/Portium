package com.michaelsebero.portium.mods116.adapter;

import net.minecraft.block.properties.PropertyHelper;

/**
 * What a 1.16 mod's own block state property builds on (1.16's abstract {@code Property}; other references to it mean
 * 1.12's {@code IProperty}): 1.12's {@link PropertyHelper}, which has the name and value class. 1.16's
 * {@code parseValue} answers with a Java optional, 1.12's with Guava's: {@code ModernCompletion} bridges it.
 * Immersive Engineering's inverted boolean property is one.
 */
public abstract class Property116<T extends Comparable<T>> extends PropertyHelper<T> {

    protected Property116(String name, Class<T> valueClass) {
        super(name, valueClass);
    }
}
