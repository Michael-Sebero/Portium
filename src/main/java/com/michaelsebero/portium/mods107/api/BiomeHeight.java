package com.michaelsebero.portium.mods107.api;

/** 1.7.10's {@code BiomeGenBase.Height}: a biome's root height and its variation. */
public class BiomeHeight {

    public float field_150777_a;
    public float field_150776_b;

    public BiomeHeight(float rootHeight, float variation) {
        this.field_150777_a = rootHeight;
        this.field_150776_b = variation;
    }

    public BiomeHeight func_150775_a() {
        return new BiomeHeight(this.field_150777_a * 0.8F, this.field_150776_b * 0.6F);
    }
}
