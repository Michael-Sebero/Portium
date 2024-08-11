package com.michaelsebero.portium.mods116.host;

import net.minecraft.world.Explosion;
import net.minecraft.world.ExplosionContext;

/** What 1.16's explosion has as fields of its own types, which Portium's explosion adapter holds loosely. */
public final class ExplosionGlue {

    private static final ExplosionContext DEFAULT = new ExplosionContext();

    /** {@code explosion.context} ({@code field_234893_k_}): the context it was made with, or the default. */
    public static ExplosionContext context(Explosion explosion) {
        Object made = com.michaelsebero.portium.mods116.adapter.Explosion116.contextOf(explosion);
        return made instanceof ExplosionContext ? (ExplosionContext) made : DEFAULT;
    }

    private ExplosionGlue() {}
}
