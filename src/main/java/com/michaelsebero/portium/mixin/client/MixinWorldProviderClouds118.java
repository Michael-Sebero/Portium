package com.michaelsebero.portium.mixin.client;

import com.michaelsebero.portium.world.v118.gen.ChunkGenerator118;
import com.michaelsebero.portium.world.v118.gen.Generation118Events;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldProviderSurface;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.18's clouds float at y 192 (1.12's at 128): 256 here, where the Overworld of 1.18.2 generation stands 64 higher. */
@Mixin(WorldProvider.class)
public abstract class MixinWorldProviderClouds118 {

    @Shadow protected World world;

    @Inject(method = "getCloudHeight", at = @At("HEAD"), cancellable = true)
    private void portium$clouds118(CallbackInfoReturnable<Float> cir) {
        if ((Object) this instanceof WorldProviderSurface && this.world != null && Generation118Events.is118(this.world)) {
            cir.setReturnValue(192.0F + ChunkGenerator118.OFFSET);
        }
    }
}
