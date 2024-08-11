package com.michaelsebero.portium.mods107.api;

/**
 * A 1.7.10 mod's creature (its template, {@code EntityCreature107}): 1.7.10's old AI, which 1.12 doesn't have. It runs for a mob
 * without AI (isAIEnabled false, no AI tasks): after 1.12's action state, or where the mob's own override called its super's.
 */
public interface LegacyCreature107 {

    void portium$legacyAI();
}
