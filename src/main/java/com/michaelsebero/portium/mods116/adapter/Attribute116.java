package com.michaelsebero.portium.mods116.adapter;

import net.minecraft.entity.ai.attributes.IAttribute;

import javax.annotation.Nullable;

/**
 * What a 1.16 mod's own attributes extend in place of 1.16's {@code Attribute} (Curios' slot attributes): 1.12's attribute
 * is an interface, so the base is a class with 1.16's constructor (a name and a default value) that implements it.
 */
public class Attribute116 implements IAttribute {

    private final String name;
    private final double defaultValue;

    public Attribute116(String name, double defaultValue) {
        this.name = name;
        this.defaultValue = defaultValue;
    }

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public double getDefaultValue() {
        return this.defaultValue;
    }

    @Override
    public boolean getShouldWatch() {
        return false;
    }

    @Override
    public double clampValue(double value) {
        return value;
    }

    @Nullable
    @Override
    public IAttribute getParent() {
        return null;
    }
}
