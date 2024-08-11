package com.michaelsebero.portium.mods116.host;

import net.minecraft.entity.SpawnReason;

/** 1.16's spawn reason of a spawn check: 1.12 knows only whether a spawner made it. */
public final class SpawnGlue {

    public static SpawnReason reason(Object event) {
        return com.michaelsebero.portium.mods116.shim.MiscShims116.spawnedBySpawner(event) ? SpawnReason.SPAWNER : SpawnReason.NATURAL;
    }

    private SpawnGlue() {}
}
