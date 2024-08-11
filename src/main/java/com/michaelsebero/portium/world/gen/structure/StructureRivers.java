package com.michaelsebero.portium.world.gen.structure;

import com.michaelsebero.portium.PortiumConfig;
import net.minecraft.init.Biomes;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeRiver;
import net.minecraftforge.common.BiomeDictionary;

/**
 * Portium: structures (all but villages) don't start where a river runs through their footprint, so none stands over
 * or straddles a river. Checked at 1.12's biome-layer resolution (four blocks), as 1.12's own area checks are, which
 * a river (several of those cells wide where it's drawn) can't slip through.
 */
public final class StructureRivers {

    /** Whether a biome is a river: 1.12's two, any river class, or one a mod tags as a river. */
    public static boolean isRiver(Biome biome) {
        if (biome == null) return false;
        if (biome == Biomes.RIVER || biome == Biomes.FROZEN_RIVER || biome instanceof BiomeRiver) return true;
        try {
            return BiomeDictionary.hasType(biome, BiomeDictionary.Type.RIVER);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /**
     * Whether a structure may start with its footprint within {@code radius} blocks of a block column: no river there
     * (always yes with the option off, or in a world whose biome source can't say).
     */
    public static boolean clear(World world, int centerX, int centerZ, int radius) {
        if (!PortiumConfig.worldGen.structuresAvoidRivers || world == null) return true;
        int x0 = (centerX - radius) >> 2;
        int z0 = (centerZ - radius) >> 2;
        int width = ((centerX + radius) >> 2) - x0 + 1;
        int depth = ((centerZ + radius) >> 2) - z0 + 1;
        Biome[] biomes;
        try {
            biomes = world.getBiomeProvider().getBiomesForGeneration(null, x0, z0, width, depth);
        } catch (RuntimeException e) {
            return true;
        }
        if (biomes == null) return true;
        for (int i = 0; i < width * depth && i < biomes.length; i++) {
            if (isRiver(biomes[i])) return false;
        }
        return true;
    }

    /** {@link #clear} about a chunk's middle. */
    public static boolean chunkClear(World world, int chunkX, int chunkZ, int radius) {
        return clear(world, (chunkX << 4) + 8, (chunkZ << 4) + 8, radius);
    }

    private StructureRivers() {}
}
