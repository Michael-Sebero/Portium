package com.michaelsebero.portium.mixin.world;

import com.michaelsebero.portium.world.v118.gen.ChunkGenerator118;
import com.michaelsebero.portium.world.v118.gen.Generation118Events;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureStart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;

/**
 * Ocean monuments stand at y 39 to 61 in 1.12 and in 1.18 (whose sea level is 63): in an Overworld of 1.18.2
 * generation, 64 blocks higher, as its sea is. Runs whenever the start is built, also when rebuilt after loading.
 */
@Mixin(targets = "net.minecraft.world.gen.structure.StructureOceanMonument$StartMonument")
public abstract class MixinStartMonument118 extends StructureStart {

    @Inject(method = "create", at = @At("RETURN"))
    private void portium$raise118(World world, Random random, int chunkX, int chunkZ, CallbackInfo ci) {
        if (!Generation118Events.is118Generator(world) || this.components.isEmpty() || this.components.get(0).getBoundingBox().minY != 39) return;
        for (StructureComponent component : this.components) {
            component.offset(0, ChunkGenerator118.OFFSET, 0);
            if (component instanceof MonumentBuildingAccessor) {
                for (StructureComponent room : ((MonumentBuildingAccessor) component).portium$getChildPieces()) room.offset(0, ChunkGenerator118.OFFSET, 0);
            }
        }
        this.updateBoundingBox();
    }
}
