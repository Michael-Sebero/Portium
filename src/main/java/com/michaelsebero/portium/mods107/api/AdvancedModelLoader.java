package com.michaelsebero.portium.mods107.api;

import net.minecraft.util.ResourceLocation;

/** Forge 1.7.10's {@code AdvancedModelLoader}: loads an OBJ model by its resource location. */
public final class AdvancedModelLoader {

    public static IModelCustom loadModel(ResourceLocation location) {
        if (!location.getPath().endsWith(".obj")) throw new IllegalArgumentException("Unsupported model: " + location);
        return new WavefrontObject(location);
    }

    private AdvancedModelLoader() {}
}
