package com.michaelsebero.portium.mixin.world;

import com.michaelsebero.portium.world.gen.structure.StructureRivers;
import net.minecraft.world.gen.MapGenBase;
import net.minecraft.world.gen.structure.StructureOceanMonument;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ocean monuments don't start where a river reaches into their 58-block footprint (1.12 counts rivers as water there):
 * see StructureRivers.
 */
@Mixin(StructureOceanMonument.class)
public abstract class MixinStructureOceanMonument extends MapGenBase {

    @Inject(method = "canSpawnStructureAtCoords", at = @At("RETURN"), cancellable = true)
    private void portium$notOnRivers(int chunkX, int chunkZ, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && this.world != null && !StructureRivers.chunkClear(this.world, chunkX, chunkZ, 29)) cir.setReturnValue(false);
    }
}
