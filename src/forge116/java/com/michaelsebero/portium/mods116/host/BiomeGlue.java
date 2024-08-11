package com.michaelsebero.portium.mods116.host;

import net.minecraft.world.biome.Biome;

import java.lang.reflect.Method;

/** A 1.16 biome's precipitation kind, worked out from what 1.12's biome says about snow and rain. */
public final class BiomeGlue {

    private static Boolean call(Object biome, String... names) {
        for (String name : names) {
            try {
                Method method = biome.getClass().getMethod(name);
                return (Boolean) method.invoke(biome);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
            }
        }
        return null;
    }

    /** {@code biome.getPrecipitation()}. */
    public static Biome.RainType precipitation(Object biome) {
        Boolean snow = call(biome, "getEnableSnow", "func_76746_c");
        if (Boolean.TRUE.equals(snow)) return Biome.RainType.SNOW;
        Boolean rain = call(biome, "canRain", "func_76738_d");
        return Boolean.FALSE.equals(rain) ? Biome.RainType.NONE : Biome.RainType.RAIN;
    }

    private BiomeGlue() {}
}
