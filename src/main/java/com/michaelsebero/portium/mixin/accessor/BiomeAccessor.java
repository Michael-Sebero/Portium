package com.michaelsebero.portium.mixin.accessor;

import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Biome.class)
public interface BiomeAccessor {

    /** The biome's own 1.12 water multiplier, before Forge's water colour event (where Portium sets 1.13's colours). */
    @Accessor("waterColor")
    int portium$getLegacyWaterColor();
}
