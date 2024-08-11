package com.michaelsebero.portium.mods107.adapter;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;

/**
 * What a 1.7.10 mod's own fluids extend in place of {@code Fluid} (Ars Magica 2's liquid essence): 1.7.10's took only
 * a name (icons came later, from the block's textures); 1.12's names its still and flowing textures, water's here as
 * for fluids made directly (WorldShims107.fluid).
 */
public class Fluid107 extends Fluid {

    public Fluid107(String name) {
        super(name, new ResourceLocation("minecraft", "blocks/water_still"), new ResourceLocation("minecraft", "blocks/water_flow"));
    }
}
