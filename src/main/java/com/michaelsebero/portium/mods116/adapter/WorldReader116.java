package com.michaelsebero.portium.mods116.adapter;

import net.minecraft.world.DimensionType;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.storage.WorldInfo;

/**
 * What a 1.16 mod's own world-like classes extend: classes that implement 1.16's world interfaces ({@code IWorldReader},
 * {@code IBlockReader}...) without being worlds (Ars Nouveau's pathfinding keeps a cache of the chunks around a job in
 * one). Those interfaces are 1.12's {@code World} class here, which a class can't implement, and the fields and
 * arguments that hold them are typed as it; so these classes are worlds, with nothing of their own beyond what the mod
 * overrides (blocks, fluids, biomes, light), as {@link World116} is for the mods' wrapping worlds.
 */
public abstract class WorldReader116 extends World116 {

    protected WorldReader116() {
        super(new WorldInfo(new WorldSettings(0L, GameType.SURVIVAL, false, false, WorldType.DEFAULT), "portium_world_reader"), null,
                DimensionType.OVERWORLD, null, true, false, 0L);
    }
}
