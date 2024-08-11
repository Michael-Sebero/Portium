package com.michaelsebero.portium.mixin.accessor;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The setters of a block that 1.7.10 made public and 1.12 protected, for the 1.7.10 mods' calls from outside their blocks. */
@Mixin(Block.class)
public interface BlockInvoker {

    @Invoker("setSoundType")
    Block portium$setSoundType(SoundType sound);

    @Invoker("setLightLevel")
    Block portium$setLightLevel(float level);

    @Invoker("setLightOpacity")
    Block portium$setLightOpacity(int opacity);

    @Invoker("setTickRandomly")
    Block portium$setTickRandomly(boolean ticks);
}
