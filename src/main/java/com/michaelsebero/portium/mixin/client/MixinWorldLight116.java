package com.michaelsebero.portium.mixin.client;

import com.michaelsebero.portium.mods116.Mods116;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Where 1.16 render libraries learn of light changes on the client (Flywheel's LightUpdateMixin on 1.16's client chunk
 * provider, which 1.12 doesn't have): each changed position's section is noted, and handed on once a frame.
 */
@Mixin(World.class)
public abstract class MixinWorldLight116 {

    @Shadow public boolean isRemote;

    @Inject(method = "notifyLightSet", at = @At("HEAD"))
    private void portium$lightChanged(BlockPos pos, CallbackInfo ci) {
        if (this.isRemote) Mods116.lightChanged(pos);
    }
}
