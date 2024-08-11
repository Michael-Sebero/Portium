package com.michaelsebero.portium.mods107.api;

import net.minecraft.block.Block;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.common.eventhandler.Event;

/**
 * Forge 1.7.10's {@code BiomeEvent.GetVillageBlockID} (a village block by biome, 1.12 asks by block state): Witchery
 * posts its own and listens for it, so it's kept as 1.7.10 had it.
 */
@Event.HasResult
public class GetVillageBlockID107 extends Event {

    public Biome biome;
    public Block original;
    public int type;
    public Block replacement;

    public GetVillageBlockID107() {}

    public GetVillageBlockID107(Biome biome, Block original, int type) {
        this.biome = biome;
        this.original = original;
        this.type = type;
    }
}
