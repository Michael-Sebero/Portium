package com.michaelsebero.portium.mods116.adapter;

import com.michaelsebero.portium.modern.Srg;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

/** 1.16's {@code BiomeManager} of a world: asks 1.12's world for the biome at a position. */
public class BiomeManager116 {

    private final World world;
    /** The world's seed, which 1.16's biome manager keeps (hashed; Create's wrapped worlds copy it). */
    @Srg("field_226833_b_")
    public final long seed;

    public BiomeManager116(World world) {
        this.world = world;
        this.seed = world.getSeed();
    }

    @Srg("func_226836_a_")
    public Biome getBiome116(BlockPos pos) {
        return this.world.getBiome(pos);
    }

    @Srg("func_226835_a_")
    public Biome getBiomeAt116(BlockPos pos) {
        return this.world.getBiome(pos);
    }
}
