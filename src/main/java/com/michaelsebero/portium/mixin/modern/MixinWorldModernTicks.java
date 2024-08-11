package com.michaelsebero.portium.mixin.modern;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.michaelsebero.portium.modern.ModernTicks;
import com.michaelsebero.portium.modern.adapter.ModernTileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Newer mods' tile entities tick through {@link ModernTicks}, which keeps Portium's gaps from crashing the game. */
@Mixin(World.class)
public abstract class MixinWorldModernTicks {

    @WrapOperation(method = "updateEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ITickable;update()V"))
    private void portium$tickModern(ITickable tickable, Operation<Void> original) {
        // Newer mods' block entities, and 1.7.10 mods' (whose gaps would otherwise end the game the same way).
        if (!(tickable instanceof ModernTileEntity) && !(tickable instanceof com.michaelsebero.portium.mods107.adapter.TileEntity107)) {
            original.call(tickable);
            return;
        }
        net.minecraft.tileentity.TileEntity tile = (net.minecraft.tileentity.TileEntity) tickable;
        if (ModernTicks.isOff(tile)) return;
        try {
            original.call(tickable);
        } catch (LinkageError e) {
            ModernTicks.switchOff(tile, e);
        } catch (RuntimeException e) {
            if (!ModernTicks.isLayerFault(e)) throw e;
            ModernTicks.switchOff(tile, e);
        }
    }
}
