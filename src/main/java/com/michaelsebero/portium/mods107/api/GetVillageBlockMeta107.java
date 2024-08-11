package com.michaelsebero.portium.mods107.api;

import net.minecraft.block.Block;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.common.eventhandler.Event;

/**
 * Forge 1.7.10's {@code BiomeEvent.GetVillageBlockMeta} (village blocks' metadata by biome), which 1.12 folded into the
 * block-state event: kept so mods that listen for it (Witchery's village walls) load; 1.12 never posts it.
 */
@Event.HasResult
public class GetVillageBlockMeta107 extends Event {

    public Biome biome;
    public Block original;
    public int type;
    public int replacement;

    public GetVillageBlockMeta107() {}

    public GetVillageBlockMeta107(Biome biome, Block original, int type) {
        this.biome = biome;
        this.original = original;
        this.type = type;
        this.replacement = type;
    }
}
