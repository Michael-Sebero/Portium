package com.michaelsebero.portium.block.sculk;

import javax.annotation.Nullable;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;

/**
 * Something that hears vibrations (1.19's GameEventListener with a VibrationSystem): a sculk sensor, a sculk shrieker
 * or a warden. {@link Vibrations} sends each vibration to the listeners whose range it is in.
 */
public interface VibrationListener {

    BlockPos listenerPos();

    int listenerRange();

    /** False once the listener is gone (a broken block, a dead or unloaded warden): it is dropped from the list. */
    boolean isListening();

    /** A vibration from {@code from}, caused by {@code source} (null: none): true if the listener takes it. */
    boolean hear(BlockPos from, Vibration vibration, @Nullable Entity source);
}
