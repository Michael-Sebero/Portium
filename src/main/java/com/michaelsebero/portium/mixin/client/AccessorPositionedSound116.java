package com.michaelsebero.portium.mixin.client;

import net.minecraft.client.audio.PositionedSound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 1.16's sounds move by setting their position (in doubles), which 1.12's keep protected as floats (see ClientShims116). */
@Mixin(PositionedSound.class)
public interface AccessorPositionedSound116 {

    @Accessor("xPosF")
    void portium$setX(float x);

    @Accessor("yPosF")
    void portium$setY(float y);

    @Accessor("zPosF")
    void portium$setZ(float z);
}
