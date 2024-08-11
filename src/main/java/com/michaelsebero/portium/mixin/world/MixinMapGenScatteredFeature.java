package com.michaelsebero.portium.mixin.world;

import com.michaelsebero.portium.world.gen.structure.TempleLocator;
import net.minecraft.world.gen.MapGenBase;
import net.minecraft.world.gen.structure.MapGenScatteredFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Scattered features (desert pyramids, jungle temples, witch huts, igloos) don't start where their footprint reaches a river (see TempleLocator.clearOfRivers). */
@Mixin(MapGenScatteredFeature.class)
public abstract class MixinMapGenScatteredFeature extends MapGenBase {

    @Inject(method = "canSpawnStructureAtCoords", at = @At("RETURN"), cancellable = true)
    private void portium$notOnRivers(int chunkX, int chunkZ, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && this.world != null && !TempleLocator.clearOfRivers(this.world, chunkX, chunkZ)) cir.setReturnValue(false);
    }
}
