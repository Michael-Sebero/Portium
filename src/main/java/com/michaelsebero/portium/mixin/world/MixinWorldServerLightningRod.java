package com.michaelsebero.portium.mixin.world;

import com.michaelsebero.portium.block.caves.BlockLightningRod;
import com.michaelsebero.portium.init.PortiumBlocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.17: natural lightning strikes the nearest open-skied lightning rod within 128 blocks before anything else. */
@Mixin(WorldServer.class)
public abstract class MixinWorldServerLightningRod {

    @Inject(method = "adjustPosToNearbyEntity", at = @At("HEAD"), cancellable = true)
    private void portium$lightningRod(BlockPos pos, CallbackInfoReturnable<BlockPos> cir) {
        if (PortiumBlocks.LIGHTNING_ROD == null) return;
        BlockPos rod = BlockLightningRod.findRod((WorldServer) (Object) this, pos);
        if (rod != null) cir.setReturnValue(rod);
    }
}
