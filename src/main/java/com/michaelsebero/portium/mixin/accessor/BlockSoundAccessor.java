package com.michaelsebero.portium.mixin.accessor;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Block's protected setSoundType, for giving shared block classes (fences, doors, logs) a wood's own sounds. */
@Mixin(Block.class)
public interface BlockSoundAccessor {

    @Invoker("setSoundType")
    Block portium$setSoundType(SoundType sound);
}
