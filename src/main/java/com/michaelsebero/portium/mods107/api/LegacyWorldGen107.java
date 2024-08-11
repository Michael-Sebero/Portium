package com.michaelsebero.portium.mods107.api;

import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;

import java.util.Random;

/** A 1.7.10 mod's world generator (FML's IWorldGenerator), as Portium calls it: its 1.7.10 {@code generate} (see LegacyGen107). */
public interface LegacyWorldGen107 {

    void portium$generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider generator, IChunkProvider provider);
}
