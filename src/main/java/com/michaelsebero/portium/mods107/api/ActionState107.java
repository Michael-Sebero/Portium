package com.michaelsebero.portium.mods107.api;

/**
 * A 1.7.10 mob that overrides {@code updateEntityActionState}, which 1.12 made final in {@code EntityLiving}: the override is renamed to this and
 * {@code MixinEntityLivingActionState} calls it where 1.7.10's call would have been.
 */
public interface ActionState107 {

    void portium$actionState();
}
